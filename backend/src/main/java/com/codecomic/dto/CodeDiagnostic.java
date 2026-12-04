package com.codecomic.dto;

public record CodeDiagnostic(
    int line,
    int column,
    String errorType,
    String severity,
    String title,
    String explanation,
    String fixHint,
    String sourceExcerpt
) {}
