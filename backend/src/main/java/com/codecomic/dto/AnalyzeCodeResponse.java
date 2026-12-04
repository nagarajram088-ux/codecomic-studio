package com.codecomic.dto;

import java.util.List;
import java.util.UUID;

public record AnalyzeCodeResponse(
    UUID id,
    String shareSlug,
    String detectedLanguage,
    String spokenLanguage,
    String storyFormat,
    String favoriteGenre,
    String errorType,
    String severity,
    String errorSummary,
    List<CodeDiagnostic> diagnostics,
    String originalCode,
    String fixedCode,
    String logicConceptKey,
    String logicConceptTitle,
    String logicConceptExplanation,
    String comicTitle,
    String comicSubtitle,
    List<ComicPanelDto> panels,
    boolean aiPowered,
    boolean aiArtworkGenerated,
    long latencyMs,
    String createdAt
) {}
