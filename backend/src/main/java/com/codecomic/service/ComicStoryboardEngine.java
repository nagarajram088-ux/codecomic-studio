package com.codecomic.service;

import com.codecomic.dto.CodeDiagnostic;
import com.codecomic.dto.ComicPanelDto;
import com.codecomic.dto.DebugAnalysisResult;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Transforms a code debugging diagnosis and core logic concept into a 4-panel
 * Anime/Manga or Movie Comic storyboard tailored to user preferences.
 */
@Service
public class ComicStoryboardEngine {

    private final LocalizationService localizationService;
    private final ComicSvgArtRenderer svgRenderer;

    public ComicStoryboardEngine(LocalizationService localizationService, ComicSvgArtRenderer svgRenderer) {
        this.localizationService = localizationService;
        this.svgRenderer = svgRenderer;
    }

    public List<ComicPanelDto> buildPanels(
        DebugAnalysisResult analysis,
        String spokenLanguage,
        String storyFormat,
        String favoriteGenre
    ) {
        String lang = localizationService.normalizeLang(spokenLanguage);
        boolean isMovie = "movie_comic".equalsIgnoreCase(storyFormat);
        boolean isClean = "CLEAN".equalsIgnoreCase(analysis.severity());
        LocalizationService.ConceptCopy concept = localizationService.conceptFor(analysis.logicConceptKey(), lang);

        String heroSymbol = analysis.extractedSymbols().isEmpty() ? "mainFlow" : analysis.extractedSymbols().getFirst();
        CodeDiagnostic topDiag = analysis.diagnostics().isEmpty() ? null : analysis.diagnostics().getFirst();
        int bugLine = topDiag != null ? topDiag.line() : 1;
        String bugExcerpt = topDiag != null && !topDiag.sourceExcerpt().isBlank()
            ? topDiag.sourceExcerpt()
            : firstNonBlankLine(analysis.fixedCode());

        Cast cast = castForGenre(favoriteGenre, isMovie, lang);

        // Panel 1: Setup & Code World
        String p1Caption = String.format(
            localizationService.text(lang, "narrator_setup"),
            analysis.detectedLanguage().toUpperCase(Locale.ROOT),
            heroSymbol
        );
        String p1Dialogue = concept.metaphorSetup();
        String p1Sfx = isMovie ? "SCENE 01" : ("ja".equals(lang) ? "ゴゴゴ..." : "WHOOSH!");

        // Panel 2: Anomaly / Bug Strike (or Stress Test for Clean Code)
        String p2Caption = isClean
            ? analysis.errorSummary()
            : String.format(localizationService.text(lang, "narrator_climax"), analysis.primaryErrorType(), bugLine);
        String p2Dialogue = topDiag != null
            ? topDiag.title() + ": " + topDiag.explanation()
            : concept.explanation();
        String p2Sfx = isClean
            ? (isMovie ? "ALL CLEAR" : ("ja".equals(lang) ? "シャキーン!" : "SHING!"))
            : (isMovie ? "CLIMAX!" : ("ja".equals(lang) ? "ドゴォ!" : "CRASH!"));

        // Panel 3: Concept & Logic Breakthrough
        String p3Caption = String.format(
            localizationService.text(lang, "narrator_concept"),
            concept.title(),
            concept.explanation()
        );
        String p3Dialogue = concept.metaphorBreakthrough();
        String p3Sfx = isMovie ? "EUREKA" : ("ja".equals(lang) ? "ピコーン!" : "FLASH!");

        // Panel 4: Clean Fix / Victory
        String p4Caption = localizationService.text(lang, "narrator_victory");
        String p4Dialogue = topDiag != null ? topDiag.fixHint() : concept.metaphorBreakthrough();
        String p4Sfx = isMovie ? "FINALE" : ("ja".equals(lang) ? "バシッ!" : "LEVEL UP!");
        String fixedPreview = firstDiffLine(analysis.fixedCode(), bugLine);

        return List.of(
            buildPanel(1, isMovie, favoriteGenre, analysis,
                isMovie ? "EXT. RUNTIME ARENA — WIDE SHOT" : "ACT I",
                isMovie ? "FRAME 01 // ESTABLISHING" : "CH.01 // PANEL 01",
                localizationService.text(lang, "scene_1"),
                cast.architect(), localizationService.text(lang, "setup_role"),
                p1Dialogue, p1Caption, p1Sfx, heroSymbol + " (" + analysis.detectedLanguage() + ")", null),

            buildPanel(2, isMovie, favoriteGenre, analysis,
                isMovie ? "CLOSE-UP — ANOMALY IMPACT" : "ACT II",
                isMovie ? "FRAME 02 // CONFLICT" : "CH.01 // PANEL 02",
                isClean ? localizationService.text(lang, "scene_2_clean")
                    : String.format(localizationService.text(lang, "scene_2_bug"), analysis.primaryErrorType()),
                cast.villain(), localizationService.text(lang, "villain_role"),
                p2Dialogue, p2Caption, p2Sfx, "L" + bugLine + ": " + bugExcerpt, null),

            buildPanel(3, isMovie, favoriteGenre, analysis,
                isMovie ? "OVER-THE-SHOULDER — BLUEPRINT" : "ACT III",
                isMovie ? "FRAME 03 // BREAKTHROUGH" : "CH.01 // PANEL 03",
                String.format(localizationService.text(lang, "scene_3"), concept.title()),
                cast.mentor(), localizationService.text(lang, "mentor_role"),
                p3Dialogue, p3Caption, p3Sfx, concept.title(), null),

            buildPanel(4, isMovie, favoriteGenre, analysis,
                isMovie ? "HERO SHOT — FINAL REEL" : "ACT IV",
                isMovie ? "FRAME 04 // RESOLUTION" : "CH.01 // PANEL 04",
                localizationService.text(lang, "scene_4"),
                cast.hero(), localizationService.text(lang, "hero_role"),
                p4Dialogue, p4Caption, p4Sfx, fixedPreview, null)
        );
    }

    public String buildComicTitle(DebugAnalysisResult analysis, String storyFormat, String favoriteGenre) {
        String prefix = "movie_comic".equalsIgnoreCase(storyFormat) ? "CINEMA REEL: " : "MANGA CHAPTER: ";
        String theme = switch (favoriteGenre) {
            case "cyberpunk_scifi" -> "Neon Protocol";
            case "detective_noir" -> "Case File #404";
            case "fantasy_quest" -> "Chronicle of the Stack";
            case "space_opera" -> "Starship Compiler";
            case "slice_of_life" -> "After-School Debug Club";
            default -> "Battle of the Runtime";
        };
        return prefix + theme + " vs. " + analysis.primaryErrorType();
    }

    private ComicPanelDto buildPanel(
        int num,
        boolean isMovie,
        String genre,
        DebugAnalysisResult analysis,
        String shotType,
        String chapterLabel,
        String sceneTitle,
        String charName,
        String charRole,
        String dialogue,
        String narrator,
        String sfx,
        String codeOverlay,
        String aiImageDataUrl
    ) {
        String svg = svgRenderer.renderPanelSvg(
            num,
            isMovie ? "movie_comic" : "anime_manga",
            genre,
            analysis.primaryErrorType(),
            sfx,
            charName,
            codeOverlay,
            analysis.severity()
        );
        String prompt = (isMovie ? "Cinematic widescreen movie comic frame, " : "Dynamic black-and-color anime manga panel with screentones, ")
            + genre.replace('_', ' ') + " style, character " + charName
            + ", scene: " + sceneTitle + ", visualising " + analysis.logicConceptTitle();
        return new ComicPanelDto(
            num,
            shotType,
            chapterLabel,
            sceneTitle,
            charName,
            charRole,
            dialogue,
            narrator,
            sfx,
            codeOverlay,
            prompt,
            svg,
            aiImageDataUrl
        );
    }

    private Cast castForGenre(String genre, boolean isMovie, String lang) {
        return switch (genre) {
            case "cyberpunk_scifi" -> new Cast("Kai-9", "Glitch Phantom", "Architect Vex", "Zero-Bug Core");
            case "detective_noir" -> new Cast("Inspector Byte", "Shadow Bug", "Chief Lexer", "Case Closed");
            case "fantasy_quest" -> new Cast("Mage Aria", "Void Dragon", "Sage Compiler", "Crystal Build");
            case "space_opera" -> new Cast("Captain Nova", "Warp Anomaly", "AI Navigator", "Hyper-Green");
            case "slice_of_life" -> new Cast("Ren", "Pop-Quiz Bug", "Senpai Sora", "A+ Commit");
            default -> isMovie
                ? new Cast("Commander Alex", "Dr. " + lang.toUpperCase(Locale.ROOT) + "-Fault", "Director Logic", "Hero Unit")
                : new Cast("Kenji", "Chaos Bug", "Sensei Byte", "Shinobi Build");
        };
    }

    private String firstNonBlankLine(String text) {
        if (text == null) return "";
        for (String line : text.split("\\R")) {
            if (!line.isBlank()) return line.trim();
        }
        return "";
    }

    private String firstDiffLine(String fixedCode, int lineNumber) {
        if (fixedCode == null) return "";
        String[] lines = fixedCode.split("\\R", -1);
        int idx = Math.max(0, Math.min(lines.length - 1, lineNumber - 1));
        return lines[idx].trim().isEmpty() ? firstNonBlankLine(fixedCode) : "FIX L" + lineNumber + ": " + lines[idx].trim();
    }

    private record Cast(String architect, String villain, String mentor, String hero) {}
}
