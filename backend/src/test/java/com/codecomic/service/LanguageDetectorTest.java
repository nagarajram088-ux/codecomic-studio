package com.codecomic.service;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class LanguageDetectorTest {

    private final LanguageDetector detector = new LanguageDetector();

    @Test
    void detectsJavaSnippetWithClassAndSystemOut() {
        String code = """
            public class Main {
                public static void main(String[] args) {
                    System.out.println("Hello");
                }
            }
            """;
        assertThat(detector.detect(code, "auto")).isEqualTo("java");
    }

    @Test
    void detectsPythonSnippetWithDefAndPrint() {
        String code = """
            def greet(name):
                if name == "hero":
                    print("Hello " + name)
            """;
        assertThat(detector.detect(code, "auto")).isEqualTo("python");
    }

    @Test
    void detectsJavaScriptSnippetWithConstAndConsoleLog() {
        String code = """
            const sum = (a, b) => a + b;
            console.log(sum(2, 3));
            """;
        assertThat(detector.detect(code, "auto")).isEqualTo("javascript");
    }

    @Test
    void detectsCppSnippetWithIncludeIostreamAndStd() {
        String code = """
            #include <iostream>
            int main() {
                std::cout << "Hello";
                return 0;
            }
            """;
        assertThat(detector.detect(code, "auto")).isEqualTo("cpp");
    }

    @Test
    void detectsGoSnippetWithPackageMainAndFmt() {
        String code = """
            package main
            import "fmt"
            func main() {
                fmt.Println("hi")
            }
            """;
        assertThat(detector.detect(code, "auto")).isEqualTo("go");
    }

    @Test
    void detectsRustSnippetWithFnMainAndPrintlnMacro() {
        String code = """
            fn main() {
                let mut x = 10;
                println!("x = {}", x);
            }
            """;
        assertThat(detector.detect(code, "auto")).isEqualTo("rust");
    }

    @Test
    void detectsSqlQuery() {
        String code = "SELECT id, title FROM debug_comic_runs WHERE is_public = true;";
        assertThat(detector.detect(code, "auto")).isEqualTo("sql");
    }

    @Test
    void respectsExplicitLanguageOverride() {
        assertThat(detector.detect("x = 1", "python")).isEqualTo("python");
    }

    @Test
    void detectsKotlinRubyPhpSwiftCSharpAndFallsBackToGeneric() {
        assertThat(detector.detect("fun hero(hp: Int) {\n  val ok = true\n  println(ok)\n}", "auto")).isEqualTo("kotlin");
        assertThat(detector.detect("def strike(power)\n  puts power\nend", "auto")).isEqualTo("ruby");
        assertThat(detector.detect("<?php\n$hero = 'Raju';\necho $hero;", "auto")).isEqualTo("php");
        assertThat(detector.detect("import Foundation\nfunc attack(hp: Int) -> Int { return hp }", "auto")).isEqualTo("swift");
        assertThat(detector.detect("using System;\nConsole.WriteLine(args.Length);", "auto")).isEqualTo("csharp");
        assertThat(detector.detect("SET x TO 42\nPRINT x", "auto")).isEqualTo("generic");
    }
}
