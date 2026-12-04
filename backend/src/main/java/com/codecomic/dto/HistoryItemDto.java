package com.codecomic.dto;

import java.util.UUID;

public record HistoryItemDto(
    UUID id,
    String shareSlug,
    String sourceLanguage,
    String spokenLanguage,
    String storyFormat,
    String favoriteGenre,
    String errorType,
    String severity,
    String comicTitle,
    String errorSummary,
    boolean aiPowered,
    long latencyMs,
    String createdAt
) {}
