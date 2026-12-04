package com.codecomic.service;

import com.codecomic.dto.ComicPanelDto;
import com.codecomic.dto.DebugAnalysisResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ComicStoryboardEngineTest {

    @Test
    void buildsFourPanelAnimeMangaInJapaneseAndEscapesXss() {
        LocalizationService loc = new LocalizationService();
        ComicStoryboardEngine engine = new ComicStoryboardEngine(loc, new ComicSvgArtRenderer());
        MultiLanguageDebugger debugger = new MultiLanguageDebugger(new LanguageDetector(), new JavaCompilerAnalyzer(), loc);

        String xssCode = """
            String hero = "<script>alert(1)</script>";
            String crash = null;
            System.out.println(crash.length());
            """;
        DebugAnalysisResult analysis = debugger.analyze(xssCode, "java", "ja");
        List<ComicPanelDto> panels = engine.buildPanels(analysis, "ja", "anime_manga", "shonen_battle");

        assertThat(panels).hasSize(4);
        assertThat(panels.get(0).chapterLabel()).contains("CH.");
        assertThat(panels.get(1).sfxText()).isNotBlank();
        for (ComicPanelDto panel : panels) {
            assertThat(panel.svgArtwork()).startsWith("<svg").endsWith("</svg>");
            assertThat(panel.svgArtwork()).doesNotContain("<script>");
        }
    }

    @Test
    void buildsMovieComicWithWidescreenCameraCuesInHindi() {
        LocalizationService loc = new LocalizationService();
        ComicStoryboardEngine engine = new ComicStoryboardEngine(loc, new ComicSvgArtRenderer());
        MultiLanguageDebugger debugger = new MultiLanguageDebugger(new LanguageDetector(), new JavaCompilerAnalyzer(), loc);

        String pyCode = "for i in range(len(arr) + 1):\n    print(arr[i])";
        DebugAnalysisResult analysis = debugger.analyze(pyCode, "python", "hi");
        List<ComicPanelDto> panels = engine.buildPanels(analysis, "hi", "movie_comic", "cyberpunk_scifi");

        assertThat(panels).hasSize(4);
        assertThat(panels.get(0).shotType()).contains("SHOT");
        assertThat(panels.get(0).svgArtwork()).contains("viewBox=\"0 0 640 360\"");
    }
}
