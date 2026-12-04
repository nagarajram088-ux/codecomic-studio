package com.codecomic.service;

import com.codecomic.dto.CodeDiagnostic;
import com.codecomic.dto.DebugAnalysisResult;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java multi-language debugger and error classifier supporting Java (with real javac),
 * Python, JavaScript, TypeScript, C, C++, Go, Rust, SQL, and generic code blocks.
 */
@Service
public class MultiLanguageDebugger {

    private static final Pattern PYTHON_BLOCK_HEADER = Pattern.compile(
        "^\\s*(?:async\\s+)?(?:def|class|if|elif|else|for|while|try|except|finally|with)\\b(.*)$"
    );
    private static final Pattern ASSIGN_EXACT_ONE_EQUALS = Pattern.compile(
        "(?<![=!<>:+\\-*/%&|^~?])=(?![=>])"
    );
    private static final Pattern DIV_ZERO = Pattern.compile("(?:/|//|%)\\s*0(?![\\d.])");
    private static final Pattern STRING_EQ_JAVA = Pattern.compile(
        "(\\b[A-Za-z_][A-Za-z0-9_]*\\b)\\s*==\\s*(\"[^\"]*\")|(\"[^\"]*\")\\s*==\\s*(\\b[A-Za-z_][A-Za-z0-9_]*\\b)"
    );
    private static final Pattern IDENTIFIER_TOKEN = Pattern.compile("\\b([a-z][A-Za-z0-9_]{1,20})\\b");
    private static final Pattern QUOTED_VAR_IN_MSG = Pattern.compile("'([a-zA-Z_$][a-zA-Z0-9_$]*)'");
    private static final Pattern RUST_CHAR_LITERAL = Pattern.compile(
        "^'(?:[^'\\\\\\r\\n]|\\\\(?:['\"\\\\ntr0]|x[0-9a-fA-F]{2}|u\\{[0-9a-fA-F_]{1,6}\\}))'"
    );
    private static final Set<String> NON_NULL_RECEIVERS = Set.of("System", "Math", "Arrays", "Collections", "Objects", "Console", "window", "document", "console");
    private static final Set<String> KEYWORDS = Set.of(
        "public", "private", "protected", "class", "static", "void", "return", "if", "else",
        "for", "while", "int", "double", "float", "boolean", "true", "false", "null", "new",
        "import", "package", "def", "print", "len", "range", "none", "const", "let", "var",
        "function", "console", "log", "select", "from", "where", "delete", "update", "insert",
        "into", "main", "args", "std", "cout", "endl", "include", "fmt", "func", "println",
        "java", "util", "lang", "io", "time", "math", "net", "system", "out", "err", "string", "override",
        "push", "pop", "peek", "length", "size", "add", "get"
    );

    private final LanguageDetector languageDetector;
    private final JavaCompilerAnalyzer javaCompilerAnalyzer;
    private final LocalizationService localizationService;

    public MultiLanguageDebugger(
        LanguageDetector languageDetector,
        JavaCompilerAnalyzer javaCompilerAnalyzer,
        LocalizationService localizationService
    ) {
        this.languageDetector = languageDetector;
        this.javaCompilerAnalyzer = javaCompilerAnalyzer;
        this.localizationService = localizationService;
    }

    public DebugAnalysisResult analyze(String code, String requestedLanguage, String spokenLanguage) {
        String detectedLanguage = languageDetector.detect(code, requestedLanguage);
        String lang = localizationService.normalizeLang(spokenLanguage);
        String[] lines = code.split("\\R", -1);

        List<CodeDiagnostic> diagnostics = new ArrayList<>();

        if ("java".equals(detectedLanguage)) {
            diagnostics.addAll(javaCompilerAnalyzer.compileCheck(code));
        }

        // Structural delimiter & quote check across all languages
        diagnostics.addAll(checkDelimiters(code, lines, detectedLanguage));

        // Language-specific syntax & semantic checks
        switch (detectedLanguage) {
            case "java" -> analyzeJavaSemantics(code, lines, diagnostics);
            case "python" -> analyzePython(code, lines, diagnostics);
            case "javascript", "typescript" -> analyzeJsTs(code, lines, detectedLanguage, diagnostics);
            case "c", "cpp" -> analyzeCpp(code, lines, diagnostics);
            case "go" -> analyzeGo(code, lines, diagnostics);
            case "rust" -> analyzeRust(code, lines, diagnostics);
            case "sql" -> analyzeSql(code, lines, diagnostics);
            default -> analyzeGeneric(lines, diagnostics);
        }

        checkDivisionByZero(lines, detectedLanguage, diagnostics);

        List<CodeDiagnostic> deduped = deduplicateDiagnostics(diagnostics);
        String severity = computeOverallSeverity(deduped);
        String primaryErrorType = deduped.isEmpty() ? "CleanCode" : deduped.getFirst().errorType();
        String errorSummary = buildSummary(deduped, lang);
        String fixedCode = buildFixedCode(code, detectedLanguage, deduped);
        String conceptKey = inferConceptKey(code, detectedLanguage, deduped);
        LocalizationService.ConceptCopy concept = localizationService.conceptFor(conceptKey, lang);
        List<String> symbols = extractSymbols(code);

        return new DebugAnalysisResult(
            detectedLanguage,
            primaryErrorType,
            severity,
            errorSummary,
            deduped,
            fixedCode,
            conceptKey,
            concept.title(),
            concept.explanation(),
            symbols
        );
    }

    private List<CodeDiagnostic> checkDelimiters(String code, String[] lines, String language) {
        List<CodeDiagnostic> found = new ArrayList<>();
        Deque<BracketEntry> stack = new ArrayDeque<>();
        boolean inLineComment = false;
        boolean inBlockComment = false;
        char activeQuote = 0;
        int quoteLine = 1;
        int line = 1;
        int col = 0;

        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            char next = i + 1 < code.length() ? code.charAt(i + 1) : '\0';

            if (c == '\n') {
                boolean multiLineQuoteAllowed =
                    (activeQuote == '`' && ("javascript".equals(language) || "typescript".equals(language) || "go".equals(language)))
                        || (activeQuote == '\'' && "sql".equals(language));
                if ((activeQuote == '"' || activeQuote == '\'') && !multiLineQuoteAllowed) {
                    found.add(new CodeDiagnostic(
                        quoteLine,
                        Math.max(1, col),
                        "SyntaxError",
                        "COMPILE_ERROR",
                        "Unclosed String Literal",
                        "A string literal opened on line " + quoteLine + " was never closed before the end of the line.",
                        "Add the matching closing quote " + activeQuote + ".",
                        excerpt(lines, quoteLine)
                    ));
                    activeQuote = 0;
                }
                inLineComment = false;
                line++;
                col = 0;
                continue;
            }
            col++;

            if (inLineComment) continue;
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                    col++;
                }
                continue;
            }
            if (activeQuote != 0) {
                // In SQL, '' inside single-quoted strings escapes a literal apostrophe; in raw backtick strings no backslash escape applies
                if (c == '\\' && activeQuote != '`' && !"sql".equals(language)) {
                    if (next != '\n' && next != '\r' && next != '\0') {
                        i++;
                        col++;
                    }
                } else if (c == '\'' && activeQuote == '\'' && "sql".equals(language) && next == '\'') {
                    i++;
                    col++;
                } else if (c == activeQuote) {
                    activeQuote = 0;
                }
                continue;
            }

            if (c == '/' && next == '/' && !"python".equals(language) && !"sql".equals(language)) {
                inLineComment = true;
                continue;
            }
            if (c == '#' && ("python".equals(language) || "ruby".equals(language) || "php".equals(language)
                || ("generic".equals(language) && !code.startsWith("#include", i) && !code.startsWith("#define", i)))) {
                inLineComment = true;
                continue;
            }
            if (c == '-' && next == '-' && "sql".equals(language)) {
                inLineComment = true;
                continue;
            }
            if (c == '/' && next == '*' && !"python".equals(language)) {
                inBlockComment = true;
                i++;
                col++;
                continue;
            }

            // Distinguish Rust lifetime annotation ('a, 'static) from char literal ('a', '\n')
            if (c == '\'' && "rust".equals(language)) {
                String tail = code.substring(i, Math.min(code.length(), i + 16));
                Matcher charLit = RUST_CHAR_LITERAL.matcher(tail);
                if (charLit.find()) {
                    int span = charLit.end() - 1;
                    i += span;
                    col += span;
                }
                continue;
            }

            if (c == '"' || c == '\''
                || (c == '`' && ("javascript".equals(language) || "typescript".equals(language) || "go".equals(language)))) {
                // Handle Python triple quotes respecting backslash escapes
                if ("python".equals(language) && (c == '"' || c == '\'')
                    && next == c && i + 2 < code.length() && code.charAt(i + 2) == c) {
                    int openLine = line;
                    int openCol = col;
                    int endPos = findClosingTripleQuote(code, i + 3, c);
                    if (endPos < 0) {
                        found.add(new CodeDiagnostic(openLine, openCol, "SyntaxError", "COMPILE_ERROR",
                            "Unclosed Triple-Quoted String", "Triple-quoted string opened on line " + openLine + " is not closed.",
                            "Add closing triple quotes.", excerpt(lines, openLine)));
                        break;
                    }
                    for (int k = i + 3; k <= endPos + 2; k++) {
                        if (code.charAt(k) == '\n') {
                            line++;
                            col = 0;
                        } else {
                            col++;
                        }
                    }
                    i = endPos + 2;
                    continue;
                }
                activeQuote = c;
                quoteLine = line;
                continue;
            }

            if (c == '(' || c == '{' || c == '[') {
                stack.push(new BracketEntry(c, line, col));
            } else if (c == ')' || c == '}' || c == ']') {
                if (stack.isEmpty()) {
                    found.add(new CodeDiagnostic(
                        line, col, "SyntaxError", "COMPILE_ERROR",
                        "Unexpected Closing Delimiter '" + c + "'",
                        "Found closing '" + c + "' at line " + line + " without a matching opening bracket.",
                        "Remove the extra '" + c + "' or add its matching opening bracket.",
                        excerpt(lines, line)
                    ));
                } else {
                    BracketEntry open = stack.pop();
                    if (!matches(open.ch(), c)) {
                        found.add(new CodeDiagnostic(
                            line, col, "SyntaxError", "COMPILE_ERROR",
                            "Mismatched Brackets",
                            "Opened '" + open.ch() + "' on line " + open.line() + " but encountered '" + c + "' on line " + line + ".",
                            "Replace '" + c + "' with '" + closingFor(open.ch()) + "'.",
                            excerpt(lines, line)
                        ));
                    }
                }
            }
        }

        if (activeQuote != 0) {
            found.add(new CodeDiagnostic(
                quoteLine, 1, "SyntaxError", "COMPILE_ERROR",
                "Unclosed String Literal",
                "String opened on line " + quoteLine + " reaches end of input without closing.",
                "Add closing " + activeQuote + ".",
                excerpt(lines, quoteLine)
            ));
        }

        while (!stack.isEmpty()) {
            BracketEntry unclosed = stack.pop();
            found.add(new CodeDiagnostic(
                unclosed.line(), unclosed.col(), "SyntaxError", "COMPILE_ERROR",
                "Unclosed '" + unclosed.ch() + "'",
                "Opening '" + unclosed.ch() + "' on line " + unclosed.line() + " is never closed.",
                "Add matching '" + closingFor(unclosed.ch()) + "' to close the block/expression.",
                excerpt(lines, unclosed.line())
            ));
        }
        return found;
    }

    private int findClosingTripleQuote(String code, int startIdx, char q) {
        for (int idx = startIdx; idx <= code.length() - 3; idx++) {
            char ch = code.charAt(idx);
            if (ch == '\\') {
                idx++;
                continue;
            }
            if (ch == q && code.charAt(idx + 1) == q && code.charAt(idx + 2) == q) {
                return idx;
            }
        }
        return -1;
    }

    private void analyzeJavaSemantics(String code, String[] lines, List<CodeDiagnostic> diagnostics) {
        Map<String, Integer> nullVars = new LinkedHashMap<>();
        Pattern javaNullDecl = Pattern.compile("\\b(?:String|[A-Z][A-Za-z0-9_<>]*)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*null\\s*;");
        Pattern javaNonNullAssign = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*(?!null\\s*;)[^=].*;");

        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String trimmed = stripLineComment(lines[i], "//");
            if (trimmed.isEmpty()) continue;
            String codeOnly = stripStringLiterals(trimmed);

            Matcher mNull = javaNullDecl.matcher(codeOnly);
            if (mNull.find()) {
                nullVars.put(mNull.group(1), ln);
            } else {
                Matcher mReassign = javaNonNullAssign.matcher(codeOnly);
                if (mReassign.find()) {
                    nullVars.remove(mReassign.group(1));
                }
            }

            checkNullDereference(nullVars, ln, lines[i], codeOnly, "java", diagnostics);

            if (STRING_EQ_JAVA.matcher(trimmed).find()) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "ReferenceEqualityBug", "LOGIC_BUG",
                    "String Compared Using '==' Instead of .equals()",
                    "In Java, '==' checks reference memory equality rather than string characters.",
                    "Replace `a == \"text\"` with `\"text\".equals(a)` to avoid false negatives and NullPointerExceptions.",
                    trimmed
                ));
            }

            if (codeOnly.matches(".*<=\\s*[A-Za-z_][A-Za-z0-9_]*\\.(?:length|size\\(\\))(?!\\s*-\\s*1).*")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "IndexOutOfBoundsRisk", "RUNTIME_RISK",
                    "Off-by-One Loop Condition (<= length)",
                    "Using '<=' against .length or .size() accesses index == length, triggering ArrayIndexOutOfBoundsException / IndexOutOfBoundsException.",
                    "Change '<=' to '<' so the loop stops at length - 1.",
                    trimmed
                ));
            }

            if (codeOnly.matches(".*\\bwhile\\s*\\(\\s*true\\s*\\).*") && !code.contains("break") && !code.contains("return")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "InfiniteLoopRisk", "LOGIC_BUG",
                    "Unbounded Infinite Loop",
                    "`while (true)` has no reachable `break` or `return` exit condition.",
                    "Add a clear loop exit condition or `break;` statement.",
                    trimmed
                ));
            }
        }
    }

    private void analyzePython(String code, String[] lines, List<CodeDiagnostic> diagnostics) {
        Map<String, Integer> nullVars = new LinkedHashMap<>();
        Pattern noneAssign = Pattern.compile("^([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*None\\b");
        Pattern nonNullAssign = Pattern.compile("^([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*(?!None\\b)[^=].+");

        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String raw = lines[i];
            String trimmed = stripLineComment(raw, "#");
            if (trimmed.isEmpty()) continue;
            String codeOnly = stripStringLiterals(trimmed);

            Matcher blockMatcher = PYTHON_BLOCK_HEADER.matcher(codeOnly);
            boolean isHeaderStart = blockMatcher.matches();
            boolean hasCompleteHeaderLine = parenBalance(codeOnly) == 0 && bracketBalance(codeOnly) == 0;
            boolean hasColon = codeOnly.contains(":");

            if (isHeaderStart && hasCompleteHeaderLine && !hasColon && !trimmed.endsWith("\\")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, raw.length(), "SyntaxError", "COMPILE_ERROR",
                    "Missing ':' in Python Block Statement",
                    "Python control-flow and function headers must end with a colon ':'.",
                    "Append ':' at the end of line " + ln + ".",
                    trimmed
                ));
            }

            // Indentation check ONLY on real block headers ending with ':' (never dict literals)
            if (isHeaderStart && codeOnly.trim().endsWith(":") && i + 1 < lines.length) {
                int j = i + 1;
                while (j < lines.length && stripLineComment(lines[j], "#").isEmpty()) {
                    j++;
                }
                if (j < lines.length) {
                    int currentIndent = leadingSpaces(raw);
                    int nextIndent = leadingSpaces(lines[j]);
                    if (nextIndent <= currentIndent) {
                        diagnostics.add(new CodeDiagnostic(
                            j + 1, 1, "IndentationError", "COMPILE_ERROR",
                            "Expected Indented Block",
                            "Line " + (j + 1) + " follows a ':' block header on line " + ln + " and must be indented further.",
                            "Indent line " + (j + 1) + " by 4 spaces.",
                            lines[j].trim()
                        ));
                    }
                }
            }

            if (codeOnly.matches("^def\\s+\\w+\\s*\\([^)]*=\\s*(\\[\\]|\\{\\})[^)]*\\).*")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "MutableDefaultArgumentBug", "LOGIC_BUG",
                    "Mutable Default Argument in Function",
                    "Default list/dict values in Python `def` are created once and shared across all future calls.",
                    "Use `None` as default and initialize `arg = [] if arg is None else arg` inside the function.",
                    trimmed
                ));
            }

            if (codeOnly.matches("^(?:if|elif|while)\\b.*")) {
                String condOnly = stripPythonCallKeywordArgs(codeOnly);
                if (ASSIGN_EXACT_ONE_EQUALS.matcher(condOnly).find() && !codeOnly.contains(":=")) {
                    diagnostics.add(new CodeDiagnostic(
                        ln, 1, "AssignmentInConditionBug", "COMPILE_ERROR",
                        "Assignment '=' Used in Condition",
                        "Python does not allow '=' assignment inside `if`/`while` conditions (did you mean '=='?).",
                        "Replace '=' with '==' for comparison.",
                        trimmed
                    ));
                }
            }

            if (codeOnly.contains("range(len(") && codeOnly.contains("+ 1")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "IndexOutOfBoundsRisk", "RUNTIME_RISK",
                    "Off-by-One IndexError in range(len(...) + 1)",
                    "`range(len(seq) + 1)` generates index `len(seq)` which causes `IndexError: list index out of range`.",
                    "Use `range(len(seq))` or iterate directly with `for item in seq:`.",
                    trimmed
                ));
            }

            Matcher mNone = noneAssign.matcher(codeOnly);
            if (mNone.find()) {
                nullVars.put(mNone.group(1), ln);
            } else {
                Matcher mReassign = nonNullAssign.matcher(codeOnly);
                if (mReassign.find()) {
                    nullVars.remove(mReassign.group(1));
                }
            }
            checkNullDereference(nullVars, ln, raw, codeOnly, "python", diagnostics);

            if (codeOnly.matches("^while\\s+True\\s*:.*") && !code.contains("break") && !code.contains("return")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "InfiniteLoopRisk", "LOGIC_BUG",
                    "Unbounded while True Loop",
                    "`while True:` has no `break` or `return` statement.",
                    "Add an exit condition or `break`.",
                    trimmed
                ));
            }
        }
    }

    private void analyzeJsTs(String code, String[] lines, String language, List<CodeDiagnostic> diagnostics) {
        Map<String, Integer> nullVars = new LinkedHashMap<>();
        Pattern nullDecl = Pattern.compile("(?:const|let|var)\\s+([a-zA-Z_$][a-zA-Z0-9_$]*)(?:\\s*:[^=]+)?\\s*=\\s*(?:null|undefined)\\b");
        Pattern nonNullAssign = Pattern.compile("\\b([a-zA-Z_$][a-zA-Z0-9_$]*)\\s*=\\s*(?!null\\b|undefined\\b)[^=>].+");

        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String trimmed = stripLineComment(lines[i], "//");
            if (trimmed.isEmpty()) continue;
            String codeOnly = stripStringLiterals(trimmed);

            String cond = extractBalancedCondition(codeOnly);
            if (cond != null && ASSIGN_EXACT_ONE_EQUALS.matcher(cond).find()) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "AssignmentInConditionBug", "LOGIC_BUG",
                    "Assignment '=' Inside Condition",
                    "Condition evaluates an assignment (`=`) instead of strict equality (`===`), mutating the left operand.",
                    "Replace `=` with `===` inside the condition.",
                    trimmed
                ));
            }

            if (codeOnly.matches(".*<=\\s*[A-Za-z_][A-Za-z0-9_]*\\.length(?!\\s*-\\s*1).*")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "IndexOutOfBoundsRisk", "RUNTIME_RISK",
                    "Off-by-One Loop Accessing Undefined Element",
                    "`i <= arr.length` visits `arr[arr.length]`, which is `undefined` in " + language + ".",
                    "Use strict `<` (`i < arr.length`).",
                    trimmed
                ));
            }

            Matcher nullAssign = nullDecl.matcher(codeOnly);
            if (nullAssign.find()) {
                nullVars.put(nullAssign.group(1), ln);
            } else {
                Matcher mReassign = nonNullAssign.matcher(codeOnly);
                if (mReassign.find()) {
                    nullVars.remove(mReassign.group(1));
                }
            }
            checkNullDereference(nullVars, ln, lines[i], codeOnly, language, diagnostics);

            if (codeOnly.matches(".*\\bwhile\\s*\\(\\s*true\\s*\\).*") && !code.contains("break") && !code.contains("return")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "InfiniteLoopRisk", "LOGIC_BUG",
                    "Unbounded Infinite Loop",
                    "`while (true)` lacks a `break` or `return` exit path.",
                    "Add a termination condition.",
                    trimmed
                ));
            }
        }
    }

    private void analyzeCpp(String code, String[] lines, List<CodeDiagnostic> diagnostics) {
        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String trimmed = stripLineComment(lines[i], "//");
            if (trimmed.isEmpty()) continue;
            String codeOnly = stripStringLiterals(trimmed);

            if (codeOnly.contains("gets(")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "SecurityVulnerability", "RUNTIME_RISK",
                    "Buffer Overflow Risk: unsafe gets()",
                    "`gets()` performs no bounds checking and causes stack buffer overflow vulnerabilities.",
                    "Replace `gets(buf)` with `fgets(buf, sizeof(buf), stdin)` or `std::getline`.",
                    trimmed
                ));
            }

            String cond = extractBalancedCondition(codeOnly);
            if (cond != null && ASSIGN_EXACT_ONE_EQUALS.matcher(cond).find()) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "AssignmentInConditionBug", "LOGIC_BUG",
                    "Assignment '=' Inside Condition",
                    "Using `=` in `if (...)` assigns a value instead of comparing with `==`.",
                    "Replace `=` with `==`.",
                    trimmed
                ));
            }

            if (codeOnly.matches(".*\\bfor\\s*\\([^;]*;[^;]*<=\\s*(?:n|size|len|sizeof\\([^)]*\\))(?!\\s*-\\s*1)[^;]*;.*")
                && !codeOnly.matches(".*\\bfor\\s*\\([^;]*=\\s*1\\s*;.*")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "IndexOutOfBoundsRisk", "RUNTIME_RISK",
                    "Off-by-One Buffer/Array Index",
                    "`<=` iterates one step past the valid `[0, N-1]` range, causing undefined behavior or segfault.",
                    "Use `<` instead of `<=`.",
                    trimmed
                ));
            }

            String nextTrimmed = nextNonEmptyTrimmed(lines, i + 1);
            if (needsCppSemicolon(codeOnly, nextTrimmed)) {
                diagnostics.add(new CodeDiagnostic(
                    ln, trimmed.length(), "SyntaxError", "COMPILE_ERROR",
                    "Missing Semicolon ';'",
                    "C/C++ statement on line " + ln + " is missing a terminating semicolon ';'.",
                    "Append ';' at the end of the statement.",
                    trimmed
                ));
            }
        }
    }

    private void analyzeGo(String code, String[] lines, List<CodeDiagnostic> diagnostics) {
        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String trimmed = stripLineComment(lines[i], "//");
            if (trimmed.isEmpty()) continue;
            String codeOnly = stripStringLiterals(trimmed);

            if (codeOnly.matches(".*<=\\s*len\\([^)]+\\)(?!\\s*-\\s*1).*")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "IndexOutOfBoundsRisk", "RUNTIME_RISK",
                    "Slice Index Out of Range (<= len)",
                    "Accessing `slice[len(slice)]` panics at runtime in Go.",
                    "Change `<= len(...)` to `< len(...)`.",
                    trimmed
                ));
            }
            if (codeOnly.matches(".*\\bfor\\s*\\{\\s*$") && !code.contains("break") && !code.contains("return")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "InfiniteLoopRisk", "LOGIC_BUG",
                    "Unbounded Infinite `for { }` Loop",
                    "Infinite `for` loop has no `break` or `return` exit condition.",
                    "Add a loop termination branch.",
                    trimmed
                ));
            }
        }
    }

    private void analyzeRust(String code, String[] lines, List<CodeDiagnostic> diagnostics) {
        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String trimmed = stripLineComment(lines[i], "//");
            if (trimmed.isEmpty()) continue;
            String codeOnly = stripStringLiterals(trimmed);

            if (codeOnly.contains(".unwrap()")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "PanicRisk", "RUNTIME_RISK",
                    "Unchecked .unwrap() Panic Hazard",
                    "Calling `.unwrap()` panics and aborts the thread if the Option/Result is `None` or `Err`.",
                    "Replace `.unwrap()` with `match`, `if let`, or `.unwrap_or_default()`.",
                    trimmed
                ));
            }
            if (codeOnly.matches(".*\\.\\.=\\s*[A-Za-z_][A-Za-z0-9_]*\\.len\\(\\).*")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "IndexOutOfBoundsRisk", "RUNTIME_RISK",
                    "Inclusive Range Out-of-Bounds (..=vec.len())",
                    "Rust `0..=vec.len()` includes `vec.len()`, causing an index-out-of-bounds panic.",
                    "Use half-open range `0..vec.len()` or iterate with `.iter()`.",
                    trimmed
                ));
            }
            if (codeOnly.startsWith("let ")
                && !codeOnly.endsWith(";")
                && !codeOnly.endsWith("{")
                && !codeOnly.endsWith("=")
                && parenBalance(codeOnly) == 0
                && bracketBalance(codeOnly) == 0) {
                diagnostics.add(new CodeDiagnostic(
                    ln, trimmed.length(), "SyntaxError", "COMPILE_ERROR",
                    "Missing Semicolon ';' on let Binding",
                    "`let` statements in Rust require a trailing semicolon ';'.",
                    "Add ';' at the end of line " + ln + ".",
                    trimmed
                ));
            }
        }
    }

    private void analyzeSql(String code, String[] lines, List<CodeDiagnostic> diagnostics) {
        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String trimmed = stripLineComment(lines[i], "--");
            if (trimmed.isEmpty()) continue;
            String upper = stripStringLiterals(trimmed).toUpperCase(Locale.ROOT);

            boolean isSetAssignment = upper.contains("SET ") && !upper.contains("WHERE ");
            if (!isSetAssignment && (upper.matches(".*\\b(?:WHERE|AND|OR|HAVING|ON)\\b.*(?:=|!=|<>)\\s*NULL\\b.*")
                || upper.matches("^(?:WHERE|AND|OR|HAVING|ON)\\b.*(?:=|!=|<>)\\s*NULL\\b.*"))) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "NullComparisonBug", "LOGIC_BUG",
                    "Invalid NULL Comparison (= NULL)",
                    "In SQL three-valued logic, `col = NULL` evaluates to UNKNOWN (never true).",
                    "Use `IS NULL` or `IS NOT NULL` instead.",
                    trimmed
                ));
            }
            if ((upper.startsWith("DELETE FROM ") || upper.startsWith("UPDATE ")) && !code.toUpperCase(Locale.ROOT).contains("WHERE")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "UnboundedMutationRisk", "RUNTIME_RISK",
                    "Unfiltered DELETE / UPDATE Without WHERE",
                    "Executing DELETE or UPDATE without a WHERE clause mutates or wipes every row in the table.",
                    "Add a specific `WHERE` predicate before running.",
                    trimmed
                ));
            }
        }
    }

    private void analyzeGeneric(String[] lines, List<CodeDiagnostic> diagnostics) {
        for (int i = 0; i < lines.length; i++) {
            int ln = i + 1;
            String rawTrim = lines[i].trim();
            if (rawTrim.isEmpty()) continue;
            String stripped = stripLineComment(lines[i], "//");
            stripped = stripLineComment(stripped, "#");
            String trimmed = stripStringLiterals(stripped.trim());
            if (trimmed.matches("(?i).*<=\\s*(?:[A-Za-z_$][A-Za-z0-9_$]*\\.)?(?:length|size|count)(?:\\(\\s*\\))?(?!\\s*-\\s*1).*")
                || trimmed.matches("(?i).*<=\\s*count\\s*\\([^)]+\\)(?!\\s*-\\s*1).*")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "IndexOutOfBoundsRisk", "RUNTIME_RISK",
                    "Off-by-One Boundary Condition",
                    "Loop condition uses `<=` against collection length/size/count, which overflows 0-indexed collections.",
                    "Replace `<=` with `<`.",
                    rawTrim
                ));
            }
            String cond = extractBalancedCondition(trimmed);
            if (cond != null && ASSIGN_EXACT_ONE_EQUALS.matcher(cond).find()
                && !trimmed.contains(":=") && !trimmed.contains("=>")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, 1, "AssignmentInConditionBug", "LOGIC_BUG",
                    "Possible Assignment (=) Inside Condition",
                    "Single '=' inside an if/while condition may overwrite a variable instead of comparing values.",
                    "Use '==' (or '===') for equality comparison.",
                    rawTrim
                ));
            }
        }
    }

    private void checkDivisionByZero(String[] lines, String language, List<CodeDiagnostic> diagnostics) {
        String marker = ("python".equals(language) || "ruby".equals(language)) ? "#" : ("sql".equals(language) ? "--" : "//");
        for (int i = 0; i < lines.length; i++) {
            String line = stripLineComment(lines[i], marker);
            if ("php".equals(language) || "generic".equals(language)) {
                line = stripLineComment(line, "#");
            }
            String codeOnly = stripStringLiterals(line);
            if (DIV_ZERO.matcher(codeOnly).find()) {
                diagnostics.add(new CodeDiagnostic(
                    i + 1, 1, "ArithmeticDivisionByZero", "RUNTIME_RISK",
                    "Division by Zero Hazard",
                    "Dividing by literal `0` causes an arithmetic exception (`ArithmeticException` / `ZeroDivisionError`) or `Infinity`.",
                    "Ensure the divisor is non-zero or guard with `if (divisor != 0)`.",
                    line
                ));
            }
        }
    }

    private void checkNullDereference(
        Map<String, Integer> nullVars,
        int ln,
        String rawLine,
        String codeOnly,
        String language,
        List<CodeDiagnostic> diagnostics
    ) {
        for (Map.Entry<String, Integer> entry : nullVars.entrySet()) {
            String varName = entry.getKey();
            int initLine = entry.getValue();
            if (ln <= initLine) continue;
            Pattern deref = Pattern.compile("\\b" + Pattern.quote(varName) + "\\.");
            if (!deref.matcher(codeOnly).find()) continue;

            if ("java".equals(language) && !codeOnly.contains(varName + " != null")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, Math.max(1, rawLine.indexOf(varName) + 1),
                    "NullPointerRisk", "RUNTIME_RISK",
                    "Potential NullPointerException",
                    "Variable '" + varName + "' was initialized to null on line " + initLine + " and dereferenced via '" + varName + ".' without a null guard.",
                    "Guard with `if (" + varName + " != null)` or initialize a non-null default.",
                    rawLine.trim()
                ));
            } else if ("python".equals(language) && !codeOnly.contains("is not None")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, Math.max(1, rawLine.indexOf(varName) + 1),
                    "NullPointerRisk", "RUNTIME_RISK",
                    "AttributeError on None Value",
                    "Variable '" + varName + "' was set to None on line " + initLine + " and accessed without an `is not None` check.",
                    "Guard with `if " + varName + " is not None:`.",
                    rawLine.trim()
                ));
            } else if (("javascript".equals(language) || "typescript".equals(language))
                && !codeOnly.contains(varName + "?.") && !codeOnly.contains(varName + " != null") && !codeOnly.contains(varName + " !== null")) {
                diagnostics.add(new CodeDiagnostic(
                    ln, Math.max(1, rawLine.indexOf(varName) + 1),
                    "NullPointerRisk", "RUNTIME_RISK",
                    "TypeError: Cannot Read Properties of " + varName,
                    "'" + varName + "' was assigned null/undefined on line " + initLine + " and dereferenced without optional chaining (`?.`).",
                    "Use `" + varName + "?.` or guard before property access.",
                    rawLine.trim()
                ));
            }
        }
    }

    private boolean needsCppSemicolon(String codeOnly, String nextTrimmed) {
        if (codeOnly.startsWith("#") || codeOnly.endsWith(";") || codeOnly.endsWith("{")
            || codeOnly.endsWith("}") || codeOnly.endsWith(":") || codeOnly.endsWith(",") || codeOnly.endsWith("\\")) {
            return false;
        }
        if (parenBalance(codeOnly) != 0 || bracketBalance(codeOnly) != 0) {
            return false;
        }
        if (nextTrimmed.startsWith("{")) {
            return false;
        }
        if (codeOnly.matches("^(?:if|else|for|while|switch)\\b.*\\)$")) {
            return false;
        }
        return codeOnly.matches(".*\\b(?:return|int|double|float|char|bool|std::cout|printf|cout)\\b.*");
    }

    private String buildFixedCode(String code, String language, List<CodeDiagnostic> diagnostics) {
        if (diagnostics.isEmpty()) {
            return code;
        }
        String[] lines = code.split("\\R", -1);
        for (CodeDiagnostic d : diagnostics) {
            int idx = d.line() - 1;
            if (idx < 0 || idx >= lines.length) continue;
            String line = lines[idx];
            switch (d.errorType()) {
                case "ReferenceEqualityBug" -> lines[idx] = line
                    .replaceAll("(\\b[A-Za-z_][A-Za-z0-9_]*\\b)\\s*==\\s*(\"[^\"]*\")", "$2.equals($1)")
                    .replaceAll("(\"[^\"]*\")\\s*==\\s*(\\b[A-Za-z_][A-Za-z0-9_]*\\b)", "$1.equals($2)");
                case "IndexOutOfBoundsRisk" -> {
                    if ("python".equals(language)) {
                        lines[idx] = line.replaceAll("range\\(len\\(([^)]+)\\)\\s*\\+\\s*1\\)", "range(len($1))");
                    } else if ("rust".equals(language)) {
                        lines[idx] = line.replace("..=", "..");
                    } else {
                        lines[idx] = line.replaceAll("<=(\\s*(?:[A-Za-z_$][A-Za-z0-9_$]*\\.(?:length|Length|size\\(\\)|size|count)|len\\([^)]+\\)|count\\([^)]+\\)|n\\b|size\\b|len\\b|sizeof\\([^)]*\\)|length\\b))", "<$1");
                    }
                }
                case "AssignmentInConditionBug" -> {
                    String eq = ("javascript".equals(language) || "typescript".equals(language)) ? "===" : "==";
                    lines[idx] = replaceSingleEqualsInCondition(line, eq);
                }
                case "NullComparisonBug" -> lines[idx] = line
                    .replaceAll("(?i)(WHERE|AND|OR|HAVING|ON)(\\s+[^\\n]*?)!=\\s*NULL\\b", "$1$2IS NOT NULL")
                    .replaceAll("(?i)(WHERE|AND|OR|HAVING|ON)(\\s+[^\\n]*?)<>\\s*NULL\\b", "$1$2IS NOT NULL")
                    .replaceAll("(?i)(WHERE|AND|OR|HAVING|ON)(\\s+[^\\n]*?)(?<![!<>])=\\s*NULL\\b", "$1$2IS NULL");
                case "NullPointerRisk" -> {
                    String targetVar = extractNullTargetVar(d, line);
                    if ("javascript".equals(language) || "typescript".equals(language)) {
                        if (targetVar != null) {
                            lines[idx] = line.replaceAll("\\b" + Pattern.quote(targetVar) + "\\.", targetVar + "?.");
                        }
                    } else if ("java".equals(language)) {
                        if (targetVar != null) {
                            String indent = line.substring(0, leadingSpaces(line));
                            lines[idx] = indent + "if (" + targetVar + " != null) { " + line.trim() + " }";
                        }
                    } else if ("python".equals(language)) {
                        if (targetVar != null) {
                            String indent = line.substring(0, leadingSpaces(line));
                            lines[idx] = indent + "if " + targetVar + " is not None:\n" + indent + "    " + line.trim();
                        }
                    }
                }
                case "PanicRisk" -> lines[idx] = line.replace(".unwrap()", ".unwrap_or_default()");
                case "UnboundedMutationRisk" -> {
                    if (!line.toUpperCase(Locale.ROOT).contains("WHERE")) {
                        lines[idx] = line.replaceFirst(";\\s*$", " WHERE /* add condition */ id = ?;");
                    }
                }
                case "ArithmeticDivisionByZero" -> lines[idx] = line.replaceAll("(?:/|//|%)\\s*0(?![\\d.])", "/ 1 /* guarded non-zero divisor */");
                case "SyntaxError" -> {
                    String trimmed = line.trim();
                    if ("python".equals(language) && PYTHON_BLOCK_HEADER.matcher(trimmed).matches() && !trimmed.contains(":")) {
                        lines[idx] = line + ":";
                    } else if (("java".equals(language) || "cpp".equals(language) || "c".equals(language) || "rust".equals(language))
                        && !trimmed.endsWith(";") && !trimmed.endsWith("{") && !trimmed.endsWith("}") && d.title().contains("Semicolon")) {
                        lines[idx] = line + ";";
                    }
                }
                case "IndentationError" -> lines[idx] = "    " + line.stripLeading();
                default -> { /* leave line intact if no automatic rewrite */ }
            }
        }
        String joined = String.join("\n", lines);
        String strippedAll = stripStringLiterals(joined);
        long openBraces = strippedAll.chars().filter(ch -> ch == '{').count();
        long closeBraces = strippedAll.chars().filter(ch -> ch == '}').count();
        if (openBraces > closeBraces && !"python".equals(language) && !"sql".equals(language)) {
            joined += "\n" + "}".repeat((int) Math.min(3, openBraces - closeBraces));
        }
        return joined;
    }

    private String extractNullTargetVar(CodeDiagnostic d, String line) {
        if (d.explanation() != null) {
            Matcher msgVar = QUOTED_VAR_IN_MSG.matcher(d.explanation());
            if (msgVar.find()) {
                return msgVar.group(1);
            }
        }
        Matcher m = Pattern.compile("\\b([a-zA-Z_$][a-zA-Z0-9_$]*)\\.").matcher(stripStringLiterals(line));
        while (m.find()) {
            String candidate = m.group(1);
            if (!NON_NULL_RECEIVERS.contains(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private String replaceSingleEqualsInCondition(String line, String equalityOp) {
        StringBuilder out = new StringBuilder();
        boolean inSingle = false;
        boolean inDouble = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            char prev = i > 0 ? line.charAt(i - 1) : '\0';
            char next = i + 1 < line.length() ? line.charAt(i + 1) : '\0';

            if (!inSingle && c == '"' && prev != '\\') inDouble = !inDouble;
            else if (!inDouble && c == '\'' && prev != '\\') inSingle = !inSingle;

            if (!inSingle && !inDouble && c == '='
                && "=!<:+-*/%&|^~?".indexOf(prev) < 0
                && next != '=' && next != '>') {
                out.append(equalityOp);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private String extractBalancedCondition(String codeOnly) {
        Matcher kw = Pattern.compile("\\b(?:if|while)\\s*\\(").matcher(codeOnly);
        if (!kw.find()) {
            return null;
        }
        int openIdx = kw.end() - 1;
        int depth = 0;
        for (int i = openIdx; i < codeOnly.length(); i++) {
            char c = codeOnly.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return codeOnly.substring(openIdx + 1, i);
                }
            }
        }
        return codeOnly.substring(openIdx + 1);
    }

    private String stripPythonCallKeywordArgs(String codeOnly) {
        // Blank paren groups inside if/while condition calls like `if check(flag=True):`
        Matcher kw = Pattern.compile("^(?:if|elif|while)\\b").matcher(codeOnly);
        if (!kw.find()) return codeOnly;
        String tail = codeOnly.substring(kw.end());
        return kw.group() + tail.replaceAll("(\\b[A-Za-z_][A-Za-z0-9_]*\\s*\\([^()]*)=", "$1==");
    }

    private String inferConceptKey(String code, String language, List<CodeDiagnostic> diagnostics) {
        if (code.matches("(?is).*\\b(Stack|push|pop|peek|LIFO)\\b.*")
            && (code.contains("push(") || code.contains("pop(") || code.contains("Stack"))) {
            return "stack_and_lifo";
        }
        if (!diagnostics.isEmpty()) {
            String err = diagnostics.getFirst().errorType();
            if (err.contains("NullPointer") || err.contains("PanicRisk")) return "null_safety";
            if (err.contains("IndexOutOfBounds")) return "bounds_and_loops";
            if (err.contains("ReferenceEquality") || err.contains("AssignmentInCondition")) return "equality_and_assignment";
            if (err.contains("DivisionByZero")) return "arithmetic_safety";
            if (err.contains("TypeMismatch")) return "type_safety";
            if (err.contains("InfiniteLoop")) return "recursion_and_flow";
            if (err.contains("NullComparison") || err.contains("UnboundedMutation") || "sql".equals(language)) return "query_safety";
            if (err.contains("Syntax") || err.contains("Indentation") || err.contains("MissingReturn")) return "syntax_structure";
        }
        if ("sql".equals(language)) return "query_safety";
        if (code.contains("for ") || code.contains("while ") || code.contains("range(")) {
            return code.matches("(?s).*\\bfactorial|fibonacci|recurs.*") ? "recursion_and_flow" : "bounds_and_loops";
        }
        return "modular_flow";
    }

    private String buildSummary(List<CodeDiagnostic> diagnostics, String lang) {
        if (diagnostics.isEmpty()) {
            return localizationService.text(lang, "clean_summary");
        }
        CodeDiagnostic top = diagnostics.getFirst();
        String template = localizationService.text(lang, "error_prefix");
        return String.format(template, top.errorType(), top.line(), top.explanation());
    }

    private List<String> extractSymbols(String code) {
        Set<String> symbols = new LinkedHashSet<>();
        Matcher m = IDENTIFIER_TOKEN.matcher(code);
        while (m.find() && symbols.size() < 4) {
            String sym = m.group(1);
            if (!KEYWORDS.contains(sym.toLowerCase(Locale.ROOT))) {
                symbols.add(sym);
            }
        }
        if (symbols.isEmpty()) {
            symbols.add("mainFlow");
        }
        return List.copyOf(symbols);
    }

    private List<CodeDiagnostic> deduplicateDiagnostics(List<CodeDiagnostic> list) {
        List<CodeDiagnostic> unique = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (CodeDiagnostic d : list) {
            String key = d.line() + ":" + d.errorType() + ":" + d.title();
            if (seen.add(key)) {
                unique.add(d);
            }
        }
        return unique;
    }

    private String computeOverallSeverity(List<CodeDiagnostic> diagnostics) {
        if (diagnostics.isEmpty()) return "CLEAN";
        boolean hasCompile = diagnostics.stream().anyMatch(d -> "COMPILE_ERROR".equals(d.severity()));
        if (hasCompile) return "COMPILE_ERROR";
        boolean hasRuntime = diagnostics.stream().anyMatch(d -> "RUNTIME_RISK".equals(d.severity()));
        return hasRuntime ? "RUNTIME_RISK" : "LOGIC_BUG";
    }

    private String stripLineComment(String line, String marker) {
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inBacktick = false;
        int mLen = marker.length();
        for (int i = 0; i <= line.length() - mLen; i++) {
            char c = line.charAt(i);
            char prev = i > 0 ? line.charAt(i - 1) : '\0';
            if (!inSingle && !inBacktick && c == '"' && prev != '\\') inDouble = !inDouble;
            else if (!inDouble && !inBacktick && c == '\'' && prev != '\\') inSingle = !inSingle;
            else if (!inSingle && !inDouble && c == '`') inBacktick = !inBacktick;
            else if (!inSingle && !inDouble && !inBacktick && line.regionMatches(i, marker, 0, mLen)) {
                return line.substring(0, i).trim();
            }
        }
        return line.trim();
    }

    private String stripStringLiterals(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        char quote = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            char prev = i > 0 ? s.charAt(i - 1) : '\0';
            if (quote == 0) {
                if (c == '"' || c == '\'' || c == '`') {
                    // Keep Rust lifetime quotes untouched when followed by identifier and not closed cleanly
                    if (c == '\'' && !RUST_CHAR_LITERAL.matcher(s.substring(i, Math.min(s.length(), i + 12))).find()
                        && i + 1 < s.length() && Character.isLetter(s.charAt(i + 1)) && s.indexOf('\'', i + 1) < 0) {
                        sb.append(c);
                        continue;
                    }
                    quote = c;
                    sb.append(c);
                } else {
                    sb.append(c);
                }
            } else {
                if (c == quote && prev != '\\') {
                    quote = 0;
                    sb.append(c);
                } else {
                    sb.append(' ');
                }
            }
        }
        return sb.toString();
    }

    private int parenBalance(String s) {
        int b = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '(') b++;
            else if (s.charAt(i) == ')') b--;
        }
        return b;
    }

    private int bracketBalance(String s) {
        int b = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '[') b++;
            else if (s.charAt(i) == ']') b--;
        }
        return b;
    }

    private String nextNonEmptyTrimmed(String[] lines, int startIdx) {
        for (int j = startIdx; j < lines.length; j++) {
            String t = lines[j].trim();
            if (!t.isEmpty()) return t;
        }
        return "";
    }

    private int leadingSpaces(String s) {
        int count = 0;
        while (count < s.length() && (s.charAt(count) == ' ' || s.charAt(count) == '\t')) {
            count += s.charAt(count) == '\t' ? 4 : 1;
        }
        return count;
    }

    private String excerpt(String[] lines, int oneBasedLine) {
        if (oneBasedLine < 1 || oneBasedLine > lines.length) return "";
        return lines[oneBasedLine - 1].trim();
    }

    private boolean matches(char open, char close) {
        return (open == '(' && close == ')') || (open == '{' && close == '}') || (open == '[' && close == ']');
    }

    private char closingFor(char open) {
        return switch (open) {
            case '(' -> ')';
            case '{' -> '}';
            case '[' -> ']';
            default -> ')';
        };
    }

    private record BracketEntry(char ch, int line, int col) {}
}
