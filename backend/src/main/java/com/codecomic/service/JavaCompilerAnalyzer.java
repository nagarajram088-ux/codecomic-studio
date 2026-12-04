package com.codecomic.service;

import com.codecomic.dto.CodeDiagnostic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs sandboxed, time-bounded in-memory JDK javac compilation checks without touching disk,
 * annotation processors, or executing untrusted bytecode.
 */
@Service
public class JavaCompilerAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(JavaCompilerAnalyzer.class);
    private static final int MAX_BRACE_DEPTH = 120;
    private static final int MAX_DIAGNOSTICS = 25;
    private static final long COMPILE_TIMEOUT_SECONDS = 3;

    private static final Pattern PUBLIC_TOP_LEVEL_TYPE = Pattern.compile(
        "(?m)^\\s*public\\s+(?:final\\s+|abstract\\s+)?(?:class|interface|enum|record)\\s+([A-Za-z_][A-Za-z0-9_]*)"
    );
    private static final Pattern ANY_TOP_LEVEL_TYPE = Pattern.compile(
        "(?m)^\\s*(?:final\\s+|abstract\\s+)?(?:class|interface|enum|record)\\s+([A-Za-z_][A-Za-z0-9_]*)"
    );
    private static final Pattern IMPORT_OR_PACKAGE_LINE = Pattern.compile(
        "(?m)^\\s*(package|import)\\s+[^;]+;\\s*$"
    );

    public List<CodeDiagnostic> compileCheck(String userCode) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null || userCode == null || userCode.isBlank()) {
            return List.of();
        }
        if (exceedsNestingLimit(userCode)) {
            return List.of(new CodeDiagnostic(
                1, 1, "SyntaxError", "COMPILE_ERROR",
                "Excessive Nesting Depth",
                "Code nesting exceeds safe analysis limits (" + MAX_BRACE_DEPTH + " levels).",
                "Flatten deeply nested blocks or generic expressions before compiling.",
                ""
            ));
        }

        WrappedSource wrapped = prepareSource(userCode);
        String[] lines = userCode.split("\\R", -1);

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            return CompletableFuture
                .supplyAsync(() -> executeJavac(compiler, wrapped, lines), executor)
                .orTimeout(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .join();
        } catch (Exception ex) {
            log.warn("Sandboxed javac skipped/timed out: {}", ex.getClass().getSimpleName());
            return List.of();
        }
    }

    private List<CodeDiagnostic> executeJavac(JavaCompiler compiler, WrappedSource wrapped, String[] lines) {
        DiagnosticCollector<JavaFileObject> collector = new DiagnosticCollector<>();
        try (StandardJavaFileManager stdManager = compiler.getStandardFileManager(collector, Locale.ENGLISH, StandardCharsets.UTF_8);
             InMemoryJavaFileManager memManager = new InMemoryJavaFileManager(stdManager)) {

            stdManager.setLocation(StandardLocation.SOURCE_PATH, List.of());
            stdManager.setLocation(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());

            JavaFileObject sourceObj = new InMemorySourceFile(wrapped.className(), wrapped.source());
            JavaCompiler.CompilationTask task = compiler.getTask(
                null,
                memManager,
                collector,
                List.of("-Xlint:none", "-proc:none", "-implicit:none"),
                null,
                List.of(sourceObj)
            );
            task.call();
        } catch (Throwable ex) {
            log.warn("In-memory javac execution aborted: {}", ex.getClass().getSimpleName());
            return List.of();
        }

        List<CodeDiagnostic> results = new ArrayList<>();
        for (Diagnostic<? extends JavaFileObject> diag : collector.getDiagnostics()) {
            if (diag.getKind() != Diagnostic.Kind.ERROR) {
                continue;
            }
            if (results.size() >= MAX_DIAGNOSTICS) {
                break;
            }
            int rawLine = (int) diag.getLineNumber();
            int mappedLine = mapRawLineToUserLine(rawLine, wrapped, lines.length);
            int column = Math.max(1, (int) diag.getColumnNumber());
            String message = diag.getMessage(Locale.ENGLISH);
            String errorType = classifyJavacMessage(message);
            String excerpt = mappedLine >= 1 && mappedLine <= lines.length ? lines[mappedLine - 1].trim() : "";

            results.add(new CodeDiagnostic(
                mappedLine,
                column,
                errorType,
                "COMPILE_ERROR",
                "Java Compiler Error",
                message,
                hintForJavacMessage(message),
                excerpt
            ));
        }
        return results;
    }

    private int mapRawLineToUserLine(int rawLine, WrappedSource wrapped, int userLineCount) {
        if (!wrapped.isHarness()) {
            return Math.max(1, Math.min(userLineCount, rawLine));
        }
        // Extracted imports sit at lines 1..importLineNumbers.size()
        if (rawLine >= 1 && rawLine <= wrapped.importLineNumbers().size()) {
            return wrapped.importLineNumbers().get(rawLine - 1);
        }
        int adjusted = rawLine - wrapped.bodyStartOffset();
        return Math.max(1, Math.min(userLineCount, adjusted));
    }

    private WrappedSource prepareSource(String userCode) {
        Matcher publicMatcher = PUBLIC_TOP_LEVEL_TYPE.matcher(userCode);
        if (publicMatcher.find()) {
            return new WrappedSource(publicMatcher.group(1), userCode, false, List.of(), 0);
        }
        Matcher anyMatcher = ANY_TOP_LEVEL_TYPE.matcher(userCode);
        if (anyMatcher.find()) {
            return new WrappedSource(anyMatcher.group(1), userCode, false, List.of(), 0);
        }

        // Bare snippet without class wrapper: extract import/package lines while preserving body line alignment
        StringBuilder imports = new StringBuilder();
        StringBuilder body = new StringBuilder();
        List<Integer> importLineNumbers = new ArrayList<>();
        String[] lines = userCode.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (IMPORT_OR_PACKAGE_LINE.matcher(line).matches()) {
                if (!line.trim().startsWith("package ")) {
                    imports.append(line).append('\n');
                    importLineNumbers.add(i + 1);
                }
                // Preserve exact line numbering inside body
                body.append('\n');
            } else {
                body.append(line).append('\n');
            }
        }
        String wrappedSource = imports
            + "import java.util.*;\n"
            + "public class SnippetHarness { public static void main(String[] args) throws Exception {\n"
            + body
            + "}\n}\n";
        int bodyStartOffset = importLineNumbers.size() + 2;
        return new WrappedSource("SnippetHarness", wrappedSource, true, importLineNumbers, bodyStartOffset);
    }

    private boolean exceedsNestingLimit(String code) {
        int depth = 0;
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{' || c == '(') {
                depth++;
                if (depth > MAX_BRACE_DEPTH) {
                    return true;
                }
            } else if ((c == '}' || c == ')') && depth > 0) {
                depth--;
            }
        }
        return false;
    }

    private String classifyJavacMessage(String msg) {
        String lower = msg.toLowerCase(Locale.ROOT);
        if (lower.contains("incompatible types")) return "TypeMismatchError";
        if (lower.contains("cannot find symbol")) return "UnresolvedSymbolError";
        if (lower.contains("';' expected") || lower.contains("reached end of file") || lower.contains("illegal start")) {
            return "SyntaxError";
        }
        if (lower.contains("might not have been initialized")) return "UninitializedVariableError";
        if (lower.contains("missing return statement")) return "MissingReturnError";
        return "CompilationError";
    }

    private String hintForJavacMessage(String msg) {
        String lower = msg.toLowerCase(Locale.ROOT);
        if (lower.contains("';' expected")) return "Add the missing semicolon ';' at the end of the statement.";
        if (lower.contains("incompatible types")) return "Match the expression type to the declared variable/return type or parse explicitly.";
        if (lower.contains("cannot find symbol")) return "Check spelling, scope, or add the missing variable declaration / import.";
        if (lower.contains("reached end of file")) return "Close any unclosed '{', '(', or string literal before the end of the file.";
        if (lower.contains("missing return statement")) return "Ensure every execution path in a non-void method returns a value.";
        return "Fix the syntax or type mismatch reported by javac at this line.";
    }

    private record WrappedSource(
        String className,
        String source,
        boolean isHarness,
        List<Integer> importLineNumbers,
        int bodyStartOffset
    ) {}

    private static final class InMemorySourceFile extends SimpleJavaFileObject {
        private final String code;

        InMemorySourceFile(String className, String code) {
            super(URI.create("string:///" + className.replace('.', '/') + Kind.SOURCE.extension), Kind.SOURCE);
            this.code = code;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return code;
        }
    }

    private static final class InMemoryClassFile extends SimpleJavaFileObject {
        private final ByteArrayOutputStream baos = new ByteArrayOutputStream();

        InMemoryClassFile(String className, Kind kind) {
            super(URI.create("mem:///" + className.replace('.', '/') + kind.extension), kind);
        }

        @Override
        public OutputStream openOutputStream() {
            return baos;
        }
    }

    private static final class InMemoryJavaFileManager extends ForwardingJavaFileManager<StandardJavaFileManager> {
        InMemoryJavaFileManager(StandardJavaFileManager fileManager) {
            super(fileManager);
        }

        @Override
        public JavaFileObject getJavaFileForOutput(Location location, String className, JavaFileObject.Kind kind, FileObject sibling) {
            return new InMemoryClassFile(className, kind);
        }

        @Override
        public FileObject getFileForOutput(Location location, String packageName, String relativeName, FileObject sibling) {
            throw new UnsupportedOperationException("Disk output is disabled in sandboxed mode");
        }
    }
}
