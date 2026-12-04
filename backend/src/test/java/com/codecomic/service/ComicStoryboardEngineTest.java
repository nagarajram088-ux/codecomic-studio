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

        assertThat(panels).hasSize(6);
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

        assertThat(panels).hasSize(6);
        assertThat(panels.get(0).shotType()).contains("BANNER");
        assertThat(panels.get(0).svgArtwork()).contains("viewBox=\"0 0 640 360\"");
    }

    @Test
    void buildsMahishmatiStackComicSpreadForStackCode() {
        LocalizationService loc = new LocalizationService();
        ComicStoryboardEngine engine = new ComicStoryboardEngine(loc, new ComicSvgArtRenderer());
        MultiLanguageDebugger debugger = new MultiLanguageDebugger(new LanguageDetector(), new JavaCompilerAnalyzer(), loc);

        String stackCode = """
            import java.util.Stack;
            public class Shields {
                public static void main(String[] args) {
                    Stack<String> s = new Stack<>();
                    s.push("Golden Shield");
                    System.out.println(s.pop());
                }
            }
            """;
        DebugAnalysisResult analysis = debugger.analyze(stackCode, "java", "en");
        List<ComicPanelDto> panels = engine.buildPanels(analysis, "en", "movie_comic", "fantasy_quest");

        assertThat(analysis.logicConceptKey()).isEqualTo("stack_and_lifo");
        assertThat(panels).hasSize(6);
        assertThat(panels.get(0).narratorCaption()).contains("Mahishmati");
        assertThat(panels.get(1).sceneTitle()).contains("PUSH()");
        assertThat(panels.get(2).sceneTitle()).contains("POP()");
        assertThat(panels.get(3).sceneTitle()).contains("PEEK()");
        assertThat(panels.get(4).sceneTitle()).contains("Overflow");
        assertThat(panels.get(5).dialogue()).contains("Mahishmati");
    }

    @Test
    void supportsIndianHollywoodAndAnimatedAnimeUniverses() {
        LocalizationService loc = new LocalizationService();
        ComicStoryboardEngine engine = new ComicStoryboardEngine(loc, new ComicSvgArtRenderer());
        MultiLanguageDebugger debugger = new MultiLanguageDebugger(new LanguageDetector(), new JavaCompilerAnalyzer(), loc);
        DebugAnalysisResult analysis = debugger.analyze("int x = 10 / 0;", "java", "en");

        List<ComicPanelDto> naruto = engine.buildPanels(analysis, "en", "anime_manga", "shonen_battle", "naruto");
        assertThat(naruto.get(0).narratorCaption()).contains("Konoha");
        assertThat(naruto.get(0).svgArtwork()).contains("<animateTransform");

        List<ComicPanelDto> onepiece = engine.buildPanels(analysis, "en", "anime_manga", "shonen_battle", "onepiece");
        assertThat(onepiece.get(0).narratorCaption()).contains("Thousand Sunny");
        assertThat(onepiece.get(0).svgArtwork()).contains("<animateTransform");

        List<ComicPanelDto> sololeveling = engine.buildPanels(analysis, "en", "anime_manga", "cyberpunk_scifi", "sololeveling");
        assertThat(sololeveling.get(0).characterName()).contains("Sung Jin-Woo");
        assertThat(sololeveling.get(0).svgArtwork()).contains("[ SYSTEM ]");

        List<ComicPanelDto> rrr = engine.buildPanels(analysis, "en", "movie_comic", "shonen_battle", "rrr");
        assertThat(rrr.get(0).characterName()).contains("Raju");

        List<ComicPanelDto> kgf = engine.buildPanels(analysis, "en", "movie_comic", "shonen_battle", "kgf");
        assertThat(kgf.get(0).characterName()).contains("Rocky Bhai");

        List<ComicPanelDto> avengers = engine.buildPanels(analysis, "en", "movie_comic", "cyberpunk_scifi", "avengers");
        assertThat(avengers.get(0).characterName()).contains("Tony Stark");
        assertThat(avengers.get(0).svgArtwork()).contains("<animate");
    }
}
