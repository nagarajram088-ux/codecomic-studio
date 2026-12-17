import { createHash } from "node:crypto";
import { getEnv } from "./ai-service.mjs";
import { normalizeLang } from "./localization.mjs";
import { renderPanelSvg } from "./svg-renderer.mjs";
import { visualStyleForUniverse } from "./storyboard.mjs";

const TOKEN_SANITIZE_RE = /[^a-zA-Z0-9_-]/g;
const MAX_CACHE_ENTRIES = 150;
const MAX_MEMORY_HISTORY_PER_SESSION = 20;

const inMemoryPrefs = new Map();
const inMemoryShareCache = new Map();
const inMemoryHistory = new Map();

export function defaultPreferences() {
    return {
        spokenLanguage: "en",
        preferredCodeLanguage: "auto",
        storyFormat: "anime_manga",
        favoriteGenre: "shonen_battle",
        storyUniverse: "auto",
        displayName: "Code Hero",
    };
}

export function normalizePreferences(input = {}) {
    const allowedCode = new Set(["auto", "java", "python", "javascript", "typescript", "cpp", "c", "go", "rust"]);
    const allowedFormat = new Set(["anime_manga", "movie_comic"]);
    const allowedGenre = new Set([
        "shonen_battle", "fantasy_quest", "cyberpunk_scifi",
        "detective_noir", "slice_of_life", "space_opera",
    ]);
    const allowedUniverse = new Set([
        "auto",
        "baahubali", "rrr", "kgf", "kalki", "pushpa_jawan", "three_idiots",
        "spiderman", "avengers", "matrix", "interstellar", "inception",
        "naruto", "onepiece", "sololeveling", "deathnote", "demonslayer", "aot",
    ]);

    const spoken = normalizeLang(input.spokenLanguage);
    const codeLang = String(input.preferredCodeLanguage || "auto").trim().toLowerCase();
    const format = String(input.storyFormat || "anime_manga").trim().toLowerCase();
    const genre = String(input.favoriteGenre || "shonen_battle").trim().toLowerCase();
    const universe = String(input.storyUniverse || "auto").trim().toLowerCase();
    const rawName = String(input.displayName || "Code Hero").trim();

    return {
        spokenLanguage: spoken,
        preferredCodeLanguage: allowedCode.has(codeLang) ? codeLang : "auto",
        storyFormat: allowedFormat.has(format) ? format : "anime_manga",
        favoriteGenre: allowedGenre.has(genre) ? genre : "shonen_battle",
        storyUniverse: allowedUniverse.has(universe) ? universe : "auto",
        displayName: rawName ? rawName.slice(0, 60) : "Code Hero",
    };
}

function hashToken(rawToken) {
    if (!rawToken) return null;
    const cleaned = String(rawToken).trim().replace(TOKEN_SANITIZE_RE, "");
    if (cleaned.length < 16 || cleaned.length > 128) {
        return null;
    }
    return createHash("sha256").update(cleaned).digest("hex");
}

function getSupabaseConfig() {
    const enabled = getEnv("SUPABASE_ENABLED").toLowerCase() !== "false";
    const url = getEnv("SUPABASE_URL").replace(/\/+$/, "");
    const key = getEnv("SUPABASE_KEY");
    const rpcSecret = getEnv("SUPABASE_RPC_SECRET");
    const configured = enabled && Boolean(url) && Boolean(key) && url.startsWith("https://");
    return { configured, url, key, rpcSecret };
}

function rpcHeaders(cfg) {
    const h = {
        "apikey": cfg.key,
        "Authorization": `Bearer ${cfg.key}`,
        "Content-Type": "application/json",
        "Accept": "application/json",
    };
    if (cfg.rpcSecret) {
        h["x-backend-secret"] = cfg.rpcSecret;
    }
    return h;
}

async function callRpc(fnName, body, timeoutMs = 3000) {
    const cfg = getSupabaseConfig();
    if (!cfg.configured) return { ok: false, data: null };
    try {
        const resp = await fetch(`${cfg.url}/rest/v1/rpc/${fnName}`, {
            method: "POST",
            headers: rpcHeaders(cfg),
            body: JSON.stringify(body),
            redirect: "manual",
            signal: AbortSignal.timeout(timeoutMs),
        });
        if (!resp.ok) return { ok: false, data: null };
        const text = await resp.text();
        if (!text) return { ok: true, data: null };
        return { ok: true, data: JSON.parse(text) };
    } catch {
        return { ok: false, data: null };
    }
}

export async function checkSupabaseHealth() {
    const cfg = getSupabaseConfig();
    if (!cfg.configured) return false;
    const res = await callRpc("check_service_health", {}, 2500);
    return res.ok && res.data === true;
}

export async function getPreferences(sessionToken) {
    const tokenHash = hashToken(sessionToken);
    if (!tokenHash) return defaultPreferences();

    const cached = inMemoryPrefs.get(tokenHash);
    const { ok, data } = await callRpc("get_user_preferences_v2", { p_session_token: tokenHash });
    if (ok && Array.isArray(data) && data.length > 0) {
        const row = data[0];
        const normalized = normalizePreferences({
            spokenLanguage: row.spoken_language,
            preferredCodeLanguage: row.preferred_code_language,
            storyFormat: row.story_format,
            favoriteGenre: row.favorite_genre,
            storyUniverse: row.story_universe,
            displayName: row.display_name,
        });
        inMemoryPrefs.set(tokenHash, normalized);
        return normalized;
    }
    return cached || defaultPreferences();
}

export async function upsertPreferences(sessionToken, prefsInput) {
    const normalized = normalizePreferences(prefsInput);
    const tokenHash = hashToken(sessionToken);
    if (!tokenHash) return normalized;

    if (inMemoryPrefs.size > MAX_CACHE_ENTRIES) {
        const firstKey = inMemoryPrefs.keys().next().value;
        inMemoryPrefs.delete(firstKey);
    }
    inMemoryPrefs.set(tokenHash, normalized);

    await callRpc("upsert_user_preferences_v2", {
        p_session_token: tokenHash,
        p_spoken_language: normalized.spokenLanguage,
        p_preferred_code_language: normalized.preferredCodeLanguage,
        p_story_format: normalized.storyFormat,
        p_favorite_genre: normalized.favoriteGenre,
        p_story_universe: normalized.storyUniverse,
        p_display_name: normalized.displayName,
    });
    return normalized;
}

function stripLargeImageBlobsForCache(panels) {
    if (!Array.isArray(panels)) return [];
    return panels.map((p) => {
        if (!p?.aiImageDataUrl) return p;
        // Keep base64 images under 350KB in JSONB/memory cache; strip huge payloads cleanly so SVG always renders
        if (p.aiImageDataUrl.length > 350_000) {
            return { ...p, aiImageDataUrl: null };
        }
        return p;
    });
}

export async function saveComicRun(sessionToken, response, originalCode) {
    const strippedResponse = {
        ...response,
        panels: stripLargeImageBlobsForCache(response.panels),
    };

    if (inMemoryShareCache.size >= MAX_CACHE_ENTRIES) {
        const oldest = inMemoryShareCache.keys().next().value;
        inMemoryShareCache.delete(oldest);
    }
    inMemoryShareCache.set(response.shareSlug, strippedResponse);

    const tokenHash = hashToken(sessionToken);
    if (!tokenHash) return;

    const historyItem = {
        id: response.id,
        shareSlug: response.shareSlug,
        sourceLanguage: response.detectedLanguage,
        spokenLanguage: response.spokenLanguage,
        storyFormat: response.storyFormat,
        favoriteGenre: response.favoriteGenre,
        errorType: response.errorType,
        severity: response.severity,
        comicTitle: response.comicTitle,
        errorSummary: response.errorSummary,
        aiPowered: Boolean(response.aiPowered),
        latencyMs: response.latencyMs,
        createdAt: response.createdAt,
    };
    const existingList = inMemoryHistory.get(tokenHash) || [];
    inMemoryHistory.set(tokenHash, [historyItem, ...existingList].slice(0, MAX_MEMORY_HISTORY_PER_SESSION));

    await callRpc("save_comic_run_v2", {
        p_id: response.id,
        p_share_slug: response.shareSlug,
        p_session_token: tokenHash,
        p_source_language: response.detectedLanguage,
        p_spoken_language: response.spokenLanguage,
        p_story_format: response.storyFormat,
        p_favorite_genre: response.favoriteGenre,
        p_story_universe: response.storyUniverse,
        p_code_snippet: String(originalCode || "").slice(0, 15000),
        p_error_type: response.errorType,
        p_severity: response.severity,
        p_error_summary: response.errorSummary,
        p_fixed_code: String(response.fixedCode || "").slice(0, 15000),
        p_logic_concept: `${response.logicConceptTitle || ""}::${response.logicConceptExplanation || ""}`,
        p_comic_title: response.comicTitle,
        p_panels_json: strippedResponse.panels,
        p_diagnostics_json: response.diagnostics || [],
        p_ai_powered: Boolean(response.aiPowered),
        p_latency_ms: Math.trunc(response.latencyMs || 0),
        p_is_public: true,
    });
}

export async function listHistory(sessionToken, limit = 15) {
    const tokenHash = hashToken(sessionToken);
    if (!tokenHash) return [];
    const safeLimit = Math.max(1, Math.min(30, Number(limit) || 15));

    const { ok, data } = await callRpc("list_comic_history", {
        p_session_token: tokenHash,
        p_limit: safeLimit,
    });
    if (ok && Array.isArray(data)) {
        return data.map((row) => ({
            id: row.id,
            shareSlug: row.share_slug,
            sourceLanguage: row.source_language,
            spokenLanguage: row.spoken_language,
            storyFormat: row.story_format,
            favoriteGenre: row.favorite_genre,
            errorType: row.error_type,
            severity: row.severity,
            comicTitle: row.comic_title,
            errorSummary: row.error_summary,
            aiPowered: Boolean(row.ai_powered),
            latencyMs: row.latency_ms,
            createdAt: row.created_at,
        }));
    }
    return (inMemoryHistory.get(tokenHash) || []).slice(0, safeLimit);
}

function safeParseJsonField(val, fallback = []) {
    if (Array.isArray(val)) return val;
    if (typeof val === "string") {
        try {
            const parsed = JSON.parse(val);
            return Array.isArray(parsed) ? parsed : fallback;
        } catch {
            return fallback;
        }
    }
    return fallback;
}

function sanitizeImageDataUrl(url) {
    if (!url || typeof url !== "string") return null;
    if (url.startsWith("data:image/png;base64,") ||
        url.startsWith("data:image/jpeg;base64,") ||
        url.startsWith("data:image/webp;base64,")) {
        return url;
    }
    return null;
}

export async function getPublicComicBySlug(slug) {
    const cleanSlug = String(slug || "").trim().replace(/[^a-zA-Z0-9_-]/g, "");
    if (!cleanSlug) return null;

    if (inMemoryShareCache.has(cleanSlug)) {
        return inMemoryShareCache.get(cleanSlug);
    }

    const { ok, data } = await callRpc("get_public_comic_by_slug_v2", { p_slug: cleanSlug });
    if (!ok || !Array.isArray(data) || data.length === 0) return null;

    const row = data[0];
    const conceptRaw = String(row.logic_concept || "");
    const sepIdx = conceptRaw.indexOf("::");
    const conceptTitle = sepIdx >= 0 ? conceptRaw.slice(0, sepIdx) : conceptRaw;
    const conceptExplanation = sepIdx >= 0 ? conceptRaw.slice(sepIdx + 2) : conceptRaw;

    const rawPanels = safeParseJsonField(row.panels_json, []);
    const panels = rawPanels.map((p, idx) => {
        const num = Number(p.panelNumber) || idx + 1;
        return {
            panelNumber: num,
            shotType: p.shotType || "",
            chapterLabel: p.chapterLabel || "",
            sceneTitle: p.sceneTitle || "",
            characterName: p.characterName || "",
            characterRole: p.characterRole || "",
            dialogue: p.dialogue || "",
            secondaryCharacterName: p.secondaryCharacterName || null,
            secondaryDialogue: p.secondaryDialogue || null,
            narratorCaption: p.narratorCaption || "",
            sfxText: p.sfxText || "",
            codeOverlay: p.codeOverlay || "",
            visualPrompt: p.visualPrompt || "",
            svgArtwork: renderPanelSvg(
                num,
                row.story_format || "anime_manga",
                row.favorite_genre || "shonen_battle",
                row.story_universe || "auto",
                row.error_type || "",
                p.sfxText || "",
                p.characterName || "",
                p.codeOverlay || "",
                row.severity || "CLEAN"
            ),
            aiImageDataUrl: sanitizeImageDataUrl(p.aiImageDataUrl),
        };
    });

    const universe = row.story_universe || "auto";
    const visualStyle = visualStyleForUniverse(universe);
    const subtitle = visualStyle === "indian_graphic_novel"
        ? "7-Panel Indian Graphic Novel"
        : (visualStyle === "western_comic" ? "7-Panel Superhero Comic Spread" : "7-Panel Anime & Manga Spread");
    return {
        id: row.id,
        shareSlug: row.share_slug,
        detectedLanguage: row.source_language,
        spokenLanguage: row.spoken_language,
        storyFormat: row.story_format,
        favoriteGenre: row.favorite_genre,
        storyUniverse: universe,
        errorType: row.error_type,
        severity: row.severity,
        errorSummary: row.error_summary,
        diagnostics: safeParseJsonField(row.diagnostics_json, []),
        originalCode: row.code_snippet,
        fixedCode: row.fixed_code,
        logicConceptKey: "persisted",
        logicConceptTitle: conceptTitle,
        logicConceptExplanation: conceptExplanation,
        comicTitle: row.comic_title,
        comicSubtitle: subtitle,
        visualStyle,
        panels,
        aiPowered: Boolean(row.ai_powered),
        aiArtworkGenerated: panels.some((p) => Boolean(p.aiImageDataUrl)),
        latencyMs: row.latency_ms,
        createdAt: row.created_at,
    };
}

export async function softDeleteRun(runId, sessionToken) {
    const tokenHash = hashToken(sessionToken);
    if (!tokenHash) return false;

    const existing = inMemoryHistory.get(tokenHash);
    let removedLocally = false;
    if (existing) {
        const next = existing.filter((item) => item.id !== runId);
        removedLocally = next.length < existing.length;
        inMemoryHistory.set(tokenHash, next);
    }

    const { ok, data } = await callRpc("soft_delete_comic_run", {
        p_id: runId,
        p_session_token: tokenHash,
    });
    if (ok && typeof data === "boolean") {
        return data;
    }
    return removedLocally;
}
