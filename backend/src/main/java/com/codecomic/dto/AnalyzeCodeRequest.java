package com.codecomic.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AnalyzeCodeRequest(
    @Size(max = 25000, message = "Code snippet cannot exceed 25,000 characters.")
    String code,

    @Pattern(
        regexp = "^(?i)([a-z0-9+#._-]{1,24})?$",
        message = "Unsupported codeLanguage value."
    )
    String codeLanguage,

    @Pattern(
        regexp = "^(?i)(en|hi|kn|ja|ta|te|es|fr|de)?$",
        message = "Supported spokenLanguage codes: en, hi, kn, ja, ta, te, es, fr, de."
    )
    String spokenLanguage,

    @Pattern(
        regexp = "^(?i)(anime_manga|movie_comic)?$",
        message = "storyFormat must be anime_manga or movie_comic."
    )
    String storyFormat,

    @Pattern(
        regexp = "^(?i)(shonen_battle|cyberpunk_scifi|detective_noir|fantasy_quest|space_opera|slice_of_life)?$",
        message = "Unsupported favoriteGenre value."
    )
    String favoriteGenre,

    @Pattern(
        regexp = "^(?i)(auto|baahubali|rrr|kgf|kalki|pushpa_jawan|three_idiots|avengers|spiderman|matrix|interstellar|inception|naruto|onepiece|sololeveling|deathnote|demonslayer|aot)?$",
        message = "Unsupported storyUniverse value."
    )
    String storyUniverse,

    @Pattern(
        regexp = "^(?i)(auto|code|story|topic)?$",
        message = "Unsupported inputMode value."
    )
    String inputMode,

    @Size(max = 2000, message = "Story topic cannot exceed 2,000 characters.")
    String storyTopic,

    Boolean generateAiArt,
    Boolean saveToHistory
) {
    public AnalyzeCodeRequest(
        String code,
        String codeLanguage,
        String spokenLanguage,
        String storyFormat,
        String favoriteGenre,
        String storyUniverse,
        Boolean generateAiArt,
        Boolean saveToHistory
    ) {
        this(code, codeLanguage, spokenLanguage, storyFormat, favoriteGenre, storyUniverse, "code", null, generateAiArt, saveToHistory);
    }

    @AssertTrue(message = "Code snippet cannot be empty.")
    public boolean isInputValidForMode() {
        if (isStoryMode()) {
            return true;
        }
        return code != null && !code.isBlank();
    }

    public boolean isStoryMode() {
        if (storyTopic != null && !storyTopic.isBlank()) {
            return true;
        }
        return inputMode != null && ("story".equalsIgnoreCase(inputMode.trim()) || "topic".equalsIgnoreCase(inputMode.trim()));
    }

    public String normalizedTopic() {
        if (storyTopic != null && !storyTopic.isBlank()) {
            return storyTopic.trim();
        }
        return isStoryMode() && code != null ? code.trim() : "";
    }

    public String effectiveCode() {
        return code == null ? "" : code;
    }

    public String normalizedCodeLanguage() {
        if (codeLanguage == null || codeLanguage.isBlank()) {
            return "auto";
        }
        String lower = codeLanguage.trim().toLowerCase();
        return "c++".equals(lower) ? "cpp" : lower;
    }

    public String normalizedSpokenLanguage() {
        return (spokenLanguage == null || spokenLanguage.isBlank()) ? "en" : spokenLanguage.trim().toLowerCase();
    }

    public String normalizedStoryFormat() {
        return (storyFormat == null || storyFormat.isBlank()) ? "anime_manga" : storyFormat.trim().toLowerCase();
    }

    public String normalizedGenre() {
        return (favoriteGenre == null || favoriteGenre.isBlank()) ? "shonen_battle" : favoriteGenre.trim().toLowerCase();
    }

    public String normalizedUniverse() {
        return (storyUniverse == null || storyUniverse.isBlank()) ? "auto" : storyUniverse.trim().toLowerCase();
    }

    public boolean shouldGenerateAiArt() {
        return Boolean.TRUE.equals(generateAiArt);
    }

    public boolean shouldSaveToHistory() {
        return saveToHistory == null || saveToHistory;
    }
}
