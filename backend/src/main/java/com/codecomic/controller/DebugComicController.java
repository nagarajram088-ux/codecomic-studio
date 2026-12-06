package com.codecomic.controller;

import com.codecomic.dto.AnalyzeCodeRequest;
import com.codecomic.dto.AnalyzeCodeResponse;
import com.codecomic.dto.ComicPanelDto;
import com.codecomic.dto.DebugAnalysisResult;
import com.codecomic.dto.HistoryItemDto;
import com.codecomic.exception.GlobalExceptionHandler.ResourceNotFoundException;
import com.codecomic.service.ComicImageGenerationService;
import com.codecomic.service.ComicStoryboardEngine;
import com.codecomic.service.ComicSvgArtRenderer;
import com.codecomic.service.GeminiAiService;
import com.codecomic.service.MultiLanguageDebugger;
import com.codecomic.service.SupabasePersistenceService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class DebugComicController {

    private final MultiLanguageDebugger debugger;
    private final ComicStoryboardEngine storyboardEngine;
    private final ComicSvgArtRenderer svgRenderer;
    private final GeminiAiService geminiAiService;
    private final SupabasePersistenceService persistenceService;

    public DebugComicController(
        MultiLanguageDebugger debugger,
        ComicStoryboardEngine storyboardEngine,
        ComicSvgArtRenderer svgRenderer,
        GeminiAiService geminiAiService,
        SupabasePersistenceService persistenceService
    ) {
        this.debugger = debugger;
        this.storyboardEngine = storyboardEngine;
        this.svgRenderer = svgRenderer;
        this.geminiAiService = geminiAiService;
        this.persistenceService = persistenceService;
    }

    @GetMapping("/catalog")
    public ResponseEntity<Map<String, Object>> catalog() {
        return ResponseEntity.ok(Map.of(
            "codeLanguages", List.of(
                Map.of("id", "auto", "label", "Auto-Detect Any Language"),
                Map.of("id", "java", "label", "Java (Real JDK javac + Semantic)"),
                Map.of("id", "python", "label", "Python"),
                Map.of("id", "javascript", "label", "JavaScript"),
                Map.of("id", "typescript", "label", "TypeScript"),
                Map.of("id", "cpp", "label", "C++"),
                Map.of("id", "c", "label", "C"),
                Map.of("id", "go", "label", "Go"),
                Map.of("id", "rust", "label", "Rust"),
                Map.of("id", "sql", "label", "SQL")
            ),
            "spokenLanguages", List.of(
                Map.of("id", "en", "label", "English"),
                Map.of("id", "kn", "label", "Kannada (ಕನ್ನಡ)"),
                Map.of("id", "hi", "label", "Hindi (हिन्दी)"),
                Map.of("id", "ja", "label", "Japanese (日本語)"),
                Map.of("id", "ta", "label", "Tamil (தமிழ்)"),
                Map.of("id", "te", "label", "Telugu (తెలుగు)"),
                Map.of("id", "es", "label", "Spanish (Español)"),
                Map.of("id", "fr", "label", "French (Français)"),
                Map.of("id", "de", "label", "German (Deutsch)")
            ),
            "storyFormats", List.of(
                Map.of("id", "anime_manga", "label", "Anime / Manga"),
                Map.of("id", "movie_comic", "label", "Movie Comic")
            ),
            "genres", List.of(
                Map.of("id", "shonen_battle", "label", "Action / Battle"),
                Map.of("id", "slice_of_life", "label", "Comedy / Campus"),
                Map.of("id", "detective_noir", "label", "Mystery / Thriller"),
                Map.of("id", "cyberpunk_scifi", "label", "Cyberpunk / Sci-Fi"),
                Map.of("id", "fantasy_quest", "label", "Royal Epic / Fantasy"),
                Map.of("id", "space_opera", "label", "Space / Cosmic")
            ),
            "universes", List.of(
                Map.of("id", "auto", "category", "auto", "label", "Auto-Match Across All Movies & Anime"),
                Map.of("id", "baahubali", "category", "indian_cinema", "label", "Baahubali"),
                Map.of("id", "rrr", "category", "indian_cinema", "label", "RRR"),
                Map.of("id", "kgf", "category", "indian_cinema", "label", "KGF"),
                Map.of("id", "kalki", "category", "indian_cinema", "label", "Kalki 2898 AD"),
                Map.of("id", "pushpa_jawan", "category", "indian_cinema", "label", "Pushpa"),
                Map.of("id", "three_idiots", "category", "indian_cinema", "label", "3 Idiots"),
                Map.of("id", "spiderman", "category", "hollywood", "label", "Spider-Man"),
                Map.of("id", "avengers", "category", "hollywood", "label", "Avengers / Iron Man"),
                Map.of("id", "matrix", "category", "hollywood", "label", "The Matrix"),
                Map.of("id", "interstellar", "category", "hollywood", "label", "Interstellar"),
                Map.of("id", "inception", "category", "hollywood", "label", "Inception"),
                Map.of("id", "naruto", "category", "anime", "label", "Naruto Shippuden"),
                Map.of("id", "onepiece", "category", "anime", "label", "One Piece"),
                Map.of("id", "sololeveling", "category", "anime", "label", "Solo Leveling"),
                Map.of("id", "deathnote", "category", "anime", "label", "Death Note"),
                Map.of("id", "demonslayer", "category", "anime", "label", "Demon Slayer"),
                Map.of("id", "aot", "category", "anime", "label", "Attack on Titan")
            )
        ));
    }

    @PostMapping("/analyze")
    public ResponseEntity<AnalyzeCodeResponse> analyzeAndBuildComic(
        @Valid @RequestBody AnalyzeCodeRequest request,
        @RequestHeader(value = "X-Session-Token", required = false) String sessionToken,
        @RequestHeader(value = "X-Gemini-Api-Key", required = false) String requestApiKey,
        @RequestHeader(value = "X-Custom-Llm-Key", required = false) String customLlmKey,
        @RequestHeader(value = "X-Custom-Llm-Url", required = false) String customLlmUrl,
        @RequestHeader(value = "X-Custom-Llm-Model", required = false) String customLlmModel,
        @RequestHeader(value = "X-Cloudflare-Account-Id", required = false) String cfAccountId,
        @RequestHeader(value = "X-Cloudflare-Api-Token", required = false) String cfApiToken,
        @RequestHeader(value = "X-Hf-Api-Key", required = false) String hfApiKey,
        @RequestHeader(value = "X-Pollinations-Api-Key", required = false) String pollinationsApiKey
    ) {
        long startNs = System.nanoTime();
        String spokenLang = request.normalizedSpokenLanguage();
        String genre = request.normalizedGenre();
        String requestedUniverse = request.normalizedUniverse();
        boolean isStory = request.isStoryMode();
        String effectiveInput = request.effectiveCode();

        DebugAnalysisResult base = isStory
            ? storyboardEngine.analyzeStoryTopic(request.normalizedTopic(), spokenLang, requestedUniverse, genre)
            : debugger.analyze(effectiveInput, request.normalizedCodeLanguage(), spokenLang);

        String storyFormat = request.normalizedStoryFormat();
        boolean isMovie = "movie_comic".equals(storyFormat) || storyboardEngine.isCinemaUniverse(requestedUniverse);
        String resolvedUniverse = storyboardEngine.resolveUniverse(base, isMovie, genre, requestedUniverse);
        String visualStyle = storyboardEngine.visualStyleForUniverse(resolvedUniverse);
        String effectiveFormat = "anime_manga".equals(visualStyle) ? "anime_manga" : "movie_comic";

        List<ComicPanelDto> panels = storyboardEngine.buildPanels(base, spokenLang, effectiveFormat, genre, resolvedUniverse);
        String comicTitle = storyboardEngine.buildComicTitle(base, effectiveFormat, genre, resolvedUniverse);
        String errorSummary = base.errorSummary();
        String fixedCode = base.fixedCode();
        String conceptTitle = base.logicConceptTitle();
        String conceptExplanation = base.logicConceptExplanation();

        boolean aiPowered = false;
        boolean aiArtworkGenerated = false;

        if (geminiAiService.isConfigured(requestApiKey, customLlmKey)) {
            ComicStoryboardEngine.UniverseProfile universeProfile = storyboardEngine.profileForUniverse(resolvedUniverse);
            GeminiAiService.AiEnhancement ai = geminiAiService.enhanceDebuggingAndStory(
                isStory ? request.normalizedTopic() : effectiveInput,
                base,
                spokenLang,
                effectiveFormat,
                genre + " / " + resolvedUniverse,
                universeProfile,
                requestApiKey,
                false,
                customLlmKey,
                customLlmUrl,
                customLlmModel
            );
            if (ai != null) {
                aiPowered = true;
                errorSummary = blankFallback(ai.errorSummary(), errorSummary);
                fixedCode = blankFallback(ai.fixedCode(), fixedCode);
                conceptTitle = blankFallback(ai.logicConceptTitle(), conceptTitle);
                conceptExplanation = blankFallback(ai.logicConceptExplanation(), conceptExplanation);
                comicTitle = blankFallback(ai.comicTitle(), comicTitle);
                panels = mergeAiPanels(panels, ai.panels(), effectiveFormat, genre, resolvedUniverse, base);
            }
        }

        String nvidiaKey = (customLlmKey != null && customLlmKey.trim().startsWith("nvapi-"))
            ? customLlmKey.trim()
            : "";
        ComicImageGenerationService.ImageProviderCredentials imageCreds =
            new ComicImageGenerationService.ImageProviderCredentials(
                requestApiKey, cfAccountId, cfApiToken, hfApiKey, pollinationsApiKey, nvidiaKey
            );
        if (request.shouldGenerateAiArt() && geminiAiService.isAnyImageProviderConfigured(imageCreds)) {
            panels = geminiAiService.generatePanelArtworkInParallel(panels, imageCreds);
            aiArtworkGenerated = panels.stream()
                .anyMatch(p -> p.aiImageDataUrl() != null && !p.aiImageDataUrl().isBlank());
            if (aiArtworkGenerated) {
                aiPowered = true;
            }
        }

        long latencyMs = Math.max(1, (System.nanoTime() - startNs) / 1_000_000L);
        UUID id = UUID.randomUUID();
        String shareSlug = id.toString().replace("-", "").substring(0, 10);
        String subtitle = switch (visualStyle) {
            case "indian_graphic_novel" -> "7-Panel Indian Graphic Novel";
            case "western_comic" -> "7-Panel Superhero Comic Spread";
            default -> "7-Panel Anime & Manga Spread";
        };

        AnalyzeCodeResponse response = new AnalyzeCodeResponse(
            id,
            shareSlug,
            base.detectedLanguage(),
            spokenLang,
            effectiveFormat,
            genre,
            resolvedUniverse,
            base.primaryErrorType(),
            base.severity(),
            errorSummary,
            base.diagnostics(),
            effectiveInput,
            fixedCode,
            base.logicConceptKey(),
            conceptTitle,
            conceptExplanation,
            comicTitle,
            subtitle,
            visualStyle,
            panels,
            aiPowered,
            aiArtworkGenerated,
            latencyMs,
            Instant.now().toString()
        );

        if (request.shouldSaveToHistory()) {
            persistenceService.saveRun(sessionToken, response);
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<HistoryItemDto>> history(
        @RequestHeader(value = "X-Session-Token", required = false) String sessionToken,
        @RequestParam(value = "limit", defaultValue = "12") int limit
    ) {
        return ResponseEntity.ok(persistenceService.listHistory(sessionToken, limit));
    }

    @GetMapping("/share/{slug}")
    public ResponseEntity<AnalyzeCodeResponse> getSharedComic(
        @PathVariable("slug") String slug,
        @RequestHeader(value = "X-Session-Token", required = false) String sessionToken
    ) {
        return persistenceService.findBySlug(slug, sessionToken)
            .map(ResponseEntity::ok)
            .orElseThrow(() -> new ResourceNotFoundException("Comic storyboard not found."));
    }

    @DeleteMapping("/history/{id}")
    public ResponseEntity<Void> deleteHistoryItem(
        @PathVariable("id") UUID id,
        @RequestHeader(value = "X-Session-Token", required = false) String sessionToken
    ) {
        boolean deleted = persistenceService.softDeleteRun(id, sessionToken);
        if (!deleted) {
            throw new ResourceNotFoundException("Comic storyboard not found.");
        }
        return ResponseEntity.noContent().build();
    }

    private List<ComicPanelDto> mergeAiPanels(
        List<ComicPanelDto> basePanels,
        List<GeminiAiService.AiPanelCopy> aiPanels,
        String storyFormat,
        String genre,
        String universe,
        DebugAnalysisResult analysis
    ) {
        List<ComicPanelDto> merged = new ArrayList<>(basePanels.size());
        for (int i = 0; i < basePanels.size(); i++) {
            ComicPanelDto base = basePanels.get(i);
            GeminiAiService.AiPanelCopy ai = i < aiPanels.size() ? aiPanels.get(i) : null;
            if (ai == null) {
                merged.add(base);
                continue;
            }
            String sfx = blankFallback(ai.sfxText(), base.sfxText());
            String charName = base.characterName();
            String secondaryChar = base.secondaryCharacterName();
            String secondaryLine = (secondaryChar != null && !secondaryChar.isBlank())
                ? blankFallback(ai.secondaryDialogue(), base.secondaryDialogue())
                : null;
            String updatedSvg = (ai.customSvg() != null && !ai.customSvg().isBlank())
                ? ai.customSvg()
                : svgRenderer.renderPanelSvg(
                    base.panelNumber(), storyFormat, genre, universe, analysis.primaryErrorType(),
                    sfx, charName, base.codeOverlay(), analysis.severity()
                );
            merged.add(new ComicPanelDto(
                base.panelNumber(),
                base.shotType(),
                base.chapterLabel(),
                blankFallback(ai.sceneTitle(), base.sceneTitle()),
                charName,
                base.characterRole(),
                blankFallback(ai.dialogue(), base.dialogue()),
                secondaryChar,
                secondaryLine,
                blankFallback(ai.narratorCaption(), base.narratorCaption()),
                sfx,
                base.codeOverlay(),
                blankFallback(ai.visualPrompt(), base.visualPrompt()),
                updatedSvg,
                base.aiImageDataUrl()
            ));
        }
        return merged;
    }

    private String blankFallback(String candidate, String fallback) {
        return (candidate == null || candidate.isBlank()) ? fallback : candidate;
    }
}
