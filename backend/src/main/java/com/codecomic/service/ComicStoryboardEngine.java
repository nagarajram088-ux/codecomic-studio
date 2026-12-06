package com.codecomic.service;

import com.codecomic.dto.CodeDiagnostic;
import com.codecomic.dto.ComicPanelDto;
import com.codecomic.dto.DebugAnalysisResult;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Transforms either code debugging diagnoses or story/educational topics into a
 * 7-panel Baahubali-inspired cinematic comic/manga spread with recognizable characters
 * across 17 franchises (Indian Cinema, Hollywood, and Anime & Manga).
 */
@Service
public class ComicStoryboardEngine {

    private static final List<String> INDIAN_CINEMA_ROTATION = List.of(
        "baahubali", "rrr", "kgf", "kalki", "pushpa_jawan", "three_idiots"
    );
    private static final List<String> HOLLYWOOD_ROTATION = List.of(
        "spiderman", "avengers", "matrix", "interstellar", "inception"
    );
    private static final List<String> ANIME_ROTATION = List.of(
        "naruto", "onepiece", "sololeveling", "deathnote", "demonslayer", "aot"
    );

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
        return buildPanels(analysis, spokenLanguage, storyFormat, favoriteGenre, "auto");
    }

    public List<ComicPanelDto> buildPanels(
        DebugAnalysisResult analysis,
        String spokenLanguage,
        String storyFormat,
        String favoriteGenre,
        String storyUniverse
    ) {
        String lang = localizationService.normalizeLang(spokenLanguage);
        boolean isMovie = "movie_comic".equalsIgnoreCase(storyFormat)
            || isCinemaUniverse(storyUniverse);
        String universe = resolveUniverse(analysis, isMovie, favoriteGenre, storyUniverse);
        UniverseProfile profile = profileForUniverse(universe);
        GenreBeat mood = genreBeatFor(favoriteGenre);

        if ("story".equalsIgnoreCase(analysis.detectedLanguage())
            || "topic".equalsIgnoreCase(analysis.detectedLanguage())) {
            return buildStoryModePanels(analysis, lang, universe, profile, mood);
        }

        boolean isClean = "CLEAN".equalsIgnoreCase(analysis.severity());
        boolean isStack = "stack_and_lifo".equals(analysis.logicConceptKey());
        LocalizationService.ConceptCopy concept = localizationService.conceptFor(analysis.logicConceptKey(), lang);

        String heroSymbol = analysis.extractedSymbols().isEmpty() ? "mainFlow" : analysis.extractedSymbols().getFirst();
        CodeDiagnostic topDiag = analysis.diagnostics().isEmpty() ? null : analysis.diagnostics().getFirst();
        int bugLine = topDiag != null ? topDiag.line() : 1;
        String bugExcerpt = topDiag != null && !topDiag.sourceExcerpt().isBlank()
            ? topDiag.sourceExcerpt()
            : firstNonBlankLine(analysis.fixedCode());

        String worldLead = universeOpening(profile, analysis.detectedLanguage(), heroSymbol, concept.title(), mood);
        String worldEnd = universeConclusion(profile, concept.title(), concept.metaphorBreakthrough(), mood);

        String p1Dialogue = isStack
            ? concept.metaphorSetup()
            : mood.p1Hook() + " " + profile.catchphrase();
        String p1Reply = profile.openingReply();
        String p1Sfx = mood.sfx1() != null ? mood.sfx1() : profile.sfx1();

        String p2Title = isStack ? "1. PUSH() — Add to the Top" : mood.p2Title(heroSymbol, profile.worldName());
        String p2Dialogue = isStack
            ? profile.hero() + ": New element arrives in " + profile.worldName() + " — pushing cleanly onto the top!"
            : mood.p2Dialogue(profile.hero(), heroSymbol, analysis.detectedLanguage());
        String p2Caption = isStack
            ? profile.hero() + " locks the latest element at the peak!"
            : String.format(localizationService.text(lang, "narrator_setup"), analysis.detectedLanguage().toUpperCase(Locale.ROOT), heroSymbol);

        String p3Title = isStack
            ? (isClean ? "2. POP() — Remove the Top" : "2. POP() / " + analysis.primaryErrorType() + "!")
            : (isClean ? localizationService.text(lang, "scene_2_clean")
                : String.format(localizationService.text(lang, "scene_2_bug"), analysis.primaryErrorType()));
        String p3Dialogue = isStack
            ? profile.mentor() + " demonstrates LIFO pop on `" + heroSymbol + "` — last item in moves out first!"
            : (isClean
                ? mood.p3CleanDialogue(profile.hero(), heroSymbol, concept.explanation())
                : profile.hero() + " tests `" + heroSymbol + "` around line " + bugLine + " to trace `" + analysis.primaryErrorType() + "`!");
        String p3Caption = isClean
            ? (isStack ? profile.worldName() + ": Last-In First-Out invariant holds steady!"
                : profile.worldName() + ": `" + heroSymbol + "` runs cleanly with zero exceptions!")
            : profile.hero() + " steps forward to inspect line " + bugLine + " (`" + bugExcerpt + "`).";

        String p4Title = isStack
            ? "3. PEEK() / TOP() — Close-Up"
            : String.format(localizationService.text(lang, "scene_3"), concept.title());
        String p4Dialogue = isStack
            ? profile.mentor() + ": Peek without popping! Looking closely at `" + heroSymbol + "` keeps every lower frame intact."
            : mood.p4Dialogue(profile.mentor(), concept.explanation());
        String p4Caption = "CLOSE-UP: " + String.format(localizationService.text(lang, "narrator_concept"), concept.title(), concept.metaphorBreakthrough());

        String p5Title = isClean ? "4. Stress-Test & Guard Check" : localizationService.text(lang, "scene_2_bug").formatted(analysis.primaryErrorType());
        String p5Dialogue = topDiag != null
            ? mood.p3BugDialogue(profile.villain(), topDiag.title(), topDiag.explanation())
            : profile.villain() + ": Attempting edge-case ambush on `" + heroSymbol + "` — can your logic withstand the pressure?";
        String p5Caption = isClean
            ? profile.villain() + " tests boundary load, but every assertion stands unbroken!"
            : String.format(localizationService.text(lang, "narrator_climax"), analysis.primaryErrorType(), bugLine);
        String p5Sfx = isClean ? mood.sfxClean() : (isMovie ? mood.sfxBugMovie() : mood.sfxBugAnime());

        String p6Title = isStack ? "4. Overflow & Underflow Guards" : localizationService.text(lang, "scene_4");
        String fixedPreview = firstDiffLine(analysis.fixedCode(), bugLine);
        String p6Dialogue = topDiag != null
            ? mood.p5FixDialogue(profile.closer(), topDiag.fixHint(), fixedPreview)
            : (isStack
                ? profile.closer() + ": Push past capacity causes Overflow; popping an empty frame causes Underflow!"
                : mood.p5CleanDialogue(profile.closer(), heroSymbol, concept.metaphorBreakthrough()));
        String p6Reply = profile.hero() + ": Guard confirmed! `" + fixedPreview + "` holds firm!";
        String p6Caption = isStack
            ? "Overflow (Full Capacity)  |  Underflow (Empty Frame)"
            : (isClean ? "Verified `" + heroSymbol + "`  |  Zero Runtime Risks"
                : "Line " + bugLine + " Hazard (" + analysis.primaryErrorType() + ")  |  Guard Applied");
        String p6Sfx = isStack ? "OVERFLOW!" : (isClean ? mood.sfxClean() : mood.sfxFix());

        String p7Title = localizationService.text(lang, "scene_6");
        String p7Sfx = isMovie ? "FINALE" : ("ja".equals(lang) ? "完!" : "LEVEL UP!");

        return List.of(
            buildPanel(1, isMovie, favoriteGenre, universe, analysis,
                isMovie ? "WIDE OPENING BANNER" : "ACT I • OPENING SPREAD",
                (isMovie ? "REEL 01 // " : "CH.01 // ") + profile.worldName().toUpperCase(Locale.ROOT),
                localizationService.text(lang, "scene_1"),
                profile.hero(), profile.role1(), p1Dialogue,
                profile.mentor(), p1Reply,
                worldLead, p1Sfx, heroSymbol + " (" + analysis.detectedLanguage() + ")", null),

            buildPanel(2, isMovie, favoriteGenre, universe, analysis,
                "CHARACTER INTRO // DIALOGUE", "STEP 01", p2Title,
                profile.hero(), profile.role1(), p2Dialogue,
                null, null,
                p2Caption, profile.sfx2(), "1: " + heroSymbol, null),

            buildPanel(3, isMovie, favoriteGenre, universe, analysis,
                "ACTION DEMONSTRATION", "STEP 02", p3Title,
                isStack ? profile.mentor() : profile.hero(), isStack ? profile.role3() : profile.role1(), p3Dialogue,
                null, null,
                p3Caption, mood.sfxInspect(), isStack ? "POP()" : heroSymbol + "()", null),

            buildPanel(4, isMovie, favoriteGenre, universe, analysis,
                "DRAMATIC CLOSE-UP", "INSIGHT", p4Title,
                profile.mentor(), profile.role3(), p4Dialogue,
                null, null,
                p4Caption, mood.sfxInspect(), concept.title(), null),

            buildPanel(5, isMovie, favoriteGenre, universe, analysis,
                "DYNAMIC CLIMAX ACTION", "CLASH", p5Title,
                profile.villain(), profile.role2(), p5Dialogue,
                null, null,
                p5Caption, p5Sfx, "L" + bugLine + ": " + bugExcerpt, null),

            buildPanel(6, isMovie, favoriteGenre, universe, analysis,
                "REACTION & SPLIT GUARD", "GUARD", p6Title,
                profile.closer(), localizationService.text(lang, "hero_role"), p6Dialogue,
                profile.hero(), p6Reply,
                p6Caption, p6Sfx, isStack ? "Guard: !empty()" : fixedPreview, null),

            buildPanel(7, isMovie, favoriteGenre, universe, analysis,
                "CONCLUDING FINALE SCROLL", profile.worldName().toUpperCase(Locale.ROOT),
                p7Title,
                profile.closer(), localizationService.text(lang, "hero_role"), worldEnd,
                profile.mentor(), profile.closingAck(),
                localizationService.text(lang, "narrator_victory"), p7Sfx, "VICTORY", null)
        );
    }

    /**
     * Builds an accurate DebugAnalysisResult when the user chooses Educational Topic or Story Mode
     * (including blank auto-generated storylines tailored to the franchise + genre).
     */
    public DebugAnalysisResult analyzeStoryTopic(
        String rawTopic,
        String spokenLanguage,
        String storyUniverse,
        String favoriteGenre
    ) {
        String topic = rawTopic == null ? "" : rawTopic.trim();
        String universe = resolveUniverse(
            new DebugAnalysisResult("story", "Original Comic", "CLEAN", "", List.of(), "", "general_flow", "Story", "", List.of()),
            isCinemaUniverse(storyUniverse),
            favoriteGenre,
            storyUniverse
        );
        UniverseProfile p = profileForUniverse(universe);
        String lower = topic.toLowerCase(Locale.ROOT);
        boolean isBlank = topic.isBlank();

        boolean isEducational = !isBlank && (
            lower.contains("explain") || lower.contains("how ") || lower.contains("what is")
                || lower.contains("learn") || lower.contains("teach") || lower.contains("algorithm")
                || lower.contains("recursion") || lower.contains("stack") || lower.contains("queue")
                || lower.contains("binary") || lower.contains("tree") || lower.contains("graph")
                || lower.contains("database") || lower.contains("sql") || lower.contains("http")
                || lower.contains("dns") || lower.contains("neural") || lower.contains("ai ")
                || lower.contains("physics") || lower.contains("gravity") || lower.contains("photosynthesis")
                || lower.contains("thread") || lower.contains("async") || lower.contains("cache")
                || lower.contains("memory") || lower.contains("oop") || lower.contains("polymorphism")
                || lower.contains("encryption") || lower.contains("api")
        );

        String effectiveTitle;
        String effectiveSummary;
        String conceptKey;
        String explanation;
        String referenceNote;
        List<String> keywords;

        if (isBlank) {
            effectiveTitle = p.titleTheme() + " — " + genreBeatFor(favoriteGenre).tag() + " Special";
            effectiveSummary = "An original cinematic adventure starring " + p.hero() + ", "
                + p.mentor() + ", and " + p.villain() + " inside " + p.worldName() + ".";
            conceptKey = "general_flow";
            explanation = p.hero() + " and " + p.mentor() + " uncover a plot led by " + p.villain()
                + " across " + p.worldName() + " and triumph using teamwork and strategy.";
            referenceNote = "// Auto-generated " + p.worldName() + " Comic Episode\n// Cast: " + p.hero() + ", " + p.mentor() + ", " + p.villain();
            keywords = List.of(p.hero(), p.villain(), p.mentor());
        } else if (isEducational) {
            effectiveTitle = trimHeadline(topic);
            conceptKey = detectTopicConceptKey(lower);
            LocalizationService.ConceptCopy localized = localizationService.conceptFor(conceptKey, localizationService.normalizeLang(spokenLanguage));
            explanation = explainEducationalTopic(topic, localized);
            effectiveSummary = p.hero() + " and " + p.mentor() + " teach \"" + effectiveTitle + "\" inside " + p.worldName() + ".";
            referenceNote = "// Educational Walkthrough: " + effectiveTitle + "\n// Key Rule: " + explanation;
            keywords = extractKeywords(topic, p.hero());
        } else {
            effectiveTitle = trimHeadline(topic);
            conceptKey = "general_flow";
            effectiveSummary = "Custom story inside " + p.worldName() + ": " + topic;
            explanation = p.hero() + " navigates \"" + effectiveTitle + "\" alongside " + p.mentor()
                + " while countering " + p.villain() + ".";
            referenceNote = "// Story Premise: " + topic + "\n// Starring: " + p.hero() + " & " + p.mentor() + " vs " + p.villain();
            keywords = extractKeywords(topic, p.hero());
        }

        return new DebugAnalysisResult(
            isEducational ? "topic" : "story",
            isEducational ? "Educational Concept" : "Original Story",
            "CLEAN",
            effectiveSummary,
            List.of(),
            referenceNote,
            conceptKey,
            effectiveTitle,
            explanation,
            keywords
        );
    }

    private List<ComicPanelDto> buildStoryModePanels(
        DebugAnalysisResult analysis,
        String lang,
        String universe,
        UniverseProfile p,
        GenreBeat mood
    ) {
        boolean isMovie = isCinemaUniverse(universe);
        boolean isEducational = "topic".equalsIgnoreCase(analysis.detectedLanguage());
        String topic = analysis.logicConceptTitle();
        String guideConcept = analysis.logicConceptExplanation();
        String focusKeyword = analysis.extractedSymbols().isEmpty() ? p.hero() : analysis.extractedSymbols().getFirst();

        String p1Lead = p.openingLead() + " [" + mood.tag() + "] Theme: " + topic;
        String p1Dialogue = p.hero() + ": \"" + p.catchphrase() + "\" Everyone focus — today's mission is " + topic + "!";
        String p1Reply = p.openingReply();

        String p2Title = isEducational ? "1. Core Premise: " + topic : "1. The Inciting Call";
        String p2Dialogue = isEducational
            ? p.hero() + ": Let's break down \"" + topic + "\" step by step — first, every piece needs a clear role!"
            : p.hero() + ": " + p.mentor() + ", here is what stands before us in " + p.worldName() + ": " + topic + "!";
        String p2Caption = isEducational
            ? "Concept Setup: Introducing \"" + topic + "\" inside " + p.worldName() + "."
            : p.hero() + " sets the stage for the unfolding adventure (" + mood.tag() + ").";

        String p3Title = isEducational ? "2. Live Demonstration" : "2. Into the Action";
        String p3Dialogue = isEducational
            ? p.mentor() + ": Watch closely! " + guideConcept
            : p.mentor() + ": Move together! Remember why `" + focusKeyword + "` decides how this unfolds!";
        String p3Caption = isEducational
            ? "Demonstration: " + p.mentor() + " puts \"" + topic + "\" directly into practice."
            : "Dynamic momentum builds across " + p.worldName() + "!";

        String p4Title = isEducational ? "3. Deep Insight — Close-Up" : "3. Turning Point — Close-Up";
        String p4Dialogue = isEducational
            ? p.hero() + ": That explains why it works! Look at the pattern — once you see the core rule, nothing breaks!"
            : p.hero() + ": Wait... look closer! Something about `" + focusKeyword + "` is about to shift!";
        String p4Caption = "DRAMATIC CLOSE-UP: " + p.hero() + " locks onto the decisive detail.";

        String p5Title = isEducational ? "4. The Challenge / Edge Case!" : "4. " + p.villain() + " Strikes!";
        String p5Dialogue = isEducational
            ? p.villain() + ": Not so fast! What happens to \"" + topic + "\" when heavy load or confusion strikes?!"
            : p.villain() + ": You think \"" + topic + "\" ends in your favor?! Face me in " + p.worldName() + "!";
        String p5Caption = "Climax collision! High tension forces " + p.hero() + " to prove every principle.";

        String p6Title = isEducational ? "5. Verified Answer & Reaction" : "5. Tactical Counter & Reaction";
        String p6Dialogue = isEducational
            ? p.closer() + ": Simple! " + guideConcept
            : p.closer() + ": Now, together — execute the counter-move on `" + focusKeyword + "`!";
        String p6Reply = p.hero() + ": Brilliant! That solves the crisis completely!";
        String p6Caption = isEducational
            ? "Challenge vs Verified Rule — " + topic + " mastered!"
            : p.villain() + " pushed back | " + p.hero() + " & " + p.mentor() + " hold the line!";

        String p7Title = isEducational ? "6. Memorable Takeaway" : "6. Legend of " + p.worldName();
        String p7Dialogue = mood.finaleLead() + " " + p.hero() + " & " + p.mentor() + " seal \"" + topic + "\" cleanly!";

        return List.of(
            buildPanel(1, isMovie, "action", universe, analysis,
                isMovie ? "WIDE OPENING BANNER" : "ACT I • OPENING SPREAD",
                (isMovie ? "REEL 01 // " : "CH.01 // ") + p.worldName().toUpperCase(Locale.ROOT),
                topic,
                p.hero(), p.role1(), p1Dialogue,
                p.mentor(), p1Reply,
                p1Lead, p.sfx1(), focusKeyword, null),

            buildPanel(2, isMovie, "action", universe, analysis,
                "CHARACTER INTRO // DIALOGUE", "BEAT 01", p2Title,
                p.hero(), p.role1(), p2Dialogue,
                null, null,
                p2Caption, p.sfx2(), topic, null),

            buildPanel(3, isMovie, "action", universe, analysis,
                "ACTION DEMONSTRATION", "BEAT 02", p3Title,
                p.mentor(), p.role3(), p3Dialogue,
                null, null,
                p3Caption, mood.sfxInspect(), focusKeyword, null),

            buildPanel(4, isMovie, "action", universe, analysis,
                "DRAMATIC CLOSE-UP", "CLOSE-UP", p4Title,
                p.hero(), p.role1(), p4Dialogue,
                null, null,
                p4Caption, mood.sfxInspect(), focusKeyword, null),

            buildPanel(5, isMovie, "action", universe, analysis,
                "DYNAMIC CLIMAX ACTION", "CLIMAX", p5Title,
                p.villain(), p.role2(), p5Dialogue,
                null, null,
                p5Caption, isMovie ? mood.sfxBugMovie() : mood.sfxBugAnime(), p.villain(), null),

            buildPanel(6, isMovie, "action", universe, analysis,
                "REACTION & COUNTER SPLIT", "COUNTER", p6Title,
                p.closer(), p.role3(), p6Dialogue,
                p.hero(), p6Reply,
                p6Caption, mood.sfxFix(), topic, null),

            buildPanel(7, isMovie, "action", universe, analysis,
                "CONCLUDING FINALE SCROLL", p.worldName().toUpperCase(Locale.ROOT), p7Title,
                p.closer(), localizationService.text(lang, "hero_role"), p7Dialogue,
                p.mentor(), p.closingAck(),
                localizationService.text(lang, "narrator_victory"), isMovie ? "FINALE" : "VICTORY!", "FINALE", null)
        );
    }

    public String buildComicTitle(DebugAnalysisResult analysis, String storyFormat, String favoriteGenre) {
        return buildComicTitle(analysis, storyFormat, favoriteGenre, "auto");
    }

    public String buildComicTitle(DebugAnalysisResult analysis, String storyFormat, String favoriteGenre, String storyUniverse) {
        boolean isMovie = "movie_comic".equalsIgnoreCase(storyFormat) || isCinemaUniverse(storyUniverse);
        String universe = resolveUniverse(analysis, isMovie, favoriteGenre, storyUniverse);
        UniverseProfile p = profileForUniverse(universe);
        if ("story".equalsIgnoreCase(analysis.detectedLanguage()) || "topic".equalsIgnoreCase(analysis.detectedLanguage())) {
            String prefix = isMovie ? "CINEMA SPREAD: " : "MANGA SPECIAL: ";
            return prefix + p.titleTheme() + " — " + analysis.logicConceptTitle();
        }
        String prefix = isMovie ? "CINEMA REEL: " : "MANGA CHAPTER: ";
        return prefix + p.titleTheme() + " vs. " + analysis.primaryErrorType();
    }

    public String resolveUniverse(DebugAnalysisResult analysis, boolean isMovie, String genre, String requestedUniverse) {
        if (requestedUniverse != null && !requestedUniverse.isBlank() && !"auto".equalsIgnoreCase(requestedUniverse.trim())) {
            return requestedUniverse.trim().toLowerCase(Locale.ROOT);
        }
        int seed = Math.abs((analysis.logicConceptKey() + "::" + analysis.detectedLanguage() + "::" + analysis.fixedCode().length()).hashCode());
        return switch (genre == null ? "" : genre.toLowerCase(Locale.ROOT)) {
            case "fantasy_quest" -> isMovie ? "baahubali" : "aot";
            case "cyberpunk_scifi" -> isMovie ? (seed % 2 == 0 ? "kalki" : "matrix") : "sololeveling";
            case "detective_noir" -> isMovie ? (seed % 2 == 0 ? "inception" : "pushpa_jawan") : "deathnote";
            case "space_opera" -> isMovie ? "interstellar" : "sololeveling";
            case "slice_of_life" -> isMovie ? "three_idiots" : "onepiece";
            default -> {
                if (isMovie) {
                    List<String> pool = new java.util.ArrayList<>(INDIAN_CINEMA_ROTATION);
                    pool.addAll(HOLLYWOOD_ROTATION);
                    yield pool.get(seed % pool.size());
                } else {
                    yield ANIME_ROTATION.get(seed % ANIME_ROTATION.size());
                }
            }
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

    public boolean isCinemaUniverse(String universe) {
        if (universe == null || universe.isBlank() || "auto".equalsIgnoreCase(universe)) {
            return false;
        }
        String u = universe.trim().toLowerCase(Locale.ROOT);
        return INDIAN_CINEMA_ROTATION.contains(u) || HOLLYWOOD_ROTATION.contains(u);
    }

    private String universeOpening(UniverseProfile p, String codeLang, String symbol, String conceptTitle, GenreBeat mood) {
        return p.openingLead() + " [" + mood.tag() + "] A " + codeLang.toUpperCase(Locale.ROOT)
            + " mission unfolds around `" + symbol + "` — " + conceptTitle + "!";
    }

    private String universeConclusion(UniverseProfile p, String conceptTitle, String breakthrough, GenreBeat mood) {
        return mood.finaleLead() + " " + conceptTitle + " in " + p.worldName() + ": " + breakthrough;
    }

    private ComicPanelDto buildPanel(
        int num,
        boolean isMovie,
        String genre,
        String universe,
        DebugAnalysisResult analysis,
        String shotType,
        String chapterLabel,
        String sceneTitle,
        String charName,
        String charRole,
        String dialogue,
        String secondaryCharacterName,
        String secondaryDialogue,
        String narrator,
        String sfx,
        String codeOverlay,
        String aiImageDataUrl
    ) {
        String svg = svgRenderer.renderPanelSvg(
            num,
            isMovie ? "movie_comic" : "anime_manga",
            genre,
            universe,
            analysis.primaryErrorType(),
            sfx,
            charName,
            codeOverlay,
            analysis.severity()
        );
        UniverseProfile p = profileForUniverse(universe);
        String styleHint = switch (visualStyleForUniverse(universe)) {
            case "indian_graphic_novel" -> "Cinematic photorealistic Indian epic graphic-novel illustration, warm golden-hour rim lighting, detailed metallic armor and rich textures, expressive heroic faces";
            case "western_comic" -> "Cinematic semi-realistic superhero graphic-novel illustration, dramatic dynamic lighting, detailed costumes and bold comic framing";
            default -> "High-detail cinematic Japanese anime key-frame illustration, crisp cel shading, expressive character faces and dramatic lighting";
        };
        String actionBeat = narrator == null ? "" : trimHeadline(narrator.replace("`", ""));
        String prompt = styleHint + ", set in " + p.worldName() + ", " + p.artStylePrompt()
            + ", shot: " + shotType + ", character focus: " + charName
            + (secondaryCharacterName != null ? " with " + secondaryCharacterName : "")
            + ", scene: " + sceneTitle
            + (actionBeat.isBlank() ? "" : ", action: " + actionBeat)
            + ". Preserve original costumes, hairstyles, weapons, and facial features. NO embedded speech text.";
        return new ComicPanelDto(
            num,
            shotType,
            chapterLabel,
            sceneTitle,
            charName,
            charRole,
            dialogue,
            secondaryCharacterName,
            secondaryDialogue,
            narrator,
            sfx,
            codeOverlay,
            prompt,
            svg,
            aiImageDataUrl
        );
    }

    public UniverseProfile profileForUniverse(String universe) {
        return switch (universe) {
            case "rrr" -> new UniverseProfile(
                "RRR • Fire & Water Arena", "RRR: Fire & Water Alliance",
                "Across blazing iron rails over tempestuous waters, Ram (Fire) and Bheem (Water) synchronize...",
                "For freedom and truth, Fire and Water strike as one!", "ROAR!", "SPLASH!",
                "Alluri Sitarama Raju", "Fire Warrior", "Governor Scott", "Armored Adversary",
                "Komaram Bheem", "Water Protector", "Ram & Bheem",
                "As you signal, brother — let the river rise!", "Fire and water honor every boundary forever!",
                "Ram in khaki / saffron archer attire alongside Bheem in denim vest beside blazing railway bridge"
            );
            case "kgf" -> new UniverseProfile(
                "KGF • El Dorado Gold Mines", "KGF: Rocky Bhai's Vault",
                "Deep inside Kolar's molten gold empire, Rocky Bhai commands the vault while enemies close in...",
                "If you break a promise in Kolar, the empire falls!", "BANG!", "CLANG!",
                "Rocky Bhai", "Kolar Sovereign", "Garuda", "Ruthless Rival",
                "Inayat Khalil", "Tactician", "Rocky Bhai & Reena",
                "The vaults are sealed, Bhai!", "Gold endures only when the rules hold true!",
                "Rocky Bhai in pinstriped black suit, long beard, sunglasses inside lantern-lit KGF gold quarry"
            );
            case "kalki" -> new UniverseProfile(
                "Kalki 2898 AD • Kashi Complex", "Kalki 2898: Complex Core",
                "Beneath the inverted pyramid of Kashi 2898 AD, Bhairava & Bujji intercept a rogue surge...",
                "Wait till Bujji calculates the odds — nothing beats Kashi tech!", "WARP!", "ZAP!",
                "Bhairava", "Cyber Hunter", "Commander Manas", "Complex Enforcer",
                "Ashwatthama", "Immortal Guardian", "Bhairava & Ashwatthama",
                "Even across millennia, duty never wavers.", "Ancient wisdom and future engineering stand united!",
                "Bhairava in futuristic weathered cyber armor with Bujji drone beside glowing pyramid"
            );
            case "pushpa_jawan" -> new UniverseProfile(
                "Pushpa • Red Sandalwood Syndicate", "Pushpa: Jhukega Nahi Build",
                "Deep inside the Seshachalam red sandalwood forest, Pushpa Raj guards every convoy route...",
                "Pushpa naam sunke flower samjha kya? Fire hai main!", "MASS!", "THAGGEDHE LE!",
                "Pushpa Raj", "Syndicate Boss", "Bhanwar Singh Shekhawat", "Rival Officer",
                "Keshava", "Loyal Confidant", "Pushpa Raj",
                "Every truck past the forest checkpost is counted, Pushpa!", "Jhukega Nahi — every path verified!",
                "Pushpa Raj with tousled curly hair, thick beard, patterned shirt in red sandalwood forest"
            );
            case "three_idiots" -> new UniverseProfile(
                "3 Idiots • ICE Campus", "All Is Well Debug Lab",
                "On the sunlit steps of Imperial College of Engineering, Rancho simplifies chaos into brilliance...",
                "Aal Izz Well — chase excellence, not fear!", "BINGO!", "DING!",
                "Rancho", "Brilliant Innovator", "Chatur Ramalingam", "Rote Challenger",
                "Farhan Qureshi", "Best Friend", "Raju & Rancho",
                "Hold on Rancho — explain how this even works!", "Excellence wins — Aal Izz Well!",
                "Rancho, Farhan, and Raju on sunny brick college courtyard steps with chalkboard"
            );
            case "spiderman" -> new UniverseProfile(
                "Spider-Man • Queens & NYC", "Spider-Man: Web-Slinger Chronicles",
                "Swinging between neon Manhattan towers and Queens rooftops, Peter Parker's Spider-Sense fires!",
                "With great logic comes great responsibility!", "THWIP!", "ZING!",
                "Peter Parker (Spider-Man)", "Web-Slinger", "Green Goblin", "Goblin Glider Foe",
                "MJ & Ned Leeds", "Queens Tech Desk", "Doctor Strange",
                "Peter, telemetry just lit up across Midtown!", "Neighborhood safe, timelines stitched cleanly!",
                "Spider-Man in classic red-and-blue webbed suit with expressive white eye lenses over NYC"
            );
            case "avengers" -> new UniverseProfile(
                "Marvel Avengers • Stark Tower", "Avengers: Iron Man Protocol",
                "Inside Avengers HQ hologram lab, Tony Stark & Steve Rogers spot an anomaly surging across the grid...",
                "JARVIS, isolate the core — Avengers Assemble!", "REPULSOR!", "WHIRR!",
                "Tony Stark (Iron Man)", "Armored Architect", "Ultron", "Rogue AI",
                "Steve Rogers", "Captain America", "Iron Man & Captain America",
                "We hold the line together, Tony!", "Earth's Mightiest Defenders keep the architecture intact!",
                "Tony Stark in red-and-gold Iron Man Mark armor beside Captain America's star shield"
            );
            case "matrix" -> new UniverseProfile(
                "The Matrix • Zion Code", "Matrix: Red-Pill Debugger",
                "Inside the cascading emerald Matrix construct, Neo and Morpheus bend pointers mid-air...",
                "Do not try to bend the code — realize the truth!", "GLITCH!", "RELOAD!",
                "Neo", "The One", "Agent Smith", "System Anomaly",
                "Morpheus", "Zion Captain", "Trinity & Neo",
                "I see the green stream shifting, Neo!", "Free from every corrupted reference in Zion!",
                "Neo and Morpheus in dark trench coats and sleek shades surrounded by emerald Matrix code rain"
            );
            case "interstellar" -> new UniverseProfile(
                "Interstellar • Gargantua", "Endurance Event Horizon",
                "Orbiting Gargantua black hole, Cooper & TARS adjust course before relativistic drift strikes...",
                "TARS, humor setting 75% — lock base case before horizon!", "WARP!", "THRUST!",
                "Joseph Cooper", "Endurance Pilot", "Dr. Mann Anomaly", "Orbital Sabotage",
                "TARS", "AI Tactician", "Murph & Cooper",
                "Affirmative, Cooper — exit condition holds at 100%!", "Across space and time, the equation resolves!",
                "Astronaut Cooper in NASA Endurance spacesuit with TARS monolith orbiting luminous black hole"
            );
            case "inception" -> new UniverseProfile(
                "Inception • Dream Stack", "Inception: Dream Stack",
                "Descending three dream layers beneath folding Parisian streets, Dom Cobb spins his brass totem...",
                "Stay awake — track every return back to reality!", "KICK!", "SPIN!",
                "Dom Cobb", "Extractor", "Mal Projection", "Stack Instability",
                "Arthur", "Point Man", "Cobb & Ariadne",
                "We have ten seconds before the synchronized kick!", "Totem still spins true — clean return from dream!",
                "Dom Cobb and Arthur in tailored suits amid surreal folding cityscapes and brass spinning top"
            );
            case "naruto" -> new UniverseProfile(
                "Naruto Shippuden • Konoha", "Konoha Shinobi Chronicles",
                "Standing atop Hokage Rock over Hidden Leaf Village, Naruto, Sasuke, and Kakashi sense trouble!",
                "That's my nindo — my ninja way! Believe it, Dattebayo!", "RASENGAN!", "CHIDORI!",
                "Naruto Uzumaki", "Nine-Tails Shinobi", "Sasuke Uchiha", "Sharingan Rival",
                "Kakashi Hatake", "Copy Ninja Sensei", "Team 7",
                "Read the enemy's seal closely, Naruto — my Sharingan sees it!", "Konoha's Will of Fire burns unbreakable!",
                "Naruto in orange-black Shippuden jacket, Kakashi with silver hair and mask, Sasuke with Sharingan"
            );
            case "onepiece" -> new UniverseProfile(
                "One Piece • Grand Line", "Straw Hat Grand Line",
                "Aboard the Thousand Sunny slicing rolling waves, Luffy, Zoro, and Nami chart the storm...",
                "I'm gonna be King of Clean Logic — Gomu Gomu!", "GOMU!", "DON!!",
                "Monkey D. Luffy", "Straw Hat Captain", "Blackbeard", "Yami Threat",
                "Roronoa Zoro", "Three-Sword Warrior", "Nami & Straw Hats",
                "Keep your swords steady, Luffy — let me slice the obstacle!", "Onward across the New World to the One Piece!",
                "Monkey D. Luffy in red vest and straw hat with Roronoa Zoro's three katanas on ship deck"
            );
            case "sololeveling" -> new UniverseProfile(
                "Solo Leveling • Red Gate", "SYSTEM: Arise Monarch",
                "Inside the towering Red Gate dungeon, the holographic [SYSTEM] warns Sung Jin-Woo...",
                "ARISE — step forth from the shadows!", "ARISE!", "SLASH!",
                "Sung Jin-Woo", "Shadow Monarch", "Statue of God", "Architect Boss",
                "Shadow Igris", "Blood-Red Knight", "Jin-Woo & Shadow Army",
                "Your Monarch commands hold — the shadow knights are ready!", "[QUEST COMPLETE] All dungeons cleared!",
                "Sung Jin-Woo with sharp glowing cyan eyes, Kasaka dagger, and crimson-plumed Igris knight"
            );
            case "deathnote" -> new UniverseProfile(
                "Death Note • Deduction", "Kira vs. L Mind Game",
                "Under midnight rain inside Task Force HQ, L locks eyes with Light while Ryuk laughs above...",
                "There is a 99.4% probability your move left a trace!", "SHINIGAMI!", "CHECKMATE!",
                "L Lawliet", "Master Detective", "Light Yagami", "Kira Strategist",
                "Ryuk", "Shinigami", "L & Near",
                "Heh heh! Humans are so interesting when traps collide!", "Logic wins the psychological chessboard!",
                "L Lawliet hunched barefoot, Light Yagami with brown hair & Death Note, Ryuk with spiky wings & apple"
            );
            case "demonslayer" -> new UniverseProfile(
                "Demon Slayer • Taisho Arena", "Hinokami Breathing",
                "Along mist-shrouded Taisho bamboo paths, Tanjiro draws his black Nichirin blade with Rengoku...",
                "Set your heart ablaze — Water & Sun Breathing!", "HINOKAMI!", "BREATH!",
                "Tanjiro Kamado", "Demon Slayer", "Muzan Kibutsuji", "Demon King",
                "Kyojuro Rengoku", "Flame Hashira", "Tanjiro & Nezuko",
                "Focus your Total Concentration Breathing, young Kamado!", "Sunlight breaks the longest night!",
                "Tanjiro in checkered green-black haori with forehead scar and flame-cloaked Rengoku"
            );
            case "aot" -> new UniverseProfile(
                "Attack on Titan • Wall Maria", "Scout Regiment Defense",
                "Soaring past Wall Maria on ODM gear, Captain Levi and Erwin confront the looming Titan breach...",
                "Give your hearts — Shinzo wo Sasageyo!", "SWOOSH!", "CLASH!",
                "Levi Ackerman", "Scout Captain", "Colossal Titan", "Wall Breacher",
                "Erwin Smith", "Commander", "Scout Regiment",
                "Hold formation, Levi — strike only when the opening appears!", "Beyond the walls lies hard-won clarity!",
                "Levi Ackerman in green Wings of Freedom cloak with dual blades beside Erwin Smith at Wall Maria"
            );
            default -> new UniverseProfile(
                "Mahishmati • Baahubali", "Chronicle of Mahishmati",
                "Atop Mahishmati's golden sandstone ramparts, Amarendra Baahubali and Kattappa face a royal crisis!",
                "Guard every life and invariant of Mahishmati with honor!", "THUD!", "SHRAK!",
                "Amarendra Baahubali", "Mahishmati Crown", "Bhallaladeva", "Armored Rival",
                "Kattappa", "Loyal Commander", "Sivagami Devi",
                "As you command, Maharaaj! Ramparts and guards stand ready!", "Long live the unbreakable Dharma of Mahishmati!",
                "Amarendra Baahubali in golden armor & crown, Bhallaladeva with spiked mace, bald bearded Kattappa with sword"
            );
        };
    }

    private GenreBeat genreBeatFor(String favoriteGenre) {
        return switch (favoriteGenre == null ? "" : favoriteGenre.toLowerCase(Locale.ROOT)) {
            case "slice_of_life" -> new GenreBeat(
                "COMEDY", "HAHA!", "BONK!", "FACEPALM!", "OOPS!", "CHILL!", "NICE!",
                "Wait—seriously?! Who wrote this without morning chai?!",
                "Step 1: %s's Comedy Setup",
                (hero, sym, lang) -> hero + " laughs: Relax! `" + sym + "` in " + lang + " looks totally harmless... right?",
                (v, t, e) -> v + " slips straight into " + t + "! (" + e + ")",
                (h, sym, exp) -> h + " high-fives `" + sym + "`: zero bugs! " + exp,
                (m, exp) -> m + " grins closely: Here is the punchline behind this logic — " + exp,
                (c, hint, fix) -> c + " chuckles: Easy fix! " + hint + " -> `" + fix + "`",
                (c, sym, br) -> c + " grabs snacks: `" + sym + "` is spotless! " + br,
                "Moral of the sitcom:"
            );
            case "detective_noir" -> new GenreBeat(
                "MYSTERY", "CLUE!", "SNAP!", "SUSPECT!", "GASP!", "SOLVED!", "VERIFIED!",
                "Every bug leaves fingerprints in the stack trace...",
                "1. Crime Scene: %s",
                (hero, sym, lang) -> hero + " opens the case file on " + lang + " symbol `" + sym + "`.",
                (v, t, e) -> "Suspect " + v + " tampered with " + t + ": " + e,
                (h, sym, exp) -> h + " clears `" + sym + "` of all suspicion: " + exp,
                (m, exp) -> m + " examines the forensic evidence up close: " + exp,
                (c, hint, fix) -> c + " cracks the alibi: " + hint + " (`" + fix + "`)",
                (c, sym, br) -> c + " stamps Case Closed on `" + sym + "`: " + br,
                "Case Closed —"
            );
            case "cyberpunk_scifi" -> new GenreBeat(
                "CYBER", "BOOT!", "PING!", "GLITCH!", "ALERT!", "PATCHED!", "ONLINE!",
                "Neural firewall online — scanning memory sectors...",
                "1. Neural Uplink: %s",
                (hero, sym, lang) -> hero + " jacks into the " + lang + " matrix via `" + sym + "`.",
                (v, t, e) -> "Rogue daemon " + v + " triggers " + t + ": " + e,
                (h, sym, exp) -> h + " syncs cyber-node `" + sym + "`: " + exp,
                (m, exp) -> m + " zooms into the telemetry core: " + exp,
                (c, hint, fix) -> c + " deploys hot-patch: " + hint + " -> `" + fix + "`",
                (c, sym, br) -> c + " locks the grid around `" + sym + "`: " + br,
                "System Hardened —"
            );
            case "fantasy_quest" -> new GenreBeat(
                "EPIC", "CLANG!", "SWOOSH!", "CURSE!", "CRACK!", "WARD!", "BLESSED!",
                "By royal decree, no cursed instruction shall pass!",
                "1. Royal Scroll: %s",
                (hero, sym, lang) -> hero + " unrolls the ancient " + lang + " scroll of `" + sym + "`.",
                (v, t, e) -> v + " unleashes the strike of " + t + ": " + e,
                (h, sym, exp) -> h + " blesses `" + sym + "` with clean runes: " + exp,
                (m, exp) -> m + " studies the prophecy up close: " + exp,
                (c, hint, fix) -> c + " forges the counter-ward: " + hint + " (`" + fix + "`)",
                (c, sym, br) -> c + " seals `" + sym + "` in gold: " + br,
                "Kingdom Decree —"
            );
            case "space_opera" -> new GenreBeat(
                "COSMIC", "WARP!", "THRUST!", "BREACH!", "MAYDAY!", "STABLE!", "ORBIT!",
                "Telemetry check across the event horizon...",
                "1. Launch Pad: %s",
                (hero, sym, lang) -> hero + " ignites " + lang + " thrusters for `" + sym + "`.",
                (v, t, e) -> "Hull breach from " + v + " (" + t + "): " + e,
                (h, sym, exp) -> h + " aligns orbital course for `" + sym + "`: " + exp,
                (m, exp) -> m + " inspects the warp equation up close: " + exp,
                (c, hint, fix) -> c + " seals the airlock: " + hint + " (`" + fix + "`)",
                (c, sym, br) -> c + " confirms smooth orbit for `" + sym + "`: " + br,
                "Mission Log —"
            );
            default -> new GenreBeat(
                "ACTION", null, "FLASH!", "CRASH!", "ドゴォ!", "COUNTER!", "SHING!",
                "Full power! Time to crush every runtime threat!",
                "1. %s Enters the Arena",
                (hero, sym, lang) -> hero + " steps onto the " + lang + " battlefield wielding `" + sym + "`!",
                (v, t, e) -> v + " strikes with " + t + ": " + e,
                (h, sym, exp) -> h + " powers up `" + sym + "` cleanly: " + exp,
                (m, exp) -> m + " locks eyes on the winning technique: " + exp,
                (c, hint, fix) -> c + " counters with precision: " + hint + " -> `" + fix + "`",
                (c, sym, br) -> c + " masters `" + sym + "`: " + br,
                "Victory Lesson —"
            );
        };
    }

    private String detectTopicConceptKey(String lower) {
        if (lower.contains("stack") || lower.contains("lifo") || lower.contains("push") || lower.contains("pop")) {
            return "stack_and_lifo";
        }
        if (lower.contains("recursion") || lower.contains("tree") || lower.contains("binary") || lower.contains("search")) {
            return "recursion_and_trees";
        }
        if (lower.contains("loop") || lower.contains("array") || lower.contains("sort") || lower.contains("iteration")) {
            return "loops_and_iteration";
        }
        if (lower.contains("thread") || lower.contains("async") || lower.contains("concurrent")) {
            return "async_and_concurrency";
        }
        return "general_flow";
    }

    private String explainEducationalTopic(String rawTopic, LocalizationService.ConceptCopy fallback) {
        String lower = rawTopic.toLowerCase(Locale.ROOT);
        if (lower.contains("binary search")) {
            return "Binary Search halves a sorted range each step (O(log n)): check middle, discard half, repeat until found.";
        }
        if (lower.contains("recursion")) {
            return "Recursion solves a big problem by breaking it into smaller identical subproblems ending at a base case.";
        }
        if (lower.contains("http") || lower.contains("api")) {
            return "HTTP works via client requests (method, headers, body) answered by stateless server status codes and payloads.";
        }
        if (lower.contains("dns")) {
            return "DNS translates human hostnames into IP addresses step-by-step across resolver, root, TLD, and authoritative servers.";
        }
        if (lower.contains("sql") || lower.contains("database") || lower.contains("index")) {
            return "Relational databases organize tables with keys and indexes (B-trees) so queries locate rows without full scans.";
        }
        if (lower.contains("neural") || lower.contains("ai")) {
            return "Neural networks transform inputs through layered weights and activations, adjusting weights via gradient descent.";
        }
        if (lower.contains("photosynthesis")) {
            return "Chloroplasts capture sunlight to convert water and carbon dioxide into glucose energy and released oxygen.";
        }
        if (lower.contains("gravity") || lower.contains("black hole") || lower.contains("relativity")) {
            return "Mass curves spacetime; objects follow geodesic paths while massive gravity slows passing time nearby.";
        }
        if (lower.contains("stack") || lower.contains("lifo")) {
            return "A Stack enforces Last-In First-Out (LIFO): push() adds on top, pop() removes the top, peek() inspects without removing.";
        }
        return trimHeadline(rawTopic) + ": " + fallback.explanation();
    }

    private String trimHeadline(String text) {
        String clean = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        if (clean.length() <= 68) {
            return clean;
        }
        return clean.substring(0, 65) + "...";
    }

    private List<String> extractKeywords(String topic, String defaultWord) {
        String[] tokens = topic.replaceAll("[^a-zA-Z0-9\\s]", " ").trim().split("\\s+");
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String t : tokens) {
            if (t.length() >= 4 && out.size() < 3) {
                out.add(t);
            }
        }
        return out.isEmpty() ? List.of(defaultWord) : out;
    }

    @FunctionalInterface private interface TriText { String apply(String a, String b, String c); }
    @FunctionalInterface private interface BiText { String apply(String a, String b); }

    private record GenreBeat(
        String tag, String sfx1, String sfxInspect, String sfxBugMovie, String sfxBugAnime, String sfxFix, String sfxClean,
        String p1Hook, String p2TitleFmt,
        TriText p2DialogueFn, TriText p3BugFn, TriText p3CleanFn, BiText p4Fn, TriText p5FixFn, TriText p5CleanFn,
        String finaleLead
    ) {
        String p2Title(String sym, String world) { return String.format(p2TitleFmt, sym, world); }
        String p2Dialogue(String hero, String sym, String lang) { return p2DialogueFn.apply(hero, sym, lang); }
        String p3BugDialogue(String villain, String title, String exp) { return p3BugFn.apply(villain, title, exp); }
        String p3CleanDialogue(String hero, String sym, String exp) { return p3CleanFn.apply(hero, sym, exp); }
        String p4Dialogue(String mentor, String exp) { return p4Fn.apply(mentor, exp); }
        String p5FixDialogue(String closer, String hint, String fix) { return p5FixFn.apply(closer, hint, fix); }
        String p5CleanDialogue(String closer, String sym, String br) { return p5CleanFn.apply(closer, sym, br); }
    }

    private String firstNonBlankLine(String text) {
        if (text == null) return "";
        for (String line : text.split("\\R")) {
            String t = line.trim();
            if (!t.isBlank() && !t.startsWith("import ") && !t.startsWith("package ") && !t.startsWith("public class ")
                && !t.startsWith("//")) {
                return t;
            }
        }
        return "";
    }

    private String firstDiffLine(String fixedCode, int lineNumber) {
        if (fixedCode == null) return "";
        String[] lines = fixedCode.split("\\R", -1);
        int idx = Math.max(0, Math.min(lines.length - 1, lineNumber - 1));
        String candidate = lines[idx].trim();
        if (candidate.isEmpty() || candidate.startsWith("import ") || candidate.startsWith("package ")
            || candidate.startsWith("public class ")) {
            return firstNonBlankLine(fixedCode);
        }
        return candidate;
    }

    public record UniverseProfile(
        String worldName,
        String titleTheme,
        String openingLead,
        String catchphrase,
        String sfx1,
        String sfx2,
        String hero,
        String role1,
        String villain,
        String role2,
        String mentor,
        String role3,
        String closer,
        String openingReply,
        String closingAck,
        String artStylePrompt
    ) {}
}
