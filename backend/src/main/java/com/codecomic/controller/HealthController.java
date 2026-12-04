package com.codecomic.controller;

import com.codecomic.service.GeminiAiService;
import com.codecomic.service.SupabasePersistenceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.tools.ToolProvider;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final SupabasePersistenceService persistenceService;
    private final GeminiAiService geminiAiService;

    public HealthController(SupabasePersistenceService persistenceService, GeminiAiService geminiAiService) {
        this.persistenceService = persistenceService;
        this.geminiAiService = geminiAiService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health(
        @RequestHeader(value = "X-Gemini-Api-Key", required = false) String requestKey
    ) {
        boolean compilerReady = ToolProvider.getSystemJavaCompiler() != null;
        boolean supabaseReady = persistenceService.isRemoteReady();
        boolean geminiConfigured = geminiAiService.isConfigured(requestKey);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("javaVersion", System.getProperty("java.version"));
        body.put("javacAvailable", compilerReady);
        body.put("supabaseConnected", supabaseReady);
        body.put("geminiConfigured", geminiConfigured);
        body.put("engineMode", geminiConfigured ? "HYBRID_GEMINI_AND_JAVA" : "DETERMINISTIC_JAVA_ENGINE");
        body.put("timestamp", Instant.now().toString());
        return ResponseEntity.ok(body);
    }
}
