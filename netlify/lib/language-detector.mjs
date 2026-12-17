const SQL_PATTERN = /\b(select\s+(?:[^\n;]{1,220}?)\bfrom\b|insert\s+into\b|update\s+[A-Za-z_][A-Za-z0-9_]*\s+set\b|delete\s+from\b|create\s+table\b)/is;

export function detectLanguage(code, requestedLanguage) {
  if (requestedLanguage && requestedLanguage.trim() && requestedLanguage.trim().toLowerCase() !== 'auto') {
    const normalized = requestedLanguage.trim().toLowerCase();
    return normalized === 'c++' ? 'cpp' : normalized;
  }
  if (!code || !code.trim()) {
    return 'generic';
  }

  const scores = {
    java: scoreJava(code),
    python: scorePython(code),
    ruby: scoreRuby(code),
    php: scorePhp(code),
    kotlin: scoreKotlin(code),
    swift: scoreSwift(code),
    csharp: scoreCSharp(code),
    typescript: scoreTypeScript(code),
    javascript: scoreJavaScript(code),
    cpp: scoreCpp(code),
    c: scoreC(code),
    go: scoreGo(code),
    rust: scoreRust(code)
  };
  const nonSqlBest = Math.max(...Object.values(scores));
  scores.sql = SQL_PATTERN.test(code) ? (nonSqlBest >= 14 ? 8 : 25) : 0;

  let bestLang = 'generic';
  let bestScore = 0;
  for (const [lang, score] of Object.entries(scores)) {
    if (score > bestScore) {
      bestScore = score;
      bestLang = lang;
    }
  }
  return bestScore >= 4 ? bestLang : 'generic';
}

function scoreJava(code) {
  let s = 0;
  if (code.includes('System.out.print') || code.includes('System.err')) s += 14;
  if (code.includes('public static void main')) s += 16;
  if (code.includes('public class ') || code.includes('import java.')) s += 12;
  if (/\b(ArrayList|HashMap|String\[\]|NullPointerException)\b/.test(code)) s += 8;
  if (/\bString\s+\w+\s*=/.test(code)) s += 6;
  if (code.includes(';') && !code.includes('std::') && !code.includes('console.log')) s += 2;
  return s;
}

function scorePython(code) {
  let s = 0;
  if (/^\s*(?:async\s+)?def\s+\w+\s*\([^)]*\)\s*:/m.test(code)) s += 16;
  else if (/^\s*def\s+\w+\s*\(/m.test(code) && !/^\s*end\b/m.test(code)) s += 12;
  if (code.includes('elif ') || code.includes('print(') || code.includes('len(')) s += 8;
  if (code.includes('range(') || code.includes('None') || code.includes('except')) s += 6;
  if (/^\s*(import|from)\s+\w+/m.test(code) && !code.includes(';')) s += 5;
  return s;
}

function scoreRuby(code) {
  let s = 0;
  const hasEnd = /^\s*end\b/m.test(code);
  if (hasEnd && /^\s*def\s+\w+/m.test(code)) s += 18;
  if (hasEnd && (code.includes('puts ') || code.includes('elsif ') || code.includes('do |'))) s += 14;
  if (/@[a-zA-Z_]\w*/.test(code) && hasEnd) s += 8;
  return s;
}

function scorePhp(code) {
  let s = 0;
  if (code.includes('<?php') || code.includes('<?=')) s += 24;
  if (/\$[a-zA-Z_]\w*\s*=/.test(code) && (code.includes('function ') || code.includes('echo ') || code.includes('->'))) s += 14;
  return s;
}

function scoreKotlin(code) {
  let s = 0;
  if (/^\s*(?:suspend\s+)?fun\s+\w+\s*\(/m.test(code)) s += 18;
  if (/\bval\s+[a-zA-Z_]\w*\s*[=:]/.test(code)) s += 8;
  if (code.includes('println(') || /:\s*(?:Int|String|Boolean|Double|Long)\b/.test(code)) s += 6;
  return s;
}

function scoreSwift(code) {
  let s = 0;
  if (/\bfunc\s+\w+\s*\([^)]*\)\s*->/.test(code)) s += 16;
  if (code.includes('guard let ') || code.includes('if let ')) s += 12;
  if (code.includes('import SwiftUI') || code.includes('import Foundation')) s += 18;
  return s;
}

function scoreCSharp(code) {
  let s = 0;
  if (code.includes('Console.WriteLine') || code.includes('Console.ReadLine')) s += 18;
  if (code.includes('using System;') || /\bnamespace\s+[A-Z]\w*/.test(code)) s += 16;
  if (code.includes('.Length') && !code.includes('System.out')) s += 6;
  return s;
}

function scoreJavaScript(code) {
  let s = 0;
  if (code.includes('console.log') || code.includes('document.')) s += 14;
  if (code.includes('=>')) s += 8;
  if (/\b(const|let)\s+\w+\s*=/.test(code)) s += 8;
  else if (/\bvar\s+\w+\s*=/.test(code) && !code.includes('fun ') && !code.includes('func ')) s += 8;
  if (code.includes('===') || code.includes('undefined')) s += 6;
  return s;
}

function scoreTypeScript(code) {
  let s = 0;
  if (/\b(interface|type)\s+[A-Z]\w*\s*[={]/.test(code)) s += 18;
  if (/:\s*(string|number|boolean|unknown|any)\b/.test(code)) s += 16;
  if (code.includes('const ') || code.includes('let ')) s += 6;
  if (code.includes('console.log')) s += 8;
  return s;
}

function scoreCpp(code) {
  let s = 0;
  if (code.includes('#include <iostream>') || code.includes('std::')) s += 18;
  if (code.includes('cout <<') || code.includes('cin >>') || code.includes('nullptr')) s += 10;
  if (code.includes('using namespace std')) s += 12;
  return s;
}

function scoreC(code) {
  let s = 0;
  if (code.includes('#include <stdio.h>') || code.includes('#include <stdlib.h>')) s += 16;
  if (code.includes('printf(') || code.includes('scanf(') || code.includes('malloc(')) s += 10;
  if (code.includes('int main(') && !code.includes('std::')) s += 6;
  return s;
}

function scoreGo(code) {
  let s = 0;
  if (code.includes('package main') || code.includes('fmt.Print')) s += 16;
  if (/\bfunc\s+\w+\s*\(/.test(code)) s += 10;
  if (code.includes(':=')) s += 8;
  return s;
}

function scoreRust(code) {
  let s = 0;
  if (code.includes('fn main()') || code.includes('println!(')) s += 16;
  if (code.includes('let mut ') || code.includes('.unwrap()')) s += 10;
  if (/\bfn\s+\w+\s*\(/.test(code)) s += 6;
  return s;
}
