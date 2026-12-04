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

    @Pattern(
        regexp = "^(?i)(auto|baahubali|rrr|kgf|kalki|pushpa_jawan|three_idiots|avengers|matrix|interstellar|inception|naruto|onepiece|sololeveling|deathnote|demonslayer|aot)$",
        message = "Invalid storyUniverse."
    )
    String storyUniverse,

    @Size(max = 60, message = "displayName cannot exceed 60 characters.")
    String displayName
) {
    public PreferenceDto(
        String spokenLanguage,
        String preferredCodeLanguage,
        String storyFormat,
        String favoriteGenre,
        String displayName
    ) {
        this(spokenLanguage, preferredCodeLanguage, storyFormat, favoriteGenre, "auto", displayName);
    }

    public static PreferenceDto defaults() {
        return new PreferenceDto("en", "auto", "anime_manga", "shonen_battle", "auto", "Code Hero");
    }
}
