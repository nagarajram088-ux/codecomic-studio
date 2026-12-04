package com.codecomic.service;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Detects the programming language of arbitrary user-submitted code snippets
 * unless an explicit non-auto language is chosen.
 */
@Service
public class LanguageDetector {

    private static final Pattern SQL_PATTERN = Pattern.compile(
        "(?is)\\b(select\\s+(?:[^\\n;]{1,220}?)\\bfrom\\b|insert\\s+into\\b|update\\s+[A-Za-z_][A-Za-z0-9_]*\\s+set\\b|delete\\s+from\\b|create\\s+table\\b)"
    );

    public String detect(String code, String requestedLanguage) {
        if (requestedLanguage != null && !requestedLanguage.isBlank() && !"auto".equalsIgnoreCase(requestedLanguage.trim())) {
            String normalized = requestedLanguage.trim().toLowerCase();
            return "c++".equals(normalized) ? "cpp" : normalized;
        }
        if (code == null || code.isBlank()) {
            return "generic";
        }

        Map<String, Integer> scores = new LinkedHashMap<>();
        scores.put("java", scoreJava(code));
        scores.put("python", scorePython(code));
        scores.put("typescript", scoreTypeScript(code));
        scores.put("javascript", scoreJavaScript(code));
        scores.put("cpp", scoreCpp(code));
        scores.put("c", scoreC(code));
        scores.put("go", scoreGo(code));
        scores.put("rust", scoreRust(code));
        int nonSqlBest = scores.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        int sqlScore = SQL_PATTERN.matcher(code).find() ? (nonSqlBest >= 14 ? 8 : 25) : 0;
        scores.put("sql", sqlScore);

        String bestLang = "generic";
        int bestScore = 0;
        for (Map.Entry<String, Integer> entry : scores.entrySet()) {
            if (entry.getValue() > bestScore) {
                bestScore = entry.getValue();
                bestLang = entry.getKey();
            }
        }
        return bestScore >= 4 ? bestLang : "generic";
    }

    private int scoreJava(String code) {
        int s = 0;
        if (code.contains("System.out.print") || code.contains("System.err")) s += 14;
        if (code.contains("public static void main")) s += 16;
        if (code.contains("public class ") || code.contains("import java.")) s += 12;
        if (Pattern.compile("\\b(ArrayList|HashMap|String\\[\\]|NullPointerException)\\b").matcher(code).find()) s += 8;
        if (Pattern.compile("\\bString\\s+\\w+\\s*=").matcher(code).find()) s += 6;
        if (code.contains(";") && !code.contains("std::") && !code.contains("console.log")) s += 2;
        return s;
    }

    private int scorePython(String code) {
        int s = 0;
        if (Pattern.compile("(?m)^\\s*def\\s+\\w+\\s*\\(").matcher(code).find()) s += 14;
        if (code.contains("elif ") || code.contains("print(") || code.contains("len(")) s += 8;
        if (code.contains("range(") || code.contains("None") || code.contains("except")) s += 6;
        if (Pattern.compile("(?m)^\\s*(import|from)\\s+\\w+").matcher(code).find() && !code.contains(";")) s += 5;
        return s;
    }

    private int scoreJavaScript(String code) {
        int s = 0;
        if (code.contains("console.log") || code.contains("document.")) s += 14;
        if (code.contains("=>")) s += 8;
        if (Pattern.compile("\\b(const|let|var)\\s+\\w+\\s*=").matcher(code).find()) s += 8;
        if (code.contains("===") || code.contains("undefined")) s += 6;
        return s;
    }

    private int scoreTypeScript(String code) {
        int s = 0;
        if (Pattern.compile("\\b(interface|type)\\s+[A-Z]\\w*\\s*[={]").matcher(code).find()) s += 18;
        if (Pattern.compile(":\\s*(string|number|boolean|unknown|any)\\b").matcher(code).find()) s += 16;
        if (code.contains("const ") || code.contains("let ")) s += 6;
        if (code.contains("console.log")) s += 8;
        return s;
    }

    private int scoreCpp(String code) {
        int s = 0;
        if (code.contains("#include <iostream>") || code.contains("std::")) s += 18;
        if (code.contains("cout <<") || code.contains("cin >>") || code.contains("nullptr")) s += 10;
        if (code.contains("using namespace std")) s += 12;
        return s;
    }

    private int scoreC(String code) {
        int s = 0;
        if (code.contains("#include <stdio.h>") || code.contains("#include <stdlib.h>")) s += 16;
        if (code.contains("printf(") || code.contains("scanf(") || code.contains("malloc(")) s += 10;
        if (code.contains("int main(") && !code.contains("std::")) s += 6;
        return s;
    }

    private int scoreGo(String code) {
        int s = 0;
        if (code.contains("package main") || code.contains("fmt.Print")) s += 16;
        if (Pattern.compile("\\bfunc\\s+\\w+\\s*\\(").matcher(code).find()) s += 10;
        if (code.contains(":=")) s += 8;
        return s;
    }

    private int scoreRust(String code) {
        int s = 0;
        if (code.contains("fn main()") || code.contains("println!(")) s += 16;
        if (code.contains("let mut ") || code.contains(".unwrap()")) s += 10;
        if (Pattern.compile("\\bfn\\s+\\w+\\s*\\(").matcher(code).find()) s += 6;
        return s;
    }
}
