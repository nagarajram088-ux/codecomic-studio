package com.codecomic.dto;

import java.util.List;

public record DebugAnalysisResult(
    String detectedLanguage,
    String primaryErrorType,
    String severity,
    String errorSummary,
    List<CodeDiagnostic> diagnostics,
    String fixedCode,
    String logicConceptKey,
    String logicConceptTitle,
    String logicConceptExplanation,
    List<String> extractedSymbols
) {}
