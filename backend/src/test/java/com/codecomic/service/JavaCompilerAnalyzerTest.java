package com.codecomic.service;

import com.codecomic.dto.CodeDiagnostic;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JavaCompilerAnalyzerTest {

    private final JavaCompilerAnalyzer analyzer = new JavaCompilerAnalyzer();

    @Test
    void detectsMissingSemicolonInFullJavaClassWithExactLine() {
        String code = """
            public class BrokenDemo {
                public static void main(String[] args) {
                    int score = 42
                    System.out.println(score);
                }
            }
            """;
        List<CodeDiagnostic> diagnostics = analyzer.compileCheck(code);
        assertThat(diagnostics).isNotEmpty();
        assertThat(diagnostics.getFirst().severity()).isEqualTo("COMPILE_ERROR");
        assertThat(diagnostics.getFirst().line()).isEqualTo(3);
    }

    @Test
    void compilesBareJavaSnippetWithoutClassWrapperAndMapsLinesCorrectly() {
        String snippet = """
            int a = 10;
            String name = 123;
            System.out.println(name);
            """;
        List<CodeDiagnostic> diagnostics = analyzer.compileCheck(snippet);
        assertThat(diagnostics).isNotEmpty();
        assertThat(diagnostics.getFirst().line()).isEqualTo(2);
        assertThat(diagnostics.getFirst().errorType()).contains("TypeMismatchError");
    }

    @Test
    void returnsEmptyDiagnosticsForValidJavaSnippet() {
        String snippet = """
            int a = 10;
            int b = 20;
            System.out.println(a + b);
            """;
        assertThat(analyzer.compileCheck(snippet)).isEmpty();
    }

    @Test
    void mapsBareSnippetErrorsAccuratelyWhenImportsPrecedeCode() {
        String snippet = """
            import java.time.LocalDate;
            int x = 10;
            int broken = "oops";
            System.out.println(LocalDate.now());
            """;
        List<CodeDiagnostic> diagnostics = analyzer.compileCheck(snippet);
        assertThat(diagnostics).isNotEmpty();
        assertThat(diagnostics.getFirst().line()).isEqualTo(3);
    }

    @Test
    void usesPublicTopLevelClassNameWhenHelperClassAppearsFirst() {
        String code = """
            class Helper {
                static int value() { return 7; }
            }
            public class MainApp {
                public static void main(String[] args) {
                    System.out.println(Helper.value());
                }
            }
            """;
        assertThat(analyzer.compileCheck(code)).isEmpty();
    }
}
