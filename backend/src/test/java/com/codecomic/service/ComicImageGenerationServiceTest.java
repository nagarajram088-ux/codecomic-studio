package com.codecomic.service;

import com.codecomic.dto.ComicPanelDto;
import com.codecomic.service.ComicImageGenerationService.ImageProviderCredentials;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ComicImageGenerationServiceTest {

    private static final byte[] VALID_PNG = new byte[] {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };
    private static final byte[] VALID_JPEG = new byte[] {
        (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
        0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
        0x01, 0x01, 0x00, 0x48
    };
    private static final byte[] VALID_WEBP = new byte[] {
        'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00,
        'W', 'E', 'B', 'P', 'V', 'P', '8', ' '
    };

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void validatesImageMagicBytesAndRejectsNonImages() {
        assertThat(ComicImageGenerationService.detectValidImageMime(VALID_PNG)).isEqualTo("image/png");
        assertThat(ComicImageGenerationService.detectValidImageMime(VALID_JPEG)).isEqualTo("image/jpeg");
        assertThat(ComicImageGenerationService.detectValidImageMime(VALID_WEBP)).isEqualTo("image/webp");

        assertThat(ComicImageGenerationService.detectValidImageMime("<html>503</html>".getBytes(StandardCharsets.UTF_8))).isNull();
        assertThat(ComicImageGenerationService.detectValidImageMime("<svg></svg>".getBytes(StandardCharsets.UTF_8))).isNull();
        assertThat(ComicImageGenerationService.detectValidImageMime(new byte[4])).isNull();
        assertThat(ComicImageGenerationService.detectValidImageMime(null)).isNull();
    }

    @Test
    void validatesCloudflareAccountIdAgainstPathTraversalOrSsrf() {
        assertThat(ComicImageGenerationService.isValidCloudflareAccountId("0123456789abcdef0123456789abcdef")).isTrue();
        assertThat(ComicImageGenerationService.isValidCloudflareAccountId("../../evil")).isFalse();
        assertThat(ComicImageGenerationService.isValidCloudflareAccountId("https://evil.com")).isFalse();
        assertThat(ComicImageGenerationService.isValidCloudflareAccountId("short")).isFalse();
        assertThat(ComicImageGenerationService.isValidCloudflareAccountId(null)).isFalse();
    }

    @Test
    @SuppressWarnings("unchecked")
    void cascadesCloudflareToHuggingFaceToPollinationsAcrossAllSevenPanels() throws Exception {
        HttpClient mockHttp = mock(HttpClient.class);
        List<String> calledHosts = new CopyOnWriteArrayList<>();

        when(mockHttp.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenAnswer(inv -> {
            HttpRequest req = inv.getArgument(0);
            String url = req.uri().toString();
            calledHosts.add(req.uri().getHost());

            // Simulate Cloudflare returning 429 rate limit, HuggingFace returning 503 loading,
            // and Pollinations returning valid JPEG image bytes so the cascade succeeds end-to-end.
            if (url.contains("api.cloudflare.com")) {
                return byteResponse(req, 429, "{\"success\":false}".getBytes(StandardCharsets.UTF_8));
            }
            if (url.contains("router.huggingface.co")) {
                return byteResponse(req, 503, "{\"error\":\"loading\"}".getBytes(StandardCharsets.UTF_8));
            }
            if (url.contains("gen.pollinations.ai")) {
                assertThat(req.headers().firstValue("Authorization")).contains("Bearer plln_test_key");
                return byteResponse(req, 200, VALID_JPEG);
            }
            return byteResponse(req, 404, new byte[0]);
        });

        ComicImageGenerationService service = new ComicImageGenerationService(
            "", "gemini-3.1-flash-lite-image",
            "0123456789abcdef0123456789abcdef", "cf-token",
            "hf_test_token", "plln_test_key",
            objectMapper, mockHttp
        );

        List<ComicPanelDto> panels = sampleSevenPanels();
        List<ComicPanelDto> result = service.generatePanelsArtwork(panels, ImageProviderCredentials.empty());

        assertThat(result).hasSize(7);
        for (ComicPanelDto panel : result) {
            assertThat(panel.aiImageDataUrl()).isEqualTo("data:image/jpeg;base64," + Base64.getEncoder().encodeToString(VALID_JPEG));
            assertThat(panel.svgArtwork()).startsWith("<svg");
        }
        assertThat(calledHosts).contains("api.cloudflare.com", "router.huggingface.co", "gen.pollinations.ai");
    }

    @Test
    @SuppressWarnings("unchecked")
    void parsesCloudflareJsonBase64ImageAndHuggingFaceRawPng() throws Exception {
        HttpClient cfHttp = mock(HttpClient.class);
        String cfJson = "{\"result\":{\"image\":\"" + Base64.getEncoder().encodeToString(VALID_PNG) + "\"},\"success\":true}";
        when(cfHttp.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenAnswer(inv -> {
            HttpRequest req = inv.getArgument(0);
            return byteResponse(req, 200, cfJson.getBytes(StandardCharsets.UTF_8));
        });

        ComicImageGenerationService cfService = new ComicImageGenerationService(
            "", "gemini-3.1-flash-lite-image", "", "", "", "", objectMapper, cfHttp
        );
        List<ComicPanelDto> cfResult = cfService.generatePanelsArtwork(
            sampleSevenPanels(),
            new ImageProviderCredentials("", "0123456789abcdef0123456789abcdef", "cf-secret", "", "")
        );
        assertThat(cfResult.get(0).aiImageDataUrl()).startsWith("data:image/png;base64,");
        assertThat(cfResult.get(6).aiImageDataUrl()).startsWith("data:image/png;base64,");

        HttpClient hfHttp = mock(HttpClient.class);
        String falJson = "{\"images\":[{\"url\":\"data:image/png;base64," + Base64.getEncoder().encodeToString(VALID_PNG) + "\"}]}";
        when(hfHttp.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenAnswer(inv -> {
            HttpRequest req = inv.getArgument(0);
            assertThat(req.uri().toString()).contains("router.huggingface.co/fal-ai/fal-ai/flux/schnell");
            return byteResponse(req, 200, falJson.getBytes(StandardCharsets.UTF_8));
        });

        ComicImageGenerationService hfService = new ComicImageGenerationService(
            "", "gemini-3.1-flash-lite-image", "", "", "", "", objectMapper, hfHttp
        );
        List<ComicPanelDto> hfResult = hfService.generatePanelsArtwork(
            sampleSevenPanels(),
            new ImageProviderCredentials("", "", "", "hf_token_123", "")
        );
        assertThat(hfResult.get(0).aiImageDataUrl()).startsWith("data:image/png;base64,");

        HttpClient nvHttp = mock(HttpClient.class);
        String nvJson = "{\"artifacts\":[{\"base64\":\"" + Base64.getEncoder().encodeToString(VALID_JPEG) + "\",\"finishReason\":\"SUCCESS\"}]}";
        when(nvHttp.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenAnswer(inv -> {
            HttpRequest req = inv.getArgument(0);
            assertThat(req.uri().toString()).isEqualTo("https://ai.api.nvidia.com/v1/genai/black-forest-labs/flux.1-schnell");
            return byteResponse(req, 200, nvJson.getBytes(StandardCharsets.UTF_8));
        });

        ComicImageGenerationService nvService = new ComicImageGenerationService(
            "", "gemini-3.1-flash-lite-image", "", "", "", "", "", objectMapper, nvHttp
        );
        List<ComicPanelDto> nvResult = nvService.generatePanelsArtwork(
            sampleSevenPanels(),
            new ImageProviderCredentials("", "", "", "", "", "nvapi-test-key")
        );
        assertThat(nvResult.get(0).aiImageDataUrl()).startsWith("data:image/jpeg;base64,");
    }

    private List<ComicPanelDto> sampleSevenPanels() {
        List<ComicPanelDto> list = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            list.add(new ComicPanelDto(
                i,
                i == 1 ? "WIDE OPENING BANNER" : "ACTION",
                "STEP " + i,
                "Scene " + i,
                "Amarendra Baahubali",
                "Hero",
                "Hold the ramparts!",
                "Kattappa",
                "As you command!",
                "Hero steps forward.",
                "THUD!",
                "push()",
                "Cinematic photorealistic Baahubali epic warrior holding golden lion shield",
                "<svg><rect width='10' height='10'/></svg>",
                null
            ));
        }
        return list;
    }

    private HttpResponse<byte[]> byteResponse(HttpRequest req, int status, byte[] body) {
        return new HttpResponse<>() {
            @Override public int statusCode() { return status; }
            @Override public HttpRequest request() { return req; }
            @Override public Optional<HttpResponse<byte[]>> previousResponse() { return Optional.empty(); }
            @Override public HttpHeaders headers() { return HttpHeaders.of(Map.of(), (a, b) -> true); }
            @Override public byte[] body() { return body; }
            @Override public Optional<javax.net.ssl.SSLSession> sslSession() { return Optional.empty(); }
            @Override public java.net.URI uri() { return req.uri(); }
            @Override public HttpClient.Version version() { return HttpClient.Version.HTTP_1_1; }
        };
    }
}
