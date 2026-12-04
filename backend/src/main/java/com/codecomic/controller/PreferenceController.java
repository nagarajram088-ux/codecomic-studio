package com.codecomic.controller;

import com.codecomic.dto.PreferenceDto;
import com.codecomic.service.SupabasePersistenceService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/preferences")
public class PreferenceController {

    private final SupabasePersistenceService persistenceService;

    public PreferenceController(SupabasePersistenceService persistenceService) {
        this.persistenceService = persistenceService;
    }

    @GetMapping
    public ResponseEntity<PreferenceDto> getPreferences(
        @RequestHeader(value = "X-Session-Token", required = false) String sessionToken
    ) {
        return ResponseEntity.ok(persistenceService.getPreferences(sessionToken));
    }

    @PutMapping
    public ResponseEntity<PreferenceDto> savePreferences(
        @RequestHeader(value = "X-Session-Token", required = false) String sessionToken,
        @Valid @RequestBody PreferenceDto request
    ) {
        String rawCodeLang = request.preferredCodeLanguage() == null ? "auto" : request.preferredCodeLanguage().trim().toLowerCase();
        String codeLang = "c++".equals(rawCodeLang) ? "cpp" : rawCodeLang;
        PreferenceDto normalized = new PreferenceDto(
            request.spokenLanguage() == null ? "en" : request.spokenLanguage().trim().toLowerCase(),
            codeLang,
            request.storyFormat() == null ? "anime_manga" : request.storyFormat().trim().toLowerCase(),
            request.favoriteGenre() == null ? "shonen_battle" : request.favoriteGenre().trim().toLowerCase(),
            request.storyUniverse() == null || request.storyUniverse().isBlank() ? "auto" : request.storyUniverse().trim().toLowerCase(),
            request.displayName() == null || request.displayName().isBlank() ? "Code Hero" : request.displayName().trim()
        );
        return ResponseEntity.ok(persistenceService.savePreferences(sessionToken, normalized));
    }
}
