package com.codecomic.service;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generates rich, XSS-safe, multi-layered & ANIMATED vector manga/comic artwork
 * purely in Java (100% free forever, zero billing APIs, zero external failure points)
 * featuring distinct multi-character compositions, dramatic close-ups, and 3 visual art styles
 * across 17 Indian Cinema, Hollywood, and Anime & Manga franchises.
 */
@Service
public class ComicSvgArtRenderer {

    private static final AtomicInteger SVG_SEQ = new AtomicInteger(0);

    public enum CharacterRole { HERO, VILLAIN, MENTOR }

    public record GenrePalette(
        String bgTop,
        String bgMid,
        String bgBottom,
        String accent,
        String secondary,
        String ink,
        String stone
    ) {}

    public String renderPanelSvg(
        int panelNumber,
        String storyFormat,
        String favoriteGenre,
        String errorType,
        String sfxText,
        String characterName,
        String codeOverlay,
        String severity
    ) {
        return renderPanelSvg(panelNumber, storyFormat, favoriteGenre, "auto", errorType, sfxText, characterName, codeOverlay, severity);
    }

    public String renderPanelSvg(
        int panelNumber,
        String storyFormat,
        String favoriteGenre,
        String storyUniverse,
        String errorType,
        String sfxText,
        String characterName,
        String codeOverlay,
        String severity
    ) {
        String universe = normalizeUniverse(storyUniverse, favoriteGenre, "movie_comic".equalsIgnoreCase(storyFormat));
        String visualStyle = visualStyleForUniverse(universe);
        boolean isMovie = !"anime_manga".equals(visualStyle);
        boolean isWideBanner = panelNumber == 1 || panelNumber >= 7;

        GenrePalette palette = paletteForUniverse(universe, isMovie);
        CharacterRole focusRole = resolveRole(characterName);

        int width = isWideBanner ? 640 : 540;
        int height = isWideBanner ? 360 : 340;
        String uid = "p" + panelNumber + "_" + SVG_SEQ.incrementAndGet();

        StringBuilder svg = new StringBuilder(9200);
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ").append(width).append(' ').append(height)
            .append("\" preserveAspectRatio=\"xMidYMid slice\" role=\"img\" aria-label=\"Panel ")
            .append(panelNumber).append(" ").append(escapeXml(universe)).append(" comic artwork\">");

        appendDefs(svg, palette, uid);

        // 1. Sky + Atmospheric Radiance
        svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
            .append("\" fill=\"url(#sky_").append(uid).append(")\"/>");
        svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
            .append("\" fill=\"url(#glow_").append(uid).append(")\"/>");

        // 2. Category-Specific Art Treatment
        switch (visualStyle) {
            case "anime_manga" -> {
                svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
                    .append("\" fill=\"url(#dots_").append(uid).append(")\"/>");
                svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
                    .append("\" fill=\"url(#hatch_").append(uid).append(")\"/>");
                drawSpeedLines(svg, width, height, palette.ink(), isWideBanner || panelNumber == 4 || panelNumber == 5);
            }
            case "western_comic" -> {
                svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
                    .append("\" fill=\"url(#dots_").append(uid).append(")\"/>");
                drawKineticStreaks(svg, width, height, palette.accent());
            }
            default -> {
                // Indian graphic novel: warm painted mist + sunlit stone highlights
                svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
                    .append("\" fill=\"url(#dots_").append(uid).append(")\" opacity=\"0.42\"/>");
                drawRoyalSunbeams(svg, width, height, palette.accent());
            }
        }

        // 3. Franchise Architectural / Iconic Backdrop
        if (panelNumber != 4) {
            drawWorldBackdrop(svg, width, height, palette, universe, isMovie, uid);
        }

        // 4. Live SMIL Animated Atmosphere & Signature Power VFX
        drawAnimatedUniverseEffects(svg, width, height, palette, universe, uid);

        // 5. Panel-Specific Multi-Character Staging or Dramatic Close-Up
        drawBeatScene(svg, panelNumber, width, height, palette, severity, universe, visualStyle, focusRole, uid);

        // 6. Category-Accurate Framing Borders
        drawPanelFrame(svg, width, height, visualStyle, palette);
        svg.append("</svg>");
        return svg.toString();
    }

    private void appendDefs(StringBuilder svg, GenrePalette palette, String uid) {
        svg.append("<defs>");
        svg.append("<linearGradient id=\"sky_").append(uid).append("\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">")
            .append("<stop offset=\"0%\" stop-color=\"").append(palette.bgTop()).append("\"/>")
            .append("<stop offset=\"55%\" stop-color=\"").append(palette.bgMid()).append("\"/>")
            .append("<stop offset=\"100%\" stop-color=\"").append(palette.bgBottom()).append("\"/>")
            .append("</linearGradient>");
        svg.append("<radialGradient id=\"glow_").append(uid).append("\" cx=\"50%\" cy=\"42%\" r=\"62%\">")
            .append("<stop offset=\"0%\" stop-color=\"").append(palette.accent()).append("\" stop-opacity=\"0.48\"/>")
            .append("<stop offset=\"100%\" stop-color=\"").append(palette.bgBottom()).append("\" stop-opacity=\"0\"/>")
            .append("</radialGradient>");
        svg.append("<linearGradient id=\"gold_").append(uid).append("\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">")
            .append("<stop offset=\"0%\" stop-color=\"#fef08a\"/>")
            .append("<stop offset=\"50%\" stop-color=\"#eab308\"/>")
            .append("<stop offset=\"100%\" stop-color=\"#78350f\"/>")
            .append("</linearGradient>");
        svg.append("<pattern id=\"dots_").append(uid).append("\" width=\"9\" height=\"9\" patternUnits=\"userSpaceOnUse\">")
            .append("<circle cx=\"2\" cy=\"2\" r=\"1.1\" fill=\"").append(palette.ink()).append("\" opacity=\"0.14\"/>")
            .append("</pattern>");
        svg.append("<pattern id=\"hatch_").append(uid).append("\" width=\"12\" height=\"12\" patternUnits=\"userSpaceOnUse\" patternTransform=\"rotate(45)\">")
            .append("<line x1=\"0\" y1=\"0\" x2=\"0\" y2=\"12\" stroke=\"").append(palette.ink()).append("\" stroke-opacity=\"0.08\" stroke-width=\"1.4\"/>")
            .append("</pattern>");
        svg.append("</defs>");
    }

    private void drawRoyalSunbeams(StringBuilder svg, int w, int h, String accent) {
        svg.append("<polygon points=\"").append(w / 2).append(",0 ").append((int) (w * 0.16)).append(',').append(h)
            .append(' ').append((int) (w * 0.42)).append(',').append(h).append("\" fill=\"").append(accent).append("\" opacity=\"0.09\"/>");
        svg.append("<polygon points=\"").append(w / 2).append(",0 ").append((int) (w * 0.62)).append(',').append(h)
            .append(' ').append((int) (w * 0.88)).append(',').append(h).append("\" fill=\"").append(accent).append("\" opacity=\"0.09\"/>");
    }

    private void drawKineticStreaks(StringBuilder svg, int w, int h, String accent) {
        for (int i = 0; i < 6; i++) {
            int y = 30 + i * 52;
            svg.append("<line x1=\"-20\" y1=\"").append(y).append("\" x2=\"").append(w + 20).append("\" y2=\"")
                .append(y - 24).append("\" stroke=\"").append(accent).append("\" stroke-opacity=\"0.15\" stroke-width=\"2\"/>");
        }
    }

    private void drawSpeedLines(StringBuilder svg, int width, int height, String ink, boolean dense) {
        int cx = width / 2;
        int cy = height / 2;
        int innerR = dense ? 95 : 135;
        int step = dense ? 10 : 14;
        for (int deg = 0; deg < 360; deg += step) {
            double rad = Math.toRadians(deg);
            int x1 = (int) (cx + Math.cos(rad) * innerR);
            int y1 = (int) (cy + Math.sin(rad) * (innerR * 0.68));
            int x2 = (int) (cx + Math.cos(rad) * 440);
            int y2 = (int) (cy + Math.sin(rad) * 440);
            svg.append("<line x1=\"").append(x1).append("\" y1=\"").append(y1)
                .append("\" x2=\"").append(x2).append("\" y2=\"").append(y2)
                .append("\" stroke=\"").append(ink).append("\" stroke-opacity=\"0.18\" stroke-width=\"1.7\"/>");
        }
    }

    private void drawPanelFrame(StringBuilder svg, int w, int h, String visualStyle, GenrePalette palette) {
        if ("indian_graphic_novel".equals(visualStyle)) {
            svg.append("<rect x=\"2\" y=\"2\" width=\"").append(w - 4).append("\" height=\"").append(h - 4)
                .append("\" fill=\"none\" stroke=\"#110c08\" stroke-width=\"4.5\"/>");
            svg.append("<rect x=\"7\" y=\"7\" width=\"").append(w - 14).append("\" height=\"").append(h - 14)
                .append("\" fill=\"none\" stroke=\"").append(palette.accent()).append("\" stroke-opacity=\"0.62\" stroke-width=\"1.5\"/>");
        } else {
            svg.append("<rect x=\"2\" y=\"2\" width=\"").append(w - 4).append("\" height=\"").append(h - 4)
                .append("\" fill=\"none\" stroke=\"#090706\" stroke-width=\"4.5\"/>");
        }
    }

    private void drawBeatScene(
        StringBuilder svg,
        int panel,
        int w,
        int h,
        GenrePalette p,
        String severity,
        String universe,
        String visualStyle,
        CharacterRole focusRole,
        String uid
    ) {
        switch (panel) {
            case 1 -> {
                // Baahubali-style Wide Opening Spread: Villain tension mid-right, Hero center-left, Mentor responding right!
                drawCharacter(svg, (int) (w * 0.56), (int) (h * 0.62), 0.78, CharacterRole.VILLAIN, universe, p, uid);
                drawCharacter(svg, (int) (w * 0.25), (int) (h * 0.66), 1.10, CharacterRole.HERO, universe, p, uid);
                drawCharacter(svg, (int) (w * 0.80), (int) (h * 0.68), 0.98, CharacterRole.MENTOR, universe, p, uid);
            }
            case 2 -> {
                // Character Introduction / Dialogue + Relic / Code Stack
                drawPowerArtifactStack(svg, (int) (w * 0.72), (int) (h * 0.86), 5, universe, p, uid);
                drawCharacter(svg, (int) (w * 0.30), (int) (h * 0.68), 1.08, focusRole, universe, p, uid);
                drawPowerArtifact(svg, (int) (w * 0.64), (int) (h * 0.44), 34, universe, p, uid);
            }
            case 3 -> {
                // Active Demonstration / Dynamic Technique
                svg.append("<path d=\"M").append((int) (w * 0.36)).append(',').append((int) (h * 0.55))
                    .append(" Q").append(w / 2).append(',').append((int) (h * 0.24)).append(' ')
                    .append((int) (w * 0.85)).append(',').append((int) (h * 0.48))
                    .append("\" fill=\"none\" stroke=\"").append(p.accent()).append("\" stroke-width=\"6\" stroke-linecap=\"round\" opacity=\"0.85\"/>");
                drawCharacter(svg, (int) (w * 0.28), (int) (h * 0.66), 1.06, focusRole, universe, p, uid);
                drawPowerArtifact(svg, (int) (w * 0.74), (int) (h * 0.46), 44, universe, p, uid);
            }
            case 4 -> {
                // DRAMATIC CLOSE-UP: Tight face/eyes crop filling the panel!
                drawDramaticCloseUp(svg, w, h, universe, focusRole, p, uid);
            }
            case 5 -> {
                // Dynamic Climax Clash with lightning crack & villain confrontation
                boolean hasBug = !"CLEAN".equalsIgnoreCase(severity);
                if (hasBug) {
                    svg.append("<polygon points=\"").append(w / 2 - 18).append(",22 ").append(w / 2 + 26).append(",112 ")
                        .append(w / 2 - 4).append(",122 ").append(w / 2 + 34).append(",208 ")
                        .append(w / 2 - 26).append(",134 ").append(w / 2 + 6).append(",128\" fill=\"#ef4444\" stroke=\"#fef08a\" stroke-width=\"2.4\"/>");
                }
                drawCharacter(svg, (int) (w * 0.28), (int) (h * 0.68), 0.96, CharacterRole.HERO, universe, p, uid);
                drawCharacter(svg, (int) (w * 0.72), (int) (h * 0.64), 1.12, CharacterRole.VILLAIN, universe, p, uid);
            }
            case 6 -> {
                // Split Hazard & Reaction Panel
                int mid = w / 2;
                drawCharacter(svg, mid / 2, (int) (h * 0.68), 0.94, CharacterRole.HERO, universe, p, uid);
                // Diagonal comic split thunderbolt
                svg.append("<polygon points=\"").append(mid - 4).append(",0 ").append(mid + 6).append(",0 ")
                    .append(mid - 6).append(',').append(h).append(' ').append(mid - 14).append(',').append(h)
                    .append("\" fill=\"#090706\" stroke=\"").append(p.accent()).append("\" stroke-width=\"2\"/>");
                drawPowerArtifactStack(svg, mid + mid / 2 + 26, (int) (h * 0.86), 5, universe, p, uid);
                drawCharacter(svg, mid + mid / 2 - 24, (int) (h * 0.68), 0.96, CharacterRole.MENTOR, universe, p, uid);
            }
            default -> {
                // Wide Concluding Finale Scroll: Triumphant Hero & Mentor/Ally flanking glowing emblem
                drawPowerArtifact(svg, w / 2, (int) (h * 0.44), 48, universe, p, uid);
                drawCharacter(svg, (int) (w * 0.24), (int) (h * 0.65), 1.08, CharacterRole.HERO, universe, p, uid);
                drawCharacter(svg, (int) (w * 0.76), (int) (h * 0.67), 1.02, CharacterRole.MENTOR, universe, p, uid);
            }
        }
    }

    private void drawDramaticCloseUp(
        StringBuilder svg, int w, int h, String universe, CharacterRole role, GenrePalette p, String uid
    ) {
        int cx = w / 2;
        int cy = (int) (h * 0.54);
        String skin = skinTone(universe, role);

        // Intense backlit aura framing face
        svg.append("<ellipse cx=\"").append(cx).append("\" cy=\"").append(cy)
            .append("\" rx=\"185\" ry=\"155\" fill=\"").append(p.accent()).append("\" opacity=\"0.22\"/>");

        // Broad shoulders rising from bottom
        String torso = costumeColor(universe, role);
        svg.append("<path d=\"M").append(cx - 210).append(',').append(h)
            .append(" L").append(cx - 145).append(',').append(cy + 75)
            .append(" L").append(cx + 145).append(',').append(cy + 75)
            .append(" L").append(cx + 210).append(',').append(h).append(" Z\" fill=\"").append(torso)
            .append("\" stroke=\"#090706\" stroke-width=\"3\"/>");

        // Zoomed-In Angular Jaw & Face
        svg.append("<path d=\"M").append(cx - 98).append(',').append(cy - 65)
            .append(" L").append(cx + 98).append(',').append(cy - 65)
            .append(" L").append(cx + 88).append(',').append(cy + 42)
            .append(" L").append(cx).append(',').append(cy + 104)
            .append(" L").append(cx - 88).append(',').append(cy + 42)
            .append(" Z\" fill=\"").append(skin).append("\" stroke=\"#090706\" stroke-width=\"3.5\"/>");

        // Universe & Role Specific Close-Up Eyes, Mask, Hair & Markings
        if ("spiderman".equals(universe)) {
            if (role == CharacterRole.VILLAIN) {
                // Green Goblin metallic pointed cowl & glowing amber lenses
                svg.append("<polygon points=\"").append(cx - 102).append(',').append(cy - 55)
                    .append(' ').append(cx - 75).append(',').append(cy - 142).append(' ').append(cx + 75).append(',').append(cy - 142)
                    .append(' ').append(cx + 102).append(',').append(cy - 55).append("\" fill=\"#15803d\" stroke=\"#090706\" stroke-width=\"3\"/>");
                drawEyePair(svg, cx, cy - 12, 34, "#facc15", "#ef4444", true);
            } else {
                // Iconic zoomed-in Spider-Man webbed mask + expressive white lenses + Spider-Sense zigzags!
                svg.append("<path d=\"M").append(cx - 98).append(',').append(cy - 20).append(" L").append(cx + 98).append(',').append(cy - 20)
                    .append(" M").append(cx).append(',').append(cy - 65).append(" L").append(cx).append(',').append(cy + 102)
                    .append(" M").append(cx - 78).append(',').append(cy - 65).append(" L").append(cx + 78).append(',').append(cy + 58)
                    .append(" M").append(cx + 78).append(',').append(cy - 65).append(" L").append(cx - 78).append(',').append(cy + 58)
                    .append("\" stroke=\"#110c08\" stroke-width=\"2\" opacity=\"0.58\"/>");
                svg.append("<polygon points=\"").append(cx - 72).append(',').append(cy - 34).append(' ')
                    .append(cx - 16).append(',').append(cy - 12).append(' ').append(cx - 28).append(',').append(cy + 20)
                    .append(' ').append(cx - 70).append(',').append(cy + 6).append("\" fill=\"#ffffff\" stroke=\"#09090b\" stroke-width=\"4\"/>");
                svg.append("<polygon points=\"").append(cx + 72).append(',').append(cy - 34).append(' ')
                    .append(cx + 16).append(',').append(cy - 12).append(' ').append(cx + 28).append(',').append(cy + 20)
                    .append(' ').append(cx + 70).append(',').append(cy + 6).append("\" fill=\"#ffffff\" stroke=\"#09090b\" stroke-width=\"4\"/>");
                // Golden Spider-Sense waves
                svg.append("<polyline points=\"").append(cx - 135).append(',').append(cy - 75).append(' ')
                    .append(cx - 115).append(',').append(cy - 55).append(' ').append(cx - 138).append(',').append(cy - 38)
                    .append(' ').append(cx - 112).append(',').append(cy - 22).append("\" fill=\"none\" stroke=\"#facc15\" stroke-width=\"3.5\"/>");
                svg.append("<polyline points=\"").append(cx + 135).append(',').append(cy - 75).append(' ')
                    .append(cx + 115).append(',').append(cy - 55).append(' ').append(cx + 138).append(',').append(cy - 38)
                    .append(' ').append(cx + 112).append(',').append(cy - 22).append("\" fill=\"none\" stroke=\"#facc15\" stroke-width=\"3.5\"/>");
            }
            return;
        }

        if ("naruto".equals(universe)) {
            if (role == CharacterRole.MENTOR) {
                // Kakashi Hatake: spiky silver hair, slanted Konoha headband, dark lower mask, gleaming Sharingan eye!
                svg.append("<polygon points=\"").append(cx - 115).append(',').append(cy - 45).append(' ')
                    .append(cx - 88).append(',').append(cy - 140).append(' ').append(cx - 25).append(',').append(cy - 102).append(' ')
                    .append(cx + 12).append(',').append(cy - 152).append(' ').append(cx + 55).append(',').append(cy - 106).append(' ')
                    .append(cx + 108).append(',').append(cy - 138).append(' ').append(cx + 115).append(',').append(cy - 45)
                    .append("\" fill=\"#cbd5e1\" stroke=\"#0f172a\" stroke-width=\"3\"/>");
                // Slanted headband across right eye
                svg.append("<polygon points=\"").append(cx - 102).append(',').append(cy - 68).append(' ').append(cx + 102).append(',').append(cy - 32)
                    .append(' ').append(cx + 98).append(',').append(cy + 4).append(' ').append(cx - 100).append(',').append(cy - 36)
                    .append("\" fill=\"#1e293b\" stroke=\"#94a3b8\" stroke-width=\"2.5\"/>");
                // Revealed Sharingan Crimson Eye (viewer left = Kakashi left eye)
                svg.append("<ellipse cx=\"").append(cx + 42).append("\" cy=\"").append(cy - 6)
                    .append("\" rx=\"24\" ry=\"12\" fill=\"#ffffff\" stroke=\"#090706\" stroke-width=\"3\"/>");
                svg.append("<circle cx=\"").append(cx + 42).append("\" cy=\"").append(cy - 6)
                    .append("\" r=\"10\" fill=\"#dc2626\" stroke=\"#090706\" stroke-width=\"2\"/>");
                svg.append("<circle cx=\"").append(cx + 42).append("\" cy=\"").append(cy - 6).append("\" r=\"3.5\" fill=\"#090706\"/>");
                // Dark face mask covering nose & mouth
                svg.append("<path d=\"M").append(cx - 90).append(',').append(cy + 16).append(" L").append(cx + 90).append(',').append(cy + 16)
                    .append(" L").append(cx + 80).append(',').append(cy + 56).append(" L").append(cx).append(',').append(cy + 104)
                    .append(" L").append(cx - 80).append(',').append(cy + 56).append(" Z\" fill=\"#1e293b\" stroke=\"#090706\" stroke-width=\"2.5\"/>");
            } else {
                // Naruto spiky yellow hair & whisker marks OR Sasuke Sharingan dark bangs
                boolean sasuke = role == CharacterRole.VILLAIN;
                String hairFill = sasuke ? "#090d16" : "#facc15";
                svg.append("<polygon points=\"").append(cx - 118).append(',').append(cy - 40).append(' ')
                    .append(cx - 95).append(',').append(cy - 135).append(' ').append(cx - 30).append(',').append(cy - 98).append(' ')
                    .append(cx).append(',').append(cy - 148).append(' ').append(cx + 35).append(',').append(cy - 98).append(' ')
                    .append(cx + 95).append(',').append(cy - 135).append(' ').append(cx + 118).append(',').append(cy - 40)
                    .append("\" fill=\"").append(hairFill).append("\" stroke=\"#090706\" stroke-width=\"3\"/>");
                if (!sasuke) {
                    svg.append("<rect x=\"").append(cx - 98).append("\" y=\"").append(cy - 70).append("\" width=\"196\" height=\"26\" fill=\"#334155\" stroke=\"#cbd5e1\" stroke-width=\"2\"/>");
                    // Whiskers
                    for (int wy : new int[]{cy + 24, cy + 36, cy + 48}) {
                        svg.append("<line x1=\"").append(cx - 66).append("\" y1=\"").append(wy).append("\" x2=\"").append(cx - 34).append("\" y2=\"").append(wy + 3).append("\" stroke=\"#090706\" stroke-width=\"2.4\"/>");
                        svg.append("<line x1=\"").append(cx + 34).append("\" y1=\"").append(wy + 3).append("\" x2=\"").append(cx + 66).append("\" y2=\"").append(wy).append("\" stroke=\"#090706\" stroke-width=\"2.4\"/>");
                    }
                    drawEyePair(svg, cx, cy - 8, 32, "#38bdf8", "#0284c7", true);
                } else {
                    drawEyePair(svg, cx, cy - 8, 32, "#dc2626", "#090706", true);
                }
            }
            return;
        }

        if ("deathnote".equals(universe)) {
            if (role == CharacterRole.MENTOR) {
                // Ryuk jagged spiky silhouette & massive glowing crimson/gold Shinigami eyes
                svg.append("<rect x=\"").append(cx - 98).append("\" y=\"").append(cy - 65).append("\" width=\"196\" height=\"140\" rx=\"28\" fill=\"#18181b\"/>");
                svg.append("<circle cx=\"").append(cx - 36).append("\" cy=\"").append(cy - 12).append("\" r=\"22\" fill=\"#fef08a\" stroke=\"#ef4444\" stroke-width=\"3\"/>");
                svg.append("<circle cx=\"").append(cx - 36).append("\" cy=\"").append(cy - 12).append("\" r=\"8\" fill=\"#dc2626\"/>");
                svg.append("<circle cx=\"").append(cx + 36).append("\" cy=\"").append(cy - 12).append("\" r=\"22\" fill=\"#fef08a\" stroke=\"#ef4444\" stroke-width=\"3\"/>");
                svg.append("<circle cx=\"").append(cx + 36).append("\" cy=\"").append(cy - 12).append("\" r=\"8\" fill=\"#dc2626\"/>");
                svg.append("<path d=\"M").append(cx - 62).append(',').append(cy + 36).append(" Q").append(cx).append(',').append(cy + 62)
                    .append(' ').append(cx + 62).append(',').append(cy + 36).append("\" fill=\"none\" stroke=\"#f8fafc\" stroke-width=\"4\" stroke-dasharray=\"8 5\"/>");
            } else {
                boolean isLight = role == CharacterRole.VILLAIN;
                String hair = isLight ? "#78350f" : "#09090b";
                svg.append("<polygon points=\"").append(cx - 108).append(',').append(cy - 12).append(' ').append(cx - 92).append(',').append(cy - 130)
                    .append(' ').append(cx).append(',').append(cy - 112).append(' ').append(cx + 95).append(',').append(cy - 130)
                    .append(' ').append(cx + 108).append(',').append(cy - 12).append(' ').append(cx + 40).append(',').append(cy - 34)
                    .append(' ').append(cx).append(',').append(cy + 8).append(' ').append(cx - 42).append(',').append(cy - 34)
                    .append("\" fill=\"").append(hair).append("\" stroke=\"#090706\" stroke-width=\"2.8\"/>");
                if (!isLight) {
                    // L's signature dark shadowed under-eye rings!
                    svg.append("<ellipse cx=\"").append(cx - 36).append("\" cy=\"").append(cy - 2).append("\" rx=\"26\" ry=\"15\" fill=\"#3f3f46\" opacity=\"0.55\"/>");
                    svg.append("<ellipse cx=\"").append(cx + 36).append("\" cy=\"").append(cy - 2).append("\" rx=\"26\" ry=\"15\" fill=\"#3f3f46\" opacity=\"0.55\"/>");
                }
                drawEyePair(svg, cx, cy - 8, 30, isLight ? "#ef4444" : "#f8fafc", "#09090b", true);
            }
            return;
        }

        // Indian Cinema / Hollywood / Remaining Anime Close-Ups
        boolean baldKattappa = "baahubali".equals(universe) && role == CharacterRole.MENTOR;
        if (!baldKattappa) {
            String hair = "onepiece".equals(universe) && role == CharacterRole.MENTOR ? "#15803d"
                : ("demonslayer".equals(universe) ? "#7f1d1d" : "#1c1917");
            svg.append("<path d=\"M").append(cx - 112).append(',').append(cy - 18)
                .append(" Q").append(cx).append(',').append(cy - 148).append(' ').append(cx + 112).append(',').append(cy - 18)
                .append(" L").append(cx + 98).append(',').append(cy - 62).append(" L").append(cx - 98).append(',').append(cy - 62).append(" Z\" fill=\"")
                .append(hair).append("\"/>");
        }
        if ("baahubali".equals(universe)) {
            if (role == CharacterRole.HERO) {
                svg.append("<polygon points=\"").append(cx - 96).append(',').append(cy - 56).append(' ').append(cx).append(',').append(cy - 114)
                    .append(' ').append(cx + 96).append(',').append(cy - 56).append("\" fill=\"url(#gold_").append(uid).append(")\" stroke=\"#451a03\" stroke-width=\"3\"/>");
            }
            svg.append("<rect x=\"").append(cx - 5).append("\" y=\"").append(cy - 50).append("\" width=\"10\" height=\"24\" rx=\"2\" fill=\"#dc2626\"/>");
            svg.append("<path d=\"M").append(cx - 72).append(',').append(cy + 34).append(" L").append(cx + 72).append(',').append(cy + 34)
                .append(" L").append(cx).append(',').append(cy + 104).append(" Z\" fill=\"").append(baldKattappa ? "#cbd5e1" : "#1c1917").append("\"/>");
        } else if ("pushpa_jawan".equals(universe) || "kgf".equals(universe) || "rrr".equals(universe)) {
            svg.append("<path d=\"M").append(cx - 72).append(',').append(cy + 34).append(" L").append(cx + 72).append(',').append(cy + 34)
                .append(" L").append(cx).append(',').append(cy + 104).append(" Z\" fill=\"#1c1917\"/>");
        } else if ("onepiece".equals(universe) && role != CharacterRole.VILLAIN) {
            if (role == CharacterRole.HERO) {
                svg.append("<ellipse cx=\"").append(cx).append("\" cy=\"").append(cy - 68).append("\" rx=\"148\" ry=\"24\" fill=\"#facc15\" stroke=\"#713f12\" stroke-width=\"3\"/>");
                svg.append("<rect x=\"").append(cx - 96).append("\" y=\"").append(cy - 86).append("\" width=\"192\" height=\"16\" fill=\"#dc2626\"/>");
                svg.append("<line x1=\"").append(cx - 56).append("\" y1=\"").append(cy + 16).append("\" x2=\"").append(cx - 32).append("\" y2=\"").append(cy + 30).append("\" stroke=\"#110c08\" stroke-width=\"3\"/>");
            }
        }
        String iris = "sololeveling".equals(universe) ? "#22d3ee"
            : ("avengers".equals(universe) ? "#38bdf8" : "#78350f");
        drawEyePair(svg, cx, cy - 10, 32, iris, "#090706", true);
        // Intense furrowed eyebrows & determined expression mouth
        svg.append("<path d=\"M").append(cx - 66).append(',').append(cy - 34).append(" L").append(cx - 14).append(',').append(cy - 20)
            .append(" M").append(cx + 66).append(',').append(cy - 34).append(" L").append(cx + 14).append(',').append(cy - 20)
            .append("\" stroke=\"#090706\" stroke-width=\"6\" stroke-linecap=\"round\"/>");
        svg.append("<path d=\"M").append(cx - 26).append(',').append(cy + 58).append(" Q").append(cx).append(',').append(cy + 50)
            .append(' ').append(cx + 26).append(',').append(cy + 58).append("\" fill=\"none\" stroke=\"#090706\" stroke-width=\"3.5\"/>");
    }

    private void drawEyePair(StringBuilder svg, int cx, int y, int offset, String irisColor, String pupilColor, boolean sharp) {
        for (int dir : new int[]{-1, 1}) {
            int ex = cx + dir * offset;
            svg.append("<ellipse cx=\"").append(ex).append("\" cy=\"").append(y)
                .append("\" rx=\"24\" ry=\"").append(sharp ? 10 : 13)
                .append("\" fill=\"#ffffff\" stroke=\"#090706\" stroke-width=\"3\"/>");
            svg.append("<circle cx=\"").append(ex).append("\" cy=\"").append(y)
                .append("\" r=\"9\" fill=\"").append(irisColor).append("\"/>");
            svg.append("<circle cx=\"").append(ex).append("\" cy=\"").append(y)
                .append("\" r=\"4\" fill=\"").append(pupilColor).append("\"/>");
            svg.append("<circle cx=\"").append(ex - 3).append("\" cy=\"").append(y - 3)
                .append("\" r=\"2\" fill=\"#ffffff\"/>");
        }
    }

    private void drawCharacter(
        StringBuilder svg,
        int cx,
        int cy,
        double scale,
        CharacterRole role,
        String universe,
        GenrePalette p,
        String uid
    ) {
        boolean isHero = role == CharacterRole.HERO;
        boolean isVillain = role == CharacterRole.VILLAIN;
        boolean isMentor = role == CharacterRole.MENTOR;
        int s = (int) (54 * scale);

        // Ryuk Wings silhouette behind Mentor in Death Note
        if ("deathnote".equals(universe) && isMentor) {
            svg.append("<path d=\"M").append(cx).append(',').append(cy - 10)
                .append(" L").append(cx - s - 42).append(',').append(cy - 68)
                .append(" L").append(cx - s - 12).append(',').append(cy + 18)
                .append(" L").append(cx + s + 12).append(',').append(cy + 18)
                .append(" L").append(cx + s + 42).append(',').append(cy - 68)
                .append(" Z\" fill=\"#09090b\" stroke=\"#3f3f46\" stroke-width=\"2\"/>");
        } else if (!"spiderman".equals(universe) && !"three_idiots".equals(universe) && (isHero || isVillain)) {
            // Dramatic cape / cloak / haori
            String cloak = isVillain ? "#18181b" : p.secondary();
            svg.append("<path d=\"M").append(cx - s - 6).append(',').append(cy + s + 14)
                .append(" Q").append(cx - s - 28).append(',').append(cy + 6)
                .append(' ').append(cx - s / 2).append(',').append(cy - 18)
                .append(" L").append(cx + s / 2).append(',').append(cy - 18)
                .append(" L").append(cx + s + 6).append(',').append(cy + s + 14)
                .append(" Z\" fill=\"").append(cloak).append("\" stroke=\"#090706\" stroke-width=\"2.4\"/>");
        }

        // Character Chest / Armor / Costume
        String chestFill = costumeColor(universe, role);
        svg.append("<path d=\"M").append(cx - s).append(',').append(cy + s)
            .append(" L").append(cx - (int) (s * 0.74)).append(',').append(cy - 16)
            .append(" L").append(cx + (int) (s * 0.74)).append(',').append(cy - 16)
            .append(" L").append(cx + s).append(',').append(cy + s)
            .append(" Z\" fill=\"").append(chestFill).append("\" stroke=\"").append(p.accent()).append("\" stroke-width=\"2.3\"/>");

        drawChestAndWeaponDetails(svg, cx, cy, s, scale, role, universe, p, uid);

        // Head & Facial Shape
        int hy = cy - (int) (42 * scale);
        int hw = (int) (23 * scale);
        String skin = skinTone(universe, role);

        svg.append("<path d=\"M").append(cx - hw).append(',').append(hy - 12)
            .append(" L").append(cx + hw).append(',').append(hy - 12)
            .append(" L").append(cx + hw - 3).append(',').append(hy + 12)
            .append(" L").append(cx).append(',').append(hy + 26)
            .append(" L").append(cx - hw + 3).append(',').append(hy + 12)
            .append(" Z\" fill=\"").append(skin).append("\" stroke=\"#090706\" stroke-width=\"2\"/>");

        drawHeadgearHairAndEyes(svg, cx, hy, hw, role, universe, p, uid);
    }

    private void drawChestAndWeaponDetails(
        StringBuilder svg, int cx, int cy, int s, double scale,
        CharacterRole role, String universe, GenrePalette p, String uid
    ) {
        if ("spiderman".equals(universe) && role == CharacterRole.HERO) {
            svg.append("<path d=\"M").append(cx - s).append(',').append(cy + s).append(" L").append(cx - s + 15).append(',').append(cy - 8)
                .append(" L").append(cx - 16).append(',').append(cy + s).append(" Z\" fill=\"#1d4ed8\"/>");
            svg.append("<path d=\"M").append(cx + s).append(',').append(cy + s).append(" L").append(cx + s - 15).append(',').append(cy - 8)
                .append(" L").append(cx + 16).append(',').append(cy + s).append(" Z\" fill=\"#1d4ed8\"/>");
            svg.append("<ellipse cx=\"").append(cx).append("\" cy=\"").append(cy + 14).append("\" rx=\"7\" ry=\"10\" fill=\"#09090b\"/>");
            svg.append("<path d=\"M").append(cx - 14).append(',').append(cy + 6).append(" L").append(cx + 14).append(',').append(cy + 22)
                .append(" M").append(cx + 14).append(',').append(cy + 6).append(" L").append(cx - 14).append(',').append(cy + 22)
                .append("\" stroke=\"#09090b\" stroke-width=\"2\"/>");
        } else if ("spiderman".equals(universe) && role == CharacterRole.VILLAIN) {
            // Green Goblin wing-glider beneath feet & glowing pumpkin orb in hand
            svg.append("<polygon points=\"").append(cx - s - 12).append(',').append(cy + s + 10)
                .append(' ').append(cx + s + 12).append(',').append(cy + s + 10)
                .append(' ').append(cx).append(',').append(cy + s + 22).append("\" fill=\"#6b21a8\" stroke=\"#4ade80\" stroke-width=\"2\"/>");
            svg.append("<circle cx=\"").append(cx + s).append("\" cy=\"").append(cy - 10).append("\" r=\"10\" fill=\"#f97316\" stroke=\"#fef08a\" stroke-width=\"2\"/>");
        } else if ("baahubali".equals(universe)) {
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy + 14)
                .append("\" r=\"").append((int) (10 * scale)).append("\" fill=\"url(#gold_").append(uid).append(")\"/>");
            if (role == CharacterRole.HERO) {
                // Baahubali tall golden spear
                svg.append("<line x1=\"").append(cx + s - 4).append("\" y1=\"").append(cy + s).append("\" x2=\"").append(cx + s - 4)
                    .append("\" y2=\"").append(cy - 78).append("\" stroke=\"#eab308\" stroke-width=\"3.5\"/>");
                svg.append("<polygon points=\"").append(cx + s - 10).append(',').append(cy - 74).append(' ')
                    .append(cx + s + 2).append(',').append(cy - 74).append(' ')
                    .append(cx + s - 4).append(',').append(cy - 94).append("\" fill=\"#fef08a\"/>");
            } else if (role == CharacterRole.VILLAIN) {
                // Bhallaladeva chained spiked war-mace
                svg.append("<line x1=\"").append(cx + s).append("\" y1=\"").append(cy + 18).append("\" x2=\"").append(cx + s + 22)
                    .append("\" y2=\"").append(cy - 44).append("\" stroke=\"#94a3b8\" stroke-width=\"3\"/>");
                svg.append("<circle cx=\"").append(cx + s + 22).append("\" cy=\"").append(cy - 48).append("\" r=\"14\" fill=\"url(#gold_").append(uid).append(")\" stroke=\"#090706\" stroke-width=\"2\"/>");
            } else {
                // Kattappa iconic curved sword
                svg.append("<path d=\"M").append(cx - s + 4).append(',').append(cy + 24).append(" Q").append(cx - s - 16).append(',').append(cy - 34)
                    .append(' ').append(cx - s + 8).append(',').append(cy - 68).append("\" fill=\"none\" stroke=\"#e2e8f0\" stroke-width=\"4\"/>");
            }
        } else if ("deathnote".equals(universe)) {
            if (role == CharacterRole.VILLAIN) {
                // Light Yagami holding black DEATH NOTE notebook & tie
                svg.append("<polygon points=\"").append(cx - 4).append(',').append(cy - 14).append(' ').append(cx + 4).append(',').append(cy - 14)
                    .append(' ').append(cx).append(',').append(cy + 18).append("\" fill=\"#dc2626\"/>");
                svg.append("<rect x=\"").append(cx + s - 14).append("\" y=\"").append(cy).append("\" width=\"22\" height=\"28\" fill=\"#09090b\" stroke=\"#f8fafc\" stroke-width=\"1.4\"/>");
            } else if (role == CharacterRole.MENTOR) {
                // Ryuk holding bright red apple
                svg.append("<circle cx=\"").append(cx - s + 4).append("\" cy=\"").append(cy - 2).append("\" r=\"9\" fill=\"#ef4444\" stroke=\"#7f1d1d\" stroke-width=\"1.6\"/>");
            }
        } else if ("naruto".equals(universe) && role == CharacterRole.VILLAIN) {
            // Sasuke Uchiha crackling blue Chidori arcs
            svg.append("<circle cx=\"").append(cx - s + 2).append("\" cy=\"").append(cy + 6).append("\" r=\"14\" fill=\"#38bdf8\" opacity=\"0.78\"/>");
        } else if ("avengers".equals(universe) && role == CharacterRole.HERO) {
            svg.append("<polygon points=\"").append(cx - 12).append(',').append(cy + 4).append(' ')
                .append(cx + 12).append(',').append(cy + 4).append(' ')
                .append(cx).append(',').append(cy + 24).append("\" fill=\"#38bdf8\" stroke=\"#ffffff\" stroke-width=\"1.8\"/>");
        } else if ("onepiece".equals(universe) && role == CharacterRole.HERO) {
            svg.append("<rect x=\"").append(cx - 12).append("\" y=\"").append(cy - 16).append("\" width=\"24\" height=\"").append(s + 10).append("\" fill=\"#fde4cf\"/>");
            svg.append("<path d=\"M").append(cx - 8).append(',').append(cy + 2).append(" L").append(cx + 8).append(',').append(cy + 16)
                .append(" M").append(cx + 8).append(',').append(cy + 2).append(" L").append(cx - 8).append(',').append(cy + 16)
                .append("\" stroke=\"#991b1b\" stroke-width=\"2.3\"/>");
            svg.append("<rect x=\"").append(cx - s + 8).append("\" y=\"").append(cy + s - 14).append("\" width=\"").append((s - 8) * 2).append("\" height=\"10\" fill=\"#facc15\"/>");
        } else if ("onepiece".equals(universe) && role == CharacterRole.MENTOR) {
            // Zoro triple katana hilts at hip
            for (int k = 0; k < 3; k++) {
                svg.append("<line x1=\"").append(cx - s - 10).append("\" y1=\"").append(cy + 12 + k * 7)
                    .append("\" x2=\"").append(cx + 12).append("\" y2=\"").append(cy + 26 + k * 5).append("\" stroke=\"#e2e8f0\" stroke-width=\"2.8\"/>");
            }
        } else {
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy + 14)
                .append("\" r=\"").append((int) (10 * scale)).append("\" fill=\"url(#gold_").append(uid).append(")\"/>");
        }
    }

    private void drawHeadgearHairAndEyes(
        StringBuilder svg, int cx, int hy, int hw,
        CharacterRole role, String universe, GenrePalette p, String uid
    ) {
        if ("spiderman".equals(universe) && role == CharacterRole.HERO) {
            svg.append("<path d=\"M").append(cx).append(',').append(hy - 12).append(" L").append(cx).append(',').append(hy + 26)
                .append(" M").append(cx - hw).append(',').append(hy).append(" L").append(cx + hw).append(',').append(hy)
                .append("\" stroke=\"#110c08\" stroke-width=\"1.2\" opacity=\"0.55\"/>");
            svg.append("<polygon points=\"").append(cx - 17).append(',').append(hy - 9).append(' ')
                .append(cx - 4).append(',').append(hy - 2).append(' ').append(cx - 7).append(',').append(hy + 7)
                .append(' ').append(cx - 16).append(',').append(hy + 3).append("\" fill=\"#ffffff\" stroke=\"#09090b\" stroke-width=\"2\"/>");
            svg.append("<polygon points=\"").append(cx + 17).append(',').append(hy - 9).append(' ')
                .append(cx + 4).append(',').append(hy - 2).append(' ').append(cx + 7).append(',').append(hy + 7)
                .append(' ').append(cx + 16).append(',').append(hy + 3).append("\" fill=\"#ffffff\" stroke=\"#09090b\" stroke-width=\"2\"/>");
            return;
        }

        if ("naruto".equals(universe)) {
            if (role == CharacterRole.HERO) {
                // Naruto: spiky yellow hair + blue headband + whiskers
                svg.append("<polygon points=\"").append(cx - hw - 10).append(',').append(hy - 6).append(' ')
                    .append(cx - hw + 2).append(',').append(hy - 32).append(' ').append(cx - 8).append(',').append(hy - 18).append(' ')
                    .append(cx).append(',').append(hy - 38).append(' ').append(cx + 10).append(',').append(hy - 20).append(' ')
                    .append(cx + hw - 2).append(',').append(hy - 32).append(' ').append(cx + hw + 10).append(',').append(hy - 6)
                    .append("\" fill=\"#facc15\" stroke=\"#110c08\" stroke-width=\"2\"/>");
                svg.append("<rect x=\"").append(cx - hw).append("\" y=\"").append(hy - 16).append("\" width=\"").append(hw * 2)
                    .append("\" height=\"8\" fill=\"#334155\" stroke=\"#cbd5e1\" stroke-width=\"1.4\"/>");
                svg.append("<line x1=\"").append(cx - 15).append("\" y1=\"").append(hy + 6).append("\" x2=\"").append(cx - 8).append("\" y2=\"").append(hy + 7).append("\" stroke=\"#110c08\" stroke-width=\"1.4\"/>");
                svg.append("<line x1=\"").append(cx + 8).append("\" y1=\"").append(hy + 7).append("\" x2=\"").append(cx + 15).append("\" y2=\"").append(hy + 6).append("\" stroke=\"#110c08\" stroke-width=\"1.4\"/>");
            } else if (role == CharacterRole.MENTOR) {
                // Kakashi Hatake: gravity-defying silver hair + slanted headband + dark mask
                svg.append("<polygon points=\"").append(cx - hw - 8).append(',').append(hy - 8).append(' ')
                    .append(cx - hw - 4).append(',').append(hy - 38).append(' ').append(cx - 4).append(',').append(hy - 24).append(' ')
                    .append(cx + 8).append(',').append(hy - 42).append(' ').append(cx + hw + 8).append(',').append(hy - 10)
                    .append("\" fill=\"#cbd5e1\" stroke=\"#0f172a\" stroke-width=\"2\"/>");
                svg.append("<rect x=\"").append(cx - hw).append("\" y=\"").append(hy - 15).append("\" width=\"").append(hw * 2)
                    .append("\" height=\"9\" transform=\"rotate(-8 ").append(cx).append(' ').append(hy - 10).append(")\" fill=\"#1e293b\" stroke=\"#94a3b8\"/>");
                svg.append("<path d=\"M").append(cx - hw + 2).append(',').append(hy + 3).append(" L").append(cx + hw - 2).append(',').append(hy + 3)
                    .append(" L").append(cx).append(',').append(hy + 26).append(" Z\" fill=\"#1e293b\"/>");
            } else {
                // Sasuke Uchiha: dark spiky duckbutt hair
                svg.append("<polygon points=\"").append(cx - hw - 10).append(',').append(hy + 2).append(' ').append(cx - hw).append(',').append(hy - 34)
                    .append(' ').append(cx).append(',').append(hy - 28).append(' ').append(cx + hw).append(',').append(hy - 34)
                    .append(' ').append(cx + hw + 10).append(',').append(hy + 2).append("\" fill=\"#090d16\" stroke=\"#1e293b\" stroke-width=\"1.6\"/>");
            }
        } else if ("deathnote".equals(universe)) {
            if (role == CharacterRole.VILLAIN) {
                // Light Yagami: chestnut brown hair
                svg.append("<path d=\"M").append(cx - hw - 4).append(',').append(hy + 2).append(" Q").append(cx).append(',').append(hy - 34)
                    .append(' ').append(cx + hw + 4).append(',').append(hy + 2).append("\" fill=\"#78350f\" stroke=\"#1c1917\" stroke-width=\"1.6\"/>");
            } else if (role == CharacterRole.MENTOR) {
                // Ryuk spiky wild hair + white grin
                svg.append("<polygon points=\"").append(cx - hw - 6).append(',').append(hy - 4).append(' ').append(cx - 12).append(',').append(hy - 40)
                    .append(' ').append(cx + 6).append(',').append(hy - 42).append(' ').append(cx + hw + 6).append(',').append(hy - 4).append("\" fill=\"#09090b\"/>");
                svg.append("<path d=\"M").append(cx - 12).append(',').append(hy + 12).append(" Q").append(cx).append(',').append(hy + 18)
                    .append(' ').append(cx + 12).append(',').append(hy + 12).append("\" fill=\"none\" stroke=\"#f8fafc\" stroke-width=\"2\"/>");
            } else {
                // L Lawliet messy black hair & under-eye shadow
                svg.append("<polygon points=\"").append(cx - hw - 6).append(',').append(hy + 4).append(' ').append(cx - hw + 2).append(',').append(hy - 32)
                    .append(' ').append(cx).append(',').append(hy - 24).append(' ').append(cx + hw - 2).append(',').append(hy - 30)
                    .append(' ').append(cx + hw + 6).append(',').append(hy + 4).append("\" fill=\"#09090b\"/>");
                svg.append("<ellipse cx=\"").append(cx - 9).append("\" cy=\"").append(hy - 2).append("\" rx=\"6\" ry=\"4\" fill=\"#52525b\" opacity=\"0.55\"/>");
                svg.append("<ellipse cx=\"").append(cx + 9).append("\" cy=\"").append(hy - 2).append("\" rx=\"6\" ry=\"4\" fill=\"#52525b\" opacity=\"0.55\"/>");
            }
        } else if ("onepiece".equals(universe)) {
            if (role == CharacterRole.HERO) {
                svg.append("<ellipse cx=\"").append(cx).append("\" cy=\"").append(hy - 14).append("\" rx=\"").append(hw + 18)
                    .append("\" ry=\"7\" fill=\"#facc15\" stroke=\"#713f12\" stroke-width=\"2\"/>");
                svg.append("<path d=\"M").append(cx - hw + 2).append(',').append(hy - 15).append(" Q").append(cx).append(',').append(hy - 38)
                    .append(' ').append(cx + hw - 2).append(',').append(hy - 15).append(" Z\" fill=\"#fde047\" stroke=\"#713f12\" stroke-width=\"2\"/>");
                svg.append("<rect x=\"").append(cx - hw + 3).append("\" y=\"").append(hy - 19).append("\" width=\"").append((hw - 3) * 2).append("\" height=\"5\" fill=\"#dc2626\"/>");
            } else {
                String hair = role == CharacterRole.MENTOR ? "#15803d" : "#09090b";
                svg.append("<path d=\"M").append(cx - hw - 5).append(',').append(hy + 4).append(" Q").append(cx).append(',').append(hy - 34)
                    .append(' ').append(cx + hw + 5).append(',').append(hy + 4).append("\" fill=\"").append(hair).append("\"/>");
            }
        } else if ("baahubali".equals(universe)) {
            if (role == CharacterRole.MENTOR) {
                // Kattappa bald head + tilak + white beard
                svg.append("<rect x=\"").append(cx - 2).append("\" y=\"").append(hy - 10).append("\" width=\"4\" height=\"7\" fill=\"#dc2626\"/>");
                svg.append("<path d=\"M").append(cx - hw + 4).append(',').append(hy + 6).append(" L").append(cx + hw - 4).append(',').append(hy + 6)
                    .append(" L").append(cx).append(',').append(hy + 29).append(" Z\" fill=\"#cbd5e1\" stroke=\"#475569\" stroke-width=\"1.2\"/>");
            } else {
                // Baahubali or Bhallaladeva royal crown, dark wavy hair & beard
                svg.append("<path d=\"M").append(cx - hw - 7).append(',').append(hy + 10)
                    .append(" Q").append(cx).append(',').append(hy - 36).append(' ').append(cx + hw + 7).append(',').append(hy + 10)
                    .append(" L").append(cx + hw).append(',').append(hy - 12).append(" L").append(cx - hw).append(',').append(hy - 12).append(" Z\" fill=\"#110c08\"/>");
                svg.append("<polygon points=\"").append(cx - hw).append(',').append(hy - 12).append(' ').append(cx).append(',').append(hy - 30)
                    .append(' ').append(cx + hw).append(',').append(hy - 12).append("\" fill=\"url(#gold_").append(uid).append(")\" stroke=\"#451a03\"/>");
                svg.append("<rect x=\"").append(cx - 2).append("\" y=\"").append(hy - 9).append("\" width=\"4\" height=\"6\" fill=\"#dc2626\"/>");
                svg.append("<path d=\"M").append(cx - hw + 4).append(',').append(hy + 6).append(" L").append(cx + hw - 4).append(',').append(hy + 6)
                    .append(" L").append(cx).append(',').append(hy + 27).append(" Z\" fill=\"#1c1917\"/>");
            }
        } else if ("avengers".equals(universe) && role == CharacterRole.HERO) {
            svg.append("<path d=\"M").append(cx - hw + 3).append(',').append(hy - 10).append(" L").append(cx + hw - 3).append(',').append(hy - 10)
                .append(" L").append(cx + hw - 6).append(',').append(hy + 18).append(" L").append(cx - hw + 6).append(',').append(hy + 18)
                .append(" Z\" fill=\"#facc15\" stroke=\"#991b1b\" stroke-width=\"2\"/>");
        } else if ("pushpa_jawan".equals(universe)) {
            svg.append("<path d=\"M").append(cx - hw - 9).append(',').append(hy + 6)
                .append(" Q").append(cx - 12).append(',').append(hy - 38).append(' ').append(cx).append(',').append(hy - 26)
                .append(" Q").append(cx + 12).append(',').append(hy - 38).append(' ').append(cx + hw + 9).append(',').append(hy + 6)
                .append("\" fill=\"#1c1917\"/>");
            svg.append("<path d=\"M").append(cx - hw + 3).append(',').append(hy + 5).append(" L").append(cx + hw - 3).append(',').append(hy + 5)
                .append(" L").append(cx).append(',').append(hy + 28).append(" Z\" fill=\"#1c1917\"/>");
        } else {
            svg.append("<path d=\"M").append(cx - hw - 6).append(',').append(hy + 10)
                .append(" Q").append(cx).append(',').append(hy - 34).append(' ').append(cx + hw + 6).append(',').append(hy + 10)
                .append("\" fill=\"#110c08\"/>");
        }

        // Sharp Eyes / Sunglasses
        if ("matrix".equals(universe) || "kgf".equals(universe)) {
            svg.append("<rect x=\"").append(cx - 15).append("\" y=\"").append(hy - 6).append("\" width=\"12\" height=\"6\" rx=\"1\" fill=\"#09090b\" stroke=\"").append(p.accent()).append("\"/>");
            svg.append("<rect x=\"").append(cx + 3).append("\" y=\"").append(hy - 6).append("\" width=\"12\" height=\"6\" rx=\"1\" fill=\"#09090b\" stroke=\"").append(p.accent()).append("\"/>");
        } else {
            String eyeGlow = "sololeveling".equals(universe) ? "#38bdf8"
                : ("deathnote".equals(universe) && role != CharacterRole.HERO ? "#ef4444"
                : ("naruto".equals(universe) && role != CharacterRole.HERO ? "#ef4444"
                : ("avengers".equals(universe) ? "#7dd3fc" : "#ffffff")));
            svg.append("<polygon points=\"").append(cx - 13).append(',').append(hy - 6).append(' ')
                .append(cx - 4).append(',').append(hy - 4).append(' ').append(cx - 6).append(',').append(hy - 1)
                .append(' ').append(cx - 13).append(',').append(hy - 2).append("\" fill=\"").append(eyeGlow).append("\"/>");
            svg.append("<polygon points=\"").append(cx + 13).append(',').append(hy - 6).append(' ')
                .append(cx + 4).append(',').append(hy - 4).append(' ').append(cx + 6).append(',').append(hy - 1)
                .append(' ').append(cx + 13).append(',').append(hy - 2).append("\" fill=\"").append(eyeGlow).append("\"/>");
        }
    }

    public CharacterRole resolveRole(String characterName) {
        if (characterName == null || characterName.isBlank()) {
            return CharacterRole.HERO;
        }
        String lower = characterName.toLowerCase(Locale.ROOT);
        if (lower.contains("bhallaladeva") || lower.contains("sasuke") || lower.contains("light")
            || lower.contains("kira") || lower.contains("goblin") || lower.contains("ultron")
            || lower.contains("blackbeard") || lower.contains("garuda") || lower.contains("scott")
            || lower.contains("manas") || lower.contains("bhanwar") || lower.contains("chatur")
            || lower.contains("smith") || lower.contains("mann") || lower.contains("mal")
            || lower.contains("statue") || lower.contains("muzan") || lower.contains("colossal")
            || lower.contains("bug") || lower.contains("glitch") || lower.contains("anomaly")
            || lower.contains("threat") || lower.contains("rival")) {
            return CharacterRole.VILLAIN;
        }
        if (lower.contains("kattappa") || lower.contains("sivagami") || lower.contains("kakashi")
            || lower.contains("ryuk") || lower.contains("near") || lower.contains("mj")
            || lower.contains("ned") || lower.contains("strange") || lower.contains("zoro")
            || lower.contains("nami") || lower.contains("steve") || lower.contains("bheem")
            || lower.contains("inayat") || lower.contains("ashwatthama") || lower.contains("keshava")
            || lower.contains("farhan") || lower.contains("raju") || lower.contains("morpheus")
            || lower.contains("trinity") || lower.contains("tars") || lower.contains("murph")
            || lower.contains("arthur") || lower.contains("ariadne") || lower.contains("igris")
            || lower.contains("rengoku") || lower.contains("nezuko") || lower.contains("erwin")) {
            return CharacterRole.MENTOR;
        }
        return CharacterRole.HERO;
    }

    private String skinTone(String universe, CharacterRole role) {
        if ("spiderman".equals(universe) && role == CharacterRole.HERO) return "#dc2626";
        if ("deathnote".equals(universe) && role == CharacterRole.MENTOR) return "#a1a1aa";
        return switch (universe) {
            case "naruto", "onepiece", "sololeveling", "deathnote", "demonslayer" -> "#fde4cf";
            case "baahubali", "rrr", "kgf", "kalki", "pushpa_jawan", "three_idiots" -> "#d69e6e";
            default -> "#eab691";
        };
    }

    private String costumeColor(String universe, CharacterRole role) {
        boolean hero = role == CharacterRole.HERO;
        boolean villain = role == CharacterRole.VILLAIN;
        return switch (universe) {
            case "naruto" -> hero ? "#ea580c" : (villain ? "#1e1b4b" : "#14532d");
            case "onepiece" -> hero ? "#b91c1c" : (villain ? "#09090b" : "#15803d");
            case "spiderman" -> hero ? "#b91c1c" : (villain ? "#15803d" : "#1e3a8a");
            case "avengers" -> hero ? "#b91c1c" : (villain ? "#334155" : "#1d4ed8");
            case "baahubali" -> hero ? "#92400e" : (villain ? "#1c1917" : "#334155");
            case "deathnote" -> hero ? "#f8fafc" : (villain ? "#78350f" : "#09090b");
            case "pushpa_jawan" -> hero ? "#b45309" : "#334155";
            case "demonslayer" -> hero ? "#047857" : "#450a0a";
            case "aot" -> "#15803d";
            default -> "#18181b";
        };
    }

    private void drawWorldBackdrop(StringBuilder svg, int w, int h, GenrePalette p, String universe, boolean isMovie, String uid) {
        int horizonY = (int) (h * 0.74);
        switch (universe) {
            case "naruto", "demonslayer" -> {
                svg.append("<path d=\"M0,").append(h)
                    .append(" L0,").append(horizonY - 50).append(" L80,").append(horizonY - 108)
                    .append(" L170,").append(horizonY - 62).append(" L255,").append(horizonY - 122)
                    .append(" L360,").append(horizonY - 55).append(" L").append(w - 130).append(",").append(horizonY - 96)
                    .append(" L").append(w).append(",").append(horizonY - 45).append(" L").append(w).append(",").append(h)
                    .append(" Z\" fill=\"").append(p.stone()).append("\" fill-opacity=\"0.82\"/>");
                svg.append("<polygon points=\"40,").append(horizonY - 65).append(" 130,").append(horizonY - 65)
                    .append(" 115,").append(horizonY - 88).append(" 55,").append(horizonY - 88).append("\" fill=\"#110c08\"/>");
            }
            case "onepiece" -> {
                svg.append("<circle cx=\"").append(w / 2).append("\" cy=\"").append(horizonY - 24)
                    .append("\" r=\"58\" fill=\"#fef08a\" opacity=\"0.38\"/>");
                svg.append("<line x1=\"").append(w - 95).append("\" y1=\"").append(horizonY + 12)
                    .append("\" x2=\"").append(w - 95).append("\" y2=\"").append(horizonY - 115)
                    .append("\" stroke=\"#1c1005\" stroke-width=\"4\"/>");
                svg.append("<path d=\"M").append(w - 95).append(",").append(horizonY - 108)
                    .append(" Q").append(w - 35).append(",").append(horizonY - 75)
                    .append(" ").append(w - 95).append(",").append(horizonY - 35).append(" Z\" fill=\"#f8fafc\" opacity=\"0.82\"/>");
            }
            case "sololeveling", "matrix", "kalki", "avengers", "spiderman" -> {
                svg.append("<path d=\"M0,").append(h)
                    .append(" L0,").append(h - 140).append(" L52,").append(h - 140).append(" L64,").append(h - 215)
                    .append(" L110,").append(h - 215).append(" L122,").append(h - 130).append(" L210,").append(h - 130)
                    .append(" L230,").append(h - 235).append(" L265,").append(h - 235).append(" L278,").append(h - 155)
                    .append(" L").append(w - 170).append(",").append(h - 155).append(" L").append(w - 150).append(",").append(h - 220)
                    .append(" L").append(w - 90).append(",").append(h - 220).append(" L").append(w - 75).append(",").append(h - 138)
                    .append(" L").append(w).append(",").append(h - 165).append(" L").append(w).append(",").append(h)
                    .append(" Z\" fill=\"").append(p.stone()).append("\" fill-opacity=\"0.85\"/>");
                if ("spiderman".equals(universe)) {
                    svg.append("<path d=\"M0,0 L120,70 M0,0 L70,120 M0,0 L140,20 M35,60 Q65,55 85,20\" stroke=\"#e2e8f0\" stroke-width=\"1.6\" opacity=\"0.42\" fill=\"none\"/>");
                }
            }
            case "deathnote" -> {
                svg.append("<circle cx=\"").append(w / 2).append("\" cy=\"82\" r=\"46\" fill=\"#fee2e2\" opacity=\"0.3\"/>");
                svg.append("<path d=\"M0,").append(h).append(" L0,").append(horizonY - 95).append(" L45,").append(horizonY - 150)
                    .append(" L90,").append(horizonY - 95).append(" L160,").append(horizonY - 50).append(" L").append(w - 110).append(",").append(horizonY - 50)
                    .append(" L").append(w - 60).append(",").append(horizonY - 145).append(" L").append(w).append(",").append(horizonY - 85)
                    .append(" L").append(w).append(",").append(h).append(" Z\" fill=\"#09090b\" opacity=\"0.85\"/>");
            }
            case "interstellar" -> {
                for (int s = 0; s < 14; s++) {
                    int sx = (s * 47 + 30) % w;
                    int sy = (s * 29 + 18) % (horizonY - 20);
                    svg.append("<circle cx=\"").append(sx).append("\" cy=\"").append(sy).append("\" r=\"").append((s % 2) + 1)
                        .append("\" fill=\"#f8fafc\" opacity=\"0.75\"/>");
                }
            }
            case "rrr" -> {
                svg.append("<rect x=\"0\" y=\"").append(horizonY - 68).append("\" width=\"").append(w).append("\" height=\"10\" fill=\"#0f172a\"/>");
                for (int bx = 20; bx < w; bx += 90) {
                    svg.append("<path d=\"M").append(bx).append(',').append(horizonY - 68)
                        .append(" L").append(bx + 45).append(',').append(horizonY - 122)
                        .append(" L").append(bx + 90).append(',').append(horizonY - 68)
                        .append("\" fill=\"none\" stroke=\"#fb923c\" stroke-width=\"4\"/>");
                    svg.append("<rect x=\"").append(bx + 40).append("\" y=\"").append(horizonY - 58)
                        .append("\" width=\"12\" height=\"60\" fill=\"#1e293b\"/>");
                }
            }
            case "kgf" -> {
                svg.append("<path d=\"M0,").append(h).append(" L0,").append(horizonY - 85)
                    .append(" L110,").append(horizonY - 85).append(" L135,").append(horizonY - 45)
                    .append(" L").append(w - 150).append(",").append(horizonY - 45).append(" L").append(w - 120).append(",").append(horizonY - 95)
                    .append(" L").append(w).append(",").append(horizonY - 95).append(" L").append(w).append(",").append(h).append(" Z\" fill=\"#1c1917\" opacity=\"0.88\"/>");
                for (int g = 0; g < 3; g++) {
                    svg.append("<rect x=\"").append(w / 2 - 48 + g * 34).append("\" y=\"").append(horizonY - 28)
                        .append("\" width=\"28\" height=\"16\" rx=\"2\" fill=\"url(#gold_").append(uid).append(")\" stroke=\"#451a03\"/>");
                }
            }
            case "three_idiots" -> {
                for (int ax = 30; ax < w - 60; ax += 110) {
                    svg.append("<path d=\"M").append(ax).append(',').append(horizonY)
                        .append(" L").append(ax).append(',').append(horizonY - 85)
                        .append(" Q").append(ax + 40).append(',').append(horizonY - 120).append(' ').append(ax + 80).append(',').append(horizonY - 85)
                        .append(" L").append(ax + 80).append(',').append(horizonY).append("\" fill=\"none\" stroke=\"#e2e8f0\" stroke-width=\"4\" opacity=\"0.5\"/>");
                }
            }
            case "inception" -> {
                for (int ix = 15; ix < w - 40; ix += 78) {
                    int bh = 55 + ((ix * 13) % 45);
                    svg.append("<rect x=\"").append(ix).append("\" y=\"0\" width=\"42\" height=\"").append(bh)
                        .append("\" fill=\"#0f172a\" fill-opacity=\"0.7\" stroke=\"#fbbf24\" stroke-width=\"1.2\"/>");
                }
            }
            case "aot" -> {
                svg.append("<rect x=\"0\" y=\"").append(horizonY - 96).append("\" width=\"").append(w)
                    .append("\" height=\"96\" fill=\"#292524\" stroke=\"#1c1917\" stroke-width=\"3\"/>");
                svg.append("<circle cx=\"").append(w / 2).append("\" cy=\"").append(horizonY - 118)
                    .append("\" r=\"32\" fill=\"#7f1d1d\" opacity=\"0.78\"/>");
            }
            case "pushpa_jawan" -> {
                svg.append("<polygon points=\"60,").append(h).append(" 180,0 245,0\" fill=\"#fbbf24\" opacity=\"0.14\"/>");
                svg.append("<polygon points=\"").append(w - 60).append(',').append(h).append(' ').append(w - 220).append(",0 ").append(w - 155).append(",0\" fill=\"#ef4444\" opacity=\"0.14\"/>");
            }
            default -> {
                svg.append("<path d=\"M0,").append(h)
                    .append(" L0,").append(horizonY - 58)
                    .append(" L36,").append(horizonY - 58).append(" L36,").append(horizonY - 78).append(" L64,").append(horizonY - 78).append(" L64,").append(horizonY - 58)
                    .append(" L115,").append(horizonY - 58).append(" L128,").append(horizonY - 125).append(" L185,").append(horizonY - 125).append(" L198,").append(horizonY - 64)
                    .append(" L290,").append(horizonY - 38).append(" L").append(w - 170).append(",").append(horizonY - 52)
                    .append(" L").append(w - 135).append(",").append(horizonY - 118).append(" L").append(w - 62).append(",").append(horizonY - 118)
                    .append(" L").append(w - 46).append(",").append(horizonY - 58).append(" L").append(w).append(",").append(horizonY - 68)
                    .append(" L").append(w).append(",").append(h).append(" Z\" fill=\"").append(p.stone()).append("\" fill-opacity=\"0.78\"/>");
                svg.append("<polygon points=\"152,").append(horizonY - 155).append(" 192,").append(horizonY - 146)
                    .append(" 152,").append(horizonY - 137).append("\" fill=\"").append(p.secondary()).append("\"/>");
                svg.append("<line x1=\"152\" y1=\"").append(horizonY - 125).append("\" x2=\"152\" y2=\"").append(horizonY - 158)
                    .append("\" stroke=\"#110c08\" stroke-width=\"2.5\"/>");
            }
        }
        svg.append("<rect x=\"0\" y=\"").append(horizonY).append("\" width=\"").append(w).append("\" height=\"").append(h - horizonY)
            .append("\" fill=\"#0d0907\" fill-opacity=\"").append(isMovie ? "0.58" : "0.26").append("\"/>");
    }

    private void drawAnimatedUniverseEffects(StringBuilder svg, int w, int h, GenrePalette p, String universe, String uid) {
        switch (universe) {
            case "naruto" -> {
                int rx = (int) (w * 0.52);
                int ry = (int) (h * 0.44);
                svg.append("<g transform=\"translate(").append(rx).append(',').append(ry).append(")\">");
                svg.append("<circle r=\"36\" fill=\"#38bdf8\" opacity=\"0.24\">")
                    .append("<animate attributeName=\"r\" values=\"30;40;30\" dur=\"2.2s\" repeatCount=\"indefinite\"/>")
                    .append("</circle>");
                svg.append("<g><animateTransform attributeName=\"transform\" type=\"rotate\" from=\"0\" to=\"360\" dur=\"3s\" repeatCount=\"indefinite\"/>");
                svg.append("<circle r=\"28\" fill=\"none\" stroke=\"#7dd3fc\" stroke-width=\"3\" stroke-dasharray=\"18 8\"/>");
                svg.append("<circle r=\"18\" fill=\"none\" stroke=\"#ffffff\" stroke-width=\"2\" stroke-dasharray=\"10 6\"/>");
                svg.append("</g></g>");
            }
            case "onepiece" -> {
                int wy = (int) (h * 0.78);
                svg.append("<g opacity=\"0.72\">");
                svg.append("<path d=\"M-60,").append(wy).append(" Q60,").append(wy - 22).append(" 180,").append(wy)
                    .append(" T420,").append(wy).append(" T700,").append(wy).append(" L700,").append(h).append(" L-60,").append(h)
                    .append(" Z\" fill=\"#0284c7\">")
                    .append("<animateTransform attributeName=\"transform\" type=\"translate\" values=\"0 0;36 0;0 0\" dur=\"3.2s\" repeatCount=\"indefinite\"/>")
                    .append("</path></g>");
            }
            case "sololeveling" -> {
                svg.append("<rect x=\"").append(w - 155).append("\" y=\"22\" width=\"136\" height=\"64\" rx=\"4\" fill=\"#090d16\" fill-opacity=\"0.78\" stroke=\"#22d3ee\" stroke-width=\"2\">")
                    .append("<animate attributeName=\"opacity\" values=\"0.55;1;0.55\" dur=\"2s\" repeatCount=\"indefinite\"/>")
                    .append("</rect>");
                svg.append("<text x=\"").append(w - 87).append("\" y=\"44\" text-anchor=\"middle\" fill=\"#67e8f9\" font-family=\"monospace\" font-weight=\"700\" font-size=\"11\">[ SYSTEM ]</text>");
                svg.append("<text x=\"").append(w - 87).append("\" y=\"66\" text-anchor=\"middle\" fill=\"#c084fc\" font-family=\"monospace\" font-weight=\"700\" font-size=\"12\">ARISE</text>");
                drawRisingSparks(svg, w, h, "#a855f7");
            }
            case "deathnote" -> {
                svg.append("<circle cx=\"").append(w / 2).append("\" cy=\"82\" r=\"46\" fill=\"none\" stroke=\"#ef4444\" stroke-width=\"2.5\">")
                    .append("<animate attributeName=\"r\" values=\"44;56;44\" dur=\"2.6s\" repeatCount=\"indefinite\"/>")
                    .append("<animate attributeName=\"opacity\" values=\"0.8;0.2;0.8\" dur=\"2.6s\" repeatCount=\"indefinite\"/>")
                    .append("</circle>");
            }
            case "demonslayer" -> {
                svg.append("<path d=\"M20,").append((int) (h * 0.7)).append(" Q").append(w / 2).append(',').append((int) (h * 0.15))
                    .append(' ').append(w - 20).append(',').append((int) (h * 0.52))
                    .append("\" fill=\"none\" stroke=\"").append(p.accent()).append("\" stroke-width=\"8\" stroke-linecap=\"round\" stroke-dasharray=\"32 16\" opacity=\"0.85\">")
                    .append("<animate attributeName=\"stroke-dashoffset\" from=\"96\" to=\"0\" dur=\"1.4s\" repeatCount=\"indefinite\"/>")
                    .append("</path>");
            }
            case "matrix", "kalki" -> {
                for (int k = 0; k < 6; k++) {
                    int x = 60 + k * ((w - 100) / 6);
                    svg.append("<rect x=\"").append(x).append("\" y=\"-30\" width=\"3\" height=\"42\" rx=\"1.5\" fill=\"").append(p.accent()).append("\" opacity=\"0.62\">")
                        .append("<animate attributeName=\"y\" from=\"-40\" to=\"").append(h + 20).append("\" dur=\"")
                        .append(1.8 + (k % 3) * 0.6).append("s\" repeatCount=\"indefinite\"/>")
                        .append("</rect>");
                }
            }
            case "avengers" -> {
                int hx = w / 2;
                int hy = (int) (h * 0.42);
                svg.append("<g transform=\"translate(").append(hx).append(',').append(hy).append(")\" opacity=\"0.65\">");
                svg.append("<g><animateTransform attributeName=\"transform\" type=\"rotate\" from=\"0\" to=\"360\" dur=\"6s\" repeatCount=\"indefinite\"/>");
                svg.append("<circle r=\"62\" fill=\"none\" stroke=\"#38bdf8\" stroke-width=\"2\" stroke-dasharray=\"22 10\"/>");
                svg.append("</g><circle r=\"22\" fill=\"#e0f2fe\" opacity=\"0.55\">")
                    .append("<animate attributeName=\"r\" values=\"18;25;18\" dur=\"1.8s\" repeatCount=\"indefinite\"/>")
                    .append("</circle></g>");
            }
            case "spiderman" -> {
                svg.append("<path d=\"M40,").append((int) (h * 0.65)).append(" Q").append(w / 2).append(',').append((int) (h * 0.22))
                    .append(' ').append(w - 30).append(",28\" fill=\"none\" stroke=\"#f8fafc\" stroke-width=\"3\" stroke-dasharray=\"18 8\" opacity=\"0.85\">")
                    .append("<animate attributeName=\"stroke-dashoffset\" from=\"52\" to=\"0\" dur=\"1.4s\" repeatCount=\"indefinite\"/>")
                    .append("</path>");
                svg.append("<circle cx=\"").append(w - 78).append("\" cy=\"72\" r=\"30\" fill=\"none\" stroke=\"#f59e0b\" stroke-width=\"3\" stroke-dasharray=\"12 6\" opacity=\"0.7\">")
                    .append("<animateTransform attributeName=\"transform\" type=\"rotate\" from=\"0 ").append(w - 78).append(" 72\" to=\"360 ").append(w - 78).append(" 72\" dur=\"5s\" repeatCount=\"indefinite\"/>")
                    .append("</circle>");
            }
            case "interstellar" -> {
                int bx = w / 2;
                int by = (int) (h * 0.36);
                svg.append("<g transform=\"translate(").append(bx).append(',').append(by).append(")\">");
                svg.append("<g><animateTransform attributeName=\"transform\" type=\"rotate\" from=\"0\" to=\"360\" dur=\"8s\" repeatCount=\"indefinite\"/>");
                svg.append("<ellipse rx=\"92\" ry=\"24\" fill=\"none\" stroke=\"#fbbf24\" stroke-width=\"5\" opacity=\"0.8\"/>");
                svg.append("</g><circle r=\"32\" fill=\"#020617\" stroke=\"#fef08a\" stroke-width=\"3\"/></g>");
            }
            case "rrr" -> {
                drawRisingSparks(svg, w / 2, h, "#fb923c");
                drawRisingSparks(svg, w, h, "#38bdf8");
            }
            default -> drawRisingSparks(svg, w, h, p.accent());
        }
    }

    private void drawRisingSparks(StringBuilder svg, int w, int h, String color) {
        for (int i = 0; i < 6; i++) {
            int cx = 45 + (i * (w / 6)) % (w - 40);
            String dur = (2.1 + (i % 3) * 0.7) + "s";
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(h - 10).append("\" r=\"").append(2 + (i % 2))
                .append("\" fill=\"").append(color).append("\" opacity=\"0.85\">")
                .append("<animate attributeName=\"cy\" from=\"").append(h - 12).append("\" to=\"18\" dur=\"").append(dur).append("\" repeatCount=\"indefinite\"/>")
                .append("<animate attributeName=\"opacity\" values=\"0.9;0.1\" dur=\"").append(dur).append("\" repeatCount=\"indefinite\"/>")
                .append("</circle>");
        }
    }

    private void drawPowerArtifactStack(StringBuilder svg, int cx, int baseY, int count, String universe, GenrePalette p, String uid) {
        String fill = ("baahubali".equals(universe) || "kgf".equals(universe) || "onepiece".equals(universe))
            ? "url(#gold_" + uid + ")"
            : p.stone();
        for (int i = 0; i < count; i++) {
            int y = baseY - (i * 16);
            svg.append("<ellipse cx=\"").append(cx).append("\" cy=\"").append(y)
                .append("\" rx=\"52\" ry=\"14\" fill=\"").append(fill)
                .append("\" stroke=\"").append(p.accent()).append("\" stroke-width=\"2\"/>");
        }
    }

    private void drawPowerArtifact(StringBuilder svg, int cx, int cy, int r, String universe, GenrePalette p, String uid) {
        if ("naruto".equals(universe) || "avengers".equals(universe) || "sololeveling".equals(universe) || "spiderman".equals(universe)) {
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy).append("\" r=\"").append(r)
                .append("\" fill=\"").append(p.accent()).append("\" fill-opacity=\"0.28\" stroke=\"#ffffff\" stroke-width=\"2.5\"/>");
            svg.append("<polygon points=\"")
                .append(cx).append(',').append(cy - (int) (r * 0.55)).append(' ')
                .append(cx + (int) (r * 0.45)).append(',').append(cy).append(' ')
                .append(cx).append(',').append(cy + (int) (r * 0.55)).append(' ')
                .append(cx - (int) (r * 0.45)).append(',').append(cy)
                .append("\" fill=\"#e0f2fe\" stroke=\"").append(p.accent()).append("\" stroke-width=\"2\"/>");
        } else {
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy).append("\" r=\"").append(r)
                .append("\" fill=\"url(#gold_").append(uid).append(")\" stroke=\"#2b180b\" stroke-width=\"3\"/>");
            svg.append("<polygon points=\"")
                .append(cx).append(',').append(cy - (int) (r * 0.42)).append(' ')
                .append(cx + (int) (r * 0.32)).append(',').append(cy).append(' ')
                .append(cx).append(',').append(cy + (int) (r * 0.42)).append(' ')
                .append(cx - (int) (r * 0.32)).append(',').append(cy)
                .append("\" fill=\"#fef08a\" stroke=\"#451a03\" stroke-width=\"1.8\"/>");
        }
    }

    public String normalizeUniverse(String storyUniverse, String genre, boolean isMovie) {
        if (storyUniverse != null && !storyUniverse.isBlank() && !"auto".equalsIgnoreCase(storyUniverse.trim())) {
            return storyUniverse.trim().toLowerCase(Locale.ROOT);
        }
        return switch (genre == null ? "" : genre.toLowerCase(Locale.ROOT)) {
            case "fantasy_quest" -> isMovie ? "baahubali" : "aot";
            case "cyberpunk_scifi" -> isMovie ? "matrix" : "sololeveling";
            case "detective_noir" -> isMovie ? "inception" : "deathnote";
            case "space_opera" -> isMovie ? "interstellar" : "sololeveling";
            case "slice_of_life" -> isMovie ? "three_idiots" : "onepiece";
            default -> isMovie ? "baahubali" : "naruto";
        };
    }

    public String visualStyleForUniverse(String universe) {
        if (universe == null) {
            return "indian_graphic_novel";
        }
        return switch (universe.trim().toLowerCase(Locale.ROOT)) {
            case "baahubali", "rrr", "kgf", "kalki", "pushpa_jawan", "three_idiots" -> "indian_graphic_novel";
            case "spiderman", "avengers", "matrix", "interstellar", "inception" -> "western_comic";
            default -> "anime_manga";
        };
    }

    private GenrePalette paletteForUniverse(String universe, boolean isMovie) {
        return switch (universe) {
            case "naruto" -> new GenrePalette("#7c2d12", "#ea580c", "#1c1917", "#38bdf8", "#f97316", "#f8fafc", "#431407");
            case "onepiece" -> new GenrePalette("#0369a1", "#f59e0b", "#0c4a6e", "#facc15", "#dc2626", "#f8fafc", "#1e293b");
            case "sololeveling" -> new GenrePalette("#090d16", "#311042", "#020617", "#22d3ee", "#a855f7", "#e2e8f0", "#1e1b4b");
            case "deathnote" -> new GenrePalette("#09090b", "#27272a", "#000000", "#ef4444", "#b91c1c", "#fafafa", "#18181b");
            case "demonslayer" -> new GenrePalette("#064e3b", "#047857", "#0f172a", "#38bdf8", "#e11d48", "#f8fafc", "#022c22");
            case "aot" -> new GenrePalette("#3f2e21", "#78350f", "#1c1917", "#fbbf24", "#15803d", "#fef3c7", "#292524");
            case "rrr" -> new GenrePalette("#0c4a6e", "#c2410c", "#1c1917", "#fb923c", "#38bdf8", "#f8fafc", "#1e293b");
            case "kgf" -> new GenrePalette("#1c1917", "#78350f", "#090706", "#facc15", "#d97706", "#fef08a", "#292524");
            case "kalki", "matrix" -> new GenrePalette("#022c22", "#064e3b", "#020617", "#34d399", "#06b6d4", "#d1fae5", "#0f172a");
            case "spiderman" -> new GenrePalette("#1e3a8a", "#991b1b", "#090d16", "#f8fafc", "#2563eb", "#f8fafc", "#172554");
            case "avengers" -> new GenrePalette("#0f172a", "#450a0a", "#090d16", "#38bdf8", "#dc2626", "#f8fafc", "#1e293b");
            case "interstellar" -> new GenrePalette("#020617", "#0f172a", "#000000", "#fbbf24", "#38bdf8", "#f8fafc", "#1e293b");
            case "three_idiots" -> new GenrePalette("#1e3a8a", "#0284c7", "#0f172a", "#facc15", "#e11d48", "#f8fafc", "#1e293b");
            default -> isMovie
                ? new GenrePalette("#1e3a5f", "#b45309", "#2b180b", "#fbbf24", "#b91c1c", "#fef3c7", "#452712")
                : new GenrePalette("#ffedd5", "#fed7aa", "#431407", "#e11d48", "#2563eb", "#111827", "#3f1d28");
        };
    }

    public static String escapeXml(String input) {
        if (input == null) return "";
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }
}
