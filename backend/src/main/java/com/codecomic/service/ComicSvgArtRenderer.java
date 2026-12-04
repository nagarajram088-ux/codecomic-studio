package com.codecomic.service;

import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generates crisp, XSS-safe, dynamic SVG comic/manga panels tailored to
 * Anime/Manga vs. Movie Comic format, chosen genre, error state, and panel beat.
 */
@Service
public class ComicSvgArtRenderer {

    private static final AtomicInteger SVG_SEQ = new AtomicInteger(0);

    public record GenrePalette(String bgTop, String bgBottom, String accent, String secondary, String ink) {}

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
        boolean isMovie = "movie_comic".equalsIgnoreCase(storyFormat);
        GenrePalette palette = paletteFor(favoriteGenre, isMovie);

        int width = isMovie ? 640 : 520;
        int height = isMovie ? 360 : 420;
        String uid = "p" + panelNumber + "_" + SVG_SEQ.incrementAndGet();
        String safeSfx = escapeXml(truncate(sfxText, 18));
        String safeChar = truncate(characterName, 20);
        String safeError = truncate(errorType, 22);
        String rawBadge = truncate(safeChar + " • " + safeError, 34);
        String safeCode = escapeXml(truncate(codeOverlay == null ? "" : codeOverlay, 44));

        StringBuilder svg = new StringBuilder(1800);
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ").append(width).append(' ').append(height)
            .append("\" role=\"img\" aria-label=\"Panel ").append(panelNumber).append(" illustration\">");

        svg.append("<defs>");
        svg.append("<linearGradient id=\"bg_").append(uid).append("\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">")
            .append("<stop offset=\"0%\" stop-color=\"").append(palette.bgTop()).append("\"/>")
            .append("<stop offset=\"100%\" stop-color=\"").append(palette.bgBottom()).append("\"/>")
            .append("</linearGradient>");
        svg.append("<pattern id=\"dots_").append(uid).append("\" width=\"10\" height=\"10\" patternUnits=\"userSpaceOnUse\">")
            .append("<circle cx=\"2\" cy=\"2\" r=\"1.2\" fill=\"").append(palette.accent()).append("\" opacity=\"0.16\"/>")
            .append("</pattern>");
        svg.append("</defs>");

        // Background canvas
        svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
            .append("\" fill=\"url(#bg_").append(uid).append(")\"/>");
        svg.append("<rect width=\"").append(width).append("\" height=\"").append(height)
            .append("\" fill=\"url(#dots_").append(uid).append(")\"/>");

        if (isMovie) {
            // Cinema letterbox bars & lens flare
            svg.append("<rect x=\"0\" y=\"0\" width=\"").append(width).append("\" height=\"22\" fill=\"#05070b\"/>");
            svg.append("<rect x=\"0\" y=\"").append(height - 22).append("\" width=\"").append(width).append("\" height=\"22\" fill=\"#05070b\"/>");
            svg.append("<circle cx=\"").append(width - 90).append("\" cy=\"90\" r=\"70\" fill=\"")
                .append(palette.accent()).append("\" opacity=\"0.12\"/>");
        } else {
            // Anime Manga speed lines radiating from center
            int cx = width / 2;
            int cy = height / 2 - 20;
            for (int deg = 0; deg < 360; deg += 15) {
                double rad = Math.toRadians(deg);
                int x1 = (int) (cx + Math.cos(rad) * 110);
                int y1 = (int) (cy + Math.sin(rad) * 110);
                int x2 = (int) (cx + Math.cos(rad) * 380);
                int y2 = (int) (cy + Math.sin(rad) * 380);
                svg.append("<line x1=\"").append(x1).append("\" y1=\"").append(y1)
                    .append("\" x2=\"").append(x2).append("\" y2=\"").append(y2)
                    .append("\" stroke=\"").append(palette.ink()).append("\" stroke-opacity=\"0.18\" stroke-width=\"2\"/>");
            }
        }

        // Dramatic panel-specific artwork beat
        drawBeatScene(svg, panelNumber, width, height, palette, severity, isMovie);

        // Code HUD overlay strip
        if (!safeCode.isEmpty()) {
            int boxY = isMovie ? height - 76 : height - 72;
            svg.append("<rect x=\"20\" y=\"").append(boxY).append("\" width=\"").append(width - 40)
                .append("\" height=\"36\" rx=\"6\" fill=\"#0b1120\" fill-opacity=\"0.9\" stroke=\"")
                .append(palette.accent()).append("\" stroke-width=\"2\"/>");
            svg.append("<text x=\"34\" y=\"").append(boxY + 23).append("\" fill=\"#e2e8f0\" font-family=\"monospace\" font-size=\"13\">")
                .append(safeCode).append("</text>");
        }

        // SFX Burst badge (Anime impact or Movie cue)
        svg.append("<g transform=\"translate(").append(width - 170).append(",36)\">");
        svg.append("<polygon points=\"10,0 148,4 156,34 6,38\" fill=\"").append(palette.accent())
            .append("\" stroke=\"#090d16\" stroke-width=\"2.5\"/>");
        svg.append("<text x=\"80\" y=\"24\" text-anchor=\"middle\" fill=\"#ffffff\" font-family=\"sans-serif\" font-weight=\"900\" font-size=\"14\">")
            .append(safeSfx).append("</text></g>");

        // Character & Error badge top-left (sized cleanly before XML escaping to prevent overlap)
        int badgeWidth = Math.min(width - 200, Math.max(190, rawBadge.codePointCount(0, rawBadge.length()) * 7 + 26));
        svg.append("<rect x=\"18\" y=\"32\" width=\"").append(badgeWidth).append("\" height=\"30\" rx=\"4\" fill=\"#090d16\" fill-opacity=\"0.88\" stroke=\"")
            .append(palette.secondary()).append("\" stroke-width=\"1.5\"/>");
        svg.append("<text x=\"28\" y=\"51\" fill=\"#f8fafc\" font-family=\"sans-serif\" font-weight=\"700\" font-size=\"11.5\">")
            .append(escapeXml(rawBadge)).append("</text>");

        // Panel border
        svg.append("<rect x=\"3\" y=\"3\" width=\"").append(width - 6).append("\" height=\"").append(height - 6)
            .append("\" fill=\"none\" stroke=\"").append(palette.ink()).append("\" stroke-width=\"4\"/>");
        svg.append("</svg>");
        return svg.toString();
    }

    private void drawBeatScene(
        StringBuilder svg,
        int panelNumber,
        int width,
        int height,
        GenrePalette p,
        String severity,
        boolean isMovie
    ) {
        int cx = width / 2;
        int cy = height / 2 - 12;

        switch (panelNumber) {
            case 1 -> {
                // Hero / Architect entering the runtime arena with glowing code core
                svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy)
                    .append("\" r=\"78\" fill=\"").append(p.secondary()).append("\" fill-opacity=\"0.22\" stroke=\"")
                    .append(p.secondary()).append("\" stroke-width=\"3\"/>");
                drawStylizedHero(svg, cx, cy + 12, p.ink(), p.secondary());
            }
            case 2 -> {
                // Bug Anomaly / Error Strike! Jagged lightning & warning crystal
                boolean clean = "CLEAN".equalsIgnoreCase(severity);
                String strikeColor = clean ? p.secondary() : "#ef4444";
                svg.append("<polygon points=\"").append(cx).append(',').append(cy - 88)
                    .append(' ').append(cx + 35).append(',').append(cy - 20)
                    .append(' ').append(cx + 95).append(',').append(cy - 10)
                    .append(' ').append(cx + 42).append(',').append(cy + 30)
                    .append(' ').append(cx + 65).append(',').append(cy + 88)
                    .append(' ').append(cx).append(',').append(cy + 45)
                    .append(' ').append(cx - 65).append(',').append(cy + 88)
                    .append(' ').append(cx - 42).append(',').append(cy + 30)
                    .append(' ').append(cx - 95).append(',').append(cy - 10)
                    .append(' ').append(cx - 35).append(',').append(cy - 20)
                    .append("\" fill=\"").append(strikeColor).append("\" fill-opacity=\"0.88\" stroke=\"#090d16\" stroke-width=\"3\"/>");
                svg.append("<text x=\"").append(cx).append("\" y=\"").append(cy + 12)
                    .append("\" text-anchor=\"middle\" fill=\"#ffffff\" font-family=\"sans-serif\" font-weight=\"900\" font-size=\"32\">")
                    .append(clean ? "OK!" : "ERR!").append("</text>");
            }
            case 3 -> {
                // Logic Breakthrough: Blueprint / Shield / Connected Nodes diagram
                svg.append("<rect x=\"").append(cx - 120).append("\" y=\"").append(cy - 58)
                    .append("\" width=\"92\" height=\"56\" rx=\"8\" fill=\"#0f172a\" stroke=\"").append(p.secondary()).append("\" stroke-width=\"3\"/>");
                svg.append("<rect x=\"").append(cx + 28).append("\" y=\"").append(cy - 58)
                    .append("\" width=\"92\" height=\"56\" rx=\"8\" fill=\"#0f172a\" stroke=\"").append(p.accent()).append("\" stroke-width=\"3\"/>");
                svg.append("<line x1=\"").append(cx - 28).append("\" y1=\"").append(cy - 30)
                    .append("\" x2=\"").append(cx + 28).append("\" y2=\"").append(cy - 30)
                    .append("\" stroke=\"#ffffff\" stroke-width=\"4\" stroke-dasharray=\"6,4\"/>");
                svg.append("<text x=\"").append(cx - 74).append("\" y=\"").append(cy - 25)
                    .append("\" text-anchor=\"middle\" fill=\"#e2e8f0\" font-family=\"monospace\" font-size=\"13\">INPUT</text>");
                svg.append("<text x=\"").append(cx + 74).append("\" y=\"").append(cy - 25)
                    .append("\" text-anchor=\"middle\" fill=\"#fde68a\" font-family=\"monospace\" font-size=\"13\">GUARD</text>");
                svg.append("<path d=\"M ").append(cx - 60).append(' ').append(cy + 58)
                    .append(" Q ").append(cx).append(' ').append(cy + 15)
                    .append(' ').append(cx + 60).append(' ').append(cy + 58)
                    .append("\" fill=\"none\" stroke=\"").append(p.accent()).append("\" stroke-width=\"5\"/>");
            }
            default -> {
                // Victory: Golden aura + verified check crest
                svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy)
                    .append("\" r=\"74\" fill=\"#10b981\" fill-opacity=\"0.24\" stroke=\"#10b981\" stroke-width=\"4\"/>");
                svg.append("<polyline points=\"").append(cx - 34).append(',').append(cy + 4)
                    .append(' ').append(cx - 8).append(',').append(cy + 30)
                    .append(' ').append(cx + 42).append(',').append(cy - 26)
                    .append("\" fill=\"none\" stroke=\"#10b981\" stroke-width=\"10\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/>");
            }
        }
    }

    private void drawStylizedHero(StringBuilder svg, int cx, int cy, String ink, String accent) {
        // Stylized anime/comic hero silhouette with visor/cape
        svg.append("<path d=\"M ").append(cx - 50).append(' ').append(cy + 64)
            .append(" L ").append(cx - 28).append(' ').append(cy - 18)
            .append(" L ").append(cx + 28).append(' ').append(cy - 18)
            .append(" L ").append(cx + 50).append(' ').append(cy + 64)
            .append(" Z\" fill=\"").append(ink).append("\" stroke=\"").append(accent).append("\" stroke-width=\"2.5\"/>");
        svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy - 44)
            .append("\" r=\"26\" fill=\"").append(ink).append("\" stroke=\"").append(accent).append("\" stroke-width=\"2.5\"/>");
        svg.append("<rect x=\"").append(cx - 16).append("\" y=\"").append(cy - 50)
            .append("\" width=\"32\" height=\"8\" rx=\"4\" fill=\"").append(accent).append("\"/>");
    }

    private GenrePalette paletteFor(String genre, boolean isMovie) {
        if (!isMovie) {
            return switch (genre) {
                case "cyberpunk_scifi" -> new GenrePalette("#0f172a", "#1e1b4b", "#06b6d4", "#f43f5e", "#e2e8f0");
                case "detective_noir" -> new GenrePalette("#18181b", "#27272a", "#f59e0b", "#a1a1aa", "#fafafa");
                case "fantasy_quest" -> new GenrePalette("#fefce8", "#fef3c7", "#d97706", "#0d9488", "#1c1917");
                case "space_opera" -> new GenrePalette("#020617", "#0f172a", "#38bdf8", "#facc15", "#f8fafc");
                case "slice_of_life" -> new GenrePalette("#fff1f2", "#ffe4e6", "#e11d48", "#0284c7", "#1e293b");
                default -> new GenrePalette("#fffbeb", "#fef2f2", "#e11d48", "#2563eb", "#111827");
            };
        }
        return switch (genre) {
            case "cyberpunk_scifi" -> new GenrePalette("#090d16", "#162447", "#00d2ff", "#ff2a85", "#e2e8f0");
            case "detective_noir" -> new GenrePalette("#111318", "#1f242d", "#f59e0b", "#cbd5e1", "#f8fafc");
            case "fantasy_quest" -> new GenrePalette("#14241e", "#1e3a2f", "#fbbf24", "#34d399", "#ecfdf5");
            case "space_opera" -> new GenrePalette("#030712", "#111827", "#38bdf8", "#fb923c", "#f1f5f9");
            case "slice_of_life" -> new GenrePalette("#1e293b", "#334155", "#fb7185", "#38bdf8", "#f8fafc");
            default -> new GenrePalette("#18181b", "#3f1d28", "#f97316", "#eab308", "#fafafa");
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

    private String truncate(String s, int maxCodePoints) {
        if (s == null || maxCodePoints <= 1) return "";
        String cleaned = s.replaceAll("\\s+", " ").trim();
        int count = cleaned.codePointCount(0, cleaned.length());
        if (count <= maxCodePoints) {
            return cleaned;
        }
        int endIdx = cleaned.offsetByCodePoints(0, maxCodePoints - 1);
        return cleaned.substring(0, endIdx) + "…";
    }
}
