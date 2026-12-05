package com.codecomic.service;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generates rich, XSS-safe, multi-layered & ANIMATED SVG manga/movie panel artwork
 * using pure Java vector geometry and SMIL animations across Indian Cinema (Baahubali, RRR, KGF,
 * Kalki, Pushpa/Jawan, 3 Idiots), Hollywood (Avengers, Matrix, Interstellar, Inception), and Anime Legends
 * (Naruto, One Piece, Solo Leveling, Death Note, Demon Slayer, Attack on Titan).
 */
@Service
public class ComicSvgArtRenderer {

    private static final AtomicInteger SVG_SEQ = new AtomicInteger(0);

    public record GenrePalette(String bgTop, String bgMid, String bgBottom, String accent, String secondary, String ink, String stone) {}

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
        boolean isMovie = "movie_comic".equalsIgnoreCase(storyFormat);
        boolean isWideBanner = panelNumber == 1 || panelNumber == 6;
        String universe = normalizeUniverse(storyUniverse, favoriteGenre, isMovie);
        GenrePalette palette = paletteForUniverse(universe, isMovie);

        int width = isWideBanner ? 640 : (isMovie ? 540 : 520);
        int height = isWideBanner ? 360 : 340;
        String uid = "p" + panelNumber + "_" + SVG_SEQ.incrementAndGet();

        StringBuilder svg = new StringBuilder(5200);
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ").append(width).append(' ').append(height)
            .append("\" preserveAspectRatio=\"xMidYMid slice\" role=\"img\" aria-label=\"Panel ").append(panelNumber).append(" animated artwork\">");

        svg.append("<defs>");
        svg.append("<linearGradient id=\"sky_").append(uid).append("\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">")
            .append("<stop offset=\"0%\" stop-color=\"").append(palette.bgTop()).append("\"/>")
            .append("<stop offset=\"55%\" stop-color=\"").append(palette.bgMid()).append("\"/>")
            .append("<stop offset=\"100%\" stop-color=\"").append(palette.bgBottom()).append("\"/>")
            .append("</linearGradient>");
        svg.append("<radialGradient id=\"glow_").append(uid).append("\" cx=\"52%\" cy=\"42%\" r=\"60%\">")
            .append("<stop offset=\"0%\" stop-color=\"").append(palette.accent()).append("\" stop-opacity=\"0.46\"/>")
            .append("<stop offset=\"100%\" stop-color=\"").append(palette.bgBottom()).append("\" stop-opacity=\"0\"/>")
            .append("</radialGradient>");
        svg.append("<linearGradient id=\"gold_").append(uid).append("\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">")
            .append("<stop offset=\"0%\" stop-color=\"#fef08a\"/>")
            .append("<stop offset=\"50%\" stop-color=\"#eab308\"/>")
            .append("<stop offset=\"100%\" stop-color=\"#92400e\"/>")
            .append("</linearGradient>");
        svg.append("<pattern id=\"dots_").append(uid).append("\" width=\"9\" height=\"9\" patternUnits=\"userSpaceOnUse\">")
            .append("<circle cx=\"2\" cy=\"2\" r=\"1.1\" fill=\"").append(palette.ink()).append("\" opacity=\"0.14\"/>")
            .append("</pattern>");
        svg.append("</defs>");

        // Atmospheric Sky & Sunburst Aura
        svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
            .append("\" fill=\"url(#sky_").append(uid).append(")\"/>");
        svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
            .append("\" fill=\"url(#glow_").append(uid).append(")\"/>");

        if (!isMovie) {
            svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
                .append("\" fill=\"url(#dots_").append(uid).append(")\"/>");
            drawSpeedLines(svg, width, height, palette.ink(), isWideBanner);
        }

        // World-specific architectural / atmospheric backdrop
        drawWorldBackdrop(svg, width, height, palette, universe, isMovie, uid);

        // Live SMIL Animated Manga / Movie Energy Layer (flames, waves, Rasengan, matrix rain, HUD, accretion rings!)
        drawAnimatedUniverseEffects(svg, width, height, palette, universe, uid);

        // Dramatic Scene Characters + Code Metaphor Props
        drawBeatScene(svg, panelNumber, width, height, palette, severity, isMovie, universe, uid);

        // Comic Ink Frame Border
        svg.append("<rect x=\"2\" y=\"2\" width=\"").append(width - 4).append("\" height=\"").append(height - 4)
            .append("\" fill=\"none\" stroke=\"#110c08\" stroke-width=\"4\"/>");
        svg.append("</svg>");
        return svg.toString();
    }

    private void drawSpeedLines(StringBuilder svg, int width, int height, String ink, boolean isWideBanner) {
        int cx = width / 2;
        int cy = height / 2;
        int innerR = isWideBanner ? 140 : 105;
        for (int deg = 0; deg < 360; deg += 12) {
            double rad = Math.toRadians(deg);
            int x1 = (int) (cx + Math.cos(rad) * innerR);
            int y1 = (int) (cy + Math.sin(rad) * (innerR * 0.72));
            int x2 = (int) (cx + Math.cos(rad) * 440);
            int y2 = (int) (cy + Math.sin(rad) * 440);
            svg.append("<line x1=\"").append(x1).append("\" y1=\"").append(y1)
                .append("\" x2=\"").append(x2).append("\" y2=\"").append(y2)
                .append("\" stroke=\"").append(ink).append("\" stroke-opacity=\"0.14\" stroke-width=\"1.6\"/>");
        }
    }

    private void drawWorldBackdrop(StringBuilder svg, int w, int h, GenrePalette p, String universe, boolean isMovie, String uid) {
        int horizonY = (int) (h * 0.74);
        switch (universe) {
            case "naruto", "demonslayer" -> {
                // Konoha cliffs & pagoda roofs silhouette
                svg.append("<path d=\"M0,").append(h)
                    .append(" L0,").append(horizonY - 50).append(" L80,").append(horizonY - 108)
                    .append(" L170,").append(horizonY - 62).append(" L255,").append(horizonY - 122)
                    .append(" L360,").append(horizonY - 55).append(" L").append(w - 130).append(",").append(horizonY - 96)
                    .append(" L").append(w).append(",").append(horizonY - 45).append(" L").append(w).append(",").append(h)
                    .append(" Z\" fill=\"").append(p.stone()).append("\" fill-opacity=\"0.82\"/>");
                // Pagoda eaves left
                svg.append("<polygon points=\"40,").append(horizonY - 65).append(" 130,").append(horizonY - 65)
                    .append(" 115,").append(horizonY - 88).append(" 55,").append(horizonY - 88).append("\" fill=\"#110c08\"/>");
            }
            case "onepiece" -> {
                // Sunset sea horizon + pirate ship mast silhouette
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
                // High-contrast NYC / cyberpunk towers / Stark Tower spire / obsidian monoliths
                svg.append("<path d=\"M0,").append(h)
                    .append(" L0,").append(h - 140).append(" L52,").append(h - 140).append(" L64,").append(h - 215)
                    .append(" L110,").append(h - 215).append(" L122,").append(h - 130).append(" L210,").append(h - 130)
                    .append(" L230,").append(h - 235).append(" L265,").append(h - 235).append(" L278,").append(h - 155)
                    .append(" L").append(w - 170).append(",").append(h - 155).append(" L").append(w - 150).append(",").append(h - 220)
                    .append(" L").append(w - 90).append(",").append(h - 220).append(" L").append(w - 75).append(",").append(h - 138)
                    .append(" L").append(w).append(",").append(h - 165).append(" L").append(w).append(",").append(h)
                    .append(" Z\" fill=\"").append(p.stone()).append("\" fill-opacity=\"0.85\"/>");
                if ("spiderman".equals(universe)) {
                    // NYC web-line diagonal + corner spiderweb
                    svg.append("<path d=\"M0,0 L120,70 M0,0 L70,120 M0,0 L140,20 M35,60 Q65,55 85,20\" stroke=\"#e2e8f0\" stroke-width=\"1.6\" opacity=\"0.42\" fill=\"none\"/>");
                }
            }
            case "deathnote" -> {
                // Gothic cathedral spires & giant moon
                svg.append("<circle cx=\"").append(w / 2).append("\" cy=\"82\" r=\"46\" fill=\"#fee2e2\" opacity=\"0.3\"/>");
                svg.append("<path d=\"M0,").append(h).append(" L0,").append(horizonY - 95).append(" L45,").append(horizonY - 150)
                    .append(" L90,").append(horizonY - 95).append(" L160,").append(horizonY - 50).append(" L").append(w - 110).append(",").append(horizonY - 50)
                    .append(" L").append(w - 60).append(",").append(horizonY - 145).append(" L").append(w).append(",").append(horizonY - 85)
                    .append(" L").append(w).append(",").append(h).append(" Z\" fill=\"#09090b\" opacity=\"0.85\"/>");
            }
            case "interstellar" -> {
                // Deep-space starfield backdrop
                for (int s = 0; s < 14; s++) {
                    int sx = (s * 47 + 30) % w;
                    int sy = (s * 29 + 18) % (horizonY - 20);
                    svg.append("<circle cx=\"").append(sx).append("\" cy=\"").append(sy).append("\" r=\"").append((s % 2) + 1)
                        .append("\" fill=\"#f8fafc\" opacity=\"0.75\"/>");
                }
            }
            case "rrr" -> {
                // Steel Railway Truss Bridge arches spanning fire & water canyon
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
                // El Dorado stepped quarry mines + stacked gold bullion pyramids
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
                // ICE Engineering College sunlit colonnade arches & chalkboard
                for (int ax = 30; ax < w - 60; ax += 110) {
                    svg.append("<path d=\"M").append(ax).append(',').append(horizonY)
                        .append(" L").append(ax).append(',').append(horizonY - 85)
                        .append(" Q").append(ax + 40).append(',').append(horizonY - 120).append(' ').append(ax + 80).append(',').append(horizonY - 85)
                        .append(" L").append(ax + 80).append(',').append(horizonY).append("\" fill=\"none\" stroke=\"#e2e8f0\" stroke-width=\"4\" opacity=\"0.5\"/>");
                }
            }
            case "inception" -> {
                // Surreal folding city skyline upside down from upper edge
                for (int ix = 15; ix < w - 40; ix += 78) {
                    int bh = 55 + ((ix * 13) % 45);
                    svg.append("<rect x=\"").append(ix).append("\" y=\"0\" width=\"42\" height=\"").append(bh)
                        .append("\" fill=\"#0f172a\" fill-opacity=\"0.7\" stroke=\"#fbbf24\" stroke-width=\"1.2\"/>");
                }
            }
            case "aot" -> {
                // Towering Wall Maria monolithic outer barrier + colossal silhouette
                svg.append("<rect x=\"0\" y=\"").append(horizonY - 96).append("\" width=\"").append(w)
                    .append("\" height=\"96\" fill=\"#292524\" stroke=\"#1c1917\" stroke-width=\"3\"/>");
                svg.append("<circle cx=\"").append(w / 2).append("\" cy=\"").append(horizonY - 118)
                    .append("\" r=\"32\" fill=\"#7f1d1d\" opacity=\"0.78\"/>");
            }
            case "pushpa_jawan" -> {
                // Blockbuster spotlights sweeping the arena
                svg.append("<polygon points=\"60,").append(h).append(" 180,0 245,0\" fill=\"#fbbf24\" opacity=\"0.14\"/>");
                svg.append("<polygon points=\"").append(w - 60).append(',').append(h).append(' ').append(w - 220).append(",0 ").append(w - 155).append(",0\" fill=\"#ef4444\" opacity=\"0.14\"/>");
            }
            default -> {
                // Mahishmati Fortress / Citadel Battlements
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

    private void drawAnimatedUniverseEffects(
        StringBuilder svg, int w, int h, GenrePalette p, String universe, String uid
    ) {
        switch (universe) {
            case "naruto" -> {
                // Spinning glowing Rasengan chakra vortex ring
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
                // Animated Grand Line rolling ocean wave crests
                int wy = (int) (h * 0.78);
                svg.append("<g opacity=\"0.72\">");
                svg.append("<path d=\"M-60,").append(wy).append(" Q60,").append(wy - 22).append(" 180,").append(wy)
                    .append(" T420,").append(wy).append(" T700,").append(wy).append(" L700,").append(h).append(" L-60,").append(h)
                    .append(" Z\" fill=\"#0284c7\">")
                    .append("<animateTransform attributeName=\"transform\" type=\"translate\" values=\"0 0;36 0;0 0\" dur=\"3.2s\" repeatCount=\"indefinite\"/>")
                    .append("</path></g>");
            }
            case "sololeveling" -> {
                // Glowing pulsing [SYSTEM] RPG Quest box + rising purple mana embers
                svg.append("<rect x=\"").append(w - 155).append("\" y=\"22\" width=\"136\" height=\"64\" rx=\"4\" fill=\"#090d16\" fill-opacity=\"0.78\" stroke=\"#22d3ee\" stroke-width=\"2\">")
                    .append("<animate attributeName=\"opacity\" values=\"0.55;1;0.55\" dur=\"2s\" repeatCount=\"indefinite\"/>")
                    .append("</rect>");
                svg.append("<text x=\"").append(w - 87).append("\" y=\"44\" text-anchor=\"middle\" fill=\"#67e8f9\" font-family=\"monospace\" font-weight=\"700\" font-size=\"11\">[ SYSTEM ]</text>");
                svg.append("<text x=\"").append(w - 87).append("\" y=\"66\" text-anchor=\"middle\" fill=\"#c084fc\" font-family=\"monospace\" font-weight=\"700\" font-size=\"12\">ARISE</text>");
                drawRisingSparks(svg, w, h, "#a855f7");
            }
            case "deathnote" -> {
                // Pulsing Crimson Shinigami Eyes aura in night sky
                svg.append("<circle cx=\"").append(w / 2).append("\" cy=\"82\" r=\"46\" fill=\"none\" stroke=\"#ef4444\" stroke-width=\"2.5\">")
                    .append("<animate attributeName=\"r\" values=\"44;56;44\" dur=\"2.6s\" repeatCount=\"indefinite\"/>")
                    .append("<animate attributeName=\"opacity\" values=\"0.8;0.2;0.8\" dur=\"2.6s\" repeatCount=\"indefinite\"/>")
                    .append("</circle>");
            }
            case "demonslayer" -> {
                // Flowing Hinokami/Water Breathing animated slash ribbon
                svg.append("<path d=\"M20,").append((int) (h * 0.7)).append(" Q").append(w / 2).append(",").append((int) (h * 0.15))
                    .append(" ").append(w - 20).append(",").append((int) (h * 0.52))
                    .append("\" fill=\"none\" stroke=\"").append(p.accent()).append("\" stroke-width=\"8\" stroke-linecap=\"round\" stroke-dasharray=\"32 16\" opacity=\"0.85\">")
                    .append("<animate attributeName=\"stroke-dashoffset\" from=\"96\" to=\"0\" dur=\"1.4s\" repeatCount=\"indefinite\"/>")
                    .append("</path>");
            }
            case "matrix", "kalki" -> {
                // Falling digital matrix streams
                for (int k = 0; k < 6; k++) {
                    int x = 60 + k * ((w - 100) / 6);
                    svg.append("<rect x=\"").append(x).append("\" y=\"-30\" width=\"3\" height=\"42\" rx=\"1.5\" fill=\"").append(p.accent()).append("\" opacity=\"0.62\">")
                        .append("<animate attributeName=\"y\" from=\"-40\" to=\"").append(h + 20).append("\" dur=\"")
                        .append(1.8 + (k % 3) * 0.6).append("s\" repeatCount=\"indefinite\"/>")
                        .append("</rect>");
                }
            }
            case "avengers" -> {
                // Rotating JARVIS targeting HUD + Arc Reactor pulse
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
                // Animated shooting web strand + Doctor Strange golden portal ring
                svg.append("<path d=\"M40,").append((int) (h * 0.65)).append(" Q").append(w / 2).append(',').append((int) (h * 0.22))
                    .append(' ').append(w - 30).append(",28\" fill=\"none\" stroke=\"#f8fafc\" stroke-width=\"3\" stroke-dasharray=\"18 8\" opacity=\"0.85\">")
                    .append("<animate attributeName=\"stroke-dashoffset\" from=\"52\" to=\"0\" dur=\"1.4s\" repeatCount=\"indefinite\"/>")
                    .append("</path>");
                svg.append("<circle cx=\"").append(w - 78).append("\" cy=\"72\" r=\"30\" fill=\"none\" stroke=\"#f59e0b\" stroke-width=\"3\" stroke-dasharray=\"12 6\" opacity=\"0.7\">")
                    .append("<animateTransform attributeName=\"transform\" type=\"rotate\" from=\"0 ").append(w - 78).append(" 72\" to=\"360 ").append(w - 78).append(" 72\" dur=\"5s\" repeatCount=\"indefinite\"/>")
                    .append("</circle>");
            }
            case "interstellar" -> {
                // Gargantua swirling black-hole accretion disk
                int bx = w / 2;
                int by = (int) (h * 0.36);
                svg.append("<g transform=\"translate(").append(bx).append(',').append(by).append(")\">");
                svg.append("<g><animateTransform attributeName=\"transform\" type=\"rotate\" from=\"0\" to=\"360\" dur=\"8s\" repeatCount=\"indefinite\"/>");
                svg.append("<ellipse rx=\"92\" ry=\"24\" fill=\"none\" stroke=\"#fbbf24\" stroke-width=\"5\" opacity=\"0.8\"/>");
                svg.append("</g><circle r=\"32\" fill=\"#020617\" stroke=\"#fef08a\" stroke-width=\"3\"/></g>");
            }
            case "rrr" -> {
                // Twin Fire (orange) & Water (cyan) animated embers rising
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

    private void drawBeatScene(
        StringBuilder svg, int panel, int w, int h, GenrePalette p,
        String severity, boolean isMovie, String universe, String uid
    ) {
        switch (panel) {
            case 1 -> {
                drawAnimeOrMovieCharacter(svg, (int) (w * 0.32), (int) (h * 0.64), 1.12, true, universe, p, uid);
                drawAnimeOrMovieCharacter(svg, (int) (w * 0.74), (int) (h * 0.68), 0.92, false, universe, p, uid);
            }
            case 2 -> {
                drawPowerArtifactStack(svg, (int) (w * 0.64), (int) (h * 0.84), 5, universe, p, uid);
                drawAnimeOrMovieCharacter(svg, (int) (w * 0.25), (int) (h * 0.70), 0.98, true, universe, p, uid);
                drawPowerArtifact(svg, (int) (w * 0.56), (int) (h * 0.44), 38, universe, p, uid);
            }
            case 3 -> {
                boolean hasBug = !"CLEAN".equalsIgnoreCase(severity);
                if (hasBug) {
                    svg.append("<polygon points=\"").append(w / 2 - 18).append(",28 ").append(w / 2 + 24).append(",112 ")
                        .append(w / 2 - 4).append(",120 ").append(w / 2 + 34).append(",202 ")
                        .append(w / 2 - 26).append(",134 ").append(w / 2 + 6).append(",128\" fill=\"#ef4444\" stroke=\"#fef08a\" stroke-width=\"2.2\"/>");
                }
                drawAnimeOrMovieCharacter(svg, (int) (w * 0.38), (int) (h * 0.66), 1.05, true, universe, p, uid);
                drawPowerArtifactStack(svg, (int) (w * 0.78), (int) (h * 0.84), 4, universe, p, uid);
                drawPowerArtifact(svg, (int) (w * 0.72), (int) (h * 0.45), 40, universe, p, uid);
            }
            case 4 -> {
                drawAnimeOrMovieCharacter(svg, (int) (w * 0.25), (int) (h * 0.66), 1.04, false, universe, p, uid);
                drawPowerArtifact(svg, (int) (w * 0.66), (int) (h * 0.56), 72, universe, p, uid);
            }
            case 5 -> {
                int mid = w / 2;
                drawPowerArtifactStack(svg, mid / 2 - 22, (int) (h * 0.86), 8, universe, p, uid);
                drawPowerArtifactStack(svg, mid / 2 + 34, (int) (h * 0.88), 7, universe, p, uid);
                svg.append("<polygon points=\"").append(mid - 3).append(",0 ").append(mid + 3).append(",0 ")
                    .append(mid - 5).append(",").append(h).append(" ").append(mid - 11).append(",").append(h)
                    .append("\" fill=\"#110c08\" stroke=\"").append(p.accent()).append("\" stroke-width=\"1.5\"/>");
                int boxX = mid + mid / 2 - 62;
                int boxY = (int) (h * 0.56);
                svg.append("<rect x=\"").append(boxX).append("\" y=\"").append(boxY).append("\" width=\"124\" height=\"76\" rx=\"4\" fill=\"#2c1b12\" stroke=\"").append(p.accent()).append("\" stroke-width=\"2.8\"/>");
                svg.append("<rect x=\"").append(boxX + 8).append("\" y=\"").append(boxY + 10).append("\" width=\"108\" height=\"24\" fill=\"#090d16\"/>");
            }
            default -> {
                drawAnimeOrMovieCharacter(svg, (int) (w * 0.14), (int) (h * 0.64), 1.06, true, universe, p, uid);
                drawAnimeOrMovieCharacter(svg, (int) (w * 0.86), (int) (h * 0.68), 0.92, false, universe, p, uid);
            }
        }
    }

    private void drawAnimeOrMovieCharacter(
        StringBuilder svg, int cx, int cy, double scale, boolean isMainHero, String universe, GenrePalette p, String uid
    ) {
        int s = (int) (56 * scale);
        // Dramatic flowing cloak / haori / leather coat
        if (isMainHero && !"spiderman".equals(universe) && !"three_idiots".equals(universe)) {
            svg.append("<path d=\"M").append(cx - s - 8).append(',').append(cy + s + 14)
                .append(" Q").append(cx - s - 32).append(',').append(cy + 8)
                .append(' ').append(cx - s / 2).append(',').append(cy - 18)
                .append(" L").append(cx + s / 2).append(',').append(cy - 18)
                .append(" L").append(cx + s + 6).append(',').append(cy + s + 14)
                .append(" Z\" fill=\"").append(p.secondary()).append("\" stroke=\"#090706\" stroke-width=\"2.5\"/>");
        }

        // Character-accurate torso / costume
        String chestFill = switch (universe) {
            case "naruto" -> "#ea580c";
            case "avengers", "onepiece", "spiderman" -> isMainHero ? "#b91c1c" : "#1e293b";
            case "baahubali" -> isMainHero ? "#92400e" : "#334155";
            case "pushpa_jawan" -> "#b45309";
            case "demonslayer" -> "#047857";
            case "aot" -> "#15803d";
            default -> "#18181b";
        };
        svg.append("<path d=\"M").append(cx - s).append(',').append(cy + s)
            .append(" L").append(cx - (int) (s * 0.74)).append(',').append(cy - 16)
            .append(" L").append(cx + (int) (s * 0.74)).append(',').append(cy - 16)
            .append(" L").append(cx + s).append(',').append(cy + s)
            .append(" Z\" fill=\"").append(chestFill).append("\" stroke=\"").append(p.accent()).append("\" stroke-width=\"2.4\"/>");

        if ("avengers".equals(universe) && isMainHero) {
            // Iron Man glowing triangular Arc Reactor
            svg.append("<polygon points=\"").append(cx - 12).append(',').append(cy + 4).append(' ')
                .append(cx + 12).append(',').append(cy + 4).append(' ')
                .append(cx).append(',').append(cy + 24).append("\" fill=\"#38bdf8\" stroke=\"#ffffff\" stroke-width=\"1.8\"/>");
        } else if ("spiderman".equals(universe) && isMainHero) {
            // Blue side panels + black chest Spider emblem
            svg.append("<path d=\"M").append(cx - s).append(',').append(cy + s).append(" L").append(cx - s + 16).append(',').append(cy - 8)
                .append(" L").append(cx - 18).append(',').append(cy + s).append(" Z\" fill=\"#1d4ed8\"/>");
            svg.append("<path d=\"M").append(cx + s).append(',').append(cy + s).append(" L").append(cx + s - 16).append(',').append(cy - 8)
                .append(" L").append(cx + 18).append(',').append(cy + s).append(" Z\" fill=\"#1d4ed8\"/>");
            svg.append("<ellipse cx=\"").append(cx).append("\" cy=\"").append(cy + 14).append("\" rx=\"7\" ry=\"10\" fill=\"#09090b\"/>");
            svg.append("<path d=\"M").append(cx - 14).append(',').append(cy + 6).append(" L").append(cx + 14).append(',').append(cy + 22)
                .append(" M").append(cx + 14).append(',').append(cy + 6).append(" L").append(cx - 14).append(',').append(cy + 22)
                .append("\" stroke=\"#09090b\" stroke-width=\"2\"/>");
        } else if ("onepiece".equals(universe) && isMainHero) {
            // Luffy open vest showing chest & X scar + yellow sash
            svg.append("<rect x=\"").append(cx - 13).append("\" y=\"").append(cy - 16).append("\" width=\"26\" height=\"").append(s + 10)
                .append("\" fill=\"#fde4cf\"/>");
            svg.append("<path d=\"M").append(cx - 8).append(',').append(cy + 2).append(" L").append(cx + 8).append(',').append(cy + 16)
                .append(" M").append(cx + 8).append(',').append(cy + 2).append(" L").append(cx - 8).append(',').append(cy + 16)
                .append("\" stroke=\"#991b1b\" stroke-width=\"2.4\"/>");
            svg.append("<rect x=\"").append(cx - s + 8).append("\" y=\"").append(cy + s - 14).append("\" width=\"").append((s - 8) * 2)
                .append("\" height=\"10\" fill=\"#facc15\"/>");
        } else if ("baahubali".equals(universe)) {
            // Royal chest armor + weapon silhouette (Baahubali golden spear / Kattappa curved sword)
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy + 14)
                .append("\" r=\"").append((int) (11 * scale)).append("\" fill=\"url(#gold_").append(uid).append(")\"/>");
            if (isMainHero) {
                svg.append("<line x1=\"").append(cx + s - 4).append("\" y1=\"").append(cy + s).append("\" x2=\"").append(cx + s - 4)
                    .append("\" y2=\"").append(cy - 78).append("\" stroke=\"#eab308\" stroke-width=\"3.5\"/>");
                svg.append("<polygon points=\"").append(cx + s - 10).append(',').append(cy - 74).append(' ')
                    .append(cx + s + 2).append(',').append(cy - 74).append(' ')
                    .append(cx + s - 4).append(',').append(cy - 94).append("\" fill=\"#fef08a\"/>");
            } else {
                svg.append("<path d=\"M").append(cx - s + 2).append(',').append(cy + 24).append(" Q").append(cx - s - 14).append(',').append(cy - 34)
                    .append(' ').append(cx - s + 6).append(',').append(cy - 68).append("\" fill=\"none\" stroke=\"#cbd5e1\" stroke-width=\"4\"/>");
            }
        } else {
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy + 14)
                .append("\" r=\"").append((int) (11 * scale)).append("\" fill=\"url(#gold_").append(uid).append(")\"/>");
        }

        // Sharp Anime / Comic Angular Head & Iconic Hair/Hat/Mask
        int hy = cy - (int) (42 * scale);
        int hw = (int) (24 * scale);
        String skin = switch (universe) {
            case "spiderman" -> isMainHero ? "#dc2626" : "#eab691";
            case "naruto", "onepiece", "sololeveling", "deathnote", "demonslayer" -> "#fde4cf";
            case "baahubali", "rrr", "kgf", "kalki", "pushpa_jawan", "three_idiots" -> "#d69e6e";
            default -> "#eab691";
        };
        svg.append("<path d=\"M").append(cx - hw).append(',').append(hy - 12)
            .append(" L").append(cx + hw).append(',').append(hy - 12)
            .append(" L").append(cx + hw - 3).append(',').append(hy + 12)
            .append(" L").append(cx).append(',').append(hy + 27)
            .append(" L").append(cx - hw + 3).append(',').append(hy + 12)
            .append(" Z\" fill=\"").append(skin).append("\" stroke=\"#090706\" stroke-width=\"2\"/>");

        if ("spiderman".equals(universe) && isMainHero) {
            // Webbed Spider-Man mask lines + iconic expressive white eye lenses
            svg.append("<path d=\"M").append(cx).append(',').append(hy - 12).append(" L").append(cx).append(',').append(hy + 26)
                .append(" M").append(cx - hw).append(',').append(hy).append(" L").append(cx + hw).append(',').append(hy)
                .append("\" stroke=\"#110c08\" stroke-width=\"1.2\" opacity=\"0.55\"/>");
            svg.append("<polygon points=\"").append(cx - 18).append(',').append(hy - 9).append(' ')
                .append(cx - 4).append(',').append(hy - 2).append(' ').append(cx - 7).append(',').append(hy + 7)
                .append(' ').append(cx - 17).append(',').append(hy + 3).append("\" fill=\"#ffffff\" stroke=\"#09090b\" stroke-width=\"2.2\"/>");
            svg.append("<polygon points=\"").append(cx + 18).append(',').append(hy - 9).append(' ')
                .append(cx + 4).append(',').append(hy - 2).append(' ').append(cx + 7).append(',').append(hy + 7)
                .append(' ').append(cx + 17).append(',').append(hy + 3).append("\" fill=\"#ffffff\" stroke=\"#09090b\" stroke-width=\"2.2\"/>");
            return;
        }

        if ("naruto".equals(universe) && isMainHero) {
            // Spiky blonde hair + Konoha steel headband + cheek whiskers
            svg.append("<polygon points=\"")
                .append(cx - hw - 12).append(',').append(hy - 6).append(' ')
                .append(cx - hw + 2).append(',').append(hy - 32).append(' ')
                .append(cx - 8).append(',').append(hy - 18).append(' ')
                .append(cx).append(',').append(hy - 38).append(' ')
                .append(cx + 10).append(',').append(hy - 20).append(' ')
                .append(cx + hw - 2).append(',').append(hy - 32).append(' ')
                .append(cx + hw + 12).append(',').append(hy - 6)
                .append("\" fill=\"#facc15\" stroke=\"#110c08\" stroke-width=\"2\"/>");
            svg.append("<rect x=\"").append(cx - hw).append("\" y=\"").append(hy - 16).append("\" width=\"").append(hw * 2)
                .append("\" height=\"8\" fill=\"#334155\" stroke=\"#cbd5e1\" stroke-width=\"1.4\"/>");
            svg.append("<line x1=\"").append(cx - 16).append("\" y1=\"").append(hy + 6).append("\" x2=\"").append(cx - 9).append("\" y2=\"").append(hy + 7).append("\" stroke=\"#110c08\" stroke-width=\"1.5\"/>");
            svg.append("<line x1=\"").append(cx + 9).append("\" y1=\"").append(hy + 7).append("\" x2=\"").append(cx + 16).append("\" y2=\"").append(hy + 6).append("\" stroke=\"#110c08\" stroke-width=\"1.5\"/>");
        } else if ("onepiece".equals(universe) && isMainHero) {
            // Iconic Straw Hat with crimson ribbon + under-eye scar
            svg.append("<ellipse cx=\"").append(cx).append("\" cy=\"").append(hy - 14).append("\" rx=\"").append(hw + 18)
                .append("\" ry=\"7\" fill=\"#facc15\" stroke=\"#713f12\" stroke-width=\"2\"/>");
            svg.append("<path d=\"M").append(cx - hw + 2).append(',').append(hy - 15).append(" Q").append(cx).append(',').append(hy - 40)
                .append(' ').append(cx + hw - 2).append(',').append(hy - 15).append(" Z\" fill=\"#fde047\" stroke=\"#713f12\" stroke-width=\"2\"/>");
            svg.append("<rect x=\"").append(cx - hw + 3).append("\" y=\"").append(hy - 19).append("\" width=\"").append((hw - 3) * 2)
                .append("\" height=\"5\" fill=\"#dc2626\"/>");
            svg.append("<line x1=\"").append(cx - 13).append("\" y1=\"").append(hy + 4).append("\" x2=\"").append(cx - 8).append("\" y2=\"").append(hy + 8).append("\" stroke=\"#110c08\" stroke-width=\"1.5\"/>");
        } else if ("avengers".equals(universe) && isMainHero) {
            // Iron Man gold faceplate
            svg.append("<path d=\"M").append(cx - hw + 3).append(',').append(hy - 10).append(" L").append(cx + hw - 3).append(',').append(hy - 10)
                .append(" L").append(cx + hw - 6).append(',').append(hy + 18).append(" L").append(cx - hw + 6).append(',').append(hy + 18)
                .append(" Z\" fill=\"#facc15\" stroke=\"#991b1b\" stroke-width=\"2\"/>");
        } else if ("baahubali".equals(universe) && !isMainHero) {
            // Kattappa: bald head with saffron tilak + iconic grey/white warrior beard
            svg.append("<rect x=\"").append(cx - 2).append("\" y=\"").append(hy - 10).append("\" width=\"4\" height=\"7\" fill=\"#dc2626\"/>");
            svg.append("<path d=\"M").append(cx - hw + 4).append(',').append(hy + 6).append(" L").append(cx + hw - 4).append(',').append(hy + 6)
                .append(" L").append(cx).append(',').append(hy + 29).append(" Z\" fill=\"#cbd5e1\" stroke=\"#475569\" stroke-width=\"1.2\"/>");
        } else if ("baahubali".equals(universe) && isMainHero) {
            // Baahubali (Prabhas): golden royal headband/crown + tilak + thick dark hair & warrior beard
            svg.append("<path d=\"M").append(cx - hw - 8).append(',').append(hy + 10)
                .append(" Q").append(cx).append(',').append(hy - 36).append(' ').append(cx + hw + 8).append(',').append(hy + 10)
                .append(" L").append(cx + hw).append(',').append(hy - 12).append(" L").append(cx - hw).append(',').append(hy - 12).append(" Z\" fill=\"#110c08\"/>");
            svg.append("<polygon points=\"").append(cx - hw).append(',').append(hy - 12).append(' ').append(cx).append(',').append(hy - 28)
                .append(' ').append(cx + hw).append(',').append(hy - 12).append("\" fill=\"url(#gold_").append(uid).append(")\" stroke=\"#451a03\"/>");
            svg.append("<rect x=\"").append(cx - 2).append("\" y=\"").append(hy - 9).append("\" width=\"4\" height=\"6\" fill=\"#dc2626\"/>");
            svg.append("<path d=\"M").append(cx - hw + 4).append(',').append(hy + 6).append(" L").append(cx + hw - 4).append(',').append(hy + 6)
                .append(" L").append(cx).append(',').append(hy + 27).append(" Z\" fill=\"#1c1917\"/>");
        } else if ("pushpa_jawan".equals(universe)) {
            // Pushpa (Allu Arjun): curly mass top hair + thick beard
            svg.append("<path d=\"M").append(cx - hw - 10).append(',').append(hy + 6)
                .append(" Q").append(cx - 14).append(',').append(hy - 40).append(' ').append(cx).append(',').append(hy - 26)
                .append(" Q").append(cx + 14).append(',').append(hy - 42).append(' ').append(cx + hw + 10).append(',').append(hy + 6)
                .append(" L").append(cx + hw).append(',').append(hy - 12).append(" L").append(cx - hw).append(',').append(hy - 12).append(" Z\" fill=\"#1c1917\"/>");
            svg.append("<path d=\"M").append(cx - hw + 3).append(',').append(hy + 5).append(" L").append(cx + hw - 3).append(',').append(hy + 5)
                .append(" L").append(cx).append(',').append(hy + 28).append(" Z\" fill=\"#1c1917\"/>");
        } else if ("sololeveling".equals(universe) || "deathnote".equals(universe) || "demonslayer".equals(universe)) {
            // Sharp dark spiky anime bangs + brooding lock
            String hair = "demonslayer".equals(universe) ? "#450a0a" : "#090d16";
            svg.append("<polygon points=\"")
                .append(cx - hw - 6).append(',').append(hy + 2).append(' ')
                .append(cx - hw + 4).append(',').append(hy - 30).append(' ')
                .append(cx).append(',').append(hy - 34).append(' ')
                .append(cx + hw - 2).append(',').append(hy - 28).append(' ')
                .append(cx + hw + 6).append(',').append(hy + 2).append(' ')
                .append(cx + 8).append(',').append(hy - 8).append(' ')
                .append(cx).append(',').append(hy).append(' ')
                .append(cx - 10).append(',').append(hy - 8)
                .append("\" fill=\"").append(hair).append("\"/>");
        } else {
            // Heroic dark flowing waves / warrior beard
            svg.append("<path d=\"M").append(cx - hw - 8).append(',').append(hy + 12)
                .append(" Q").append(cx).append(',').append(hy - 38).append(' ').append(cx + hw + 8).append(',').append(hy + 12)
                .append(" L").append(cx + hw).append(',').append(hy - 12).append(" L").append(cx - hw).append(',').append(hy - 12).append(" Z\" fill=\"#110c08\"/>");
            svg.append("<path d=\"M").append(cx - hw + 4).append(',').append(hy + 6).append(" L").append(cx + hw - 4).append(',').append(hy + 6)
                .append(" L").append(cx).append(',').append(hy + 27).append(" Z\" fill=\"#1c1917\"/>");
        }

        // Sharp Angled Anime/Hero Eyes (or cyber visor)
        if ("matrix".equals(universe) || "kgf".equals(universe)) {
            svg.append("<rect x=\"").append(cx - 16).append("\" y=\"").append(hy - 6).append("\" width=\"13\" height=\"6\" rx=\"1\" fill=\"#09090b\" stroke=\"").append(p.accent()).append("\"/>");
            svg.append("<rect x=\"").append(cx + 3).append("\" y=\"").append(hy - 6).append("\" width=\"13\" height=\"6\" rx=\"1\" fill=\"#09090b\" stroke=\"").append(p.accent()).append("\"/>");
        } else {
            String eyeGlow = "sololeveling".equals(universe) ? "#38bdf8"
                : ("deathnote".equals(universe) ? "#ef4444"
                : ("avengers".equals(universe) ? "#7dd3fc" : "#ffffff"));
            svg.append("<polygon points=\"").append(cx - 14).append(',').append(hy - 6).append(' ')
                .append(cx - 4).append(',').append(hy - 4).append(' ').append(cx - 6).append(',').append(hy - 1)
                .append(' ').append(cx - 14).append(',').append(hy - 2).append("\" fill=\"").append(eyeGlow).append("\"/>");
            svg.append("<polygon points=\"").append(cx + 14).append(',').append(hy - 6).append(' ')
                .append(cx + 4).append(',').append(hy - 4).append(' ').append(cx + 6).append(',').append(hy - 1)
                .append(' ').append(cx + 14).append(',').append(hy - 2).append("\" fill=\"").append(eyeGlow).append("\"/>");
        }
    }

    private void drawPowerArtifactStack(
        StringBuilder svg, int cx, int baseY, int count, String universe, GenrePalette p, String uid
    ) {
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

    private void drawPowerArtifact(
        StringBuilder svg, int cx, int cy, int r, String universe, GenrePalette p, String uid
    ) {
        if ("naruto".equals(universe) || "avengers".equals(universe) || "sololeveling".equals(universe)) {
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
            default -> isMovie ? "rrr" : "naruto";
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
