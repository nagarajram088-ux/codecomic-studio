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
    String storyUniverse,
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
    String visualStyle,
    List<ComicPanelDto> panels,
    boolean aiPowered,
    boolean aiArtworkGenerated,
    long latencyMs,
    String createdAt
) {
    public AnalyzeCodeResponse(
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
    ) {
        this(
            id, shareSlug, detectedLanguage, spokenLanguage, storyFormat, favoriteGenre,
            "auto", errorType, severity, errorSummary, diagnostics, originalCode, fixedCode,
            logicConceptKey, logicConceptTitle, logicConceptExplanation, comicTitle,
            comicSubtitle, "anime_manga", panels, aiPowered, aiArtworkGenerated, latencyMs, createdAt
        );
    }
}
