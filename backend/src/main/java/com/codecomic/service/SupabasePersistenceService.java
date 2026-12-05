package com.codecomic.service;

import com.codecomic.dto.AnalyzeCodeResponse;
import com.codecomic.dto.CodeDiagnostic;
import com.codecomic.dto.ComicPanelDto;
import com.codecomic.dto.HistoryItemDto;
import com.codecomic.dto.PreferenceDto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Persists user preferences and comic debug runs to Supabase PostgreSQL via hardened PostgREST RPCs,
 * hashing session tokens via SHA-256 and keeping bounded in-memory fallbacks.
 */
@Service
public class SupabasePersistenceService {

    private static final Logger log = LoggerFactory.getLogger(SupabasePersistenceService.class);
    private static final int MAX_MEMORY_RUNS = 150;
    private static final int MAX_MEMORY_PREFS = 500;
    private static final long HEALTH_CACHE_TTL_MS = 15_000L;
    private static final Pattern SAFE_IMAGE_DATA_URL = Pattern.compile(
        "^data:image/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+$"
    );

    private final String supabaseUrl;
    private final String supabaseKey;
    private final String rpcSecret;
    private final boolean enabled;
    private final ObjectMapper objectMapper;
    private final ComicSvgArtRenderer svgRenderer;
    private final HttpClient httpClient;

    private final Map<String, PreferenceDto> localPreferences = new ConcurrentHashMap<>();
    private final Map<String, StoredRun> localRunsBySlug = new ConcurrentHashMap<>();
    private volatile CachedHealth cachedHealth;

    @Autowired
    public SupabasePersistenceService(
        @Value("${app.supabase.url:}") String supabaseUrl,
        @Value("${app.supabase.key:}") String supabaseKey,
        @Value("${app.supabase.rpc-secret:}") String rpcSecret,
        @Value("${app.supabase.enabled:true}") boolean enabled,
        ObjectMapper objectMapper,
        ComicSvgArtRenderer svgRenderer
    ) {
        this.supabaseUrl = supabaseUrl == null ? "" : supabaseUrl.replaceAll("/+$", "");
        this.supabaseKey = supabaseKey == null ? "" : supabaseKey.trim();
        this.rpcSecret = rpcSecret == null ? "" : rpcSecret.trim();
        this.enabled = enabled && !this.supabaseUrl.isBlank() && !this.supabaseKey.isBlank();
        this.objectMapper = objectMapper;
        this.svgRenderer = svgRenderer == null ? new ComicSvgArtRenderer() : svgRenderer;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    }

    public SupabasePersistenceService(
        String supabaseUrl,
        String supabaseKey,
        boolean enabled,
        ObjectMapper objectMapper
    ) {
        this(supabaseUrl, supabaseKey, "", enabled, objectMapper, new ComicSvgArtRenderer());
    }

    public boolean isRemoteReady() {
        if (!enabled) return false;
        long now = System.currentTimeMillis();
        CachedHealth cached = this.cachedHealth;
        if (cached != null && now - cached.checkedAtMs() < HEALTH_CACHE_TTL_MS) {
            return cached.ready();
        }
        boolean ready = false;
        try {
            HttpRequest req = baseRpcRequest(supabaseUrl + "/rest/v1/rpc/check_service_health")
                .timeout(Duration.ofSeconds(3))
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            ready = resp.statusCode() >= 200 && resp.statusCode() < 300 && "true".equalsIgnoreCase(resp.body().trim());
        } catch (Exception ignored) {
            ready = false;
        }
        this.cachedHealth = new CachedHealth(ready, now);
        return ready;
    }

    public PreferenceDto getPreferences(String sessionToken) {
        String tokenHash = tokenDigest(normalizeToken(sessionToken));
        if (tokenHash == null) {
            return PreferenceDto.defaults();
        }
        PreferenceDto cached = localPreferences.get(tokenHash);
        if (cached != null) {
            return cached;
        }
        if (enabled) {
            try {
                String body = objectMapper.writeValueAsString(Map.of("p_session_token", tokenHash));
                HttpRequest req = baseRpcRequest(supabaseUrl + "/rest/v1/rpc/get_user_preferences_v2")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    JsonNode arr = objectMapper.readTree(resp.body());
                    if (arr.isArray() && !arr.isEmpty()) {
                        JsonNode n = arr.get(0);
                        PreferenceDto dto = new PreferenceDto(
                            n.path("spoken_language").asText("en"),
                            n.path("preferred_code_language").asText("auto"),
                            n.path("story_format").asText("anime_manga"),
                            n.path("favorite_genre").asText("shonen_battle"),
                            n.path("story_universe").asText("auto"),
                            n.path("display_name").asText("Code Hero")
                        );
                        cachePreference(tokenHash, dto);
                        return dto;
                    }
                }
            } catch (Exception ex) {
                log.debug("Supabase getPreferences fallback: {}", ex.getClass().getSimpleName());
            }
        }
        return PreferenceDto.defaults();
    }

    public PreferenceDto savePreferences(String sessionToken, PreferenceDto prefs) {
        String tokenHash = tokenDigest(normalizeToken(sessionToken));
        if (tokenHash == null) {
            return prefs;
        }
        cachePreference(tokenHash, prefs);
        if (enabled) {
            try {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("p_session_token", tokenHash);
                payload.put("p_spoken_language", prefs.spokenLanguage());
                payload.put("p_preferred_code_language", prefs.preferredCodeLanguage());
                payload.put("p_story_format", prefs.storyFormat());
                payload.put("p_favorite_genre", prefs.favoriteGenre());
                payload.put("p_story_universe", prefs.storyUniverse() == null ? "auto" : prefs.storyUniverse());
                payload.put("p_display_name", prefs.displayName());

                HttpRequest req = baseRpcRequest(supabaseUrl + "/rest/v1/rpc/upsert_user_preferences_v2")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() >= 400) {
                    log.warn("Supabase upsert_user_preferences returned status {}", resp.statusCode());
                }
            } catch (Exception ex) {
                log.debug("Supabase savePreferences fallback: {}", ex.getClass().getSimpleName());
            }
        }
        return prefs;
    }

    public void saveRun(String sessionToken, AnalyzeCodeResponse run) {
        String tokenHash = tokenDigest(normalizeToken(sessionToken));
        // Avoid pooling anonymous runs into a shared bucket; generate a non-listable ephemeral hash
        String effectiveHash = tokenHash != null ? tokenHash : sha256Hex("ephemeral-" + UUID.randomUUID());

        trimRunsCacheIfNeeded();
        AnalyzeCodeResponse memoryRun = stripLargeImageBlobsForCache(run);
        localRunsBySlug.put(run.shareSlug(), new StoredRun(effectiveHash, memoryRun, Instant.now().toEpochMilli()));

        if (enabled) {
            try {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("p_id", run.id().toString());
                payload.put("p_share_slug", run.shareSlug());
                payload.put("p_session_token", effectiveHash);
                payload.put("p_source_language", run.detectedLanguage());
                payload.put("p_spoken_language", run.spokenLanguage());
                payload.put("p_story_format", run.storyFormat());
                payload.put("p_favorite_genre", run.favoriteGenre());
                payload.put("p_story_universe", run.storyUniverse() == null ? "auto" : run.storyUniverse());
                payload.put("p_code_snippet", run.originalCode());
                payload.put("p_error_type", run.errorType());
                payload.put("p_severity", run.severity());
                payload.put("p_error_summary", run.errorSummary());
                payload.put("p_fixed_code", run.fixedCode());
                payload.put("p_logic_concept", run.logicConceptTitle() + "::" + run.logicConceptExplanation());
                payload.put("p_comic_title", run.comicTitle());
                payload.put("p_panels_json", run.panels());
                payload.put("p_diagnostics_json", run.diagnostics());
                payload.put("p_ai_powered", run.aiPowered());
                payload.put("p_latency_ms", run.latencyMs());
                payload.put("p_is_public", true);

                HttpRequest req = baseRpcRequest(supabaseUrl + "/rest/v1/rpc/save_comic_run_v2")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() >= 400) {
                    log.warn("Supabase save_comic_run returned status {}", resp.statusCode());
                }
            } catch (Exception ex) {
                log.debug("Supabase saveRun fallback: {}", ex.getClass().getSimpleName());
            }
        }
    }

    public List<HistoryItemDto> listHistory(String sessionToken, int limit) {
        String tokenHash = tokenDigest(normalizeToken(sessionToken));
        if (tokenHash == null) {
            return List.of();
        }
        int boundedLimit = Math.max(1, Math.min(30, limit));

        if (enabled) {
            try {
                Map<String, Object> payload = Map.of(
                    "p_session_token", tokenHash,
                    "p_limit", boundedLimit
                );
                HttpRequest req = baseRpcRequest(supabaseUrl + "/rest/v1/rpc/list_comic_history")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    JsonNode arr = objectMapper.readTree(resp.body());
                    List<HistoryItemDto> items = new ArrayList<>();
                    if (arr.isArray()) {
                        for (JsonNode n : arr) {
                            items.add(new HistoryItemDto(
                                UUID.fromString(n.path("id").asText()),
                                n.path("share_slug").asText(),
                                n.path("source_language").asText(),
                                n.path("spoken_language").asText(),
                                n.path("story_format").asText(),
                                n.path("favorite_genre").asText(),
                                n.path("error_type").asText(),
                                n.path("severity").asText(),
                                n.path("comic_title").asText(),
                                n.path("error_summary").asText(),
                                n.path("ai_powered").asBoolean(false),
                                n.path("latency_ms").asLong(0),
                                n.path("created_at").asText()
                            ));
                        }
                    }
                    return items;
                }
            } catch (Exception ex) {
                log.debug("Supabase listHistory fallback: {}", ex.getClass().getSimpleName());
            }
        }

        return localRunsBySlug.values().stream()
            .filter(r -> tokenHash.equals(r.sessionTokenHash()))
            .sorted(Comparator.comparingLong(StoredRun::storedAtEpochMs).reversed())
            .map(StoredRun::run)
            .limit(boundedLimit)
            .map(r -> new HistoryItemDto(
                r.id(), r.shareSlug(), r.detectedLanguage(), r.spokenLanguage(),
                r.storyFormat(), r.favoriteGenre(), r.errorType(), r.severity(),
                r.comicTitle(), r.errorSummary(), r.aiPowered(), r.latencyMs(), r.createdAt()
            ))
            .toList();
    }

    public Optional<AnalyzeCodeResponse> findBySlug(String shareSlug, String sessionToken) {
        if (shareSlug == null || shareSlug.isBlank()) {
            return Optional.empty();
        }
        StoredRun cached = localRunsBySlug.get(shareSlug.trim());
        if (cached != null) {
            return Optional.of(cached.run());
        }
        if (enabled) {
            try {
                Map<String, Object> payload = Map.of("p_slug", shareSlug.trim());
                HttpRequest req = baseRpcRequest(supabaseUrl + "/rest/v1/rpc/get_public_comic_by_slug_v2")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    JsonNode arr = objectMapper.readTree(resp.body());
                    if (arr.isArray() && !arr.isEmpty()) {
                        JsonNode n = arr.get(0);
                        String storyFormat = n.path("story_format").asText("anime_manga");
                        String genre = n.path("favorite_genre").asText("shonen_battle");
                        String universe = n.path("story_universe").asText("auto");
                        String errorType = n.path("error_type").asText("CleanCode");
                        String severity = n.path("severity").asText("CLEAN");

                        List<ComicPanelDto> rawPanels = n.hasNonNull("panels_json") && n.path("panels_json").isArray()
                            ? objectMapper.convertValue(n.path("panels_json"), new TypeReference<List<ComicPanelDto>>() {})
                            : List.of();
                        List<ComicPanelDto> sanitizedPanels = sanitizeAndReRenderPanels(
                            rawPanels, storyFormat, genre, universe, errorType, severity
                        );

                        List<CodeDiagnostic> diagnostics = n.hasNonNull("diagnostics_json") && n.path("diagnostics_json").isArray()
                            ? objectMapper.convertValue(n.path("diagnostics_json"), new TypeReference<List<CodeDiagnostic>>() {})
                            : List.of();

                        String conceptRaw = n.path("logic_concept").asText("");
                        String[] conceptParts = conceptRaw.split("::", 2);
                        boolean hasAiImage = sanitizedPanels.stream()
                            .anyMatch(p -> p.aiImageDataUrl() != null && !p.aiImageDataUrl().isBlank());

                        String visualStyle = svgRenderer.visualStyleForUniverse(universe);
                        String comicSubtitle = switch (visualStyle) {
                            case "indian_graphic_novel" -> "7-Panel Indian Graphic Novel";
                            case "western_comic" -> "7-Panel Superhero Comic Spread";
                            default -> "7-Panel Anime & Manga Spread";
                        };

                        AnalyzeCodeResponse loaded = new AnalyzeCodeResponse(
                            UUID.fromString(n.path("id").asText()),
                            n.path("share_slug").asText(),
                            n.path("source_language").asText(),
                            n.path("spoken_language").asText(),
                            storyFormat,
                            genre,
                            universe,
                            errorType,
                            severity,
                            n.path("error_summary").asText(),
                            diagnostics == null ? List.of() : diagnostics,
                            n.path("code_snippet").asText(),
                            n.path("fixed_code").asText(),
                            "persisted",
                            conceptParts.length > 0 ? conceptParts[0] : "Code Logic",
                            conceptParts.length > 1 ? conceptParts[1] : conceptRaw,
                            n.path("comic_title").asText(),
                            comicSubtitle,
                            visualStyle,
                            sanitizedPanels,
                            n.path("ai_powered").asBoolean(false),
                            hasAiImage,
                            n.path("latency_ms").asLong(0),
                            n.path("created_at").asText()
                        );
                        return Optional.of(loaded);
                    }
                }
            } catch (Exception ex) {
                log.debug("Supabase findBySlug fallback: {}", ex.getClass().getSimpleName());
            }
        }
        return Optional.empty();
    }

    public boolean softDeleteRun(UUID id, String sessionToken) {
        String tokenHash = tokenDigest(normalizeToken(sessionToken));
        if (id == null || tokenHash == null) {
            return false;
        }
        boolean removedLocally = localRunsBySlug.entrySet().removeIf(
            entry -> entry.getValue().run().id().equals(id) && tokenHash.equals(entry.getValue().sessionTokenHash())
        );

        if (enabled) {
            try {
                Map<String, Object> payload = Map.of(
                    "p_id", id.toString(),
                    "p_session_token", tokenHash
                );
                HttpRequest req = baseRpcRequest(supabaseUrl + "/rest/v1/rpc/soft_delete_comic_run")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    return "true".equalsIgnoreCase(resp.body().trim()) || removedLocally;
                }
            } catch (Exception ex) {
                log.debug("Supabase softDeleteRun fallback: {}", ex.getClass().getSimpleName());
            }
        }
        return removedLocally;
    }

    String normalizeToken(String token) {
        if (token == null) return null;
        String cleaned = token.trim().replaceAll("[^a-zA-Z0-9_-]", "");
        if (cleaned.length() < 16 || cleaned.length() > 128) {
            return null;
        }
        return cleaned;
    }

    String tokenDigest(String normalizedToken) {
        if (normalizedToken == null) return null;
        return sha256Hex(normalizedToken);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private HttpRequest.Builder baseRpcRequest(String url) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(4))
            .header("apikey", supabaseKey)
            .header("Authorization", "Bearer " + supabaseKey)
            .header("Content-Type", "application/json");
        if (!rpcSecret.isBlank()) {
            builder.header("x-backend-secret", rpcSecret);
        }
        return builder;
    }

    private List<ComicPanelDto> sanitizeAndReRenderPanels(
        List<ComicPanelDto> panels,
        String storyFormat,
        String favoriteGenre,
        String storyUniverse,
        String errorType,
        String severity
    ) {
        if (panels == null) return List.of();
        List<ComicPanelDto> safe = new ArrayList<>(panels.size());
        for (int i = 0; i < panels.size(); i++) {
            ComicPanelDto p = panels.get(i);
            if (p == null) continue;
            int panelNum = p.panelNumber() > 0 ? p.panelNumber() : (i + 1);
            String renderedSvg = svgRenderer.renderPanelSvg(
                panelNum,
                storyFormat,
                favoriteGenre,
                storyUniverse,
                errorType,
                p.sfxText(),
                p.characterName(),
                p.codeOverlay(),
                severity
            );
            String validImageUrl = isSafeImageDataUrl(p.aiImageDataUrl()) ? p.aiImageDataUrl() : null;
            safe.add(new ComicPanelDto(
                panelNum,
                p.shotType(),
                p.chapterLabel(),
                p.sceneTitle(),
                p.characterName(),
                p.characterRole(),
                p.dialogue(),
                p.secondaryCharacterName(),
                p.secondaryDialogue(),
                p.narratorCaption(),
                p.sfxText(),
                p.codeOverlay(),
                p.visualPrompt(),
                renderedSvg,
                validImageUrl
            ));
        }
        return safe;
    }

    private boolean isSafeImageDataUrl(String url) {
        return url != null && url.length() < 4_500_000 && SAFE_IMAGE_DATA_URL.matcher(url).matches();
    }

    private AnalyzeCodeResponse stripLargeImageBlobsForCache(AnalyzeCodeResponse run) {
        boolean hasLargeImage = run.panels().stream()
            .anyMatch(p -> p.aiImageDataUrl() != null && p.aiImageDataUrl().length() > 65_536);
        if (!hasLargeImage) {
            return run;
        }
        List<ComicPanelDto> compactPanels = run.panels().stream()
            .map(p -> p.aiImageDataUrl() != null && p.aiImageDataUrl().length() > 65_536
                ? new ComicPanelDto(
                    p.panelNumber(), p.shotType(), p.chapterLabel(), p.sceneTitle(),
                    p.characterName(), p.characterRole(), p.dialogue(),
                    p.secondaryCharacterName(), p.secondaryDialogue(), p.narratorCaption(),
                    p.sfxText(), p.codeOverlay(), p.visualPrompt(), p.svgArtwork(), null
                )
                : p)
            .toList();
        return new AnalyzeCodeResponse(
            run.id(), run.shareSlug(), run.detectedLanguage(), run.spokenLanguage(),
            run.storyFormat(), run.favoriteGenre(), run.storyUniverse(), run.errorType(), run.severity(),
            run.errorSummary(), run.diagnostics(), run.originalCode(), run.fixedCode(),
            run.logicConceptKey(), run.logicConceptTitle(), run.logicConceptExplanation(),
            run.comicTitle(), run.comicSubtitle(), run.visualStyle(), compactPanels, run.aiPowered(),
            run.aiArtworkGenerated(), run.latencyMs(), run.createdAt()
        );
    }

    private void cachePreference(String tokenHash, PreferenceDto dto) {
        if (localPreferences.size() >= MAX_MEMORY_PREFS && !localPreferences.containsKey(tokenHash)) {
            localPreferences.keySet().stream().findFirst().ifPresent(localPreferences::remove);
        }
        localPreferences.put(tokenHash, dto);
    }

    private void trimRunsCacheIfNeeded() {
        while (localRunsBySlug.size() >= MAX_MEMORY_RUNS) {
            Optional<Map.Entry<String, StoredRun>> oldest = localRunsBySlug.entrySet().stream()
                .min(Comparator.comparingLong(e -> e.getValue().storedAtEpochMs()));
            if (oldest.isEmpty()) break;
            localRunsBySlug.remove(oldest.get().getKey());
        }
    }

    private record StoredRun(String sessionTokenHash, AnalyzeCodeResponse run, long storedAtEpochMs) {}

    private record CachedHealth(boolean ready, long checkedAtMs) {}
}
