import { detectLanguage } from './language-detector.mjs';
import { conceptFor, normalizeLang, uiText } from './localization.mjs';

const PYTHON_BLOCK_HEADER = /^\s*(?:async\s+)?(?:def|class|if|elif|else|for|while|try|except|finally|with)\b(.*)$/;
const ASSIGN_EXACT_ONE_EQUALS = /(?<![=!<>:+\-*/%&|^~?])=(?![=>])/;
const DIV_ZERO = /(?:\/|\/\/|%)\s*0(?![\d.])/;
const STRING_EQ_JAVA = /(\b[A-Za-z_][A-Za-z0-9_]*\b)\s*==\s*("[^"]*")|("[^"]*")\s*==\s*(\b[A-Za-z_][A-Za-z0-9_]*\b)/;
const IDENTIFIER_TOKEN = /\b([a-z][A-Za-z0-9_]{1,20})\b/g;
const RUST_CHAR_LITERAL = /^'(?:[^'\\\r\n]|\\(?:['"\\ntr0]|x[0-9a-fA-F]{2}|u\{[0-9a-fA-F_]{1,6}\}))'/;
const NON_NULL_RECEIVERS = new Set(['System', 'Math', 'Arrays', 'Collections', 'Objects', 'Console', 'window', 'document', 'console']);
const KEYWORDS = new Set([
  'public', 'private', 'protected', 'class', 'static', 'void', 'return', 'if', 'else',
  'for', 'while', 'int', 'double', 'float', 'boolean', 'true', 'false', 'null', 'new',
  'import', 'package', 'def', 'print', 'len', 'range', 'none', 'const', 'let', 'var',
  'function', 'console', 'log', 'select', 'from', 'where', 'delete', 'update', 'insert',
  'into', 'main', 'args', 'std', 'cout', 'endl', 'include', 'fmt', 'func', 'println',
  'java', 'util', 'lang', 'io', 'time', 'math', 'net', 'system', 'out', 'err', 'string', 'override',
  'push', 'pop', 'peek', 'length', 'size', 'add', 'get'
]);

export function analyzeCode(code, requestedLanguage, spokenLanguage) {
  const detectedLanguage = detectLanguage(code, requestedLanguage);
  const lang = normalizeLang(spokenLanguage);
  const lines = (code || '').split(/\r?\n/);

  const diagnostics = [
    ...checkDelimiters(code || '', lines, detectedLanguage)
  ];

  switch (detectedLanguage) {
    case 'java':
      analyzeJava(code || '', lines, diagnostics);
      break;
    case 'python':
      analyzePython(code || '', lines, diagnostics);
      break;
    case 'javascript':
    case 'typescript':
      analyzeJsTs(code || '', lines, detectedLanguage, diagnostics);
      break;
    case 'c':
    case 'cpp':
      analyzeCpp(lines, diagnostics);
      break;
    case 'go':
      analyzeGo(code || '', lines, diagnostics);
      break;
    case 'rust':
      analyzeRust(lines, diagnostics);
      break;
    case 'sql':
      analyzeSql(code || '', lines, diagnostics);
      break;
    default:
      analyzeGeneric(lines, diagnostics);
      break;
  }

  checkDivisionByZero(lines, detectedLanguage, diagnostics);

  const deduped = deduplicateDiagnostics(diagnostics);
  const severity = computeOverallSeverity(deduped);
  const primaryErrorType = deduped.length === 0 ? 'CleanCode' : deduped[0].errorType;
  const errorSummary = buildSummary(deduped, lang);
  const fixedCode = buildFixedCode(code || '', detectedLanguage, deduped);
  const conceptKey = inferConceptKey(code || '', detectedLanguage, deduped);
  const concept = conceptFor(conceptKey, lang);
  const extractedSymbols = extractSymbols(code || '');

  return {
    detectedLanguage,
    primaryErrorType,
    severity,
    errorSummary,
    diagnostics: deduped,
    fixedCode,
    logicConceptKey: conceptKey,
    logicConceptTitle: concept.title,
    logicConceptExplanation: concept.explanation,
    extractedSymbols
  };
}

function checkDelimiters(code, lines, language) {
  const found = [];
  const stack = [];
  let inLineComment = false;
  let inBlockComment = false;
  let activeQuote = '';
  let quoteLine = 1;
  let line = 1;
  let col = 0;

  for (let i = 0; i < code.length; i++) {
    const c = code[i];
    const next = i + 1 < code.length ? code[i + 1] : '\0';

    if (c === '\n') {
      const multiLineQuoteAllowed =
        (activeQuote === '`' && (language === 'javascript' || language === 'typescript' || language === 'go'))
        || (activeQuote === "'" && language === 'sql');
      if ((activeQuote === '"' || activeQuote === "'") && !multiLineQuoteAllowed) {
        found.push({
          line: quoteLine,
          column: Math.max(1, col),
          errorType: 'SyntaxError',
          severity: 'COMPILE_ERROR',
          title: 'Unclosed String Literal',
          explanation: `A string literal opened on line ${quoteLine} was never closed before the end of the line.`,
          fixHint: `Add the matching closing quote ${activeQuote}.`,
          sourceExcerpt: excerpt(lines, quoteLine)
        });
        activeQuote = '';
      }
      inLineComment = false;
      line++;
      col = 0;
      continue;
    }
    col++;

    if (inLineComment) continue;
    if (inBlockComment) {
      if (c === '*' && next === '/') {
        inBlockComment = false;
        i++;
        col++;
      }
      continue;
    }
    if (activeQuote) {
      if (c === '\\' && activeQuote !== '`' && language !== 'sql') {
        if (next !== '\n' && next !== '\r' && next !== '\0') {
          i++;
          col++;
        }
      } else if (c === "'" && activeQuote === "'" && language === 'sql' && next === "'") {
        i++;
        col++;
      } else if (c === activeQuote) {
        activeQuote = '';
      }
      continue;
    }

    if (c === '/' && next === '/' && language !== 'python' && language !== 'sql') {
      inLineComment = true;
      continue;
    }
    if (c === '#' && (language === 'python' || language === 'ruby' || language === 'php'
      || (language === 'generic' && !code.startsWith('#include', i) && !code.startsWith('#define', i)))) {
      inLineComment = true;
      continue;
    }
    if (c === '-' && next === '-' && language === 'sql') {
      inLineComment = true;
      continue;
    }
    if (c === '/' && next === '*' && language !== 'python') {
      inBlockComment = true;
      i++;
      col++;
      continue;
    }

    if (c === "'" && language === 'rust') {
      const tail = code.slice(i, i + 16);
      const charLit = RUST_CHAR_LITERAL.exec(tail);
      if (charLit) {
        const span = charLit[0].length - 1;
        i += span;
        col += span;
      }
      continue;
    }

    if (c === '"' || c === "'"
      || (c === '`' && (language === 'javascript' || language === 'typescript' || language === 'go'))) {
      if (language === 'python' && (c === '"' || c === "'") && next === c && code[i + 2] === c) {
        const openLine = line;
        const openCol = col;
        const endPos = findClosingTripleQuote(code, i + 3, c);
        if (endPos < 0) {
          found.push({
            line: openLine,
            column: openCol,
            errorType: 'SyntaxError',
            severity: 'COMPILE_ERROR',
            title: 'Unclosed Triple-Quoted String',
            explanation: `Triple-quoted string opened on line ${openLine} is not closed.`,
            fixHint: 'Add closing triple quotes.',
            sourceExcerpt: excerpt(lines, openLine)
          });
          break;
        }
        for (let k = i + 3; k <= endPos + 2; k++) {
          if (code[k] === '\n') {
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

    if (c === '(' || c === '{' || c === '[') {
      stack.push({ ch: c, line, col });
    } else if (c === ')' || c === '}' || c === ']') {
      if (stack.length === 0) {
        found.push({
          line,
          column: col,
          errorType: 'SyntaxError',
          severity: 'COMPILE_ERROR',
          title: `Unexpected Closing Delimiter '${c}'`,
          explanation: `Found closing '${c}' at line ${line} without a matching opening bracket.`,
          fixHint: `Remove the extra '${c}' or add its matching opening bracket.`,
          sourceExcerpt: excerpt(lines, line)
        });
      } else {
        const open = stack.pop();
        if (!matches(open.ch, c)) {
          found.push({
            line,
            column: col,
            errorType: 'SyntaxError',
            severity: 'COMPILE_ERROR',
            title: 'Mismatched Brackets',
            explanation: `Opened '${open.ch}' on line ${open.line} but encountered '${c}' on line ${line}.`,
            fixHint: `Replace '${c}' with '${closingFor(open.ch)}'.`,
            sourceExcerpt: excerpt(lines, line)
          });
        }
      }
    }
  }

  if (activeQuote) {
    found.push({
      line: quoteLine,
      column: 1,
      errorType: 'SyntaxError',
      severity: 'COMPILE_ERROR',
      title: 'Unclosed String Literal',
      explanation: `String opened on line ${quoteLine} reaches end of input without closing.`,
      fixHint: `Add closing ${activeQuote}.`,
      sourceExcerpt: excerpt(lines, quoteLine)
    });
  }

  while (stack.length > 0) {
    const unclosed = stack.pop();
    found.push({
      line: unclosed.line,
      column: unclosed.col,
      errorType: 'SyntaxError',
      severity: 'COMPILE_ERROR',
      title: `Unclosed '${unclosed.ch}'`,
      explanation: `Opening '${unclosed.ch}' on line ${unclosed.line} is never closed.`,
      fixHint: `Add matching '${closingFor(unclosed.ch)}' to close the block/expression.`,
      sourceExcerpt: excerpt(lines, unclosed.line)
    });
  }
  return found;
}

function findClosingTripleQuote(code, startIdx, q) {
  for (let idx = startIdx; idx <= code.length - 3; idx++) {
    const ch = code[idx];
    if (ch === '\\') {
      idx++;
      continue;
    }
    if (ch === q && code[idx + 1] === q && code[idx + 2] === q) {
      return idx;
    }
  }
  return -1;
}

function analyzeJava(code, lines, diagnostics) {
  const nullVars = new Map();
  const varTypes = new Map();
  const javaNullDecl = /\b(?:String|[A-Z][A-Za-z0-9_<>]*)\s+([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*null\s*;/;
  const javaNonNullAssign = /\b([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*(?!null\s*;)[^=].*;/;
  const javaTypedDecl = /^(?:final\s+)?(int|long|double|float|boolean|String)\s+([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*([^;]+)/;

  for (let i = 0; i < lines.length; i++) {
    const ln = i + 1;
    const trimmed = stripLineComment(lines[i], '//');
    if (!trimmed) continue;
    const codeOnly = stripStringLiterals(trimmed);

    const decl = javaTypedDecl.exec(trimmed);
    if (decl) {
      const [, declType, varName, rhsRaw] = decl;
      const rhs = rhsRaw.trim().replace(/;$/, '').trim();
      varTypes.set(varName, declType);
      if (declType === 'String' && (/^\d+(?:\.\d+)?$/.test(rhs) || ['int', 'long', 'double', 'float'].includes(varTypes.get(rhs)))) {
        diagnostics.push({
          line: ln,
          column: 1,
          errorType: 'TypeMismatchError',
          severity: 'COMPILE_ERROR',
          title: `Incompatible Types Assigned to String '${varName}'`,
          explanation: `Cannot convert numeric value '${rhs}' to java.lang.String on line ${ln}.`,
          fixHint: `Wrap with String.valueOf(${rhs}) or change variable type to int/double.`,
          sourceExcerpt: trimmed
        });
      } else if ((declType === 'int' || declType === 'long' || declType === 'double')
        && (/^"[^"]*"$/.test(rhs) || varTypes.get(rhs) === 'String')) {
        diagnostics.push({
          line: ln,
          column: 1,
          errorType: 'TypeMismatchError',
          severity: 'COMPILE_ERROR',
          title: `Incompatible Types Assigned to ${declType} '${varName}'`,
          explanation: `Cannot assign a String expression '${rhs}' to primitive ${declType} on line ${ln}.`,
          fixHint: `Parse with Integer.parseInt(...) or declare '${varName}' as String.`,
          sourceExcerpt: trimmed
        });
      }
    }

    const nextTrimmed = nextNonEmptyTrimmed(lines, i + 1);
    if (needsJavaSemicolon(codeOnly, nextTrimmed)) {
      diagnostics.push({
        line: ln,
        column: trimmed.length,
        errorType: 'SyntaxError',
        severity: 'COMPILE_ERROR',
        title: "Missing Semicolon ';' (javac syntax check)",
        explanation: `Java statement on line ${ln} is missing a terminating semicolon ';'.`,
        fixHint: "Append ';' at the end of the statement.",
        sourceExcerpt: trimmed
      });
    }

    const mNull = javaNullDecl.exec(codeOnly);
    if (mNull) {
      nullVars.set(mNull[1], ln);
    } else {
      const mReassign = javaNonNullAssign.exec(codeOnly);
      if (mReassign) {
        nullVars.delete(mReassign[1]);
      }
    }

    checkNullDereference(nullVars, ln, lines[i], codeOnly, 'java', diagnostics);

    if (STRING_EQ_JAVA.test(trimmed)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'ReferenceEqualityBug',
        severity: 'LOGIC_BUG',
        title: "String Compared Using '==' Instead of .equals()",
        explanation: "In Java, '==' checks reference memory equality rather than string characters.",
        fixHint: 'Replace `a == "text"` with `"text".equals(a)` to avoid false negatives and NullPointerExceptions.',
        sourceExcerpt: trimmed
      });
    }

    if (/<=[\s]*[A-Za-z_][A-Za-z0-9_]*\.(?:length|size\(\))(?!\s*-\s*1)/.test(codeOnly)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'IndexOutOfBoundsRisk',
        severity: 'RUNTIME_RISK',
        title: 'Off-by-One Loop Condition (<= length)',
        explanation: "Using '<=' against .length or .size() accesses index == length, triggering ArrayIndexOutOfBoundsException / IndexOutOfBoundsException.",
        fixHint: "Change '<=' to '<' so the loop stops at length - 1.",
        sourceExcerpt: trimmed
      });
    }

    if (/\bwhile\s*\(\s*true\s*\)/.test(codeOnly) && !code.includes('break') && !code.includes('return')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'InfiniteLoopRisk',
        severity: 'LOGIC_BUG',
        title: 'Unbounded Infinite Loop',
        explanation: '`while (true)` has no reachable `break` or `return` exit condition.',
        fixHint: 'Add a clear loop exit condition or `break;` statement.',
        sourceExcerpt: trimmed
      });
    }
  }
}

function needsJavaSemicolon(codeOnly, nextTrimmed) {
  if (!codeOnly || codeOnly.startsWith('@') || codeOnly.endsWith(';') || codeOnly.endsWith('{')
    || codeOnly.endsWith('}') || codeOnly.endsWith(':') || codeOnly.endsWith(',')) {
    return false;
  }
  if (parenBalance(codeOnly) !== 0 || bracketBalance(codeOnly) !== 0) return false;
  if (nextTrimmed.startsWith('{')) return false;
  if (/^(?:public|private|protected|class|interface|enum|record|if|else|for|while|switch|try|catch|finally)\b/.test(codeOnly)) {
    return false;
  }
  return /^(?:import|package|return|throw|int|long|double|float|boolean|char|String|var|[A-Z][A-Za-z0-9_<>]*\s+[a-zA-Z_]|System\.|[a-zA-Z_][A-Za-z0-9_]*\s*(?:=|\(|\+\+|--))/.test(codeOnly);
}

function analyzePython(code, lines, diagnostics) {
  const nullVars = new Map();
  const noneAssign = /^([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*None\b/;
  const nonNullAssign = /^([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*(?!None\b)[^=].+/;

  for (let i = 0; i < lines.length; i++) {
    const ln = i + 1;
    const raw = lines[i];
    const trimmed = stripLineComment(raw, '#');
    if (!trimmed) continue;
    const codeOnly = stripStringLiterals(trimmed);

    const isHeaderStart = PYTHON_BLOCK_HEADER.test(codeOnly);
    const hasCompleteHeaderLine = parenBalance(codeOnly) === 0 && bracketBalance(codeOnly) === 0;
    const hasColon = codeOnly.includes(':');

    if (isHeaderStart && hasCompleteHeaderLine && !hasColon && !trimmed.endsWith('\\')) {
      diagnostics.push({
        line: ln,
        column: raw.length,
        errorType: 'SyntaxError',
        severity: 'COMPILE_ERROR',
        title: "Missing ':' in Python Block Statement",
        explanation: "Python control-flow and function headers must end with a colon ':'.",
        fixHint: `Append ':' at the end of line ${ln}.`,
        sourceExcerpt: trimmed
      });
    }

    if (isHeaderStart && codeOnly.trim().endsWith(':') && i + 1 < lines.length) {
      let j = i + 1;
      while (j < lines.length && !stripLineComment(lines[j], '#')) j++;
      if (j < lines.length) {
        if (leadingSpaces(lines[j]) <= leadingSpaces(raw)) {
          diagnostics.push({
            line: j + 1,
            column: 1,
            errorType: 'IndentationError',
            severity: 'COMPILE_ERROR',
            title: 'Expected Indented Block',
            explanation: `Line ${j + 1} follows a ':' block header on line ${ln} and must be indented further.`,
            fixHint: `Indent line ${j + 1} by 4 spaces.`,
            sourceExcerpt: lines[j].trim()
          });
        }
      }
    }

    if (/^def\s+\w+\s*\([^)]*=\s*(\[\]|\{\})[^)]*\)/.test(codeOnly)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'MutableDefaultArgumentBug',
        severity: 'LOGIC_BUG',
        title: 'Mutable Default Argument in Function',
        explanation: 'Default list/dict values in Python `def` are created once and shared across all future calls.',
        fixHint: 'Use `None` as default and initialize `arg = [] if arg is None else arg` inside the function.',
        sourceExcerpt: trimmed
      });
    }

    if (/^(?:if|elif|while)\b/.test(codeOnly)) {
      const condOnly = stripPythonCallKeywordArgs(codeOnly);
      if (ASSIGN_EXACT_ONE_EQUALS.test(condOnly) && !codeOnly.includes(':=')) {
        diagnostics.push({
          line: ln,
          column: 1,
          errorType: 'AssignmentInConditionBug',
          severity: 'COMPILE_ERROR',
          title: "Assignment '=' Used in Condition",
          explanation: "Python does not allow '=' assignment inside `if`/`while` conditions (did you mean '=='?).",
          fixHint: "Replace '=' with '==' for comparison.",
          sourceExcerpt: trimmed
        });
      }
    }

    if (codeOnly.includes('range(len(') && codeOnly.includes('+ 1')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'IndexOutOfBoundsRisk',
        severity: 'RUNTIME_RISK',
        title: 'Off-by-One IndexError in range(len(...) + 1)',
        explanation: '`range(len(seq) + 1)` generates index `len(seq)` which causes `IndexError: list index out of range`.',
        fixHint: 'Use `range(len(seq))` or iterate directly with `for item in seq:`.',
        sourceExcerpt: trimmed
      });
    }

    const mNone = noneAssign.exec(codeOnly);
    if (mNone) {
      nullVars.set(mNone[1], ln);
    } else {
      const mReassign = nonNullAssign.exec(codeOnly);
      if (mReassign) nullVars.delete(mReassign[1]);
    }
    checkNullDereference(nullVars, ln, raw, codeOnly, 'python', diagnostics);

    if (/^while\s+True\s*:/.test(codeOnly) && !code.includes('break') && !code.includes('return')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'InfiniteLoopRisk',
        severity: 'LOGIC_BUG',
        title: 'Unbounded while True Loop',
        explanation: '`while True:` has no `break` or `return` statement.',
        fixHint: 'Add an exit condition or `break`.',
        sourceExcerpt: trimmed
      });
    }
  }
}

function analyzeJsTs(code, lines, language, diagnostics) {
  const nullVars = new Map();
  const nullDecl = /(?:const|let|var)\s+([a-zA-Z_$][a-zA-Z0-9_$]*)(?:\s*:[^=]+)?\s*=\s*(?:null|undefined)\b/;
  const nonNullAssign = /\b([a-zA-Z_$][a-zA-Z0-9_$]*)\s*=\s*(?!null\b|undefined\b)[^=>].+/;

  for (let i = 0; i < lines.length; i++) {
    const ln = i + 1;
    const trimmed = stripLineComment(lines[i], '//');
    if (!trimmed) continue;
    const codeOnly = stripStringLiterals(trimmed);

    const cond = extractBalancedCondition(codeOnly);
    if (cond !== null && ASSIGN_EXACT_ONE_EQUALS.test(cond)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'AssignmentInConditionBug',
        severity: 'LOGIC_BUG',
        title: "Assignment '=' Inside Condition",
        explanation: 'Condition evaluates an assignment (`=`) instead of strict equality (`===`), mutating the left operand.',
        fixHint: 'Replace `=` with `===` inside the condition.',
        sourceExcerpt: trimmed
      });
    }

    if (/<=[\s]*[A-Za-z_][A-Za-z0-9_]*\.length(?!\s*-\s*1)/.test(codeOnly)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'IndexOutOfBoundsRisk',
        severity: 'RUNTIME_RISK',
        title: 'Off-by-One Loop Accessing Undefined Element',
        explanation: `\`i <= arr.length\` visits \`arr[arr.length]\`, which is \`undefined\` in ${language}.`,
        fixHint: 'Use strict `<` (`i < arr.length`).',
        sourceExcerpt: trimmed
      });
    }

    const nullAssign = nullDecl.exec(codeOnly);
    if (nullAssign) {
      nullVars.set(nullAssign[1], ln);
    } else {
      const mReassign = nonNullAssign.exec(codeOnly);
      if (mReassign) nullVars.delete(mReassign[1]);
    }
    checkNullDereference(nullVars, ln, lines[i], codeOnly, language, diagnostics);

    if (/\bwhile\s*\(\s*true\s*\)/.test(codeOnly) && !code.includes('break') && !code.includes('return')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'InfiniteLoopRisk',
        severity: 'LOGIC_BUG',
        title: 'Unbounded Infinite Loop',
        explanation: '`while (true)` lacks a `break` or `return` exit path.',
        fixHint: 'Add a termination condition.',
        sourceExcerpt: trimmed
      });
    }
  }
}

function analyzeCpp(lines, diagnostics) {
  for (let i = 0; i < lines.length; i++) {
    const ln = i + 1;
    const trimmed = stripLineComment(lines[i], '//');
    if (!trimmed) continue;
    const codeOnly = stripStringLiterals(trimmed);

    if (codeOnly.includes('gets(')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'SecurityVulnerability',
        severity: 'RUNTIME_RISK',
        title: 'Buffer Overflow Risk: unsafe gets()',
        explanation: '`gets()` performs no bounds checking and causes stack buffer overflow vulnerabilities.',
        fixHint: 'Replace `gets(buf)` with `fgets(buf, sizeof(buf), stdin)` or `std::getline`.',
        sourceExcerpt: trimmed
      });
    }

    const cond = extractBalancedCondition(codeOnly);
    if (cond !== null && ASSIGN_EXACT_ONE_EQUALS.test(cond)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'AssignmentInConditionBug',
        severity: 'LOGIC_BUG',
        title: "Assignment '=' Inside Condition",
        explanation: 'Using `=` in `if (...)` assigns a value instead of comparing with `==`.',
        fixHint: 'Replace `=` with `==`.',
        sourceExcerpt: trimmed
      });
    }

    if (/\bfor\s*\([^;]*;[^;]*<=\s*(?:n|size|len|sizeof\([^)]*\))(?!\s*-\s*1)[^;]*;/.test(codeOnly)
      && !/\bfor\s*\([^;]*=\s*1\s*;/.test(codeOnly)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'IndexOutOfBoundsRisk',
        severity: 'RUNTIME_RISK',
        title: 'Off-by-One Buffer/Array Index',
        explanation: '`<=` iterates one step past the valid `[0, N-1]` range, causing undefined behavior or segfault.',
        fixHint: 'Use `<` instead of `<=`.',
        sourceExcerpt: trimmed
      });
    }

    const nextTrimmed = nextNonEmptyTrimmed(lines, i + 1);
    if (needsCppSemicolon(codeOnly, nextTrimmed)) {
      diagnostics.push({
        line: ln,
        column: trimmed.length,
        errorType: 'SyntaxError',
        severity: 'COMPILE_ERROR',
        title: "Missing Semicolon ';'",
        explanation: `C/C++ statement on line ${ln} is missing a terminating semicolon ';'.`,
        fixHint: "Append ';' at the end of the statement.",
        sourceExcerpt: trimmed
      });
    }
  }
}

function analyzeGo(code, lines, diagnostics) {
  for (let i = 0; i < lines.length; i++) {
    const ln = i + 1;
    const trimmed = stripLineComment(lines[i], '//');
    if (!trimmed) continue;
    const codeOnly = stripStringLiterals(trimmed);

    if (/<=[\s]*len\([^)]+\)(?!\s*-\s*1)/.test(codeOnly)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'IndexOutOfBoundsRisk',
        severity: 'RUNTIME_RISK',
        title: 'Slice Index Out of Range (<= len)',
        explanation: 'Accessing `slice[len(slice)]` panics at runtime in Go.',
        fixHint: 'Change `<= len(...)` to `< len(...)`.',
        sourceExcerpt: trimmed
      });
    }
    if (/\bfor\s*\{\s*$/.test(codeOnly) && !code.includes('break') && !code.includes('return')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'InfiniteLoopRisk',
        severity: 'LOGIC_BUG',
        title: 'Unbounded Infinite `for { }` Loop',
        explanation: 'Infinite `for` loop has no `break` or `return` exit condition.',
        fixHint: 'Add a loop termination branch.',
        sourceExcerpt: trimmed
      });
    }
  }
}

function analyzeRust(lines, diagnostics) {
  for (let i = 0; i < lines.length; i++) {
    const ln = i + 1;
    const trimmed = stripLineComment(lines[i], '//');
    if (!trimmed) continue;
    const codeOnly = stripStringLiterals(trimmed);

    if (codeOnly.includes('.unwrap()')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'PanicRisk',
        severity: 'RUNTIME_RISK',
        title: 'Unchecked .unwrap() Panic Hazard',
        explanation: 'Calling `.unwrap()` panics and aborts the thread if the Option/Result is `None` or `Err`.',
        fixHint: 'Replace `.unwrap()` with `match`, `if let`, or `.unwrap_or_default()`.',
        sourceExcerpt: trimmed
      });
    }
    if (/\.\.=\s*[A-Za-z_][A-Za-z0-9_]*\.len\(\)/.test(codeOnly)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'IndexOutOfBoundsRisk',
        severity: 'RUNTIME_RISK',
        title: 'Inclusive Range Out-of-Bounds (..=vec.len())',
        explanation: 'Rust `0..=vec.len()` includes `vec.len()`, causing an index-out-of-bounds panic.',
        fixHint: 'Use half-open range `0..vec.len()` or iterate with `.iter()`.',
        sourceExcerpt: trimmed
      });
    }
    if (codeOnly.startsWith('let ') && !codeOnly.endsWith(';') && !codeOnly.endsWith('{')
      && !codeOnly.endsWith('=') && parenBalance(codeOnly) === 0 && bracketBalance(codeOnly) === 0) {
      diagnostics.push({
        line: ln,
        column: trimmed.length,
        errorType: 'SyntaxError',
        severity: 'COMPILE_ERROR',
        title: "Missing Semicolon ';' on let Binding",
        explanation: "`let` statements in Rust require a trailing semicolon ';'.",
        fixHint: `Add ';' at the end of line ${ln}.`,
        sourceExcerpt: trimmed
      });
    }
  }
}

function analyzeSql(code, lines, diagnostics) {
  for (let i = 0; i < lines.length; i++) {
    const ln = i + 1;
    const trimmed = stripLineComment(lines[i], '--');
    if (!trimmed) continue;
    const upper = stripStringLiterals(trimmed).toUpperCase();

    const isSetAssignment = upper.includes('SET ') && !upper.includes('WHERE ');
    if (!isSetAssignment && (/\b(?:WHERE|AND|OR|HAVING|ON)\b.*(?:=|!=|<>)\s*NULL\b/.test(upper))) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'NullComparisonBug',
        severity: 'LOGIC_BUG',
        title: 'Invalid NULL Comparison (= NULL)',
        explanation: 'In SQL three-valued logic, `col = NULL` evaluates to UNKNOWN (never true).',
        fixHint: 'Use `IS NULL` or `IS NOT NULL` instead.',
        sourceExcerpt: trimmed
      });
    }
    if ((upper.startsWith('DELETE FROM ') || upper.startsWith('UPDATE ')) && !code.toUpperCase().includes('WHERE')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'UnboundedMutationRisk',
        severity: 'RUNTIME_RISK',
        title: 'Unfiltered DELETE / UPDATE Without WHERE',
        explanation: 'Executing DELETE or UPDATE without a WHERE clause mutates or wipes every row in the table.',
        fixHint: 'Add a specific `WHERE` predicate before running.',
        sourceExcerpt: trimmed
      });
    }
  }
}

function analyzeGeneric(lines, diagnostics) {
  for (let i = 0; i < lines.length; i++) {
    const ln = i + 1;
    const rawTrim = lines[i].trim();
    if (!rawTrim) continue;
    let stripped = stripLineComment(lines[i], '//');
    stripped = stripLineComment(stripped, '#');
    const trimmed = stripStringLiterals(stripped.trim());

    if (/<=\s*(?:[A-Za-z_$][A-Za-z0-9_$]*\.)?(?:length|size|count)(?:\(\s*\))?(?!\s*-\s*1)/i.test(trimmed)
      || /<=\s*count\s*\([^)]+\)(?!\s*-\s*1)/i.test(trimmed)) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'IndexOutOfBoundsRisk',
        severity: 'RUNTIME_RISK',
        title: 'Off-by-One Boundary Condition',
        explanation: 'Loop condition uses `<=` against collection length/size/count, which overflows 0-indexed collections.',
        fixHint: 'Replace `<=` with `<`.',
        sourceExcerpt: rawTrim
      });
    }

    const cond = extractBalancedCondition(trimmed);
    if (cond !== null && ASSIGN_EXACT_ONE_EQUALS.test(cond) && !trimmed.includes(':=') && !trimmed.includes('=>')) {
      diagnostics.push({
        line: ln,
        column: 1,
        errorType: 'AssignmentInConditionBug',
        severity: 'LOGIC_BUG',
        title: 'Possible Assignment (=) Inside Condition',
        explanation: "Single '=' inside an if/while condition may overwrite a variable instead of comparing values.",
        fixHint: "Use '==' (or '===') for equality comparison.",
        sourceExcerpt: rawTrim
      });
    }
  }
}

function checkDivisionByZero(lines, language, diagnostics) {
  const marker = (language === 'python' || language === 'ruby') ? '#' : (language === 'sql' ? '--' : '//');
  for (let i = 0; i < lines.length; i++) {
    let line = stripLineComment(lines[i], marker);
    if (language === 'php' || language === 'generic') {
      line = stripLineComment(line, '#');
    }
    const codeOnly = stripStringLiterals(line);
    if (DIV_ZERO.test(codeOnly)) {
      diagnostics.push({
        line: i + 1,
        column: 1,
        errorType: 'ArithmeticDivisionByZero',
        severity: 'RUNTIME_RISK',
        title: 'Division by Zero Hazard',
        explanation: 'Dividing by literal `0` causes an arithmetic exception (`ArithmeticException` / `ZeroDivisionError`) or `Infinity`.',
        fixHint: 'Ensure the divisor is non-zero or guard with `if (divisor != 0)`.',
        sourceExcerpt: line
      });
    }
  }
}

function checkNullDereference(nullVars, ln, rawLine, codeOnly, language, diagnostics) {
  for (const [varName, initLine] of nullVars.entries()) {
    if (ln <= initLine) continue;
    const deref = new RegExp(`\\b${escapeRegExp(varName)}\\.`);
    if (!deref.test(codeOnly)) continue;

    if (language === 'java' && !codeOnly.includes(`${varName} != null`)) {
      diagnostics.push({
        line: ln,
        column: Math.max(1, rawLine.indexOf(varName) + 1),
        errorType: 'NullPointerRisk',
        severity: 'RUNTIME_RISK',
        title: 'Potential NullPointerException',
        explanation: `Variable '${varName}' was initialized to null on line ${initLine} and dereferenced via '${varName}.' without a null guard.`,
        fixHint: `Guard with \`if (${varName} != null)\` or initialize a non-null default.`,
        sourceExcerpt: rawLine.trim()
      });
    } else if (language === 'python' && !codeOnly.includes('is not None')) {
      diagnostics.push({
        line: ln,
        column: Math.max(1, rawLine.indexOf(varName) + 1),
        errorType: 'NullPointerRisk',
        severity: 'RUNTIME_RISK',
        title: 'AttributeError on None Value',
        explanation: `Variable '${varName}' was set to None on line ${initLine} and accessed without an \`is not None\` check.`,
        fixHint: `Guard with \`if ${varName} is not None:\`.`,
        sourceExcerpt: rawLine.trim()
      });
    } else if ((language === 'javascript' || language === 'typescript')
      && !codeOnly.includes(`${varName}?.`) && !codeOnly.includes(`${varName} != null`) && !codeOnly.includes(`${varName} !== null`)) {
      diagnostics.push({
        line: ln,
        column: Math.max(1, rawLine.indexOf(varName) + 1),
        errorType: 'NullPointerRisk',
        severity: 'RUNTIME_RISK',
        title: `TypeError: Cannot Read Properties of ${varName}`,
        explanation: `'${varName}' was assigned null/undefined on line ${initLine} and dereferenced without optional chaining (\`?.\`).`,
        fixHint: `Use \`${varName}?.\` or guard before property access.`,
        sourceExcerpt: rawLine.trim()
      });
    }
  }
}

function needsCppSemicolon(codeOnly, nextTrimmed) {
  if (codeOnly.startsWith('#') || codeOnly.endsWith(';') || codeOnly.endsWith('{')
    || codeOnly.endsWith('}') || codeOnly.endsWith(':') || codeOnly.endsWith(',') || codeOnly.endsWith('\\')) {
    return false;
  }
  if (parenBalance(codeOnly) !== 0 || bracketBalance(codeOnly) !== 0) return false;
  if (nextTrimmed.startsWith('{')) return false;
  if (/^(?:if|else|for|while|switch)\b.*\)$/.test(codeOnly)) return false;
  return /\b(?:return|int|double|float|char|bool|std::cout|printf|cout)\b/.test(codeOnly);
}

function buildFixedCode(code, language, diagnostics) {
  if (diagnostics.length === 0) return code;
  const lines = code.split(/\r?\n/);

  for (const d of diagnostics) {
    const idx = d.line - 1;
    if (idx < 0 || idx >= lines.length) continue;
    const line = lines[idx];

    switch (d.errorType) {
      case 'ReferenceEqualityBug':
        lines[idx] = line
          .replace(/(\b[A-Za-z_][A-Za-z0-9_]*\b)\s*==\s*("[^"]*")/g, '$2.equals($1)')
          .replace(/("[^"]*")\s*==\s*(\b[A-Za-z_][A-Za-z0-9_]*\b)/g, '$1.equals($2)');
        break;
      case 'TypeMismatchError':
        if (/^\s*String\s+([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*([a-zA-Z0-9_]+)\s*;?\s*$/.test(line)) {
          lines[idx] = line.replace(/^(\s*String\s+[a-zA-Z_][a-zA-Z0-9_]*\s*=\s*)([a-zA-Z0-9_]+)(\s*;?\s*)$/, '$1String.valueOf($2)$3');
        }
        break;
      case 'IndexOutOfBoundsRisk':
        if (language === 'python') {
          lines[idx] = line.replace(/range\(len\(([^)]+)\)\s*\+\s*1\)/g, 'range(len($1))');
        } else if (language === 'rust') {
          lines[idx] = line.replaceAll('..=', '..');
        } else {
          lines[idx] = line.replace(/<=(\s*(?:[A-Za-z_$][A-Za-z0-9_$]*\.(?:length|Length|size\(\)|size|count)|len\([^)]+\)|count\([^)]+\)|n\b|size\b|len\b|sizeof\([^)]*\)|length\b))/g, '<$1');
        }
        break;
      case 'AssignmentInConditionBug': {
        const eq = (language === 'javascript' || language === 'typescript') ? '===' : '==';
        lines[idx] = replaceSingleEqualsInCondition(line, eq);
        break;
      }
      case 'NullComparisonBug':
        lines[idx] = line
          .replace(/(WHERE|AND|OR|HAVING|ON)(\s+[^\n]*?)!=\s*NULL\b/gi, '$1$2IS NOT NULL')
          .replace(/(WHERE|AND|OR|HAVING|ON)(\s+[^\n]*?)<>\s*NULL\b/gi, '$1$2IS NOT NULL')
          .replace(/(WHERE|AND|OR|HAVING|ON)(\s+[^\n]*?)(?<![!<>])=\s*NULL\b/gi, '$1$2IS NULL');
        break;
      case 'NullPointerRisk': {
        const targetVar = extractNullTargetVar(d, line);
        if (targetVar) {
          const indent = line.slice(0, leadingSpaces(line));
          if (language === 'javascript' || language === 'typescript') {
            lines[idx] = line.replace(new RegExp(`\\b${escapeRegExp(targetVar)}\\.`, 'g'), `${targetVar}?.`);
          } else if (language === 'java') {
            lines[idx] = `${indent}if (${targetVar} != null) { ${line.trim()} }`;
          } else if (language === 'python') {
            lines[idx] = `${indent}if ${targetVar} is not None:\n${indent}    ${line.trim()}`;
          }
        }
        break;
      }
      case 'PanicRisk':
        lines[idx] = line.replaceAll('.unwrap()', '.unwrap_or_default()');
        break;
      case 'UnboundedMutationRisk':
        if (!line.toUpperCase().includes('WHERE')) {
          lines[idx] = line.replace(/;\s*$/, ' WHERE /* add condition */ id = ?;');
        }
        break;
      case 'ArithmeticDivisionByZero':
        lines[idx] = line.replace(/(?:\/|\/\/|%)\s*0(?![\d.])/g, '/ 1 /* guarded non-zero divisor */');
        break;
      case 'SyntaxError': {
        const trimmed = line.trim();
        if (language === 'python' && PYTHON_BLOCK_HEADER.test(trimmed) && !trimmed.includes(':')) {
          lines[idx] = `${line}:`;
        } else if (['java', 'cpp', 'c', 'rust'].includes(language)
          && !trimmed.endsWith(';') && !trimmed.endsWith('{') && !trimmed.endsWith('}') && d.title.includes('Semicolon')) {
          lines[idx] = `${line};`;
        }
        break;
      }
      case 'IndentationError':
        lines[idx] = `    ${line.trimStart()}`;
        break;
      default:
        break;
    }
  }

  let joined = lines.join('\n');
  const strippedAll = stripStringLiterals(joined);
  const openBraces = (strippedAll.match(/\{/g) || []).length;
  const closeBraces = (strippedAll.match(/\}/g) || []).length;
  if (openBraces > closeBraces && language !== 'python' && language !== 'sql') {
    joined += `\n${'}'.repeat(Math.min(3, openBraces - closeBraces))}`;
  }
  return joined;
}

function extractNullTargetVar(d, line) {
  const msgVar = /'([a-zA-Z_$][a-zA-Z0-9_$]*)'/.exec(d.explanation || '');
  if (msgVar) return msgVar[1];
  const stripped = stripStringLiterals(line);
  const m = /\b([a-zA-Z_$][a-zA-Z0-9_$]*)\./g;
  let match;
  while ((match = m.exec(stripped)) !== null) {
    if (!NON_NULL_RECEIVERS.has(match[1])) return match[1];
  }
  return null;
}

function replaceSingleEqualsInCondition(line, equalityOp) {
  let out = '';
  let inSingle = false;
  let inDouble = false;
  for (let i = 0; i < line.length; i++) {
    const c = line[i];
    const prev = i > 0 ? line[i - 1] : '\0';
    const next = i + 1 < line.length ? line[i + 1] : '\0';
    if (!inSingle && c === '"' && prev !== '\\') inDouble = !inDouble;
    else if (!inDouble && c === "'" && prev !== '\\') inSingle = !inSingle;

    if (!inSingle && !inDouble && c === '=' && !'=!<:+-*/%&|^~?'.includes(prev) && next !== '=' && next !== '>') {
      out += equalityOp;
    } else {
      out += c;
    }
  }
  return out;
}

function extractBalancedCondition(codeOnly) {
  const kw = /\b(?:if|while)\s*\(/.exec(codeOnly);
  if (!kw) return null;
  const openIdx = kw.index + kw[0].length - 1;
  let depth = 0;
  for (let i = openIdx; i < codeOnly.length; i++) {
    if (codeOnly[i] === '(') depth++;
    else if (codeOnly[i] === ')') {
      depth--;
      if (depth === 0) return codeOnly.slice(openIdx + 1, i);
    }
  }
  return codeOnly.slice(openIdx + 1);
}

function stripPythonCallKeywordArgs(codeOnly) {
  const kw = /^(?:if|elif|while)\b/.exec(codeOnly);
  if (!kw) return codeOnly;
  const tail = codeOnly.slice(kw[0].length);
  return kw[0] + tail.replace(/(\b[A-Za-z_][A-Za-z0-9_]*\s*\([^()]*)=/g, '$1==');
}

function inferConceptKey(code, language, diagnostics) {
  if (/\b(Stack|push|pop|peek|LIFO)\b/is.test(code) && (code.includes('push(') || code.includes('pop(') || code.includes('Stack'))) {
    return 'stack_and_lifo';
  }
  if (diagnostics.length > 0) {
    const err = diagnostics[0].errorType;
    if (err.includes('NullPointer') || err.includes('PanicRisk')) return 'null_safety';
    if (err.includes('IndexOutOfBounds')) return 'bounds_and_loops';
    if (err.includes('ReferenceEquality') || err.includes('AssignmentInCondition')) return 'equality_and_assignment';
    if (err.includes('DivisionByZero')) return 'arithmetic_safety';
    if (err.includes('TypeMismatch')) return 'type_safety';
    if (err.includes('InfiniteLoop')) return 'recursion_and_flow';
    if (err.includes('NullComparison') || err.includes('UnboundedMutation') || language === 'sql') return 'query_safety';
    if (err.includes('Syntax') || err.includes('Indentation') || err.includes('MissingReturn')) return 'syntax_structure';
  }
  if (language === 'sql') return 'query_safety';
  if (code.includes('for ') || code.includes('while ') || code.includes('range(')) {
    return /factorial|fibonacci|recurs/s.test(code) ? 'recursion_and_flow' : 'bounds_and_loops';
  }
  return 'modular_flow';
}

function buildSummary(diagnostics, lang) {
  if (diagnostics.length === 0) return uiText(lang, 'clean_summary');
  const top = diagnostics[0];
  return uiText(lang, 'error_prefix', top.errorType, top.line, top.explanation);
}

function extractSymbols(code) {
  const symbols = new Set();
  for (const m of code.matchAll(IDENTIFIER_TOKEN)) {
    const sym = m[1];
    if (!KEYWORDS.has(sym.toLowerCase())) {
      symbols.add(sym);
      if (symbols.size >= 4) break;
    }
  }
  if (symbols.size === 0) symbols.add('mainFlow');
  return [...symbols];
}

function deduplicateDiagnostics(list) {
  const unique = [];
  const seen = new Set();
  for (const d of list) {
    const key = `${d.line}:${d.errorType}:${d.title}`;
    if (!seen.has(key)) {
      seen.add(key);
      unique.push(d);
    }
  }
  return unique;
}

function computeOverallSeverity(diagnostics) {
  if (diagnostics.length === 0) return 'CLEAN';
  if (diagnostics.some((d) => d.severity === 'COMPILE_ERROR')) return 'COMPILE_ERROR';
  return diagnostics.some((d) => d.severity === 'RUNTIME_RISK') ? 'RUNTIME_RISK' : 'LOGIC_BUG';
}

function stripLineComment(line, marker) {
  let inSingle = false;
  let inDouble = false;
  let inBacktick = false;
  for (let i = 0; i <= line.length - marker.length; i++) {
    const c = line[i];
    const prev = i > 0 ? line[i - 1] : '\0';
    if (!inSingle && !inBacktick && c === '"' && prev !== '\\') inDouble = !inDouble;
    else if (!inDouble && !inBacktick && c === "'" && prev !== '\\') inSingle = !inSingle;
    else if (!inSingle && !inDouble && c === '`') inBacktick = !inBacktick;
    else if (!inSingle && !inDouble && !inBacktick && line.startsWith(marker, i)) {
      return line.slice(0, i).trim();
    }
  }
  return line.trim();
}

function stripStringLiterals(s) {
  let sb = '';
  let quote = '';
  for (let i = 0; i < s.length; i++) {
    const c = s[i];
    const prev = i > 0 ? s[i - 1] : '\0';
    if (!quote) {
      if (c === '"' || c === "'" || c === '`') {
        if (c === "'" && !RUST_CHAR_LITERAL.test(s.slice(i, i + 12))
          && i + 1 < s.length && /[a-zA-Z]/.test(s[i + 1]) && s.indexOf("'", i + 1) < 0) {
          sb += c;
          continue;
        }
        quote = c;
        sb += c;
      } else {
        sb += c;
      }
    } else if (c === quote && prev !== '\\') {
      quote = '';
      sb += c;
    } else {
      sb += ' ';
    }
  }
  return sb;
}

function parenBalance(s) {
  let b = 0;
  for (const ch of s) {
    if (ch === '(') b++;
    else if (ch === ')') b--;
  }
  return b;
}

function bracketBalance(s) {
  let b = 0;
  for (const ch of s) {
    if (ch === '[') b++;
    else if (ch === ']') b--;
  }
  return b;
}

function nextNonEmptyTrimmed(lines, startIdx) {
  for (let j = startIdx; j < lines.length; j++) {
    const t = lines[j].trim();
    if (t) return t;
  }
  return '';
}

function leadingSpaces(s) {
  let count = 0;
  for (const ch of s) {
    if (ch === ' ') count++;
    else if (ch === '\t') count += 4;
    else break;
  }
  return count;
}

function excerpt(lines, oneBasedLine) {
  if (oneBasedLine < 1 || oneBasedLine > lines.length) return '';
  return (lines[oneBasedLine - 1] || '').trim();
}

function matches(open, close) {
  return (open === '(' && close === ')') || (open === '{' && close === '}') || (open === '[' && close === ']');
}

function closingFor(open) {
  if (open === '(') return ')';
  if (open === '{') return '}';
  return ']';
}

function escapeRegExp(s) {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}
