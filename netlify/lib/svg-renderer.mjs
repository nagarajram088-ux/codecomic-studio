/**
 * Generates XSS-safe, multi-layered & SMIL-animated vector manga/comic artwork
 * purely in JS across 17 Indian Cinema, Hollywood, and Anime & Manga franchises.
 */

export const CharacterRole = Object.freeze({
    HERO: "HERO",
    VILLAIN: "VILLAIN",
    MENTOR: "MENTOR",
});

let svgSeq = 0;

export function escapeXml(input) {
    if (input == null) return "";
    return String(input)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

export function normalizeUniverse(storyUniverse, genre, isMovie) {
    if (storyUniverse && storyUniverse.trim() && storyUniverse.trim().toLowerCase() !== "auto") {
        return storyUniverse.trim().toLowerCase();
    }
    switch ((genre || "").toLowerCase()) {
        case "fantasy_quest": return isMovie ? "baahubali" : "aot";
        case "cyberpunk_scifi": return isMovie ? "matrix" : "sololeveling";
        case "detective_noir": return isMovie ? "inception" : "deathnote";
        case "space_opera": return isMovie ? "interstellar" : "sololeveling";
        case "slice_of_life": return isMovie ? "three_idiots" : "onepiece";
        default: return isMovie ? "baahubali" : "naruto";
    }
}

export function visualStyleForUniverse(universe) {
    if (!universe) return "indian_graphic_novel";
    switch (universe.trim().toLowerCase()) {
        case "baahubali":
        case "rrr":
        case "kgf":
        case "kalki":
        case "pushpa_jawan":
        case "three_idiots":
            return "indian_graphic_novel";
        case "spiderman":
        case "avengers":
        case "matrix":
        case "interstellar":
        case "inception":
            return "western_comic";
        default:
            return "anime_manga";
    }
}

export function resolveRole(characterName) {
    if (!characterName || !characterName.trim()) {
        return CharacterRole.HERO;
    }
    const lower = characterName.toLowerCase();
    if (
        lower.includes("bhallaladeva") || lower.includes("sasuke") || lower.includes("light") ||
        lower.includes("kira") || lower.includes("goblin") || lower.includes("ultron") ||
        lower.includes("blackbeard") || lower.includes("garuda") || lower.includes("scott") ||
        lower.includes("manas") || lower.includes("bhanwar") || lower.includes("chatur") ||
        lower.includes("smith") || lower.includes("mann") || lower.includes("mal") ||
        lower.includes("statue") || lower.includes("muzan") || lower.includes("colossal") ||
        lower.includes("bug") || lower.includes("glitch") || lower.includes("anomaly") ||
        lower.includes("threat") || lower.includes("rival")
    ) {
        return CharacterRole.VILLAIN;
    }
    if (
        lower.includes("kattappa") || lower.includes("sivagami") || lower.includes("kakashi") ||
        lower.includes("ryuk") || lower.includes("near") || lower.includes("mj") ||
        lower.includes("ned") || lower.includes("strange") || lower.includes("zoro") ||
        lower.includes("nami") || lower.includes("steve") || lower.includes("bheem") ||
        lower.includes("inayat") || lower.includes("ashwatthama") || lower.includes("keshava") ||
        lower.includes("farhan") || lower.includes("raju") || lower.includes("morpheus") ||
        lower.includes("trinity") || lower.includes("tars") || lower.includes("murph") ||
        lower.includes("arthur") || lower.includes("ariadne") || lower.includes("igris") ||
        lower.includes("rengoku") || lower.includes("nezuko") || lower.includes("erwin")
    ) {
        return CharacterRole.MENTOR;
    }
    return CharacterRole.HERO;
}

function paletteForUniverse(universe, isMovie) {
    switch (universe) {
        case "naruto":
            return { bgTop: "#7c2d12", bgMid: "#ea580c", bgBottom: "#1c1917", accent: "#38bdf8", secondary: "#f97316", ink: "#f8fafc", stone: "#431407" };
        case "onepiece":
            return { bgTop: "#0369a1", bgMid: "#f59e0b", bgBottom: "#0c4a6e", accent: "#facc15", secondary: "#dc2626", ink: "#f8fafc", stone: "#1e293b" };
        case "sololeveling":
            return { bgTop: "#090d16", bgMid: "#311042", bgBottom: "#020617", accent: "#22d3ee", secondary: "#a855f7", ink: "#e2e8f0", stone: "#1e1b4b" };
        case "deathnote":
            return { bgTop: "#09090b", bgMid: "#27272a", bgBottom: "#000000", accent: "#ef4444", secondary: "#b91c1c", ink: "#fafafa", stone: "#18181b" };
        case "demonslayer":
            return { bgTop: "#064e3b", bgMid: "#047857", bgBottom: "#0f172a", accent: "#38bdf8", secondary: "#e11d48", ink: "#f8fafc", stone: "#022c22" };
        case "aot":
            return { bgTop: "#3f2e21", bgMid: "#78350f", bgBottom: "#1c1917", accent: "#fbbf24", secondary: "#15803d", ink: "#fef3c7", stone: "#292524" };
        case "rrr":
            return { bgTop: "#0c4a6e", bgMid: "#c2410c", bgBottom: "#1c1917", accent: "#fb923c", secondary: "#38bdf8", ink: "#f8fafc", stone: "#1e293b" };
        case "kgf":
            return { bgTop: "#1c1917", bgMid: "#78350f", bgBottom: "#090706", accent: "#facc15", secondary: "#d97706", ink: "#fef08a", stone: "#292524" };
        case "kalki":
        case "matrix":
            return { bgTop: "#022c22", bgMid: "#064e3b", bgBottom: "#020617", accent: "#34d399", secondary: "#06b6d4", ink: "#d1fae5", stone: "#0f172a" };
        case "spiderman":
            return { bgTop: "#1e3a8a", bgMid: "#991b1b", bgBottom: "#090d16", accent: "#f8fafc", secondary: "#2563eb", ink: "#f8fafc", stone: "#172554" };
        case "avengers":
            return { bgTop: "#0f172a", bgMid: "#450a0a", bgBottom: "#090d16", accent: "#38bdf8", secondary: "#dc2626", ink: "#f8fafc", stone: "#1e293b" };
        case "interstellar":
            return { bgTop: "#020617", bgMid: "#0f172a", bgBottom: "#000000", accent: "#fbbf24", secondary: "#38bdf8", ink: "#f8fafc", stone: "#1e293b" };
        case "three_idiots":
            return { bgTop: "#1e3a8a", bgMid: "#0284c7", bgBottom: "#0f172a", accent: "#facc15", secondary: "#e11d48", ink: "#f8fafc", stone: "#1e293b" };
        default:
            return isMovie
                ? { bgTop: "#1e3a5f", bgMid: "#b45309", bgBottom: "#2b180b", accent: "#fbbf24", secondary: "#b91c1c", ink: "#fef3c7", stone: "#452712" }
                : { bgTop: "#ffedd5", bgMid: "#fed7aa", bgBottom: "#431407", accent: "#e11d48", secondary: "#2563eb", ink: "#111827", stone: "#3f1d28" };
    }
}

export function renderPanelSvg(
    panelNumber,
    storyFormat,
    favoriteGenre,
    storyUniverse,
    errorType,
    sfxText,
    characterName,
    codeOverlay,
    severity
) {
    const isMovieFormat = String(storyFormat || "").toLowerCase() === "movie_comic";
    const universe = normalizeUniverse(storyUniverse, favoriteGenre, isMovieFormat);
    const visualStyle = visualStyleForUniverse(universe);
    const isMovie = visualStyle !== "anime_manga";
    const isWideBanner = panelNumber === 1 || panelNumber >= 7;

    const palette = paletteForUniverse(universe, isMovie);
    const focusRole = resolveRole(characterName);

    const width = isWideBanner ? 640 : 540;
    const height = isWideBanner ? 360 : 340;
    svgSeq += 1;
    const uid = `p${panelNumber}_${svgSeq}`;

    const parts = [];
    parts.push(
        `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} ${height}" preserveAspectRatio="xMidYMid slice" role="img" aria-label="Panel ${panelNumber} ${escapeXml(universe)} comic artwork">`
    );

    appendDefs(parts, palette, uid);

    parts.push(`<rect width="${width}" height="${height}" fill="url(#sky_${uid})"/>`);
    parts.push(`<rect width="${width}" height="${height}" fill="url(#glow_${uid})"/>`);

    if (visualStyle === "anime_manga") {
        parts.push(`<rect width="${width}" height="${height}" fill="url(#dots_${uid})"/>`);
        parts.push(`<rect width="${width}" height="${height}" fill="url(#hatch_${uid})"/>`);
        drawSpeedLines(parts, width, height, palette.ink, isWideBanner || panelNumber === 4 || panelNumber === 5);
    } else if (visualStyle === "western_comic") {
        parts.push(`<rect width="${width}" height="${height}" fill="url(#dots_${uid})"/>`);
        drawKineticStreaks(parts, width, height, palette.accent);
    } else {
        parts.push(`<rect width="${width}" height="${height}" fill="url(#dots_${uid})" opacity="0.42"/>`);
        drawRoyalSunbeams(parts, width, height, palette.accent);
    }

    if (panelNumber !== 4) {
        drawWorldBackdrop(parts, width, height, palette, universe, isMovie, uid);
    }

    drawAnimatedUniverseEffects(parts, width, height, palette, universe, uid);
    drawBeatScene(parts, panelNumber, width, height, palette, severity, universe, visualStyle, focusRole, uid);
    drawPanelFrame(parts, width, height, visualStyle, palette);

    parts.push("</svg>");
    return parts.join("");
}

function appendDefs(svg, palette, uid) {
    svg.push(
        `<defs>`,
        `<linearGradient id="sky_${uid}" x1="0" y1="0" x2="0" y2="1">`,
        `<stop offset="0%" stop-color="${palette.bgTop}"/>`,
        `<stop offset="55%" stop-color="${palette.bgMid}"/>`,
        `<stop offset="100%" stop-color="${palette.bgBottom}"/>`,
        `</linearGradient>`,
        `<radialGradient id="glow_${uid}" cx="50%" cy="42%" r="62%">`,
        `<stop offset="0%" stop-color="${palette.accent}" stop-opacity="0.48"/>`,
        `<stop offset="100%" stop-color="${palette.bgBottom}" stop-opacity="0"/>`,
        `</radialGradient>`,
        `<linearGradient id="gold_${uid}" x1="0" y1="0" x2="1" y2="1">`,
        `<stop offset="0%" stop-color="#fef08a"/>`,
        `<stop offset="50%" stop-color="#eab308"/>`,
        `<stop offset="100%" stop-color="#78350f"/>`,
        `</linearGradient>`,
        `<pattern id="dots_${uid}" width="9" height="9" patternUnits="userSpaceOnUse">`,
        `<circle cx="2" cy="2" r="1.1" fill="${palette.ink}" opacity="0.14"/>`,
        `</pattern>`,
        `<pattern id="hatch_${uid}" width="12" height="12" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">`,
        `<line x1="0" y1="0" x2="0" y2="12" stroke="${palette.ink}" stroke-opacity="0.08" stroke-width="1.4"/>`,
        `</pattern>`,
        `</defs>`
    );
}

function drawRoyalSunbeams(svg, w, h, accent) {
    svg.push(
        `<polygon points="${Math.trunc(w / 2)},0 ${Math.trunc(w * 0.16)},${h} ${Math.trunc(w * 0.42)},${h}" fill="${accent}" opacity="0.09"/>`,
        `<polygon points="${Math.trunc(w / 2)},0 ${Math.trunc(w * 0.62)},${h} ${Math.trunc(w * 0.88)},${h}" fill="${accent}" opacity="0.09"/>`
    );
}

function drawKineticStreaks(svg, w, h, accent) {
    for (let i = 0; i < 6; i++) {
        const y = 30 + i * 52;
        svg.push(`<line x1="-20" y1="${y}" x2="${w + 20}" y2="${y - 24}" stroke="${accent}" stroke-opacity="0.15" stroke-width="2"/>`);
    }
}

function drawSpeedLines(svg, width, height, ink, dense) {
    const cx = Math.trunc(width / 2);
    const cy = Math.trunc(height / 2);
    const innerR = dense ? 95 : 135;
    const step = dense ? 10 : 14;
    for (let deg = 0; deg < 360; deg += step) {
        const rad = (deg * Math.PI) / 180;
        const x1 = Math.trunc(cx + Math.cos(rad) * innerR);
        const y1 = Math.trunc(cy + Math.sin(rad) * (innerR * 0.68));
        const x2 = Math.trunc(cx + Math.cos(rad) * 440);
        const y2 = Math.trunc(cy + Math.sin(rad) * 440);
        svg.push(`<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${ink}" stroke-opacity="0.18" stroke-width="1.7"/>`);
    }
}

function drawPanelFrame(svg, w, h, visualStyle, palette) {
    if (visualStyle === "indian_graphic_novel") {
        svg.push(
            `<rect x="2" y="2" width="${w - 4}" height="${h - 4}" fill="none" stroke="#110c08" stroke-width="4.5"/>`,
            `<rect x="7" y="7" width="${w - 14}" height="${h - 14}" fill="none" stroke="${palette.accent}" stroke-opacity="0.62" stroke-width="1.5"/>`
        );
    } else {
        svg.push(`<rect x="2" y="2" width="${w - 4}" height="${h - 4}" fill="none" stroke="#090706" stroke-width="4.5"/>`);
    }
}

function drawBeatScene(svg, panel, w, h, p, severity, universe, visualStyle, focusRole, uid) {
    switch (panel) {
        case 1:
            drawCharacter(svg, Math.trunc(w * 0.56), Math.trunc(h * 0.62), 0.78, CharacterRole.VILLAIN, universe, p, uid);
            drawCharacter(svg, Math.trunc(w * 0.25), Math.trunc(h * 0.66), 1.10, CharacterRole.HERO, universe, p, uid);
            drawCharacter(svg, Math.trunc(w * 0.80), Math.trunc(h * 0.68), 0.98, CharacterRole.MENTOR, universe, p, uid);
            break;
        case 2:
            drawPowerArtifactStack(svg, Math.trunc(w * 0.72), Math.trunc(h * 0.86), 5, universe, p, uid);
            drawCharacter(svg, Math.trunc(w * 0.30), Math.trunc(h * 0.68), 1.08, focusRole, universe, p, uid);
            drawPowerArtifact(svg, Math.trunc(w * 0.64), Math.trunc(h * 0.44), 34, universe, p, uid);
            break;
        case 3:
            svg.push(
                `<path d="M${Math.trunc(w * 0.36)},${Math.trunc(h * 0.55)} Q${Math.trunc(w / 2)},${Math.trunc(h * 0.24)} ${Math.trunc(w * 0.85)},${Math.trunc(h * 0.48)}" fill="none" stroke="${p.accent}" stroke-width="6" stroke-linecap="round" opacity="0.85"/>`
            );
            drawCharacter(svg, Math.trunc(w * 0.28), Math.trunc(h * 0.66), 1.06, focusRole, universe, p, uid);
            drawPowerArtifact(svg, Math.trunc(w * 0.74), Math.trunc(h * 0.46), 44, universe, p, uid);
            break;
        case 4:
            drawDramaticCloseUp(svg, w, h, universe, focusRole, p, uid);
            break;
        case 5: {
            const hasBug = String(severity || "").toUpperCase() !== "CLEAN";
            if (hasBug) {
                const mw = Math.trunc(w / 2);
                svg.push(
                    `<polygon points="${mw - 18},22 ${mw + 26},112 ${mw - 4},122 ${mw + 34},208 ${mw - 26},134 ${mw + 6},128" fill="#ef4444" stroke="#fef08a" stroke-width="2.4"/>`
                );
            }
            drawCharacter(svg, Math.trunc(w * 0.28), Math.trunc(h * 0.68), 0.96, CharacterRole.HERO, universe, p, uid);
            drawCharacter(svg, Math.trunc(w * 0.72), Math.trunc(h * 0.64), 1.12, CharacterRole.VILLAIN, universe, p, uid);
            break;
        }
        case 6: {
            const mid = Math.trunc(w / 2);
            drawCharacter(svg, Math.trunc(mid / 2), Math.trunc(h * 0.68), 0.94, CharacterRole.HERO, universe, p, uid);
            svg.push(
                `<polygon points="${mid - 4},0 ${mid + 6},0 ${mid - 6},${h} ${mid - 14},${h}" fill="#090706" stroke="${p.accent}" stroke-width="2"/>`
            );
            drawPowerArtifactStack(svg, mid + Math.trunc(mid / 2) + 26, Math.trunc(h * 0.86), 5, universe, p, uid);
            drawCharacter(svg, mid + Math.trunc(mid / 2) - 24, Math.trunc(h * 0.68), 0.96, CharacterRole.MENTOR, universe, p, uid);
            break;
        }
        default:
            drawPowerArtifact(svg, Math.trunc(w / 2), Math.trunc(h * 0.44), 48, universe, p, uid);
            drawCharacter(svg, Math.trunc(w * 0.24), Math.trunc(h * 0.65), 1.08, CharacterRole.HERO, universe, p, uid);
            drawCharacter(svg, Math.trunc(w * 0.76), Math.trunc(h * 0.67), 1.02, CharacterRole.MENTOR, universe, p, uid);
            break;
    }
}

function drawDramaticCloseUp(svg, w, h, universe, role, p, uid) {
    const cx = Math.trunc(w / 2);
    const cy = Math.trunc(h * 0.54);
    const skin = skinTone(universe, role);

    svg.push(`<ellipse cx="${cx}" cy="${cy}" rx="185" ry="155" fill="${p.accent}" opacity="0.22"/>`);

    const torso = costumeColor(universe, role);
    svg.push(
        `<path d="M${cx - 210},${h} L${cx - 145},${cy + 75} L${cx + 145},${cy + 75} L${cx + 210},${h} Z" fill="${torso}" stroke="#090706" stroke-width="3"/>`
    );

    svg.push(
        `<path d="M${cx - 98},${cy - 65} L${cx + 98},${cy - 65} L${cx + 88},${cy + 42} L${cx},${cy + 104} L${cx - 88},${cy + 42} Z" fill="${skin}" stroke="#090706" stroke-width="3.5"/>`
    );

    if (universe === "spiderman") {
        if (role === CharacterRole.VILLAIN) {
            svg.push(
                `<polygon points="${cx - 102},${cy - 55} ${cx - 75},${cy - 142} ${cx + 75},${cy - 142} ${cx + 102},${cy - 55}" fill="#15803d" stroke="#090706" stroke-width="3"/>`
            );
            drawEyePair(svg, cx, cy - 12, 34, "#facc15", "#ef4444", true);
        } else {
            svg.push(
                `<path d="M${cx - 98},${cy - 20} L${cx + 98},${cy - 20} M${cx},${cy - 65} L${cx},${cy + 102} M${cx - 78},${cy - 65} L${cx + 78},${cy + 58} M${cx + 78},${cy - 65} L${cx - 78},${cy + 58}" stroke="#110c08" stroke-width="2" opacity="0.58"/>`,
                `<polygon points="${cx - 72},${cy - 34} ${cx - 16},${cy - 12} ${cx - 28},${cy + 20} ${cx - 70},${cy + 6}" fill="#ffffff" stroke="#09090b" stroke-width="4"/>`,
                `<polygon points="${cx + 72},${cy - 34} ${cx + 16},${cy - 12} ${cx + 28},${cy + 20} ${cx + 70},${cy + 6}" fill="#ffffff" stroke="#09090b" stroke-width="4"/>`,
                `<polyline points="${cx - 135},${cy - 75} ${cx - 115},${cy - 55} ${cx - 138},${cy - 38} ${cx - 112},${cy - 22}" fill="none" stroke="#facc15" stroke-width="3.5"/>`,
                `<polyline points="${cx + 135},${cy - 75} ${cx + 115},${cy - 55} ${cx + 138},${cy - 38} ${cx + 112},${cy - 22}" fill="none" stroke="#facc15" stroke-width="3.5"/>`
            );
        }
        return;
    }

    if (universe === "naruto") {
        if (role === CharacterRole.MENTOR) {
            svg.push(
                `<polygon points="${cx - 115},${cy - 45} ${cx - 88},${cy - 140} ${cx - 25},${cy - 102} ${cx + 12},${cy - 152} ${cx + 55},${cy - 106} ${cx + 108},${cy - 138} ${cx + 115},${cy - 45}" fill="#cbd5e1" stroke="#0f172a" stroke-width="3"/>`,
                `<polygon points="${cx - 102},${cy - 68} ${cx + 102},${cy - 32} ${cx + 98},${cy + 4} ${cx - 100},${cy - 36}" fill="#1e293b" stroke="#94a3b8" stroke-width="2.5"/>`,
                `<ellipse cx="${cx + 42}" cy="${cy - 6}" rx="24" ry="12" fill="#ffffff" stroke="#090706" stroke-width="3"/>`,
                `<circle cx="${cx + 42}" cy="${cy - 6}" r="10" fill="#dc2626" stroke="#090706" stroke-width="2"/>`,
                `<circle cx="${cx + 42}" cy="${cy - 6}" r="3.5" fill="#090706"/>`,
                `<path d="M${cx - 90},${cy + 16} L${cx + 90},${cy + 16} L${cx + 80},${cy + 56} L${cx},${cy + 104} L${cx - 80},${cy + 56} Z" fill="#1e293b" stroke="#090706" stroke-width="2.5"/>`
            );
        } else {
            const sasuke = role === CharacterRole.VILLAIN;
            const hairFill = sasuke ? "#090d16" : "#facc15";
            svg.push(
                `<polygon points="${cx - 118},${cy - 40} ${cx - 95},${cy - 135} ${cx - 30},${cy - 98} ${cx},${cy - 148} ${cx + 35},${cy - 98} ${cx + 95},${cy - 135} ${cx + 118},${cy - 40}" fill="${hairFill}" stroke="#090706" stroke-width="3"/>`
            );
            if (!sasuke) {
                svg.push(`<rect x="${cx - 98}" y="${cy - 70}" width="196" height="26" fill="#334155" stroke="#cbd5e1" stroke-width="2"/>`);
                for (const wy of [cy + 24, cy + 36, cy + 48]) {
                    svg.push(
                        `<line x1="${cx - 66}" y1="${wy}" x2="${cx - 34}" y2="${wy + 3}" stroke="#090706" stroke-width="2.4"/>`,
                        `<line x1="${cx + 34}" y1="${wy + 3}" x2="${cx + 66}" y2="${wy}" stroke="#090706" stroke-width="2.4"/>`
                    );
                }
                drawEyePair(svg, cx, cy - 8, 32, "#38bdf8", "#0284c7", true);
            } else {
                drawEyePair(svg, cx, cy - 8, 32, "#dc2626", "#090706", true);
            }
        }
        return;
    }

    if (universe === "deathnote") {
        if (role === CharacterRole.MENTOR) {
            svg.push(
                `<rect x="${cx - 98}" y="${cy - 65}" width="196" height="140" rx="28" fill="#18181b"/>`,
                `<circle cx="${cx - 36}" cy="${cy - 12}" r="22" fill="#fef08a" stroke="#ef4444" stroke-width="3"/>`,
                `<circle cx="${cx - 36}" cy="${cy - 12}" r="8" fill="#dc2626"/>`,
                `<circle cx="${cx + 36}" cy="${cy - 12}" r="22" fill="#fef08a" stroke="#ef4444" stroke-width="3"/>`,
                `<circle cx="${cx + 36}" cy="${cy - 12}" r="8" fill="#dc2626"/>`,
                `<path d="M${cx - 62},${cy + 36} Q${cx},${cy + 62} ${cx + 62},${cy + 36}" fill="none" stroke="#f8fafc" stroke-width="4" stroke-dasharray="8 5"/>`
            );
        } else {
            const isLight = role === CharacterRole.VILLAIN;
            const hair = isLight ? "#78350f" : "#09090b";
            svg.push(
                `<polygon points="${cx - 108},${cy - 12} ${cx - 92},${cy - 130} ${cx},${cy - 112} ${cx + 95},${cy - 130} ${cx + 108},${cy - 12} ${cx + 40},${cy - 34} ${cx},${cy + 8} ${cx - 42},${cy - 34}" fill="${hair}" stroke="#090706" stroke-width="2.8"/>`
            );
            if (!isLight) {
                svg.push(
                    `<ellipse cx="${cx - 36}" cy="${cy - 2}" rx="26" ry="15" fill="#3f3f46" opacity="0.55"/>`,
                    `<ellipse cx="${cx + 36}" cy="${cy - 2}" rx="26" ry="15" fill="#3f3f46" opacity="0.55"/>`
                );
            }
            drawEyePair(svg, cx, cy - 8, 30, isLight ? "#ef4444" : "#f8fafc", "#09090b", true);
        }
        return;
    }

    const baldKattappa = universe === "baahubali" && role === CharacterRole.MENTOR;
    if (!baldKattappa) {
        const hair = universe === "onepiece" && role === CharacterRole.MENTOR
            ? "#15803d"
            : (universe === "demonslayer" ? "#7f1d1d" : "#1c1917");
        svg.push(
            `<path d="M${cx - 112},${cy - 18} Q${cx},${cy - 148} ${cx + 112},${cy - 18} L${cx + 98},${cy - 62} L${cx - 98},${cy - 62} Z" fill="${hair}"/>`
        );
    }
    if (universe === "baahubali") {
        if (role === CharacterRole.HERO) {
            svg.push(
                `<polygon points="${cx - 96},${cy - 56} ${cx},${cy - 114} ${cx + 96},${cy - 56}" fill="url(#gold_${uid})" stroke="#451a03" stroke-width="3"/>`
            );
        }
        svg.push(
            `<rect x="${cx - 5}" y="${cy - 50}" width="10" height="24" rx="2" fill="#dc2626"/>`,
            `<path d="M${cx - 72},${cy + 34} L${cx + 72},${cy + 34} L${cx},${cy + 104} Z" fill="${baldKattappa ? "#cbd5e1" : "#1c1917"}"/>`
        );
    } else if (universe === "pushpa_jawan" || universe === "kgf" || universe === "rrr") {
        svg.push(`<path d="M${cx - 72},${cy + 34} L${cx + 72},${cy + 34} L${cx},${cy + 104} Z" fill="#1c1917"/>`);
    } else if (universe === "onepiece" && role !== CharacterRole.VILLAIN) {
        if (role === CharacterRole.HERO) {
            svg.push(
                `<ellipse cx="${cx}" cy="${cy - 68}" rx="148" ry="24" fill="#facc15" stroke="#713f12" stroke-width="3"/>`,
                `<rect x="${cx - 96}" y="${cy - 86}" width="192" height="16" fill="#dc2626"/>`,
                `<line x1="${cx - 56}" y1="${cy + 16}" x2="${cx - 32}" y2="${cy + 30}" stroke="#110c08" stroke-width="3"/>`
            );
        }
    }

    const iris = universe === "sololeveling" ? "#22d3ee" : (universe === "avengers" ? "#38bdf8" : "#78350f");
    drawEyePair(svg, cx, cy - 10, 32, iris, "#090706", true);
    svg.push(
        `<path d="M${cx - 66},${cy - 34} L${cx - 14},${cy - 20} M${cx + 66},${cy - 34} L${cx + 14},${cy - 20}" stroke="#090706" stroke-width="6" stroke-linecap="round"/>`,
        `<path d="M${cx - 26},${cy + 58} Q${cx},${cy + 50} ${cx + 26},${cy + 58}" fill="none" stroke="#090706" stroke-width="3.5"/>`
    );
}

function drawEyePair(svg, cx, y, offset, irisColor, pupilColor, sharp) {
    for (const dir of [-1, 1]) {
        const ex = cx + dir * offset;
        svg.push(
            `<ellipse cx="${ex}" cy="${y}" rx="24" ry="${sharp ? 10 : 13}" fill="#ffffff" stroke="#090706" stroke-width="3"/>`,
            `<circle cx="${ex}" cy="${y}" r="9" fill="${irisColor}"/>`,
            `<circle cx="${ex}" cy="${y}" r="4" fill="${pupilColor}"/>`,
            `<circle cx="${ex - 3}" cy="${y - 3}" r="2" fill="#ffffff"/>`
        );
    }
}

function drawCharacter(svg, cx, cy, scale, role, universe, p, uid) {
    const isHero = role === CharacterRole.HERO;
    const isVillain = role === CharacterRole.VILLAIN;
    const isMentor = role === CharacterRole.MENTOR;
    const s = Math.trunc(54 * scale);

    if (universe === "deathnote" && isMentor) {
        svg.push(
            `<path d="M${cx},${cy - 10} L${cx - s - 42},${cy - 68} L${cx - s - 12},${cy + 18} L${cx + s + 12},${cy + 18} L${cx + s + 42},${cy - 68} Z" fill="#09090b" stroke="#3f3f46" stroke-width="2"/>`
        );
    } else if (universe !== "spiderman" && universe !== "three_idiots" && (isHero || isVillain)) {
        const cloak = isVillain ? "#18181b" : p.secondary;
        svg.push(
            `<path d="M${cx - s - 6},${cy + s + 14} Q${cx - s - 28},${cy + 6} ${cx - Math.trunc(s / 2)},${cy - 18} L${cx + Math.trunc(s / 2)},${cy - 18} L${cx + s + 6},${cy + s + 14} Z" fill="${cloak}" stroke="#090706" stroke-width="2.4"/>`
        );
    }

    const chestFill = costumeColor(universe, role);
    svg.push(
        `<path d="M${cx - s},${cy + s} L${cx - Math.trunc(s * 0.74)},${cy - 16} L${cx + Math.trunc(s * 0.74)},${cy - 16} L${cx + s},${cy + s} Z" fill="${chestFill}" stroke="${p.accent}" stroke-width="2.3"/>`
    );

    drawChestAndWeaponDetails(svg, cx, cy, s, scale, role, universe, p, uid);

    const hy = cy - Math.trunc(42 * scale);
    const hw = Math.trunc(23 * scale);
    const skin = skinTone(universe, role);

    svg.push(
        `<path d="M${cx - hw},${hy - 12} L${cx + hw},${hy - 12} L${cx + hw - 3},${hy + 12} L${cx},${hy + 26} L${cx - hw + 3},${hy + 12} Z" fill="${skin}" stroke="#090706" stroke-width="2"/>`
    );

    drawHeadgearHairAndEyes(svg, cx, hy, hw, role, universe, p, uid);
}

function drawChestAndWeaponDetails(svg, cx, cy, s, scale, role, universe, p, uid) {
    if (universe === "spiderman" && role === CharacterRole.HERO) {
        svg.push(
            `<path d="M${cx - s},${cy + s} L${cx - s + 15},${cy - 8} L${cx - 16},${cy + s} Z" fill="#1d4ed8"/>`,
            `<path d="M${cx + s},${cy + s} L${cx + s - 15},${cy - 8} L${cx + 16},${cy + s} Z" fill="#1d4ed8"/>`,
            `<ellipse cx="${cx}" cy="${cy + 14}" rx="7" ry="10" fill="#09090b"/>`,
            `<path d="M${cx - 14},${cy + 6} L${cx + 14},${cy + 22} M${cx + 14},${cy + 6} L${cx - 14},${cy + 22}" stroke="#09090b" stroke-width="2"/>`
        );
    } else if (universe === "spiderman" && role === CharacterRole.VILLAIN) {
        svg.push(
            `<polygon points="${cx - s - 12},${cy + s + 10} ${cx + s + 12},${cy + s + 10} ${cx},${cy + s + 22}" fill="#6b21a8" stroke="#4ade80" stroke-width="2"/>`,
            `<circle cx="${cx + s}" cy="${cy - 10}" r="10" fill="#f97316" stroke="#fef08a" stroke-width="2"/>`
        );
    } else if (universe === "baahubali") {
        svg.push(`<circle cx="${cx}" cy="${cy + 14}" r="${Math.trunc(10 * scale)}" fill="url(#gold_${uid})"/>`);
        if (role === CharacterRole.HERO) {
            svg.push(
                `<line x1="${cx + s - 4}" y1="${cy + s}" x2="${cx + s - 4}" y2="${cy - 78}" stroke="#eab308" stroke-width="3.5"/>`,
                `<polygon points="${cx + s - 10},${cy - 74} ${cx + s + 2},${cy - 74} ${cx + s - 4},${cy - 94}" fill="#fef08a"/>`
            );
        } else if (role === CharacterRole.VILLAIN) {
            svg.push(
                `<line x1="${cx + s}" y1="${cy + 18}" x2="${cx + s + 22}" y2="${cy - 44}" stroke="#94a3b8" stroke-width="3"/>`,
                `<circle cx="${cx + s + 22}" cy="${cy - 48}" r="14" fill="url(#gold_${uid})" stroke="#090706" stroke-width="2"/>`
            );
        } else {
            svg.push(`<path d="M${cx - s + 4},${cy + 24} Q${cx - s - 16},${cy - 34} ${cx - s + 8},${cy - 68}" fill="none" stroke="#e2e8f0" stroke-width="4"/>`);
        }
    } else if (universe === "deathnote") {
        if (role === CharacterRole.VILLAIN) {
            svg.push(
                `<polygon points="${cx - 4},${cy - 14} ${cx + 4},${cy - 14} ${cx},${cy + 18}" fill="#dc2626"/>`,
                `<rect x="${cx + s - 14}" y="${cy}" width="22" height="28" fill="#09090b" stroke="#f8fafc" stroke-width="1.4"/>`
            );
        } else if (role === CharacterRole.MENTOR) {
            svg.push(`<circle cx="${cx - s + 4}" cy="${cy - 2}" r="9" fill="#ef4444" stroke="#7f1d1d" stroke-width="1.6"/>`);
        }
    } else if (universe === "naruto" && role === CharacterRole.VILLAIN) {
        svg.push(`<circle cx="${cx - s + 2}" cy="${cy + 6}" r="14" fill="#38bdf8" opacity="0.78"/>`);
    } else if (universe === "avengers" && role === CharacterRole.HERO) {
        svg.push(`<polygon points="${cx - 12},${cy + 4} ${cx + 12},${cy + 4} ${cx},${cy + 24}" fill="#38bdf8" stroke="#ffffff" stroke-width="1.8"/>`);
    } else if (universe === "onepiece" && role === CharacterRole.HERO) {
        svg.push(
            `<rect x="${cx - 12}" y="${cy - 16}" width="24" height="${s + 10}" fill="#fde4cf"/>`,
            `<path d="M${cx - 8},${cy + 2} L${cx + 8},${cy + 16} M${cx + 8},${cy + 2} L${cx - 8},${cy + 16}" stroke="#991b1b" stroke-width="2.3"/>`,
            `<rect x="${cx - s + 8}" y="${cy + s - 14}" width="${(s - 8) * 2}" height="10" fill="#facc15"/>`
        );
    } else if (universe === "onepiece" && role === CharacterRole.MENTOR) {
        for (let k = 0; k < 3; k++) {
            svg.push(`<line x1="${cx - s - 10}" y1="${cy + 12 + k * 7}" x2="${cx + 12}" y2="${cy + 26 + k * 5}" stroke="#e2e8f0" stroke-width="2.8"/>`);
        }
    } else {
        svg.push(`<circle cx="${cx}" cy="${cy + 14}" r="${Math.trunc(10 * scale)}" fill="url(#gold_${uid})"/>`);
    }
}

function drawHeadgearHairAndEyes(svg, cx, hy, hw, role, universe, p, uid) {
    if (universe === "spiderman" && role === CharacterRole.HERO) {
        svg.push(
            `<path d="M${cx},${hy - 12} L${cx},${hy + 26} M${cx - hw},${hy} L${cx + hw},${hy}" stroke="#110c08" stroke-width="1.2" opacity="0.55"/>`,
            `<polygon points="${cx - 17},${hy - 9} ${cx - 4},${hy - 2} ${cx - 7},${hy + 7} ${cx - 16},${hy + 3}" fill="#ffffff" stroke="#09090b" stroke-width="2"/>`,
            `<polygon points="${cx + 17},${hy - 9} ${cx + 4},${hy - 2} ${cx + 7},${hy + 7} ${cx + 16},${hy + 3}" fill="#ffffff" stroke="#09090b" stroke-width="2"/>`
        );
        return;
    }

    if (universe === "naruto") {
        if (role === CharacterRole.HERO) {
            svg.push(
                `<polygon points="${cx - hw - 10},${hy - 6} ${cx - hw + 2},${hy - 32} ${cx - 8},${hy - 18} ${cx},${hy - 38} ${cx + 10},${hy - 20} ${cx + hw - 2},${hy - 32} ${cx + hw + 10},${hy - 6}" fill="#facc15" stroke="#110c08" stroke-width="2"/>`,
                `<rect x="${cx - hw}" y="${hy - 16}" width="${hw * 2}" height="8" fill="#334155" stroke="#cbd5e1" stroke-width="1.4"/>`,
                `<line x1="${cx - 15}" y1="${hy + 6}" x2="${cx - 8}" y2="${hy + 7}" stroke="#110c08" stroke-width="1.4"/>`,
                `<line x1="${cx + 8}" y1="${hy + 7}" x2="${cx + 15}" y2="${hy + 6}" stroke="#110c08" stroke-width="1.4"/>`
            );
        } else if (role === CharacterRole.MENTOR) {
            svg.push(
                `<polygon points="${cx - hw - 8},${hy - 8} ${cx - hw - 4},${hy - 38} ${cx - 4},${hy - 24} ${cx + 8},${hy - 42} ${cx + hw + 8},${hy - 10}" fill="#cbd5e1" stroke="#0f172a" stroke-width="2"/>`,
                `<rect x="${cx - hw}" y="${hy - 15}" width="${hw * 2}" height="9" transform="rotate(-8 ${cx} ${hy - 10})" fill="#1e293b" stroke="#94a3b8"/>`,
                `<path d="M${cx - hw + 2},${hy + 3} L${cx + hw - 2},${hy + 3} L${cx},${hy + 26} Z" fill="#1e293b"/>`
            );
        } else {
            svg.push(
                `<polygon points="${cx - hw - 10},${hy + 2} ${cx - hw},${hy - 34} ${cx},${hy - 28} ${cx + hw},${hy - 34} ${cx + hw + 10},${hy + 2}" fill="#090d16" stroke="#1e293b" stroke-width="1.6"/>`
            );
        }
    } else if (universe === "deathnote") {
        if (role === CharacterRole.VILLAIN) {
            svg.push(`<path d="M${cx - hw - 4},${hy + 2} Q${cx},${hy - 34} ${cx + hw + 4},${hy + 2}" fill="#78350f" stroke="#1c1917" stroke-width="1.6"/>`);
        } else if (role === CharacterRole.MENTOR) {
            svg.push(
                `<polygon points="${cx - hw - 6},${hy - 4} ${cx - 12},${hy - 40} ${cx + 6},${hy - 42} ${cx + hw + 6},${hy - 4}" fill="#09090b"/>`,
                `<path d="M${cx - 12},${hy + 12} Q${cx},${hy + 18} ${cx + 12},${hy + 12}" fill="none" stroke="#f8fafc" stroke-width="2"/>`
            );
        } else {
            svg.push(
                `<polygon points="${cx - hw - 6},${hy + 4} ${cx - hw + 2},${hy - 32} ${cx},${hy - 24} ${cx + hw - 2},${hy - 30} ${cx + hw + 6},${hy + 4}" fill="#09090b"/>`,
                `<ellipse cx="${cx - 9}" cy="${hy - 2}" rx="6" ry="4" fill="#52525b" opacity="0.55"/>`,
                `<ellipse cx="${cx + 9}" cy="${hy - 2}" rx="6" ry="4" fill="#52525b" opacity="0.55"/>`
            );
        }
    } else if (universe === "onepiece") {
        if (role === CharacterRole.HERO) {
            svg.push(
                `<ellipse cx="${cx}" cy="${hy - 14}" rx="${hw + 18}" ry="7" fill="#facc15" stroke="#713f12" stroke-width="2"/>`,
                `<path d="M${cx - hw + 2},${hy - 15} Q${cx},${hy - 38} ${cx + hw - 2},${hy - 15} Z" fill="#fde047" stroke="#713f12" stroke-width="2"/>`,
                `<rect x="${cx - hw + 3}" y="${hy - 19}" width="${(hw - 3) * 2}" height="5" fill="#dc2626"/>`
            );
        } else {
            const hair = role === CharacterRole.MENTOR ? "#15803d" : "#09090b";
            svg.push(`<path d="M${cx - hw - 5},${hy + 4} Q${cx},${hy - 34} ${cx + hw + 5},${hy + 4}" fill="${hair}"/>`);
        }
    } else if (universe === "baahubali") {
        if (role === CharacterRole.MENTOR) {
            svg.push(
                `<rect x="${cx - 2}" y="${hy - 10}" width="4" height="7" fill="#dc2626"/>`,
                `<path d="M${cx - hw + 4},${hy + 6} L${cx + hw - 4},${hy + 6} L${cx},${hy + 29} Z" fill="#cbd5e1" stroke="#475569" stroke-width="1.2"/>`
            );
        } else {
            svg.push(
                `<path d="M${cx - hw - 7},${hy + 10} Q${cx},${hy - 36} ${cx + hw + 7},${hy + 10} L${cx + hw},${hy - 12} L${cx - hw},${hy - 12} Z" fill="#110c08"/>`,
                `<polygon points="${cx - hw},${hy - 12} ${cx},${hy - 30} ${cx + hw},${hy - 12}" fill="url(#gold_${uid})" stroke="#451a03"/>`,
                `<rect x="${cx - 2}" y="${hy - 9}" width="4" height="6" fill="#dc2626"/>`,
                `<path d="M${cx - hw + 4},${hy + 6} L${cx + hw - 4},${hy + 6} L${cx},${hy + 27} Z" fill="#1c1917"/>`
            );
        }
    } else if (universe === "avengers" && role === CharacterRole.HERO) {
        svg.push(
            `<path d="M${cx - hw + 3},${hy - 10} L${cx + hw - 3},${hy - 10} L${cx + hw - 6},${hy + 18} L${cx - hw + 6},${hy + 18} Z" fill="#facc15" stroke="#991b1b" stroke-width="2"/>`
        );
    } else if (universe === "pushpa_jawan") {
        svg.push(
            `<path d="M${cx - hw - 9},${hy + 6} Q${cx - 12},${hy - 38} ${cx},${hy - 26} Q${cx + 12},${hy - 38} ${cx + hw + 9},${hy + 6}" fill="#1c1917"/>`,
            `<path d="M${cx - hw + 3},${hy + 5} L${cx + hw - 3},${hy + 5} L${cx},${hy + 28} Z" fill="#1c1917"/>`
        );
    } else {
        svg.push(`<path d="M${cx - hw - 6},${hy + 10} Q${cx},${hy - 34} ${cx + hw + 6},${hy + 10}" fill="#110c08"/>`);
    }

    if (universe === "matrix" || universe === "kgf") {
        svg.push(
            `<rect x="${cx - 15}" y="${hy - 6}" width="12" height="6" rx="1" fill="#09090b" stroke="${p.accent}"/>`,
            `<rect x="${cx + 3}" y="${hy - 6}" width="12" height="6" rx="1" fill="#09090b" stroke="${p.accent}"/>`
        );
    } else {
        const eyeGlow = universe === "sololeveling"
            ? "#38bdf8"
            : (universe === "deathnote" && role !== CharacterRole.HERO
                ? "#ef4444"
                : (universe === "naruto" && role !== CharacterRole.HERO
                    ? "#ef4444"
                    : (universe === "avengers" ? "#7dd3fc" : "#ffffff")));
        svg.push(
            `<polygon points="${cx - 13},${hy - 6} ${cx - 4},${hy - 4} ${cx - 6},${hy - 1} ${cx - 13},${hy - 2}" fill="${eyeGlow}"/>`,
            `<polygon points="${cx + 13},${hy - 6} ${cx + 4},${hy - 4} ${cx + 6},${hy - 1} ${cx + 13},${hy - 2}" fill="${eyeGlow}"/>`
        );
    }
}

function skinTone(universe, role) {
    if (universe === "spiderman" && role === CharacterRole.HERO) return "#dc2626";
    if (universe === "deathnote" && role === CharacterRole.MENTOR) return "#a1a1aa";
    switch (universe) {
        case "naruto":
        case "onepiece":
        case "sololeveling":
        case "deathnote":
        case "demonslayer":
            return "#fde4cf";
        case "baahubali":
        case "rrr":
        case "kgf":
        case "kalki":
        case "pushpa_jawan":
        case "three_idiots":
            return "#d69e6e";
        default:
            return "#eab691";
    }
}

function costumeColor(universe, role) {
    const hero = role === CharacterRole.HERO;
    const villain = role === CharacterRole.VILLAIN;
    switch (universe) {
        case "naruto": return hero ? "#ea580c" : (villain ? "#1e1b4b" : "#14532d");
        case "onepiece": return hero ? "#b91c1c" : (villain ? "#09090b" : "#15803d");
        case "spiderman": return hero ? "#b91c1c" : (villain ? "#15803d" : "#1e3a8a");
        case "avengers": return hero ? "#b91c1c" : (villain ? "#334155" : "#1d4ed8");
        case "baahubali": return hero ? "#92400e" : (villain ? "#1c1917" : "#334155");
        case "deathnote": return hero ? "#f8fafc" : (villain ? "#78350f" : "#09090b");
        case "pushpa_jawan": return hero ? "#b45309" : "#334155";
        case "demonslayer": return hero ? "#047857" : "#450a0a";
        case "aot": return "#15803d";
        default: return "#18181b";
    }
}

function drawWorldBackdrop(svg, w, h, p, universe, isMovie, uid) {
    const horizonY = Math.trunc(h * 0.74);
    switch (universe) {
        case "naruto":
        case "demonslayer":
            svg.push(
                `<path d="M0,${h} L0,${horizonY - 50} L80,${horizonY - 108} L170,${horizonY - 62} L255,${horizonY - 122} L360,${horizonY - 55} L${w - 130},${horizonY - 96} L${w},${horizonY - 45} L${w},${h} Z" fill="${p.stone}" fill-opacity="0.82"/>`,
                `<polygon points="40,${horizonY - 65} 130,${horizonY - 65} 115,${horizonY - 88} 55,${horizonY - 88}" fill="#110c08"/>`
            );
            break;
        case "onepiece":
            svg.push(
                `<circle cx="${Math.trunc(w / 2)}" cy="${horizonY - 24}" r="58" fill="#fef08a" opacity="0.38"/>`,
                `<line x1="${w - 95}" y1="${horizonY + 12}" x2="${w - 95}" y2="${horizonY - 115}" stroke="#1c1005" stroke-width="4"/>`,
                `<path d="M${w - 95},${horizonY - 108} Q${w - 35},${horizonY - 75} ${w - 95},${horizonY - 35} Z" fill="#f8fafc" opacity="0.82"/>`
            );
            break;
        case "sololeveling":
        case "matrix":
        case "kalki":
        case "avengers":
        case "spiderman":
            svg.push(
                `<path d="M0,${h} L0,${h - 140} L52,${h - 140} L64,${h - 215} L110,${h - 215} L122,${h - 130} L210,${h - 130} L230,${h - 235} L265,${h - 235} L278,${h - 155} L${w - 170},${h - 155} L${w - 150},${h - 220} L${w - 90},${h - 220} L${w - 75},${h - 138} L${w},${h - 165} L${w},${h} Z" fill="${p.stone}" fill-opacity="0.85"/>`
            );
            if (universe === "spiderman") {
                svg.push(`<path d="M0,0 L120,70 M0,0 L70,120 M0,0 L140,20 M35,60 Q65,55 85,20" stroke="#e2e8f0" stroke-width="1.6" opacity="0.42" fill="none"/>`);
            }
            break;
        case "deathnote":
            svg.push(
                `<circle cx="${Math.trunc(w / 2)}" cy="82" r="46" fill="#fee2e2" opacity="0.3"/>`,
                `<path d="M0,${h} L0,${horizonY - 95} L45,${horizonY - 150} L90,${horizonY - 95} L160,${horizonY - 50} L${w - 110},${horizonY - 50} L${w - 60},${horizonY - 145} L${w},${horizonY - 85} L${w},${h} Z" fill="#09090b" opacity="0.85"/>`
            );
            break;
        case "interstellar":
            for (let s = 0; s < 14; s++) {
                const sx = (s * 47 + 30) % w;
                const sy = (s * 29 + 18) % (horizonY - 20);
                svg.push(`<circle cx="${sx}" cy="${sy}" r="${(s % 2) + 1}" fill="#f8fafc" opacity="0.75"/>`);
            }
            break;
        case "rrr":
            svg.push(`<rect x="0" y="${horizonY - 68}" width="${w}" height="10" fill="#0f172a"/>`);
            for (let bx = 20; bx < w; bx += 90) {
                svg.push(
                    `<path d="M${bx},${horizonY - 68} L${bx + 45},${horizonY - 122} L${bx + 90},${horizonY - 68}" fill="none" stroke="#fb923c" stroke-width="4"/>`,
                    `<rect x="${bx + 40}" y="${horizonY - 58}" width="12" height="60" fill="#1e293b"/>`
                );
            }
            break;
        case "kgf":
            svg.push(
                `<path d="M0,${h} L0,${horizonY - 85} L110,${horizonY - 85} L135,${horizonY - 45} L${w - 150},${horizonY - 45} L${w - 120},${horizonY - 95} L${w},${horizonY - 95} L${w},${h} Z" fill="#1c1917" opacity="0.88"/>`
            );
            for (let g = 0; g < 3; g++) {
                svg.push(`<rect x="${Math.trunc(w / 2) - 48 + g * 34}" y="${horizonY - 28}" width="28" height="16" rx="2" fill="url(#gold_${uid})" stroke="#451a03"/>`);
            }
            break;
        case "three_idiots":
            for (let ax = 30; ax < w - 60; ax += 110) {
                svg.push(
                    `<path d="M${ax},${horizonY} L${ax},${horizonY - 85} Q${ax + 40},${horizonY - 120} ${ax + 80},${horizonY - 85} L${ax + 80},${horizonY}" fill="none" stroke="#e2e8f0" stroke-width="4" opacity="0.5"/>`
                );
            }
            break;
        case "inception":
            for (let ix = 15; ix < w - 40; ix += 78) {
                const bh = 55 + ((ix * 13) % 45);
                svg.push(`<rect x="${ix}" y="0" width="42" height="${bh}" fill="#0f172a" fill-opacity="0.7" stroke="#fbbf24" stroke-width="1.2"/>`);
            }
            break;
        case "aot":
            svg.push(
                `<rect x="0" y="${horizonY - 96}" width="${w}" height="96" fill="#292524" stroke="#1c1917" stroke-width="3"/>`,
                `<circle cx="${Math.trunc(w / 2)}" cy="${horizonY - 118}" r="32" fill="#7f1d1d" opacity="0.78"/>`
            );
            break;
        case "pushpa_jawan":
            svg.push(
                `<polygon points="60,${h} 180,0 245,0" fill="#fbbf24" opacity="0.14"/>`,
                `<polygon points="${w - 60},${h} ${w - 220},0 ${w - 155},0" fill="#ef4444" opacity="0.14"/>`
            );
            break;
        default:
            svg.push(
                `<path d="M0,${h} L0,${horizonY - 58} L36,${horizonY - 58} L36,${horizonY - 78} L64,${horizonY - 78} L64,${horizonY - 58} L115,${horizonY - 58} L128,${horizonY - 125} L185,${horizonY - 125} L198,${horizonY - 64} L290,${horizonY - 38} L${w - 170},${horizonY - 52} L${w - 135},${horizonY - 118} L${w - 62},${horizonY - 118} L${w - 46},${horizonY - 58} L${w},${horizonY - 68} L${w},${h} Z" fill="${p.stone}" fill-opacity="0.78"/>`,
                `<polygon points="152,${horizonY - 155} 192,${horizonY - 146} 152,${horizonY - 137}" fill="${p.secondary}"/>`,
                `<line x1="152" y1="${horizonY - 125}" x2="152" y2="${horizonY - 158}" stroke="#110c08" stroke-width="2.5"/>`
            );
            break;
    }
    svg.push(`<rect x="0" y="${horizonY}" width="${w}" height="${h - horizonY}" fill="#0d0907" fill-opacity="${isMovie ? "0.58" : "0.26"}"/>`);
}

function drawAnimatedUniverseEffects(svg, w, h, p, universe, uid) {
    switch (universe) {
        case "naruto": {
            const rx = Math.trunc(w * 0.52);
            const ry = Math.trunc(h * 0.44);
            svg.push(
                `<g transform="translate(${rx},${ry})">`,
                `<circle r="36" fill="#38bdf8" opacity="0.24"><animate attributeName="r" values="30;40;30" dur="2.2s" repeatCount="indefinite"/></circle>`,
                `<g><animateTransform attributeName="transform" type="rotate" from="0" to="360" dur="3s" repeatCount="indefinite"/>`,
                `<circle r="28" fill="none" stroke="#7dd3fc" stroke-width="3" stroke-dasharray="18 8"/>`,
                `<circle r="18" fill="none" stroke="#ffffff" stroke-width="2" stroke-dasharray="10 6"/>`,
                `</g></g>`
            );
            break;
        }
        case "onepiece": {
            const wy = Math.trunc(h * 0.78);
            svg.push(
                `<g opacity="0.72">`,
                `<path d="M-60,${wy} Q60,${wy - 22} 180,${wy} T420,${wy} T700,${wy} L700,${h} L-60,${h} Z" fill="#0284c7">`,
                `<animateTransform attributeName="transform" type="translate" values="0 0;36 0;0 0" dur="3.2s" repeatCount="indefinite"/>`,
                `</path></g>`
            );
            break;
        }
        case "sololeveling":
            svg.push(
                `<rect x="${w - 155}" y="22" width="136" height="64" rx="4" fill="#090d16" fill-opacity="0.78" stroke="#22d3ee" stroke-width="2"><animate attributeName="opacity" values="0.55;1;0.55" dur="2s" repeatCount="indefinite"/></rect>`,
                `<text x="${w - 87}" y="44" text-anchor="middle" fill="#67e8f9" font-family="monospace" font-weight="700" font-size="11">[ SYSTEM ]</text>`,
                `<text x="${w - 87}" y="66" text-anchor="middle" fill="#c084fc" font-family="monospace" font-weight="700" font-size="12">ARISE</text>`
            );
            drawRisingSparks(svg, w, h, "#a855f7");
            break;
        case "deathnote":
            svg.push(
                `<circle cx="${Math.trunc(w / 2)}" cy="82" r="46" fill="none" stroke="#ef4444" stroke-width="2.5">`,
                `<animate attributeName="r" values="44;56;44" dur="2.6s" repeatCount="indefinite"/>`,
                `<animate attributeName="opacity" values="0.8;0.2;0.8" dur="2.6s" repeatCount="indefinite"/>`,
                `</circle>`
            );
            break;
        case "demonslayer":
            svg.push(
                `<path d="M20,${Math.trunc(h * 0.7)} Q${Math.trunc(w / 2)},${Math.trunc(h * 0.15)} ${w - 20},${Math.trunc(h * 0.52)}" fill="none" stroke="${p.accent}" stroke-width="8" stroke-linecap="round" stroke-dasharray="32 16" opacity="0.85">`,
                `<animate attributeName="stroke-dashoffset" from="96" to="0" dur="1.4s" repeatCount="indefinite"/>`,
                `</path>`
            );
            break;
        case "matrix":
        case "kalki":
            for (let k = 0; k < 6; k++) {
                const x = 60 + k * Math.trunc((w - 100) / 6);
                const dur = (1.8 + (k % 3) * 0.6).toFixed(1);
                svg.push(
                    `<rect x="${x}" y="-30" width="3" height="42" rx="1.5" fill="${p.accent}" opacity="0.62">`,
                    `<animate attributeName="y" from="-40" to="${h + 20}" dur="${dur}s" repeatCount="indefinite"/>`,
                    `</rect>`
                );
            }
            break;
        case "avengers": {
            const hx = Math.trunc(w / 2);
            const hy = Math.trunc(h * 0.42);
            svg.push(
                `<g transform="translate(${hx},${hy})" opacity="0.65">`,
                `<g><animateTransform attributeName="transform" type="rotate" from="0" to="360" dur="6s" repeatCount="indefinite"/>`,
                `<circle r="62" fill="none" stroke="#38bdf8" stroke-width="2" stroke-dasharray="22 10"/>`,
                `</g><circle r="22" fill="#e0f2fe" opacity="0.55"><animate attributeName="r" values="18;25;18" dur="1.8s" repeatCount="indefinite"/></circle></g>`
            );
            break;
        }
        case "spiderman":
            svg.push(
                `<path d="M40,${Math.trunc(h * 0.65)} Q${Math.trunc(w / 2)},${Math.trunc(h * 0.22)} ${w - 30},28" fill="none" stroke="#f8fafc" stroke-width="3" stroke-dasharray="18 8" opacity="0.85">`,
                `<animate attributeName="stroke-dashoffset" from="52" to="0" dur="1.4s" repeatCount="indefinite"/>`,
                `</path>`,
                `<circle cx="${w - 78}" cy="72" r="30" fill="none" stroke="#f59e0b" stroke-width="3" stroke-dasharray="12 6" opacity="0.7">`,
                `<animateTransform attributeName="transform" type="rotate" from="0 ${w - 78} 72" to="360 ${w - 78} 72" dur="5s" repeatCount="indefinite"/>`,
                `</circle>`
            );
            break;
        case "interstellar": {
            const bx = Math.trunc(w / 2);
            const by = Math.trunc(h * 0.36);
            svg.push(
                `<g transform="translate(${bx},${by})">`,
                `<g><animateTransform attributeName="transform" type="rotate" from="0" to="360" dur="8s" repeatCount="indefinite"/>`,
                `<ellipse rx="92" ry="24" fill="none" stroke="#fbbf24" stroke-width="5" opacity="0.8"/>`,
                `</g><circle r="32" fill="#020617" stroke="#fef08a" stroke-width="3"/></g>`
            );
            break;
        }
        case "rrr":
            drawRisingSparks(svg, Math.trunc(w / 2), h, "#fb923c");
            drawRisingSparks(svg, w, h, "#38bdf8");
            break;
        default:
            drawRisingSparks(svg, w, h, p.accent);
            break;
    }
}

function drawRisingSparks(svg, w, h, color) {
    for (let i = 0; i < 6; i++) {
        const cx = 45 + ((i * Math.trunc(w / 6)) % Math.max(1, w - 40));
        const dur = `${(2.1 + (i % 3) * 0.7).toFixed(1)}s`;
        svg.push(
            `<circle cx="${cx}" cy="${h - 10}" r="${2 + (i % 2)}" fill="${color}" opacity="0.85">`,
            `<animate attributeName="cy" from="${h - 12}" to="18" dur="${dur}" repeatCount="indefinite"/>`,
            `<animate attributeName="opacity" values="0.9;0.1" dur="${dur}" repeatCount="indefinite"/>`,
            `</circle>`
        );
    }
}

function drawPowerArtifactStack(svg, cx, baseY, count, universe, p, uid) {
    const fill = (universe === "baahubali" || universe === "kgf" || universe === "onepiece")
        ? `url(#gold_${uid})`
        : p.stone;
    for (let i = 0; i < count; i++) {
        const y = baseY - (i * 16);
        svg.push(`<ellipse cx="${cx}" cy="${y}" rx="52" ry="14" fill="${fill}" stroke="${p.accent}" stroke-width="2"/>`);
    }
}

function drawPowerArtifact(svg, cx, cy, r, universe, p, uid) {
    if (universe === "naruto" || universe === "avengers" || universe === "sololeveling" || universe === "spiderman") {
        svg.push(
            `<circle cx="${cx}" cy="${cy}" r="${r}" fill="${p.accent}" fill-opacity="0.28" stroke="#ffffff" stroke-width="2.5"/>`,
            `<polygon points="${cx},${cy - Math.trunc(r * 0.55)} ${cx + Math.trunc(r * 0.45)},${cy} ${cx},${cy + Math.trunc(r * 0.55)} ${cx - Math.trunc(r * 0.45)},${cy}" fill="#e0f2fe" stroke="${p.accent}" stroke-width="2"/>`
        );
    } else {
        svg.push(
            `<circle cx="${cx}" cy="${cy}" r="${r}" fill="url(#gold_${uid})" stroke="#2b180b" stroke-width="3"/>`,
            `<polygon points="${cx},${cy - Math.trunc(r * 0.42)} ${cx + Math.trunc(r * 0.32)},${cy} ${cx},${cy + Math.trunc(r * 0.42)} ${cx - Math.trunc(r * 0.32)},${cy}" fill="#fef08a" stroke="#451a03" stroke-width="1.8"/>`
        );
    }
}
