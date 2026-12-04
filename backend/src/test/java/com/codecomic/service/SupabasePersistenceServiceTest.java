package com.codecomic.service;

import com.codecomic.dto.AnalyzeCodeResponse;
import com.codecomic.dto.CodeDiagnostic;
import com.codecomic.dto.ComicPanelDto;
import com.codecomic.dto.PreferenceDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SupabasePersistenceServiceTest {

    private final SupabasePersistenceService service =
        new SupabasePersistenceService("", "", false, new ObjectMapper());

    @Test
    void rejectsMalformedOrShortTokensAfterSanitizationAndHashesValidTokens() {
        assertThat(service.normalizeToken(null)).isNull();
        assertThat(service.normalizeToken("short")).isNull();
        assertThat(service.normalizeToken("!@#$%^&*()!@#$%^&*()")).isNull();

        String valid = "cc-user-token-1234567890";
        assertThat(service.normalizeToken(valid)).isEqualTo(valid);
        String digest = service.tokenDigest(valid);
        assertThat(digest).hasSize(64).doesNotContain(valid);
    }

    @Test
    void enforcesStrictSessionIsolationAndPreventsNullTokenLeakage() {
        UUID idA = UUID.randomUUID();
        AnalyzeCodeResponse runA = new AnalyzeCodeResponse(
            idA, "slug-alpha-1", "java", "en", "anime_manga", "shonen_battle",
            "NullPointerRisk", "RUNTIME_RISK", "Summary", List.<CodeDiagnostic>of(),
            "String s = null;", "String s = \"\";", "null_safety", "Null Safety",
            "Guard null", "Comic A", "4-Koma Manga Edition",
            List.of(new ComicPanelDto(1, "ACT I", "P1", "S1", "Hero", "Lead", "Hi", "Cap", "BAM", "s", "prompt", "<svg/>", null)),
            false, false, 12L, Instant.now().toString()
        );

        service.saveRun("session-alpha-valid-token-01", runA);

        assertThat(service.listHistory(null, 10)).isEmpty();
        assertThat(service.listHistory("invalid", 10)).isEmpty();
        assertThat(service.listHistory("session-bravo-valid-token-02", 10)).isEmpty();
        assertThat(service.listHistory("session-alpha-valid-token-01", 10)).hasSize(1);

        assertThat(service.softDeleteRun(idA, "session-bravo-valid-token-02")).isFalse();
        assertThat(service.softDeleteRun(idA, "session-alpha-valid-token-01")).isTrue();
        assertThat(service.listHistory("session-alpha-valid-token-01", 10)).isEmpty();
    }

    @Test
    void defaultsPreferencesWhenSessionMissing() {
        PreferenceDto prefs = service.getPreferences("too-short");
        assertThat(prefs).isEqualTo(PreferenceDto.defaults());
    }
}
