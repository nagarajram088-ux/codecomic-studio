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

        assertThat(panels).hasSize(7);
        assertThat(panels.get(0).chapterLabel()).contains("CH.");
        assertThat(panels.get(1).sfxText()).isNotBlank();
        assertThat(panels.get(3).shotType()).contains("CLOSE-UP");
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

        assertThat(panels).hasSize(7);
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
        assertThat(panels).hasSize(7);
        assertThat(panels.get(0).narratorCaption()).contains("Mahishmati");
        assertThat(panels.get(0).characterName()).contains("Baahubali");
        assertThat(panels.get(0).secondaryCharacterName()).contains("Kattappa");
        assertThat(panels.get(1).sceneTitle()).contains("PUSH()");
        assertThat(panels.get(2).sceneTitle()).contains("POP()");
        assertThat(panels.get(3).sceneTitle()).contains("PEEK()");
        assertThat(panels.get(5).sceneTitle()).contains("Overflow");
        assertThat(panels.get(6).dialogue()).contains("Mahishmati");
    }

    @Test
    void supportsAuthenticCastsAcrossBaahubaliNarutoDeathNoteSpiderManAndAllUniverses() {
        LocalizationService loc = new LocalizationService();
        ComicStoryboardEngine engine = new ComicStoryboardEngine(loc, new ComicSvgArtRenderer());
        MultiLanguageDebugger debugger = new MultiLanguageDebugger(new LanguageDetector(), new JavaCompilerAnalyzer(), loc);
        DebugAnalysisResult analysis = debugger.analyze("int x = 10 / 0;", "java", "en");

        List<ComicPanelDto> naruto = engine.buildPanels(analysis, "en", "anime_manga", "shonen_battle", "naruto");
        assertThat(naruto).hasSize(7);
        assertThat(naruto.get(0).characterName()).contains("Naruto Uzumaki");
        assertThat(naruto.get(0).secondaryCharacterName()).contains("Kakashi Hatake");
        assertThat(naruto.get(4).characterName()).contains("Sasuke Uchiha");
        assertThat(naruto.get(0).svgArtwork()).contains("<animateTransform");

        List<ComicPanelDto> deathnote = engine.buildPanels(analysis, "en", "anime_manga", "detective_noir", "deathnote");
        assertThat(deathnote.get(0).characterName()).contains("L Lawliet");
        assertThat(deathnote.get(0).secondaryCharacterName()).contains("Ryuk");
        assertThat(deathnote.get(4).characterName()).contains("Light Yagami");

        List<ComicPanelDto> spiderman = engine.buildPanels(analysis, "en", "movie_comic", "shonen_battle", "spiderman");
        assertThat(spiderman.get(0).characterName()).contains("Peter Parker");
        assertThat(spiderman.get(0).secondaryCharacterName()).contains("MJ & Ned");
        assertThat(spiderman.get(4).characterName()).contains("Green Goblin");
        assertThat(spiderman.get(0).svgArtwork()).contains("stroke-dasharray");

        List<ComicPanelDto> baahubali = engine.buildPanels(analysis, "kn", "movie_comic", "fantasy_quest", "baahubali");
        assertThat(baahubali.get(0).characterName()).contains("Baahubali");
        assertThat(baahubali.get(3).characterName()).contains("Kattappa");
        assertThat(baahubali.get(4).characterName()).contains("Bhallaladeva");

        List<ComicPanelDto> rrr = engine.buildPanels(analysis, "en", "movie_comic", "shonen_battle", "rrr");
        assertThat(rrr.get(0).characterName()).contains("Raju");

        List<ComicPanelDto> kgf = engine.buildPanels(analysis, "en", "movie_comic", "shonen_battle", "kgf");
        assertThat(kgf.get(0).characterName()).contains("Rocky Bhai");

        List<ComicPanelDto> pushpa = engine.buildPanels(analysis, "en", "movie_comic", "shonen_battle", "pushpa_jawan");
        assertThat(pushpa.get(0).characterName()).contains("Pushpa Raj");

        assertThat(engine.visualStyleForUniverse("baahubali")).isEqualTo("indian_graphic_novel");
        assertThat(engine.visualStyleForUniverse("spiderman")).isEqualTo("western_comic");
        assertThat(engine.visualStyleForUniverse("naruto")).isEqualTo("anime_manga");
    }

    @Test
    void generatesEducationalAndBlankAutoStoriesWithoutCode() {
        LocalizationService loc = new LocalizationService();
        ComicStoryboardEngine engine = new ComicStoryboardEngine(loc, new ComicSvgArtRenderer());

        DebugAnalysisResult edu = engine.analyzeStoryTopic("Explain Binary Search step by step", "en", "naruto", "shonen_battle");
        assertThat(edu.detectedLanguage()).isEqualTo("topic");
        assertThat(edu.logicConceptExplanation()).contains("O(log n)");
        List<ComicPanelDto> eduPanels = engine.buildPanels(edu, "en", "anime_manga", "shonen_battle", "naruto");
        assertThat(eduPanels).hasSize(7);
        assertThat(eduPanels.get(0).dialogue()).contains("Binary Search");
        assertThat(eduPanels.get(3).shotType()).contains("CLOSE-UP");

        DebugAnalysisResult blankStory = engine.analyzeStoryTopic("", "en", "baahubali", "fantasy_quest");
        assertThat(blankStory.detectedLanguage()).isEqualTo("story");
        List<ComicPanelDto> autoPanels = engine.buildPanels(blankStory, "en", "movie_comic", "fantasy_quest", "baahubali");
        assertThat(autoPanels).hasSize(7);
        assertThat(autoPanels.get(0).characterName()).contains("Baahubali");
        assertThat(autoPanels.get(4).characterName()).contains("Bhallaladeva");
    }

    @Test
    void generatesDistinctGenreStoriesAndNeverReusesStackCopyForNonStackCode() {
        LocalizationService loc = new LocalizationService();
        ComicStoryboardEngine engine = new ComicStoryboardEngine(loc, new ComicSvgArtRenderer());
        MultiLanguageDebugger debugger = new MultiLanguageDebugger(new LanguageDetector(), new JavaCompilerAnalyzer(), loc);
        DebugAnalysisResult cleanLoop = debugger.analyze("for (int i = 0; i < 5; i++) { System.out.println(i); }", "java", "kn");

        assertThat(cleanLoop.logicConceptTitle()).contains("Off-by-One");

        List<ComicPanelDto> comedy = engine.buildPanels(cleanLoop, "en", "movie_comic", "slice_of_life", "spiderman");
        List<ComicPanelDto> mystery = engine.buildPanels(cleanLoop, "en", "movie_comic", "detective_noir", "spiderman");

        assertThat(comedy.get(0).sfxText()).isEqualTo("HAHA!");
        assertThat(mystery.get(0).sfxText()).isEqualTo("CLUE!");
        assertThat(comedy.get(1).dialogue()).isNotEqualTo(mystery.get(1).dialogue());
        assertThat(comedy.get(2).narratorCaption()).doesNotContain("Last-In First-Out");
        assertThat(comedy.get(5).dialogue()).doesNotContain("Overflow");
    }
}
