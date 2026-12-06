package com.codecomic.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "app.supabase.enabled=false",
    "app.gemini.api-key="
})
class DebugComicControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthEndpointReturnsJavaAndCompilerStatus() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.javacAvailable").value(true))
            .andExpect(jsonPath("$.imageAiConfigured").value(false));
    }

    @Test
    void healthRecognizesFreeImageHeadersAndAnalyzeGracefullyFallsBackWithoutKeys() throws Exception {
        mockMvc.perform(get("/api/health")
                .header("X-Hf-Api-Key", "hf_header_test"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.imageAiConfigured").value(true));

        mockMvc.perform(post("/api/v1/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "int a = 5 / 0;",
                      "codeLanguage": "java",
                      "generateAiArt": true
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.aiArtworkGenerated").value(false))
            .andExpect(jsonPath("$.panels.length()").value(7))
            .andExpect(jsonPath("$.panels[0].svgArtwork").isNotEmpty());
    }

    @Test
    void rejectsEmptyCodeWithUnifiedValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"   \"}"))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void fullWorkflowAnalyzeHistoryShareAndCrossTenantDeleteProtection() throws Exception {
        String sessionA = "session-alpha-1234567890";
        String sessionB = "session-bravo-0987654321";

        // Save preferences for Session A
        mockMvc.perform(put("/api/v1/preferences")
                .header("X-Session-Token", sessionA)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "spokenLanguage": "hi",
                      "preferredCodeLanguage": "python",
                      "storyFormat": "movie_comic",
                      "favoriteGenre": "cyberpunk_scifi",
                      "displayName": "Raj"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.storyFormat").value("movie_comic"));

        // Analyze Python snippet and generate comic
        MvcResult result = mockMvc.perform(post("/api/v1/analyze")
                .header("X-Session-Token", sessionA)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "def run(items)\\n    for i in range(len(items) + 1):\\n        print(items[i])",
                      "codeLanguage": "auto",
                      "spokenLanguage": "hi",
                      "storyFormat": "movie_comic",
                      "favoriteGenre": "cyberpunk_scifi",
                      "generateAiArt": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.detectedLanguage").value("python"))
            .andExpect(jsonPath("$.panels.length()").value(7))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String id = json.path("id").asText();
        String slug = json.path("shareSlug").asText();

        // History returns the run for Session A
        mockMvc.perform(get("/api/v1/history").header("X-Session-Token", sessionA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].shareSlug").value(slug));

        // Share endpoint resolves the comic by slug
        mockMvc.perform(get("/api/v1/share/" + slug))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));

        // Cross-tenant IDOR check: Session B cannot delete Session A's comic -> 404
        mockMvc.perform(delete("/api/v1/history/" + id).header("X-Session-Token", sessionB))
            .andExpect(status().isNotFound());

        // Session A can delete its own comic -> 204
        mockMvc.perform(delete("/api/v1/history/" + id).header("X-Session-Token", sessionA))
            .andExpect(status().isNoContent());

        assertThat(slug).hasSize(10);
    }

    @Test
    void missingStaticResourceReturns404Not500AndBadUuidReturns400() throws Exception {
        mockMvc.perform(get("/nonexistent-asset.png"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/history/not-a-valid-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    }

    @Test
    void historyRequiresValidSessionTokenAndNeverLeaksAcrossSessions() throws Exception {
        String sessionOwner = "session-owner-secret-token-01";
        mockMvc.perform(post("/api/v1/analyze")
                .header("X-Session-Token", sessionOwner)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "console.log(1 / 0);",
                      "spokenLanguage": "ta",
                      "storyFormat": "anime_manga"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.logicConceptExplanation").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("தமிழ் விளக்கம்:"))));

        // Request without token or with malformed short token gets []
        mockMvc.perform(get("/api/v1/history"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/history").header("X-Session-Token", "short"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unsupportedHttpMethodReturns405MethodNotAllowed() throws Exception {
        mockMvc.perform(get("/api/v1/analyze"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.error.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void offlineGenericAndKotlinSnippetsRenderSelectedMovieUniverseManga() throws Exception {
        mockMvc.perform(post("/api/v1/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "fun strike(hp: Int) {\\n  if (hp = 0) {\\n    println(10 / 0)\\n  }\\n}",
                      "codeLanguage": "kotlin",
                      "spokenLanguage": "en",
                      "storyFormat": "movie_comic",
                      "favoriteGenre": "shonen_battle",
                      "storyUniverse": "kgf",
                      "generateAiArt": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.detectedLanguage").value("kotlin"))
            .andExpect(jsonPath("$.storyUniverse").value("kgf"))
            .andExpect(jsonPath("$.visualStyle").value("indian_graphic_novel"))
            .andExpect(jsonPath("$.panels.length()").value(7))
            .andExpect(jsonPath("$.panels[0].characterName").value(org.hamcrest.Matchers.containsString("Rocky Bhai")));
    }

    @Test
    void supportsKannadaTranslationAndSpiderManComedyGenre() throws Exception {
        mockMvc.perform(post("/api/v1/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "int x = 10 / 0;",
                      "codeLanguage": "java",
                      "spokenLanguage": "kn",
                      "storyFormat": "movie_comic",
                      "favoriteGenre": "slice_of_life",
                      "storyUniverse": "spiderman",
                      "generateAiArt": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.spokenLanguage").value("kn"))
            .andExpect(jsonPath("$.storyUniverse").value("spiderman"))
            .andExpect(jsonPath("$.visualStyle").value("western_comic"))
            .andExpect(jsonPath("$.errorSummary").value(org.hamcrest.Matchers.containsString("ಸಾಲು")))
            .andExpect(jsonPath("$.logicConceptTitle").value(org.hamcrest.Matchers.containsString("ಗಣಿತ")))
            .andExpect(jsonPath("$.panels[0].characterName").value(org.hamcrest.Matchers.containsString("Peter Parker")))
            .andExpect(jsonPath("$.panels[0].sfxText").value("HAHA!"));
    }

    @Test
    void supportsStoryModeAndBlankTopicForDeathNoteAndBaahubali() throws Exception {
        mockMvc.perform(post("/api/v1/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "inputMode": "story",
                      "storyTopic": "Explain Binary Search trees and logarithmic speed",
                      "spokenLanguage": "en",
                      "favoriteGenre": "detective_noir",
                      "storyUniverse": "deathnote"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.detectedLanguage").value("topic"))
            .andExpect(jsonPath("$.visualStyle").value("anime_manga"))
            .andExpect(jsonPath("$.panels.length()").value(7))
            .andExpect(jsonPath("$.panels[0].characterName").value(org.hamcrest.Matchers.containsString("L Lawliet")))
            .andExpect(jsonPath("$.panels[0].secondaryCharacterName").value(org.hamcrest.Matchers.containsString("Ryuk")))
            .andExpect(jsonPath("$.panels[4].characterName").value(org.hamcrest.Matchers.containsString("Light Yagami")));

        mockMvc.perform(post("/api/v1/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "inputMode": "story",
                      "storyTopic": "",
                      "spokenLanguage": "en",
                      "favoriteGenre": "fantasy_quest",
                      "storyUniverse": "baahubali"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.detectedLanguage").value("story"))
            .andExpect(jsonPath("$.visualStyle").value("indian_graphic_novel"))
            .andExpect(jsonPath("$.panels.length()").value(7))
            .andExpect(jsonPath("$.panels[0].characterName").value(org.hamcrest.Matchers.containsString("Baahubali")))
            .andExpect(jsonPath("$.panels[0].secondaryCharacterName").value(org.hamcrest.Matchers.containsString("Kattappa")));
    }
}
