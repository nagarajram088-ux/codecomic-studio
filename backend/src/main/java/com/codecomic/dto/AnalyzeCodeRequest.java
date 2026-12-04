package com.codecomic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AnalyzeCodeRequest(
    @NotBlank(message = "Code snippet cannot be empty.")
    @Size(max = 25000, message = "Code snippet cannot exceed 25,000 characters.")
    String code,

    @Pattern(
        regexp = "^(?i)(auto|java|python|javascript|typescript|cpp|c\\+\\+|c|go|rust|sql|generic)?$",
        message = "Unsupported codeLanguage value."
    )
    String codeLanguage,

    @Pattern(
        regexp = "^(?i)(en|hi|ja|ta|te|es|fr|de)?$",
        message = "Supported spokenLanguage codes: en, hi, ja, ta, te, es, fr, de."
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
        regexp = "^(?i)(auto|baahubali|rrr|kgf|kalki|pushpa_jawan|three_idiots|avengers|matrix|interstellar|inception|naruto|onepiece|sololeveling|deathnote|demonslayer|aot)?$",
        message = "Unsupported storyUniverse value."
    )
    String storyUniverse,

    Boolean generateAiArt,
    Boolean saveToHistory
) {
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
