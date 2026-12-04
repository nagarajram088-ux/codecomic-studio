package com.codecomic.service;

import com.codecomic.dto.CodeDiagnostic;
import com.codecomic.dto.ComicPanelDto;
import com.codecomic.dto.DebugAnalysisResult;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Transforms a code debugging diagnosis and core logic concept into a 6-panel
 * graphic-novel page spread tailored across Indian Cinema (Baahubali, RRR, KGF, Kalki, Pushpa/Jawan, 3 Idiots),
 * Hollywood (Avengers, Matrix, Interstellar, Inception), and Anime Legends (Naruto, One Piece, Solo Leveling,
 * Death Note, Demon Slayer, Attack on Titan).
 */
@Service
public class ComicStoryboardEngine {

    private static final List<String> INDIAN_CINEMA_ROTATION = List.of(
        "baahubali", "rrr", "kgf", "kalki", "pushpa_jawan", "three_idiots"
    );
    private static final List<String> HOLLYWOOD_ROTATION = List.of(
        "avengers", "matrix", "interstellar", "inception"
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
        boolean isMovie = "movie_comic".equalsIgnoreCase(storyFormat);
        boolean isClean = "CLEAN".equalsIgnoreCase(analysis.severity());
        boolean isStack = "stack_and_lifo".equals(analysis.logicConceptKey());
        String universe = resolveUniverse(analysis, isMovie, favoriteGenre, storyUniverse);
        LocalizationService.ConceptCopy concept = localizationService.conceptFor(analysis.logicConceptKey(), lang);

        String heroSymbol = analysis.extractedSymbols().isEmpty() ? "mainFlow" : analysis.extractedSymbols().getFirst();
        CodeDiagnostic topDiag = analysis.diagnostics().isEmpty() ? null : analysis.diagnostics().getFirst();
        int bugLine = topDiag != null ? topDiag.line() : 1;
        String bugExcerpt = topDiag != null && !topDiag.sourceExcerpt().isBlank()
            ? topDiag.sourceExcerpt()
            : firstNonBlankLine(analysis.fixedCode());

        UniverseProfile profile = profileForUniverse(universe);
        String worldLead = universeOpening(profile, analysis.detectedLanguage(), heroSymbol, concept.title());
        String worldEnd = universeConclusion(profile, concept.title(), concept.metaphorBreakthrough());

        String p1Dialogue = isStack
            ? concept.metaphorSetup()
            : profile.catchphrase() + " " + concept.metaphorSetup();
        String p1Sfx = profile.sfx1();

        String p2Title = isStack ? "1. PUSH() — Add to the Top" : "1. " + heroSymbol + " in " + profile.worldName();
        String p2Dialogue = isStack
            ? profile.hero() + ": New item arrives in " + profile.worldName() + " — pushing onto the top!"
            : String.format(localizationService.text(lang, "narrator_setup"), analysis.detectedLanguage().toUpperCase(Locale.ROOT), heroSymbol);
        String p2Caption = isStack
            ? profile.hero() + " locks the latest item at the top!"
            : profile.hero() + " initializes `" + heroSymbol + "` inside " + profile.worldName() + ".";

        String p3Title = isStack
            ? (isClean ? "2. POP() — Remove the Top" : "2. POP() / " + analysis.primaryErrorType() + "!")
            : (isClean ? localizationService.text(lang, "scene_2_clean")
                : String.format(localizationService.text(lang, "scene_2_bug"), analysis.primaryErrorType()));
        String p3Dialogue = topDiag != null
            ? profile.villain() + " strikes with " + topDiag.title() + ": " + topDiag.explanation()
            : (isStack ? profile.hero() + " releases only the topmost item — never disturbing what sits below!" : concept.explanation());
        String p3Caption = isClean
            ? profile.worldName() + ": Last in comes out first — invariant holds!"
            : "Line " + bugLine + ": " + bugExcerpt;
        String p3Sfx = isStack ? "SHRAK!" : (isClean ? "SHING!" : (isMovie ? "CRASH!" : "ドゴォ!"));

        String p4Title = isStack ? "3. PEEK() / TOP() — Just Look" : String.format(localizationService.text(lang, "scene_3"), concept.title());
        String p4Dialogue = isStack
            ? profile.mentor() + ": Peek without popping! Inspecting `" + heroSymbol + "` leaves the sequence intact."
            : profile.mentor() + ": " + concept.explanation();
        String p4Caption = concept.metaphorBreakthrough();
        String p4Sfx = isMovie ? "INSPECT!" : ("ja".equals(lang) ? "ピコーン!" : "FLASH!");

        String p5Title = isStack ? "4. Overflow & Underflow Guards" : localizationService.text(lang, "scene_4");
        String p5Dialogue = topDiag != null
            ? profile.closer() + " counters: " + topDiag.fixHint()
            : profile.closer() + ": Push past capacity causes Overflow; popping an empty frame causes Underflow!";
        String p5Caption = isStack
            ? "Overflow (Full Capacity)  |  Underflow (Empty Frame)"
            : "Hazard: " + analysis.primaryErrorType() + "  |  Safe Guard Applied";
        String p5Sfx = isStack ? "OVERFLOW!" : (isClean ? "GUARDED!" : "CRITICAL!");

        String p6Title = localizationService.text(lang, "scene_6");
        String p6Sfx = isMovie ? "FINALE" : ("ja".equals(lang) ? "完!" : "LEVEL UP!");

        return List.of(
            buildPanel(1, isMovie, favoriteGenre, universe, analysis,
                isMovie ? "EXT. CINEMA SPREAD — WIDE BANNER" : "ACT I • ANIME OPENING",
                (isMovie ? "REEL 01 // " : "CH.01 // ") + profile.worldName().toUpperCase(Locale.ROOT),
                localizationService.text(lang, "scene_1"),
                profile.hero(), profile.role1(),
                p1Dialogue, worldLead, p1Sfx, heroSymbol + " (" + analysis.detectedLanguage() + ")", null),

            buildPanel(2, isMovie, favoriteGenre, universe, analysis,
                "ACTION FRAME 01", "STEP 01", p2Title,
                profile.hero(), profile.role1(),
                p2Dialogue, p2Caption, profile.sfx2(), "1: " + heroSymbol, null),

            buildPanel(3, isMovie, favoriteGenre, universe, analysis,
                "CLIMAX FRAME 02", "STEP 02", p3Title,
                profile.villain(), profile.role2(),
                p3Dialogue, p3Caption, p3Sfx, "L" + bugLine + ": " + bugExcerpt, null),

            buildPanel(4, isMovie, favoriteGenre, universe, analysis,
                "BREAKTHROUGH FRAME 03", "STEP 03", p4Title,
                profile.mentor(), profile.role3(),
                p4Dialogue, p4Caption, p4Sfx, concept.title(), null),

            buildPanel(5, isMovie, favoriteGenre, universe, analysis,
                "SPLIT FRAME 04", "STEP 04", p5Title,
                profile.closer(), localizationService.text(lang, "hero_role"),
                p5Dialogue, p5Caption, p5Sfx, isStack ? "Guard: !empty()" : firstDiffLine(analysis.fixedCode(), bugLine), null),

            buildPanel(6, isMovie, favoriteGenre, universe, analysis,
                "WIDE FINALE SCROLL", profile.worldName().toUpperCase(Locale.ROOT),
                p6Title,
                profile.closer(), localizationService.text(lang, "hero_role"),
                worldEnd, localizationService.text(lang, "narrator_victory"), p6Sfx, "VICTORY", null)
        );
    }

    public String buildComicTitle(DebugAnalysisResult analysis, String storyFormat, String favoriteGenre) {
        return buildComicTitle(analysis, storyFormat, favoriteGenre, "auto");
    }

    public String buildComicTitle(DebugAnalysisResult analysis, String storyFormat, String favoriteGenre, String storyUniverse) {
        boolean isMovie = "movie_comic".equalsIgnoreCase(storyFormat);
        String universe = resolveUniverse(analysis, isMovie, favoriteGenre, storyUniverse);
        UniverseProfile p = profileForUniverse(universe);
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

    private String universeOpening(UniverseProfile p, String codeLang, String symbol, String conceptTitle) {
        return p.openingLead() + " A critical " + codeLang.toUpperCase(Locale.ROOT)
            + " mission unfolds around `" + symbol + "` — revealing: " + conceptTitle + "!";
    }

    private String universeConclusion(UniverseProfile p, String conceptTitle, String breakthrough) {
        return "Thus, " + conceptTitle + ": In " + p.worldName() + ", and in Computer Science — " + breakthrough;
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
        String prompt = (isMovie ? "Cinematic movie panel in " : "Expressive animated anime manga panel in ")
            + p.artStylePrompt() + ", featuring " + charName + ", scene: " + sceneTitle
            + ", visualizing " + analysis.logicConceptTitle()
            + ". NO text bubbles, NO words baked into artwork.";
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

    public UniverseProfile profileForUniverse(String universe) {
        return switch (universe) {
            case "rrr" -> new UniverseProfile(
                "RRR • Fire & Water Arena", "RRR: Fire & Water Alliance",
                "Across blazing iron rails under siege, Ram (Fire) and Bheem (Water) synchronize timing...",
                "Unite Fire and Water execution!", "ROAR!", "SPLASH!",
                "Alluri Raju", "Commander", "Scott Bug", "Runtime Foe", "Komaram Bheem", "Ally", "RRR Squad",
                "RRR Indian action cinema with fire sparks and surging water waves"
            );
            case "kgf" -> new UniverseProfile(
                "KGF • El Dorado Gold Mines", "KGF: Rocky Bhai's Vault",
                "Deep inside Kolar's molten gold empire, every vault guard must obey strict invariants...",
                "Violating the contract collapses the empire!", "BANG!", "CLANG!",
                "Rocky Bhai", "Architect", "Garuda Glitch", "Vault Saboteur", "Inayat Logic", "Strategist", "Monster Build",
                "KGF moody golden-noir cinema lighting with stacked gold bars"
            );
            case "kalki" -> new UniverseProfile(
                "Kalki 2898 AD • Kashi Complex", "Kalki 2898: Complex Core",
                "High beneath the inverted pyramid of Kashi 2898 AD, Bujji & Bhairava intercept a rogue fault...",
                "Time to upgrade the bounty unit!", "WARP!", "ZAP!",
                "Bhairava", "Cyber Hunter", "Commander Manas Bug", "Complex Threat", "Ashwatthama", "Immortal Mentor", "Kalki Core",
                "Kalki 2898 AD futuristic Indian cyber sci-fi aesthetics"
            );
            case "pushpa_jawan" -> new UniverseProfile(
                "Indian Action • Jawan & Pushpa", "Blockbuster Mass Build",
                "With swagger and precision, Vikram & Pushpa trace every corrupted state variable across the syndicate...",
                "Jhukega Nahi — Clean logic never bows!", "MASS!", "BOOM!",
                "Vikram Rathore", "Lead", "Kaleesha Bug", "Villain", "Azaad Sensei", "Planner", "Ready Build",
                "Indian blockbuster stylish action thriller cinema"
            );
            case "three_idiots" -> new UniverseProfile(
                "3 Idiots • ICE Campus", "All Is Well Debug Lab",
                "On the sunny courtyard steps of ICE, Rancho turns a intimidating bug into effortless clarity...",
                "Aal Izz Well — chase excellence!", "BINGO!", "DING!",
                "Rancho", "Innovator", "Chatur Crammer", "Syntax Trap", "Farhan", "Partner", "Raju Fixed",
                "3 Idiots vibrant Indian engineering college campus vibe"
            );
            case "avengers" -> new UniverseProfile(
                "Marvel Avengers • Stark Tower", "Avengers: Endgame Build",
                "Inside Stark Tower Lab, Tony & JARVIS detect an anomaly surging across the Arc Reactor bus...",
                "JARVIS, isolate the execution thread!", "REPULSOR!", "WHIRR!",
                "Tony Stark", "Iron Architect", "Ultron Bug", "AI Rogue", "JARVIS", "HUD Mentor", "Steve Clean",
                "Marvel Avengers high-tech holographic Stark workshop art"
            );
            case "matrix" -> new UniverseProfile(
                "The Matrix • Zion Code", "Matrix: Red-Pill Debugger",
                "Inside the green raining construct, Morpheus stops bullet-time pointers right in mid-air...",
                "Free your mind from bad references!", "GLITCH!", "RELOAD!",
                "Neo", "The One", "Agent Smith", "Memory Leak", "Morpheus", "Operator", "Trinity Fix",
                "The Matrix green digital rain noir cyber action cinema"
            );
            case "interstellar" -> new UniverseProfile(
                "Interstellar • Gargantua", "Endurance Event Horizon",
                "Orbiting Gargantua black hole, Cooper & TARS adjust base cases before time dilation crashes the loop...",
                "TARS, calibrate exit condition — 100%!", "WARP!", "THRUST!",
                "Cooper", "Pilot", "Singularity Bug", "Infinite Loop", "TARS", "AI Tactician", "Murph Solution",
                "Interstellar deep-space IMAX Gargantua accretion disk sci-fi"
            );
            case "inception" -> new UniverseProfile(
                "Inception • Dream Stack", "Inception: Call Stack",
                "Descending three dream frames deep, Dom Cobb spins his totem to guard every pop() return...",
                "Stay awake — track every frame on the stack!", "KICK!", "SPIN!",
                "Dom Cobb", "Extractor", "Projection Glitch", "Stack Corruption", "Arthur", "Point Man", "Eames Clean",
                "Inception surreal folding skyline thriller cinematography"
            );
            case "naruto" -> new UniverseProfile(
                "Naruto Shippuden • Konoha", "Konoha Shadow-Clone Logic",
                "Beneath the Hokage Mountain in Hidden Konoha, Naruto summons chakra clones to expose every bug...",
                "Believe it — Dattebayo!", "RASENGAN!", "POOF!",
                "Naruto Uzumaki", "Shinobi Hero", "Madara Glitch", "S-Rank Bug", "Kakashi Sensei", "Jounin Mentor", "Hokage Build",
                "Naruto Shippuden dynamic anime manga style with Rasengan aura"
            );
            case "onepiece" -> new UniverseProfile(
                "One Piece • Grand Line", "Straw Hat Grand Line",
                "Aboard the Thousand Sunny slicing across stormy waves, Luffy & Zoro smash every boundary bug...",
                "Set sail for zero bugs — Gomu Gomu Guard!", "GOMU!", "DON!!",
                "Monkey D. Luffy", "Captain", "Blackbeard Bug", "Yami Threat", "Roronoa Zoro", "Swordsman", "Gear-5 Build",
                "One Piece vibrant anime style aboard the Thousand Sunny ocean"
            );
            case "sololeveling" -> new UniverseProfile(
                "Solo Leveling • Red Gate", "SYSTEM: Arise Debugger",
                "Inside the glowing S-Rank Dungeon, the holographic SYSTEM window flashes to Sung Jin-Woo...",
                "ARISE — extract clean logic from the shadows!", "ARISE!", "SLASH!",
                "Sung Jin-Woo", "Shadow Monarch", "Architect Statue", "Fatal Boss", "System HUD", "Quest Guide", "Shadow Igris",
                "Solo Leveling glowing cyan and purple necromancer manhwa anime art"
            );
            case "deathnote" -> new UniverseProfile(
                "Death Note • Deduction", "Kira vs. L Logic Case",
                "Under stormy midnight lightning, L uncovers the flawed boolean predicate written inside the notebook...",
                "There is a 99% probability that condition mutates state!", "SHINIGAMI!", "CHECKMATE!",
                "L Lawliet", "Detective", "Kira Trap", "Logic Tamper", "Near", "Analyst", "Truth Ledger",
                "Death Note high-contrast gothic anime thriller lighting"
            );
            case "demonslayer" -> new UniverseProfile(
                "Demon Slayer • Taisho Arena", "Hinokami Bug Breathing",
                "With Water & Sun Breathing glowing around his Nichirin blade, Tanjiro severs the fatal exception...",
                "Water Breathing Eleventh Form — Clean Code Calm!", "WATER SLASH!", "BREATH!",
                "Tanjiro Kamado", "Slayer", "Muzan Exception", "Upper Bug", "Rengoku", "Flame Hashira", "Nezuko Guard",
                "Demon Slayer ufotable-style flowing water dragon anime brushwork"
            );
            case "aot" -> new UniverseProfile(
                "Attack on Titan • Wall Maria", "Scout Regiment Defense",
                "Launching Omni-Directional Maneuver Gear past Wall Maria, Captain Levi spots the off-by-one breach...",
                "Dedicate your guards — Shinzo wo Sasageyo!", "SWOOSH!", "CLASH!",
                "Levi Ackerman", "Captain", "Colossal Bug", "Bounds Breach", "Erwin Smith", "Commander", "Scout Build",
                "Attack on Titan intense ink screentone manga aesthetic"
            );
            default -> new UniverseProfile(
                "Mahishmati • Baahubali", "Chronicle of Mahishmati",
                "In the mighty kingdom of Mahishmati, a fierce runtime crisis looms across the citadel ramparts...",
                "Guard the realm with clean invariants!", "THUD!", "SHRAK!",
                "Maharaaj Rex", "Code Sovereign", "Bhalla Bug", "Siege Fault", "Senapati", "Master Tactician", "Royal Guard",
                "Baahubali epic Indian historical war cinema with golden shields"
            );
        };
    }

    private String firstNonBlankLine(String text) {
        if (text == null) return "";
        for (String line : text.split("\\R")) {
            String t = line.trim();
            if (!t.isBlank() && !t.startsWith("import ") && !t.startsWith("package ") && !t.startsWith("public class ")) {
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
        if (candidate.isEmpty() || candidate.startsWith("import ") || candidate.startsWith("package ") || candidate.startsWith("public class ")) {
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
        String artStylePrompt
    ) {}
}
