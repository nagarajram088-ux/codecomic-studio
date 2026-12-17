import { randomUUID } from "node:crypto";
import { analyzeCode } from "../lib/debugger.mjs";
import { renderPanelSvg, visualStyleForUniverse } from "../lib/svg-renderer.mjs";
import {
    analyzeStoryTopic,
    buildComicTitle,
    buildPanels,
    isCinemaUniverse,
    profileForUniverse,
    resolveUniverse,
} from "../lib/storyboard.mjs";
import {
    enhanceDebuggingAndStory,
    generatePanelArtworkInParallel,
    getEnv,
    isAiConfigured,
    isAnyImageProviderConfigured,
} from "../lib/ai-service.mjs";
import {
    checkSupabaseHealth,
    getPreferences,
    getPublicComicBySlug,
    listHistory,
    saveComicRun,
    softDeleteRun,
    upsertPreferences,
} from "../lib/supabase.mjs";

export const config = {
    path: [
        "/api/health",
        "/api/v1/catalog",
        "/api/v1/preferences",
        "/api/v1/analyze",
        "/api/v1/history",
        "/api/v1/history/:id",
        "/api/v1/share/:slug",
    ],
};

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const VALIDATION_PATTERNS = {
    codeLanguage: /^([a-z0-9+#._-]{1,24})?$/i,
    spokenLanguage: /^(en|hi|kn|ja|ta|te|es|fr|de)?$/i,
    storyFormat: /^(anime_manga|movie_comic)?$/i,
    favoriteGenre: /^(shonen_battle|cyberpunk_scifi|detective_noir|fantasy_quest|space_opera|slice_of_life)?$/i,
    storyUniverse: /^(auto|baahubali|rrr|kgf|kalki|pushpa_jawan|three_idiots|avengers|spiderman|matrix|interstellar|inception|naruto|onepiece|sololeveling|deathnote|demonslayer|aot)?$/i,
    inputMode: /^(auto|code|story|topic)?$/i,
};

const CATALOG = Object.freeze({
    codeLanguages: [
        { id: "auto", label: "Auto-Detect Any Language" },
        { id: "java", label: "Java (Real JDK javac + Semantic)" },
        { id: "python", label: "Python" },
        { id: "javascript", label: "JavaScript" },
        { id: "typescript", label: "TypeScript" },
        { id: "cpp", label: "C++" },
        { id: "c", label: "C" },
        { id: "go", label: "Go" },
        { id: "rust", label: "Rust" },
        { id: "sql", label: "SQL" },
    ],
    spokenLanguages: [
        { id: "en", label: "English" },
        { id: "kn", label: "Kannada (ಕನ್ನಡ)" },
        { id: "hi", label: "Hindi (हिन्दी)" },
        { id: "ja", label: "Japanese (日本語)" },
        { id: "ta", label: "Tamil (தமிழ்)" },
        { id: "te", label: "Telugu (తెలుగు)" },
        { id: "es", label: "Spanish (Español)" },
        { id: "fr", label: "French (Français)" },
        { id: "de", label: "German (Deutsch)" },
    ],
    storyFormats: [
        { id: "anime_manga", label: "Anime / Manga" },
        { id: "movie_comic", label: "Movie Comic" },
    ],
    genres: [
        { id: "shonen_battle", label: "Action / Battle" },
        { id: "slice_of_life", label: "Comedy / Campus" },
        { id: "detective_noir", label: "Mystery / Thriller" },
        { id: "cyberpunk_scifi", label: "Cyberpunk / Sci-Fi" },
        { id: "fantasy_quest", label: "Royal Epic / Fantasy" },
        { id: "space_opera", label: "Space / Cosmic" },
    ],
    universes: [
        { id: "auto", category: "auto", label: "Auto-Match Across All Movies & Anime" },
        { id: "baahubali", category: "indian_cinema", label: "Baahubali" },
        { id: "rrr", category: "indian_cinema", label: "RRR" },
        { id: "kgf", category: "indian_cinema", label: "KGF" },
        { id: "kalki", category: "indian_cinema", label: "Kalki 2898 AD" },
        { id: "pushpa_jawan", category: "indian_cinema", label: "Pushpa" },
        { id: "three_idiots", category: "indian_cinema", label: "3 Idiots" },
        { id: "spiderman", category: "hollywood", label: "Spider-Man" },
        { id: "avengers", category: "hollywood", label: "Avengers / Iron Man" },
        { id: "matrix", category: "hollywood", label: "The Matrix" },
        { id: "interstellar", category: "hollywood", label: "Interstellar" },
        { id: "inception", category: "hollywood", label: "Inception" },
        { id: "naruto", category: "anime", label: "Naruto Shippuden" },
        { id: "onepiece", category: "anime", label: "One Piece" },
        { id: "sololeveling", category: "anime", label: "Solo Leveling" },
        { id: "deathnote", category: "anime", label: "Death Note" },
        { id: "demonslayer", category: "anime", label: "Demon Slayer" },
        { id: "aot", category: "anime", label: "Attack on Titan" },
    ],
});

const ipRateBuckets = new Map();

function securityHeaders(extra = {}) {
    return {
        "Content-Type": "application/json; charset=utf-8",
        "Cache-Control": "no-store",
        "X-Content-Type-Options": "nosniff",
        "Referrer-Policy": "strict-origin-when-cross-origin",
        ...extra,
    };
}

function jsonResponse(body, status = 200) {
    return new Response(JSON.stringify(body), {
        status,
        headers: securityHeaders(),
    });
}

function apiError(status, code, message, details = null) {
    return jsonResponse(
        {
            error: {
                code,
                message,
                details,
                timestamp: new Date().toISOString(),
            },
        },
        status
    );
}

function checkRateLimit(req, context, isAnalyze) {
    const baseRpm = Math.max(10, Number(getEnv("RATE_LIMIT_RPM")) || 60);
    const limit = isAnalyze ? baseRpm : baseRpm * 3;
    const bucket = isAnalyze ? "analyze" : "api";
    const clientIp =
        context?.ip ||
        req.headers.get("x-nf-client-connection-ip") ||
        req.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ||
        "local";

    const key = `${bucket}:${clientIp}`;
    const now = Date.now();
    const windowStart = now - 60_000;
    let timestamps = ipRateBuckets.get(key);
    if (!timestamps) {
        if (ipRateBuckets.size > 2000) ipRateBuckets.clear();
        timestamps = [];
        ipRateBuckets.set(key, timestamps);
    }
    const fresh = timestamps.filter((t) => t > windowStart);
    if (fresh.length >= limit) {
        ipRateBuckets.set(key, fresh);
        return false;
    }
    fresh.push(now);
    ipRateBuckets.set(key, fresh);
    return true;
}

function readHeaders(req) {
    const customLlmKey = req.headers.get("X-Custom-Llm-Key") || "";
    const nvidiaKey = customLlmKey.trim().startsWith("nvapi-") ? customLlmKey.trim() : "";
    return {
        sessionToken: req.headers.get("X-Session-Token") || "",
        geminiApiKey: req.headers.get("X-Gemini-Api-Key") || "",
        customLlmKey,
        customLlmUrl: req.headers.get("X-Custom-Llm-Url") || "",
        customLlmModel: req.headers.get("X-Custom-Llm-Model") || "",
        imageCreds: {
            geminiApiKey: req.headers.get("X-Gemini-Api-Key") || "",
            cloudflareAccountId: req.headers.get("X-Cloudflare-Account-Id") || "",
            cloudflareApiToken: req.headers.get("X-Cloudflare-Api-Token") || "",
            huggingfaceToken: req.headers.get("X-Hf-Api-Key") || "",
            pollinationsApiKey: req.headers.get("X-Pollinations-Api-Key") || "",
            nvidiaApiKey: nvidiaKey,
        },
    };
}

function validateAnalyzeRequest(body) {
    if (!body || typeof body !== "object" || Array.isArray(body)) {
        return "Request body must be a JSON object.";
    }
    if (body.code !== undefined && body.code !== null && typeof body.code !== "string") {
        return "code must be a string.";
    }
    if ((body.code || "").length > 25000) {
        return "Code snippet cannot exceed 25,000 characters.";
    }
    if (body.storyTopic !== undefined && body.storyTopic !== null && typeof body.storyTopic !== "string") {
        return "storyTopic must be a string.";
    }
    if ((body.storyTopic || "").length > 2000) {
        return "Story topic cannot exceed 2,000 characters.";
    }

    for (const [field, re] of Object.entries(VALIDATION_PATTERNS)) {
        const val = body[field];
        if (val !== undefined && val !== null) {
            if (typeof val !== "string" || !re.test(val.trim())) {
                return `Unsupported ${field} value.`;
            }
        }
    }

    const topic = (body.storyTopic || "").trim();
    const mode = (body.inputMode || "").trim().toLowerCase();
    const isStory = Boolean(topic) || mode === "story" || mode === "topic";
    if (!isStory && !(body.code || "").trim()) {
        return "Code snippet cannot be empty.";
    }
    return null;
}

function subtitleForVisualStyle(visualStyle) {
    if (visualStyle === "indian_graphic_novel") return "7-Panel Indian Graphic Novel";
    if (visualStyle === "western_comic") return "7-Panel Superhero Comic Spread";
    return "7-Panel Anime & Manga Spread";
}

function blankFallback(candidate, fallback) {
    return candidate && candidate.trim() ? candidate : fallback;
}

function mergeAiPanels(basePanels, aiPanels, storyFormat, genre, universe, analysis) {
    return basePanels.map((base, i) => {
        const ai = i < aiPanels.length ? aiPanels[i] : null;
        if (!ai) return base;
        const sfx = blankFallback(ai.sfxText, base.sfxText);
        const charName = base.characterName;
        const secondaryChar = base.secondaryCharacterName;
        const secondaryLine = secondaryChar && secondaryChar.trim()
            ? blankFallback(ai.secondaryDialogue, base.secondaryDialogue)
            : null;
        const updatedSvg = ai.customSvg && ai.customSvg.trim()
            ? ai.customSvg
            : renderPanelSvg(
                base.panelNumber, storyFormat, genre, universe, analysis.primaryErrorType,
                sfx, charName, base.codeOverlay, analysis.severity
            );
        return {
            panelNumber: base.panelNumber,
            shotType: base.shotType,
            chapterLabel: base.chapterLabel,
            sceneTitle: blankFallback(ai.sceneTitle, base.sceneTitle),
            characterName: charName,
            characterRole: base.characterRole,
            dialogue: blankFallback(ai.dialogue, base.dialogue),
            secondaryCharacterName: secondaryChar,
            secondaryDialogue: secondaryLine,
            narratorCaption: blankFallback(ai.narratorCaption, base.narratorCaption),
            sfxText: sfx,
            codeOverlay: base.codeOverlay,
            visualPrompt: blankFallback(ai.visualPrompt, base.visualPrompt),
            svgArtwork: updatedSvg,
            aiImageDataUrl: base.aiImageDataUrl,
        };
    });
}

function enforceResponsePayloadBudget(response) {
    // Netlify synchronous functions cap buffered JSON responses at 6 MB; stay cleanly under 4.5 MB
    const serialized = JSON.stringify(response);
    if (serialized.length <= 4_500_000) return response;

    const trimmedPanels = response.panels.map((p, idx) =>
        idx === 0 ? p : { ...p, aiImageDataUrl: null }
    );
    const secondPass = { ...response, panels: trimmedPanels };
    if (JSON.stringify(secondPass).length <= 4_500_000) return secondPass;

    return {
        ...response,
        aiArtworkGenerated: false,
        panels: response.panels.map((p) => ({ ...p, aiImageDataUrl: null })),
    };
}

async function handleHealth(req) {
    if (req.method !== "GET") {
        return apiError(405, "METHOD_NOT_ALLOWED", `Method ${req.method} not supported on /api/health.`);
    }
    const hdrs = readHeaders(req);
    const supabaseConnected = await checkSupabaseHealth();
    const geminiConfigured = isAiConfigured(hdrs.geminiApiKey, hdrs.customLlmKey);
    const imageAiConfigured = isAnyImageProviderConfigured(hdrs.imageCreds);

    return jsonResponse({
        status: "UP",
        javaVersion: `Netlify Serverless (${process.version})`,
        javacAvailable: false,
        supabaseConnected,
        geminiConfigured,
        imageAiConfigured,
        engineMode: geminiConfigured ? "HYBRID_GEMINI_AND_SERVERLESS" : "DETERMINISTIC_SERVERLESS_ENGINE",
        timestamp: new Date().toISOString(),
    });
}

async function handleAnalyze(req) {
    if (req.method !== "POST") {
        return apiError(405, "METHOD_NOT_ALLOWED", `Method ${req.method} not supported on /api/v1/analyze.`);
    }
    let body;
    try {
        body = await req.json();
    } catch {
        return apiError(400, "INVALID_REQUEST", "Malformed JSON request body.");
    }

    const validationErr = validateAnalyzeRequest(body);
    if (validationErr) {
        return apiError(422, "VALIDATION_ERROR", "Input validation failed.", [validationErr]);
    }

    const startNs = process.hrtime.bigint();
    const hdrs = readHeaders(req);
    const spokenLang = (body.spokenLanguage || "en").trim().toLowerCase() || "en";
    const genre = (body.favoriteGenre || "shonen_battle").trim().toLowerCase() || "shonen_battle";
    const requestedUniverse = (body.storyUniverse || "auto").trim().toLowerCase() || "auto";
    const rawCodeLanguage = (body.codeLanguage || "auto").trim().toLowerCase() || "auto";
    const normalizedCodeLanguage = rawCodeLanguage === "c++" ? "cpp" : rawCodeLanguage;
    const topicTrimmed = (body.storyTopic || "").trim();
    const inputModeLower = (body.inputMode || "").trim().toLowerCase();
    const isStory = Boolean(topicTrimmed) || inputModeLower === "story" || inputModeLower === "topic";
    const effectiveInput = body.code || "";
    const effectiveTopic = topicTrimmed || (isStory ? effectiveInput.trim() : "");

    const base = isStory
        ? analyzeStoryTopic(effectiveTopic, spokenLang, requestedUniverse, genre)
        : analyzeCode(effectiveInput, normalizedCodeLanguage, spokenLang);

    const reqFormat = (body.storyFormat || "anime_manga").trim().toLowerCase() || "anime_manga";
    const isMovie = reqFormat === "movie_comic" || isCinemaUniverse(requestedUniverse);
    const resolvedUniverse = resolveUniverse(base, isMovie, genre, requestedUniverse);
    const visualStyle = visualStyleForUniverse(resolvedUniverse);
    const effectiveFormat = visualStyle === "anime_manga" ? "anime_manga" : "movie_comic";

    let panels = buildPanels(base, spokenLang, effectiveFormat, genre, resolvedUniverse);
    let comicTitle = buildComicTitle(base, effectiveFormat, genre, resolvedUniverse);
    let errorSummary = base.errorSummary;
    let fixedCode = base.fixedCode;
    let conceptTitle = base.logicConceptTitle;
    let conceptExplanation = base.logicConceptExplanation;

    let aiPowered = false;
    let aiArtworkGenerated = false;

    if (isAiConfigured(hdrs.geminiApiKey, hdrs.customLlmKey)) {
        const universeProfile = profileForUniverse(resolvedUniverse);
        const ai = await enhanceDebuggingAndStory(
            isStory ? effectiveTopic : effectiveInput,
            base,
            spokenLang,
            effectiveFormat,
            `${genre} / ${resolvedUniverse}`,
            universeProfile,
            hdrs.geminiApiKey,
            false,
            hdrs.customLlmKey,
            hdrs.customLlmUrl,
            hdrs.customLlmModel
        );
        if (ai) {
            aiPowered = true;
            errorSummary = blankFallback(ai.errorSummary, errorSummary);
            fixedCode = blankFallback(ai.fixedCode, fixedCode);
            conceptTitle = blankFallback(ai.logicConceptTitle, conceptTitle);
            conceptExplanation = blankFallback(ai.logicConceptExplanation, conceptExplanation);
            comicTitle = blankFallback(ai.comicTitle, comicTitle);
            panels = mergeAiPanels(panels, ai.panels, effectiveFormat, genre, resolvedUniverse, base);
        }
    }

    if (body.generateAiArt === true && isAnyImageProviderConfigured(hdrs.imageCreds)) {
        const elapsedMs = Number(process.hrtime.bigint() - startNs) / 1_000_000;
        const remainingForImages = Math.max(4500, 18000 - Math.trunc(elapsedMs));
        panels = await generatePanelArtworkInParallel(panels, hdrs.imageCreds, remainingForImages);
        aiArtworkGenerated = panels.some((p) => Boolean(p.aiImageDataUrl));
        if (aiArtworkGenerated) {
            aiPowered = true;
        }
    }

    const latencyMs = Math.max(1, Math.trunc(Number(process.hrtime.bigint() - startNs) / 1_000_000));
    const id = randomUUID();
    const shareSlug = id.replace(/-/g, "").slice(0, 10);

    const response = enforceResponsePayloadBudget({
        id,
        shareSlug,
        detectedLanguage: base.detectedLanguage,
        spokenLanguage: spokenLang,
        storyFormat: effectiveFormat,
        favoriteGenre: genre,
        storyUniverse: resolvedUniverse,
        errorType: base.primaryErrorType,
        severity: base.severity,
        errorSummary,
        diagnostics: base.diagnostics || [],
        originalCode: effectiveInput,
        fixedCode,
        logicConceptKey: base.logicConceptKey,
        logicConceptTitle: conceptTitle,
        logicConceptExplanation: conceptExplanation,
        comicTitle,
        comicSubtitle: subtitleForVisualStyle(visualStyle),
        visualStyle,
        panels,
        aiPowered,
        aiArtworkGenerated,
        latencyMs,
        createdAt: new Date().toISOString(),
    });

    if (body.saveToHistory !== false) {
        await saveComicRun(hdrs.sessionToken, response, effectiveInput);
    }
    return jsonResponse(response, 200);
}

export default async (req, context) => {
    const url = new URL(req.url);
    const path = url.pathname;

    if (path !== "/api/health" && !checkRateLimit(req, context, path.startsWith("/api/v1/analyze"))) {
        return apiError(429, "RATE_LIMIT_EXCEEDED", "Too many requests. Please wait a moment and try again.", { retryAfterSeconds: 60 });
    }

    if (path === "/api/health") {
        return handleHealth(req);
    }

    if (path === "/api/v1/catalog") {
        if (req.method !== "GET") {
            return apiError(405, "METHOD_NOT_ALLOWED", `Method ${req.method} not supported on /api/v1/catalog.`);
        }
        return jsonResponse(CATALOG);
    }

    if (path === "/api/v1/preferences") {
        const sessionToken = req.headers.get("X-Session-Token") || "";
        if (req.method === "GET") {
            return jsonResponse(await getPreferences(sessionToken));
        }
        if (req.method === "PUT") {
            let body;
            try {
                body = await req.json();
            } catch {
                return apiError(400, "INVALID_REQUEST", "Malformed JSON request body.");
            }
            return jsonResponse(await upsertPreferences(sessionToken, body));
        }
        return apiError(405, "METHOD_NOT_ALLOWED", `Method ${req.method} not supported on /api/v1/preferences.`);
    }

    if (path === "/api/v1/analyze") {
        return handleAnalyze(req);
    }

    if (path === "/api/v1/history") {
        if (req.method !== "GET") {
            return apiError(405, "METHOD_NOT_ALLOWED", `Method ${req.method} not supported on /api/v1/history.`);
        }
        const sessionToken = req.headers.get("X-Session-Token") || "";
        const limit = url.searchParams.get("limit") || "12";
        return jsonResponse(await listHistory(sessionToken, limit));
    }

    if (path.startsWith("/api/v1/history/")) {
        if (req.method !== "DELETE") {
            return apiError(405, "METHOD_NOT_ALLOWED", `Method ${req.method} not supported.`);
        }
        const rawId = decodeURIComponent(path.slice("/api/v1/history/".length));
        if (!UUID_RE.test(rawId)) {
            return apiError(400, "INVALID_REQUEST", `Invalid UUID format: ${rawId}`);
        }
        const sessionToken = req.headers.get("X-Session-Token") || "";
        const deleted = await softDeleteRun(rawId, sessionToken);
        if (!deleted) {
            return apiError(404, "NOT_FOUND", "Comic storyboard not found.");
        }
        return new Response(null, { status: 204, headers: securityHeaders() });
    }

    if (path.startsWith("/api/v1/share/")) {
        if (req.method !== "GET") {
            return apiError(405, "METHOD_NOT_ALLOWED", `Method ${req.method} not supported.`);
        }
        const slug = decodeURIComponent(path.slice("/api/v1/share/".length));
        const shared = await getPublicComicBySlug(slug);
        if (!shared) {
            return apiError(404, "NOT_FOUND", "Comic storyboard not found.");
        }
        return jsonResponse(shared);
    }

    return apiError(404, "NOT_FOUND", "Endpoint not found.");
};
