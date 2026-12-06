package com.codecomic.service;

import com.codecomic.dto.ComicPanelDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import com.google.genai.types.Blob;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import com.google.genai.types.ImageConfig;
import com.google.genai.types.Part;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Generates consistent, cinematic character artwork for comic panels across multiple
 * free-tier and Gemini image providers:
 * 1) Google Gemini Image models (gemini-3.1-flash-lite-image, gemini-nano-banana-2.1,
 *    gemini-3.1-flash-image, gemini-2.5-flash-image) with reference-image character lock
 * 2) Cloudflare Workers AI (@cf/black-forest-labs/flux-1-schnell — free daily Neurons tier)
 * 3) Hugging Face Inference API (black-forest-labs/FLUX.1-schnell -> FLUX.1-dev)
 * 4) Pollinations.ai (gen.pollinations.ai flux model with deterministic shared comic seed)
 */
@Service
public class ComicImageGenerationService {

    private static final Logger log = LoggerFactory.getLogger(ComicImageGenerationService.class);
    private static final int MAX_IMAGE_BYTES = 4_000_000;
    private static final int MAX_CLIENT_CACHE = 24;
    private static final long PER_PANEL_TIMEOUT_SECONDS = 24;
    private static final long BATCH_TIMEOUT_SECONDS = 40;
    private static final long MODEL_COOLDOWN_SECONDS = 180;
    private static final Pattern CLOUDFLARE_ACCOUNT_RE = Pattern.compile("^[a-fA-F0-9]{16,64}$");
    private static final HttpOptions IMAGE_HTTP_OPTIONS = HttpOptions.builder()
        .timeout(22_000)
        .retryOptions(HttpRetryOptions.builder().attempts(1).build())
        .build();

    private final String serverGeminiKey;
    private final String configuredGeminiImageModel;
    private final String serverCfAccountId;
    private final String serverCfApiToken;
    private final String serverHfToken;
    private final String serverPollinationsKey;
    private final String serverNvidiaKey;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<String, Client> geminiClients = new ConcurrentHashMap<>();
    private final Map<String, Instant> modelCooldownUntil = new ConcurrentHashMap<>();

    public record ImageProviderCredentials(
        String geminiApiKey,
        String cloudflareAccountId,
        String cloudflareApiToken,
        String huggingfaceToken,
        String pollinationsApiKey,
        String nvidiaApiKey
    ) {
        public ImageProviderCredentials(
            String geminiApiKey,
            String cloudflareAccountId,
            String cloudflareApiToken,
            String huggingfaceToken,
            String pollinationsApiKey
        ) {
            this(geminiApiKey, cloudflareAccountId, cloudflareApiToken, huggingfaceToken, pollinationsApiKey, "");
        }

        public static ImageProviderCredentials empty() {
            return new ImageProviderCredentials("", "", "", "", "", "");
        }
    }

    public record GeneratedImage(byte[] bytes, String mimeType) {
        public String toDataUrl() {
            return "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(bytes);
        }
    }

    public ComicImageGenerationService(
        String serverGeminiKey,
        String configuredGeminiImageModel,
        ObjectMapper objectMapper
    ) {
        this(serverGeminiKey, configuredGeminiImageModel, "", "", "", "", "", objectMapper,
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build());
    }

    @Autowired
    public ComicImageGenerationService(
        @Value("${app.gemini.api-key:}") String serverGeminiKey,
        @Value("${app.gemini.image-model:gemini-3.1-flash-lite-image}") String configuredGeminiImageModel,
        @Value("${app.image.cloudflare.account-id:}") String serverCfAccountId,
        @Value("${app.image.cloudflare.api-token:}") String serverCfApiToken,
        @Value("${app.image.huggingface.token:}") String serverHfToken,
        @Value("${app.image.pollinations.api-key:}") String serverPollinationsKey,
        @Value("${app.image.nvidia.api-key:}") String serverNvidiaKey,
        ObjectMapper objectMapper
    ) {
        this(
            serverGeminiKey,
            configuredGeminiImageModel,
            serverCfAccountId,
            serverCfApiToken,
            serverHfToken,
            serverPollinationsKey,
            serverNvidiaKey,
            objectMapper,
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build()
        );
    }

    ComicImageGenerationService(
        String serverGeminiKey,
        String configuredGeminiImageModel,
        String serverCfAccountId,
        String serverCfApiToken,
        String serverHfToken,
        String serverPollinationsKey,
        ObjectMapper objectMapper,
        HttpClient httpClient
    ) {
        this(
            serverGeminiKey, configuredGeminiImageModel,
            serverCfAccountId, serverCfApiToken, serverHfToken, serverPollinationsKey, "",
            objectMapper, httpClient
        );
    }

    ComicImageGenerationService(
        String serverGeminiKey,
        String configuredGeminiImageModel,
        String serverCfAccountId,
        String serverCfApiToken,
        String serverHfToken,
        String serverPollinationsKey,
        String serverNvidiaKey,
        ObjectMapper objectMapper,
        HttpClient httpClient
    ) {
        this.serverGeminiKey = trimSafe(serverGeminiKey);
        this.configuredGeminiImageModel = trimSafe(configuredGeminiImageModel);
        this.serverCfAccountId = trimSafe(serverCfAccountId);
        this.serverCfApiToken = trimSafe(serverCfApiToken);
        this.serverHfToken = trimSafe(serverHfToken);
        this.serverPollinationsKey = trimSafe(serverPollinationsKey);
        this.serverNvidiaKey = trimSafe(serverNvidiaKey);
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    public boolean isAnyProviderConfigured(ImageProviderCredentials requestCreds) {
        ImageProviderCredentials resolved = resolveCredentials(requestCreds);
        return hasGeminiKey(resolved)
            || hasCloudflare(resolved)
            || hasNvidia(resolved)
            || hasHuggingFace(resolved)
            || hasPollinations(resolved);
    }

    public List<ComicPanelDto> generatePanelsArtwork(
        List<ComicPanelDto> panels,
        ImageProviderCredentials requestCreds
    ) {
        if (panels == null || panels.isEmpty()) {
            return panels;
        }
        ImageProviderCredentials creds = resolveCredentials(requestCreds);
        if (!isAnyProviderConfigured(creds)) {
            return panels;
        }

        int sharedSeed = computeSharedComicSeed(panels);
        GeneratedImage anchorReference = null;
        Map<Integer, String> generatedByPanel = new ConcurrentHashMap<>();

        // Generate Panel 1 first so Gemini (when available) locks character face/costume across Panels 2..7
        ComicPanelDto firstPanel = panels.getFirst();
        GeneratedImage firstImage = generateSinglePanelWithTimeout(firstPanel, null, sharedSeed, creds);
        if (firstImage == null) {
            // All configured providers failed or cooled down on Panel 1; fall back cleanly to local SVG
            return panels;
        }
        anchorReference = firstImage;
        generatedByPanel.put(firstPanel.panelNumber(), firstImage.toDataUrl());

        if (panels.size() > 1) {
            Semaphore concurrency = new Semaphore(4);
            final GeneratedImage refForRemaining = anchorReference;
            List<CompletableFuture<Void>> futures = new ArrayList<>();
            for (int i = 1; i < panels.size(); i++) {
                final ComicPanelDto panel = panels.get(i);
                futures.add(CompletableFuture.runAsync(() -> {
                    boolean acquired = false;
                    try {
                        acquired = concurrency.tryAcquire(BATCH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        if (!acquired) return;
                        GeneratedImage img = generateSinglePanel(panel, refForRemaining, sharedSeed, creds);
                        if (img != null) {
                            generatedByPanel.put(panel.panelNumber(), img.toDataUrl());
                        }
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    } finally {
                        if (acquired) {
                            concurrency.release();
                        }
                    }
                }, executor));
            }
            try {
                CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                    .orTimeout(BATCH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .join();
            } catch (Exception ex) {
                log.debug("Parallel panel image batch finished with partial results: {}", ex.getClass().getSimpleName());
            }
        }

        List<ComicPanelDto> updated = new ArrayList<>(panels.size());
        for (ComicPanelDto panel : panels) {
            String dataUrl = generatedByPanel.get(panel.panelNumber());
            if (dataUrl != null && !dataUrl.isBlank()) {
                updated.add(new ComicPanelDto(
                    panel.panelNumber(),
                    panel.shotType(),
                    panel.chapterLabel(),
                    panel.sceneTitle(),
                    panel.characterName(),
                    panel.characterRole(),
                    panel.dialogue(),
                    panel.secondaryCharacterName(),
                    panel.secondaryDialogue(),
                    panel.narratorCaption(),
                    panel.sfxText(),
                    panel.codeOverlay(),
                    panel.visualPrompt(),
                    panel.svgArtwork(),
                    dataUrl
                ));
            } else {
                updated.add(panel);
            }
        }
        return updated;
    }

    private GeneratedImage generateSinglePanelWithTimeout(
        ComicPanelDto panel,
        GeneratedImage reference,
        int sharedSeed,
        ImageProviderCredentials creds
    ) {
        try {
            return CompletableFuture
                .supplyAsync(() -> generateSinglePanel(panel, reference, sharedSeed, creds), executor)
                .orTimeout(PER_PANEL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .join();
        } catch (Exception ex) {
            log.debug("Panel {} image generation timed out/failed: {}", panel.panelNumber(), ex.getClass().getSimpleName());
            return null;
        }
    }

    GeneratedImage generateSinglePanel(
        ComicPanelDto panel,
        GeneratedImage reference,
        int sharedSeed,
        ImageProviderCredentials creds
    ) {
        String prompt = buildCharacterLockedPrompt(panel, reference != null);
        boolean isWide = panel.panelNumber() == 1 || panel.panelNumber() >= 7;
        String aspectRatio = isWide ? "16:9" : "4:3";
        int width = isWide ? 896 : 768;
        int height = isWide ? 512 : 576;

        // 1. Try Gemini Image models first when a Gemini key is present
        if (hasGeminiKey(creds)) {
            GeneratedImage img = tryGeminiImageModels(creds.geminiApiKey(), prompt, aspectRatio, reference);
            if (img != null) {
                return img;
            }
        }

        // 2. Try Cloudflare Workers AI (Free daily Neurons tier — FLUX.1-schnell)
        if (hasCloudflare(creds)) {
            GeneratedImage img = tryCloudflareFlux(creds.cloudflareAccountId(), creds.cloudflareApiToken(), prompt);
            if (img != null) {
                return img;
            }
        }

        // 3. Try NVIDIA NIM (Free developer rate-limited tier — FLUX.1-schnell)
        if (hasNvidia(creds)) {
            GeneratedImage img = tryNvidiaNimFlux(creds.nvidiaApiKey(), prompt, width, height, sharedSeed + panel.panelNumber());
            if (img != null) {
                return img;
            }
        }

        // 4. Try Hugging Face Inference Providers (fal-ai FLUX.1-schnell -> hf-inference)
        if (hasHuggingFace(creds)) {
            GeneratedImage img = tryHuggingFaceFlux(creds.huggingfaceToken(), prompt, width, height);
            if (img != null) {
                return img;
            }
        }

        // 4. Try Pollinations.ai (gen.pollinations.ai FLUX with shared comic seed)
        if (hasPollinations(creds)) {
            int panelSeed = sharedSeed + (panel.panelNumber() * 31);
            return tryPollinationsFlux(creds.pollinationsApiKey(), prompt, width, height, panelSeed);
        }

        return null;
    }

    private GeneratedImage tryGeminiImageModels(
        String apiKey,
        String prompt,
        String aspectRatio,
        GeneratedImage reference
    ) {
        String keyScopeCooldown = "gemini-image-scope::" + fingerprint(apiKey);
        if (isCoolingDown(keyScopeCooldown)) {
            return null;
        }
        Client client = getOrCreateGeminiClient(apiKey);
        Instant now = Instant.now();
        for (String model : candidateGeminiImageModels()) {
            Instant blockedUntil = modelCooldownUntil.get(model);
            if (blockedUntil != null && now.isBefore(blockedUntil)) {
                continue;
            }
            try {
                GenerateContentConfig config = GenerateContentConfig.builder()
                    .responseModalities("IMAGE")
                    .imageConfig(ImageConfig.builder().aspectRatio(aspectRatio).build())
                    .build();

                GenerateContentResponse response;
                if (reference != null) {
                    Content multimodal = Content.fromParts(
                        Part.fromBytes(reference.bytes(), reference.mimeType()),
                        Part.fromText("Preserve the exact character faces, builds, hairstyles, and costumes from the reference image. " + prompt)
                    );
                    response = client.models.generateContent(model, multimodal, config);
                } else {
                    response = client.models.generateContent(model, prompt, config);
                }

                for (Part part : response.parts()) {
                    Optional<Blob> inlineOpt = part.inlineData();
                    if (inlineOpt.isPresent() && inlineOpt.get().data().isPresent()) {
                        byte[] rawBytes = inlineOpt.get().data().get();
                        String mime = detectValidImageMime(rawBytes);
                        if (mime != null) {
                            modelCooldownUntil.remove(model);
                            return new GeneratedImage(rawBytes, mime);
                        }
                    }
                }
            } catch (Exception ex) {
                String errText = fullErrorText(ex);
                log.debug("Gemini image model {} unavailable ({}): putting on cooldown", model, ex.getClass().getSimpleName());
                if (errText.contains("freetier") || errText.contains("limit: 0") || errText.contains("401") || errText.contains("403")) {
                    putCooldown(keyScopeCooldown, MODEL_COOLDOWN_SECONDS);
                    return null;
                }
                putCooldown(model, MODEL_COOLDOWN_SECONDS);
            }
        }
        return null;
    }

    private GeneratedImage tryCloudflareFlux(String accountId, String apiToken, String prompt) {
        if (!isValidCloudflareAccountId(accountId)) {
            return null;
        }
        String key = "cf::@cf/black-forest-labs/flux-1-schnell";
        if (isCoolingDown(key)) {
            return null;
        }
        try {
            URI uri = URI.create(
                "https://api.cloudflare.com/client/v4/accounts/" + accountId + "/ai/run/@cf/black-forest-labs/flux-1-schnell"
            );
            Map<String, Object> body = Map.of(
                "prompt", prompt,
                "steps", 4
            );
            HttpRequest req = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + apiToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();

            HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                log.debug("Cloudflare Workers AI returned HTTP {}", resp.statusCode());
                if (resp.statusCode() == 401 || resp.statusCode() == 403 || resp.statusCode() == 429) {
                    putCooldown(key, 90);
                }
                return null;
            }
            byte[] rawBody = resp.body();
            String directMime = detectValidImageMime(rawBody);
            if (directMime != null) {
                return new GeneratedImage(rawBody, directMime);
            }
            JsonNode root = objectMapper.readTree(rawBody);
            String b64 = root.path("result").path("image").asText("");
            if (!b64.isBlank()) {
                byte[] decoded = Base64.getDecoder().decode(b64.trim());
                String mime = detectValidImageMime(decoded);
                if (mime != null) {
                    return new GeneratedImage(decoded, mime);
                }
            }
        } catch (Exception ex) {
            log.debug("Cloudflare Workers AI image error: {}", ex.getClass().getSimpleName());
        }
        return null;
    }

    private GeneratedImage tryNvidiaNimFlux(String apiKey, String prompt, int width, int height, int seed) {
        String key = "nvidia::flux.1-schnell";
        if (isCoolingDown(key)) {
            return null;
        }
        try {
            URI uri = URI.create("https://ai.api.nvidia.com/v1/genai/black-forest-labs/flux.1-schnell");
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("prompt", prompt);
            body.put("width", width);
            body.put("height", height);
            body.put("steps", 4);
            body.put("seed", seed);

            HttpRequest req = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(22))
                .header("Authorization", "Bearer " + apiKey)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();

            HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(resp.body());
                String b64 = root.path("artifacts").path(0).path("base64").asText("");
                if (!b64.isBlank()) {
                    byte[] decoded = Base64.getDecoder().decode(b64.trim());
                    String mime = detectValidImageMime(decoded);
                    if (mime != null) {
                        modelCooldownUntil.remove(key);
                        return new GeneratedImage(decoded, mime);
                    }
                }
            } else {
                log.debug("NVIDIA NIM flux.1-schnell returned HTTP {}", resp.statusCode());
                putCooldown(key, (resp.statusCode() == 401 || resp.statusCode() == 402 || resp.statusCode() == 403) ? 180 : 45);
            }
        } catch (Exception ex) {
            log.debug("NVIDIA NIM flux.1-schnell error: {}", ex.getClass().getSimpleName());
            putCooldown(key, 45);
        }
        return null;
    }

    private GeneratedImage tryHuggingFaceFlux(String hfToken, String prompt, int width, int height) {
        // 1. Hugging Face router -> fal-ai provider for FLUX.1-schnell (JSON response with base64 data URI)
        String falCooldown = "hf::fal-ai/flux/schnell";
        if (!isCoolingDown(falCooldown)) {
            try {
                URI uri = URI.create("https://router.huggingface.co/fal-ai/fal-ai/flux/schnell");
                Map<String, Object> imageSize = Map.of("width", width, "height", height);
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("prompt", prompt);
                body.put("num_inference_steps", 4);
                body.put("image_size", imageSize);
                body.put("sync_mode", true);

                HttpRequest req = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(22))
                    .header("Authorization", "Bearer " + hfToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();

                HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    GeneratedImage parsed = parseFalImageResponse(resp.body());
                    if (parsed != null) {
                        modelCooldownUntil.remove(falCooldown);
                        return parsed;
                    }
                } else {
                    log.debug("HuggingFace fal-ai returned HTTP {}", resp.statusCode());
                    boolean billingOrAuth = resp.statusCode() == 402 || resp.statusCode() == 401 || resp.statusCode() == 403;
                    putCooldown(falCooldown, billingOrAuth ? 180 : 45);
                    if (billingOrAuth) {
                        return null;
                    }
                }
            } catch (Exception ex) {
                log.debug("HuggingFace fal-ai image error: {}", ex.getClass().getSimpleName());
                putCooldown(falCooldown, 45);
            }
        }

        // 2. Fallback to hf-inference native text-to-image models (raw image bytes)
        String hfModel = "stabilityai/stable-diffusion-3-medium-diffusers";
        String hfCooldown = "hf::" + hfModel;
        if (!isCoolingDown(hfCooldown)) {
            try {
                URI uri = URI.create("https://router.huggingface.co/hf-inference/models/" + hfModel);
                Map<String, Object> body = Map.of("inputs", prompt);
                HttpRequest req = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(22))
                    .header("Authorization", "Bearer " + hfToken)
                    .header("Content-Type", "application/json")
                    .header("Accept", "image/png")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();

                HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    String mime = detectValidImageMime(resp.body());
                    if (mime != null) {
                        modelCooldownUntil.remove(hfCooldown);
                        return new GeneratedImage(resp.body(), mime);
                    }
                } else {
                    log.debug("HuggingFace {} returned HTTP {}", hfModel, resp.statusCode());
                    putCooldown(hfCooldown, (resp.statusCode() == 402 || resp.statusCode() == 401) ? 180 : 45);
                }
            } catch (Exception ex) {
                log.debug("HuggingFace {} image error: {}", hfModel, ex.getClass().getSimpleName());
                putCooldown(hfCooldown, 45);
            }
        }
        return null;
    }

    private GeneratedImage parseFalImageResponse(byte[] rawBody) {
        String directMime = detectValidImageMime(rawBody);
        if (directMime != null) {
            return new GeneratedImage(rawBody, directMime);
        }
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String urlOrData = root.path("images").path(0).path("url").asText("");
            if (urlOrData.startsWith("data:image/")) {
                int commaIdx = urlOrData.indexOf(',');
                if (commaIdx > 0) {
                    byte[] decoded = Base64.getDecoder().decode(urlOrData.substring(commaIdx + 1).trim());
                    String mime = detectValidImageMime(decoded);
                    if (mime != null) {
                        return new GeneratedImage(decoded, mime);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private GeneratedImage tryPollinationsFlux(
        String pollinationsKey,
        String prompt,
        int width,
        int height,
        int seed
    ) {
        String cooldownKey = "pollinations::flux";
        if (isCoolingDown(cooldownKey)) {
            return null;
        }
        try {
            String encodedPrompt = URLEncoder.encode(prompt, StandardCharsets.UTF_8).replace("+", "%20");
            URI uri = URI.create(
                "https://gen.pollinations.ai/image/" + encodedPrompt
                    + "?model=flux&width=" + width
                    + "&height=" + height
                    + "&nologo=true&seed=" + seed
            );
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(22))
                .GET();
            if (!pollinationsKey.isBlank()) {
                reqBuilder.header("Authorization", "Bearer " + pollinationsKey);
            }
            HttpResponse<byte[]> resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                String mime = detectValidImageMime(resp.body());
                if (mime != null) {
                    modelCooldownUntil.remove(cooldownKey);
                    return new GeneratedImage(resp.body(), mime);
                }
            } else {
                log.debug("Pollinations returned HTTP {}", resp.statusCode());
                putCooldown(cooldownKey, resp.statusCode() == 401 || resp.statusCode() == 403 ? 180 : 45);
            }
        } catch (Exception ex) {
            log.debug("Pollinations image error: {}", ex.getClass().getSimpleName());
            putCooldown(cooldownKey, 45);
        }
        return null;
    }

    String buildCharacterLockedPrompt(ComicPanelDto panel, boolean hasReferenceImage) {
        String base = trimSafe(panel.visualPrompt());
        if (base.isEmpty()) {
            base = "Cinematic comic book illustration of " + trimSafe(panel.characterName())
                + " in scene " + trimSafe(panel.sceneTitle());
        }
        // Strip trailing redundant note if present so prompt stays focused and dense
        base = base.replace("NO embedded speech text.", "").trim();
        String refDirective = hasReferenceImage
            ? " Consistent character faces, hair, armor, and color palette across panels."
            : "";
        return base
            + refDirective
            + " Expressive detailed human anatomy, rich lighting, high-craft painted graphic novel panel."
            + " Strictly NO text, NO speech bubbles, NO captions, NO letters, NO watermark.";
    }

    public static String detectValidImageMime(byte[] bytes) {
        if (bytes == null || bytes.length < 16 || bytes.length > MAX_IMAGE_BYTES) {
            return null;
        }
        // PNG magic: 89 50 4E 47 0D 0A 1A 0A
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
            && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return "image/png";
        }
        // JPEG magic: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        // WebP magic: RIFF....WEBP
        if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
            && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    public static boolean isValidCloudflareAccountId(String accountId) {
        return accountId != null && CLOUDFLARE_ACCOUNT_RE.matcher(accountId.trim()).matches();
    }

    private List<String> candidateGeminiImageModels() {
        Set<String> models = new LinkedHashSet<>();
        if (!configuredGeminiImageModel.isBlank() && !"free-svg-engine".equalsIgnoreCase(configuredGeminiImageModel)) {
            models.add(configuredGeminiImageModel);
        }
        models.add("gemini-3.1-flash-lite-image");
        models.add("gemini-nano-banana-2.1");
        models.add("gemini-3.1-flash-image");
        models.add("gemini-2.5-flash-image");
        return List.copyOf(models);
    }

    private ImageProviderCredentials resolveCredentials(ImageProviderCredentials req) {
        String gKey = req != null && !trimSafe(req.geminiApiKey()).isEmpty()
            ? trimSafe(req.geminiApiKey()) : serverGeminiKey;
        String cfAcc = req != null && !trimSafe(req.cloudflareAccountId()).isEmpty()
            ? trimSafe(req.cloudflareAccountId()) : serverCfAccountId;
        String cfTok = req != null && !trimSafe(req.cloudflareApiToken()).isEmpty()
            ? trimSafe(req.cloudflareApiToken()) : serverCfApiToken;
        String hfTok = req != null && !trimSafe(req.huggingfaceToken()).isEmpty()
            ? trimSafe(req.huggingfaceToken()) : serverHfToken;
        String polKey = req != null && !trimSafe(req.pollinationsApiKey()).isEmpty()
            ? trimSafe(req.pollinationsApiKey()) : serverPollinationsKey;
        String nvKey = req != null && !trimSafe(req.nvidiaApiKey()).isEmpty()
            ? trimSafe(req.nvidiaApiKey()) : serverNvidiaKey;
        return new ImageProviderCredentials(gKey, cfAcc, cfTok, hfTok, polKey, nvKey);
    }

    private boolean hasGeminiKey(ImageProviderCredentials c) {
        return !c.geminiApiKey().isEmpty() && c.geminiApiKey().startsWith("AIza");
    }

    private boolean hasCloudflare(ImageProviderCredentials c) {
        return isValidCloudflareAccountId(c.cloudflareAccountId()) && !c.cloudflareApiToken().isEmpty();
    }

    private boolean hasNvidia(ImageProviderCredentials c) {
        return !c.nvidiaApiKey().isEmpty();
    }

    private boolean hasHuggingFace(ImageProviderCredentials c) {
        return !c.huggingfaceToken().isEmpty();
    }

    private boolean hasPollinations(ImageProviderCredentials c) {
        return !c.pollinationsApiKey().isEmpty();
    }

    private int computeSharedComicSeed(List<ComicPanelDto> panels) {
        String anchor = panels.getFirst().visualPrompt() + "::" + panels.getFirst().characterName();
        return Math.abs(anchor.hashCode() % 900_000) + 1000;
    }

    private boolean isCoolingDown(String key) {
        Instant until = modelCooldownUntil.get(key);
        return until != null && Instant.now().isBefore(until);
    }

    private void putCooldown(String key, long seconds) {
        if (modelCooldownUntil.size() > 64) {
            modelCooldownUntil.clear();
        }
        modelCooldownUntil.put(key, Instant.now().plusSeconds(seconds));
    }

    private Client getOrCreateGeminiClient(String apiKey) {
        String fp = fingerprint(apiKey);
        if (geminiClients.size() >= MAX_CLIENT_CACHE && !geminiClients.containsKey(fp)) {
            geminiClients.values().forEach(this::closeQuietly);
            geminiClients.clear();
        }
        return geminiClients.computeIfAbsent(fp, ignored ->
            Client.builder().apiKey(apiKey).httpOptions(IMAGE_HTTP_OPTIONS).build()
        );
    }

    @PreDestroy
    public void shutdown() {
        geminiClients.values().forEach(this::closeQuietly);
        geminiClients.clear();
    }

    private void closeQuietly(Client c) {
        try {
            c.close();
        } catch (Exception ignored) {
        }
    }

    private String fingerprint(String key) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d, 0, 8);
        } catch (Exception ex) {
            return "default";
        }
    }

    private String trimSafe(String s) {
        return s == null ? "" : s.trim();
    }

    private String fullErrorText(Throwable ex) {
        StringBuilder sb = new StringBuilder();
        Throwable cur = ex;
        int depth = 0;
        while (cur != null && depth < 5) {
            if (cur.getMessage() != null) {
                sb.append(cur.getMessage().toLowerCase(Locale.ROOT)).append(' ');
            }
            cur = cur.getCause();
            depth++;
        }
        return sb.toString();
    }
}
