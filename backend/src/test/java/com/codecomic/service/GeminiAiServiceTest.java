package com.codecomic.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiAiServiceTest {

    private final GeminiAiService service = new GeminiAiService(
        "",
        "gemini-4-hydrogen",
        "gemini-nano-banana-2.1",
        new ObjectMapper()
    );

    @Test
    void sanitizesValidAnimatedSvgWhileStrippingDangerousElementsAndHandlers() {
        String raw = """
            <svg viewBox="0 0 540 340" onload="alert(1)">
              <defs>
                <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#0f172a"/>
                  <stop offset="100%" stop-color="#ea580c"/>
                </linearGradient>
              </defs>
              <script>alert('xss')</script>
              <foreignObject width="100" height="100"/>
              <rect width="540" height="340" fill="url(#sky)" onclick="steal()"/>
              <circle cx="270" cy="140" r="36" fill="#facc15">
                <animate attributeName="opacity" values="0.5;1;0.5" dur="2s" repeatCount="indefinite"/>
              </circle>
              <rect x="10" y="10" width="20" height="20">
                <animate attributeName="href" values="javascript:alert(2)" dur="1s"/>
              </rect>
            </svg>
            """;

        String cleaned = service.sanitizeCustomSvg(raw);
        assertThat(cleaned)
            .isNotNull()
            .contains("preserveAspectRatio=\"xMidYMid slice\"")
            .contains("<linearGradient")
            .contains("<animate attributeName=\"opacity\"")
            .doesNotContain("<script")
            .doesNotContain("<foreignObject")
            .doesNotContain("onload")
            .doesNotContain("onclick")
            .doesNotContain("javascript:")
            .doesNotContain("attributeName=\"href\"");
    }

    @Test
    void rejectsDtdXxeAndNonSvgInputs() {
        String xxe = """
            <!DOCTYPE svg [<!ENTITY xxe SYSTEM "file:///etc/passwd">]>
            <svg><rect width="10" height="10"/><circle cx="5" cy="5" r="2"/></svg>
            """;
        assertThat(service.sanitizeCustomSvg(xxe)).isNull();
        assertThat(service.sanitizeCustomSvg("not svg at all")).isNull();
        assertThat(service.sanitizeCustomSvg("<svg><rect/></svg>")).isNull();
    }

    @Test
    void resolvesConfigurationFromRequestHeaderOrServerKey() {
        assertThat(service.isConfigured(null)).isFalse();
        assertThat(service.isConfigured("   ")).isFalse();
        assertThat(service.isConfigured("AIza-test-session-key")).isTrue();
        assertThat(service.isConfigured(null, "gsk_free_key_test")).isTrue();
    }

    @Test
    void enforcesHttpsAllowlistForCustomFreeLlmUrlsToPreventSsrf() {
        assertThat(service.validateCustomLlmUrl("http://127.0.0.1:8080/v1/chat", "key")).isNull();
        assertThat(service.validateCustomLlmUrl("http://169.254.169.254/latest/meta-data", "key")).isNull();
        assertThat(service.validateCustomLlmUrl("https://evil.attacker.com/v1", "key")).isNull();
        assertThat(service.validateCustomLlmUrl("https://api.groq.com/openai/v1/chat/completions", "gsk_test"))
            .isNotNull();
        assertThat(service.validateCustomLlmUrl("", "gsk_auto_detect_prefix"))
            .isNotNull();
    }
}
