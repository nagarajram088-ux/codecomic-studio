package com.codecomic.service;

import com.codecomic.dto.DebugAnalysisResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MultiLanguageDebuggerTest {

    private final MultiLanguageDebugger debugger =
        new MultiLanguageDebugger(new LanguageDetector(), new JavaCompilerAnalyzer(), new LocalizationService());

    @Test
    void detectsJavaNullPointerAndStringEqualityBugs() {
        String code = """
            public class AuthCheck {
                public static void main(String[] args) {
                    String role = null;
                    if (role == "admin") {
                        System.out.println(role.length());
                    }
                }
            }
            """;
        DebugAnalysisResult res = debugger.analyze(code, "auto", "en");
        assertThat(res.detectedLanguage()).isEqualTo("java");
        assertThat(res.diagnostics()).isNotEmpty();
        assertThat(res.primaryErrorType()).isIn("NullPointerRisk", "ReferenceEqualityBug");
        assertThat(res.fixedCode()).contains(".equals(");
    }

    @Test
    void detectsPythonMissingColonAndOffByOneRange() {
        String code = """
            nums = [10, 20, 30]
            def total(items)
                s = 0
                for i in range(len(items) + 1):
                    s += items[i]
                return s
            """;
        DebugAnalysisResult res = debugger.analyze(code, "auto", "en");
        assertThat(res.detectedLanguage()).isEqualTo("python");
        assertThat(res.diagnostics()).extracting("errorType")
            .anyMatch(t -> t.toString().contains("SyntaxError"))
            .anyMatch(t -> t.toString().contains("IndexOutOfBoundsRisk"));
        assertThat(res.fixedCode()).contains("def total(items):");
    }

    @Test
    void detectsJavaScriptAssignmentInConditionAndOffByOneLoop() {
        String code = """
            const arr = [1, 2, 3];
            for (let i = 0; i <= arr.length; i++) {
              if (arr[i] = 2) {
                console.log(arr[i]);
              }
            }
            """;
        DebugAnalysisResult res = debugger.analyze(code, "auto", "en");
        assertThat(res.detectedLanguage()).isEqualTo("javascript");
        assertThat(res.diagnostics()).extracting("errorType")
            .anyMatch(t -> t.toString().contains("IndexOutOfBoundsRisk") || t.toString().contains("AssignmentInConditionBug"));
        assertThat(res.fixedCode()).contains("i < arr.length");
    }

    @Test
    void detectsSqlMissingWhereAndEqualsNullTrap() {
        String code = "DELETE FROM users WHERE deleted_at = NULL;";
        DebugAnalysisResult res = debugger.analyze(code, "auto", "en");
        assertThat(res.detectedLanguage()).isEqualTo("sql");
        assertThat(res.diagnostics()).extracting("errorType")
            .anyMatch(t -> t.toString().contains("NullComparisonBug"));
        assertThat(res.fixedCode().toUpperCase()).contains("IS NULL");
    }

    @Test
    void detectsDivisionByZeroAcrossLanguages() {
        String code = """
            #include <iostream>
            int main() {
                int x = 100 / 0;
                return x;
            }
            """;
        DebugAnalysisResult res = debugger.analyze(code, "cpp", "en");
        assertThat(res.diagnostics()).extracting("errorType")
            .anyMatch(t -> t.toString().contains("ArithmeticDivisionByZero"));
    }

    @Test
    void handlesCleanCodeGracefullyAndExplainsConcept() {
        String code = """
            def factorial(n):
                if n <= 1:
                    return 1
                return n * factorial(n - 1)
            """;
        DebugAnalysisResult res = debugger.analyze(code, "python", "en");
        assertThat(res.severity()).isEqualTo("CLEAN");
        assertThat(res.logicConceptTitle()).isNotBlank();
    }

    @Test
    void detectsGoSliceOutOfBoundsAndRustUnwrapPanic() {
        String goCode = """
            package main
            import "fmt"
            func main() {
                nums := []int{1, 2, 3}
                for i := 0; i <= len(nums); i++ {
                    fmt.Println(nums[i])
                }
            }
            """;
        DebugAnalysisResult goRes = debugger.analyze(goCode, "auto", "en");
        assertThat(goRes.detectedLanguage()).isEqualTo("go");
        assertThat(goRes.diagnostics()).extracting("errorType")
            .anyMatch(t -> t.toString().contains("IndexOutOfBoundsRisk"));

        String rustCode = """
            fn main() {
                let mut val = Some(10).unwrap();
                println!("{}", val)
            }
            """;
        DebugAnalysisResult rustRes = debugger.analyze(rustCode, "auto", "en");
        assertThat(rustRes.detectedLanguage()).isEqualTo("rust");
        assertThat(rustRes.diagnostics()).extracting("errorType")
            .anyMatch(t -> t.toString().contains("PanicRisk"));
    }

    @Test
    void guardsJavaNullDereferenceEvenInsideSystemOutPrintln() {
        String code = """
            public class Profile {
                public static void main(String[] args) {
                    String role = null;
                    System.out.println(role.length());
                }
            }
            """;
        DebugAnalysisResult res = debugger.analyze(code, "java", "en");
        assertThat(res.diagnostics()).extracting("errorType").contains("NullPointerRisk");
        assertThat(res.fixedCode()).contains("if (role != null) { System.out.println(role.length()); }");
    }

    @Test
    void avoidsFalsePositivesOnJsArrowsRustLifetimesPythonDictsAllmanCppAndSqlSetNull() {
        String jsArrow = """
            const arr = [1, 2, 3];
            if (arr.some(x => x > 2)) {
              console.log("ok");
            }
            """;
        assertThat(debugger.analyze(jsArrow, "javascript", "en").severity()).isEqualTo("CLEAN");

        String rustLifetime = """
            fn pick_first<'a>(left: &'a str, _right: &'a str) -> &'a str {
                left
            }
            """;
        assertThat(debugger.analyze(rustLifetime, "rust", "en").severity()).isEqualTo("CLEAN");

        String pyDictAndSingleLine = """
            config = {
                "name":
                "hero"
            }
            if True: print(config["name"])
            """;
        assertThat(debugger.analyze(pyDictAndSingleLine, "python", "en").severity()).isEqualTo("CLEAN");

        String cppAllman = """
            #include <iostream>
            int add(int a, int b)
            {
                return a + b;
            }
            """;
        assertThat(debugger.analyze(cppAllman, "cpp", "en").severity()).isEqualTo("CLEAN");

        String sqlSetNull = "UPDATE users SET deleted_at = NULL WHERE id = 42;";
        assertThat(debugger.analyze(sqlSetNull, "sql", "en").severity()).isEqualTo("CLEAN");
    }

    @Test
    void detectsCBufferOverflowAndTypeScriptTypedNull() {
        String cCode = """
            #include <stdio.h>
            int main() {
                char buf[32];
                gets(buf);
                return 0;
            }
            """;
        DebugAnalysisResult cRes = debugger.analyze(cCode, "c", "en");
        assertThat(cRes.diagnostics()).extracting("errorType").contains("SecurityVulnerability");

        String tsCode = """
            let userName: string | null = null;
            console.log(userName.toUpperCase());
            """;
        DebugAnalysisResult tsRes = debugger.analyze(tsCode, "typescript", "en");
        assertThat(tsRes.detectedLanguage()).isEqualTo("typescript");
        assertThat(tsRes.diagnostics()).extracting("errorType").contains("NullPointerRisk");
    }

    @Test
    void debugsKotlinRubyPhpAndGenericCodeOfflineWithoutFalsePythonErrors() {
        String kotlinBug = """
            fun patrol(items: List<String>) {
                // Comment with if (fake = 1) should be ignored
                if (power = 100) {
                    for (i in 0..items.size()) {
                        if (i <= items.size()) {
                            println(items[i])
                        }
                    }
                }
            }
            """;
        DebugAnalysisResult ktRes = debugger.analyze(kotlinBug, "kotlin", "en");
        assertThat(ktRes.detectedLanguage()).isEqualTo("kotlin");
        assertThat(ktRes.diagnostics()).extracting("errorType")
            .contains("AssignmentInConditionBug", "IndexOutOfBoundsRisk");
        assertThat(ktRes.fixedCode()).contains("i < items.size()");

        String rubyCode = """
            # Comment about division / 0 should be ignored
            def summon_jutsu(chakra)
              if (chakra = 0)
                return 10 / 0
              end
            end
            """;
        DebugAnalysisResult rbRes = debugger.analyze(rubyCode, "auto", "en");
        assertThat(rbRes.detectedLanguage()).isEqualTo("ruby");
        assertThat(rbRes.diagnostics()).extracting("errorType")
            .contains("AssignmentInConditionBug", "ArithmeticDivisionByZero")
            .doesNotContain("SyntaxError");

        String phpCode = """
            <?php
            function loopItems($arr) {
              for ($i = 0; $i <= count($arr); $i++) {
                echo $arr[$i];
              }
            }
            """;
        DebugAnalysisResult phpRes = debugger.analyze(phpCode, "auto", "en");
        assertThat(phpRes.detectedLanguage()).isEqualTo("php");
        assertThat(phpRes.diagnostics()).extracting("errorType")
            .contains("IndexOutOfBoundsRisk");
    }
}
