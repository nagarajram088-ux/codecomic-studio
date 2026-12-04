package com.codecomic.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PreferenceDto(
    @Pattern(regexp = "^(?i)(en|hi|ja|ta|te|es|fr|de)$", message = "Invalid spokenLanguage.")
    String spokenLanguage,

    @Pattern(regexp = "^(?i)(auto|java|python|javascript|typescript|cpp|c\\+\\+|c|go|rust|sql)$", message = "Invalid preferredCodeLanguage.")
    String preferredCodeLanguage,

    @Pattern(regexp = "^(?i)(anime_manga|movie_comic)$", message = "Invalid storyFormat.")
    String storyFormat,

    @Pattern(regexp = "^(?i)(shonen_battle|cyberpunk_scifi|detective_noir|fantasy_quest|space_opera|slice_of_life)$", message = "Invalid favoriteGenre.")
    String favoriteGenre,

    @Size(max = 60, message = "displayName cannot exceed 60 characters.")
    String displayName
) {
    public static PreferenceDto defaults() {
        return new PreferenceDto("en", "auto", "anime_manga", "shonen_battle", "Code Hero");
    }
}
