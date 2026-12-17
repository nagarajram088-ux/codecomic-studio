import { conceptFor, normalizeLang, uiText } from "./localization.mjs";
import { renderPanelSvg, visualStyleForUniverse } from "./svg-renderer.mjs";

const INDIAN_CINEMA_ROTATION = [
    "baahubali", "rrr", "kgf", "kalki", "pushpa_jawan", "three_idiots",
];
const HOLLYWOOD_ROTATION = [
    "spiderman", "avengers", "matrix", "interstellar", "inception",
];
const ANIME_ROTATION = [
    "naruto", "onepiece", "sololeveling", "deathnote", "demonslayer", "aot",
];

export { visualStyleForUniverse };

function javaHashAbs(str) {
    let h = 0;
    for (let i = 0; i < str.length; i++) {
        h = (Math.imul(31, h) + str.charCodeAt(i)) | 0;
    }
    if (h === -2147483648) return 0;
    return Math.abs(h);
}

export function isCinemaUniverse(universe) {
    if (!universe || !universe.trim() || universe.trim().toLowerCase() === "auto") {
        return false;
    }
    const u = universe.trim().toLowerCase();
    return INDIAN_CINEMA_ROTATION.includes(u) || HOLLYWOOD_ROTATION.includes(u);
}

export function resolveUniverse(analysis, isMovie, genre, requestedUniverse) {
    if (requestedUniverse && requestedUniverse.trim() && requestedUniverse.trim().toLowerCase() !== "auto") {
        return requestedUniverse.trim().toLowerCase();
    }
    const fixedLen = (analysis.fixedCode || "").length;
    const seed = javaHashAbs(`${analysis.logicConceptKey || ""}::${analysis.detectedLanguage || ""}::${fixedLen}`);
    switch ((genre || "").toLowerCase()) {
        case "fantasy_quest":
            return isMovie ? "baahubali" : "aot";
        case "cyberpunk_scifi":
            return isMovie ? (seed % 2 === 0 ? "kalki" : "matrix") : "sololeveling";
        case "detective_noir":
            return isMovie ? (seed % 2 === 0 ? "inception" : "pushpa_jawan") : "deathnote";
        case "space_opera":
            return isMovie ? "interstellar" : "sololeveling";
        case "slice_of_life":
            return isMovie ? "three_idiots" : "onepiece";
        default:
            if (isMovie) {
                const pool = [...INDIAN_CINEMA_ROTATION, ...HOLLYWOOD_ROTATION];
                return pool[seed % pool.length];
            }
            return ANIME_ROTATION[seed % ANIME_ROTATION.length];
    }
}

export function profileForUniverse(universe) {
    switch (universe) {
        case "rrr":
            return {
                worldName: "RRR • Fire & Water Arena",
                titleTheme: "RRR: Fire & Water Alliance",
                openingLead: "Across blazing iron rails over tempestuous waters, Ram (Fire) and Bheem (Water) synchronize...",
                catchphrase: "For freedom and truth, Fire and Water strike as one!",
                sfx1: "ROAR!",
                sfx2: "SPLASH!",
                hero: "Alluri Sitarama Raju",
                role1: "Fire Warrior",
                villain: "Governor Scott",
                role2: "Armored Adversary",
                mentor: "Komaram Bheem",
                role3: "Water Protector",
                closer: "Ram & Bheem",
                openingReply: "As you signal, brother — let the river rise!",
                closingAck: "Fire and water honor every boundary forever!",
                artStylePrompt: "Ram in khaki / saffron archer attire alongside Bheem in denim vest beside blazing railway bridge",
            };
        case "kgf":
            return {
                worldName: "KGF • El Dorado Gold Mines",
                titleTheme: "KGF: Rocky Bhai's Vault",
                openingLead: "Deep inside Kolar's molten gold empire, Rocky Bhai commands the vault while enemies close in...",
                catchphrase: "If you break a promise in Kolar, the empire falls!",
                sfx1: "BANG!",
                sfx2: "CLANG!",
                hero: "Rocky Bhai",
                role1: "Kolar Sovereign",
                villain: "Garuda",
                role2: "Ruthless Rival",
                mentor: "Inayat Khalil",
                role3: "Tactician",
                closer: "Rocky Bhai & Reena",
                openingReply: "The vaults are sealed, Bhai!",
                closingAck: "Gold endures only when the rules hold true!",
                artStylePrompt: "Rocky Bhai in pinstriped black suit, long beard, sunglasses inside lantern-lit KGF gold quarry",
            };
        case "kalki":
            return {
                worldName: "Kalki 2898 AD • Kashi Complex",
                titleTheme: "Kalki 2898: Complex Core",
                openingLead: "Beneath the inverted pyramid of Kashi 2898 AD, Bhairava & Bujji intercept a rogue surge...",
                catchphrase: "Wait till Bujji calculates the odds — nothing beats Kashi tech!",
                sfx1: "WARP!",
                sfx2: "ZAP!",
                hero: "Bhairava",
                role1: "Cyber Hunter",
                villain: "Commander Manas",
                role2: "Complex Enforcer",
                mentor: "Ashwatthama",
                role3: "Immortal Guardian",
                closer: "Bhairava & Ashwatthama",
                openingReply: "Even across millennia, duty never wavers.",
                closingAck: "Ancient wisdom and future engineering stand united!",
                artStylePrompt: "Bhairava in futuristic weathered cyber armor with Bujji drone beside glowing pyramid",
            };
        case "pushpa_jawan":
            return {
                worldName: "Pushpa • Red Sandalwood Syndicate",
                titleTheme: "Pushpa: Jhukega Nahi Build",
                openingLead: "Deep inside the Seshachalam red sandalwood forest, Pushpa Raj guards every convoy route...",
                catchphrase: "Pushpa naam sunke flower samjha kya? Fire hai main!",
                sfx1: "MASS!",
                sfx2: "THAGGEDHE LE!",
                hero: "Pushpa Raj",
                role1: "Syndicate Boss",
                villain: "Bhanwar Singh Shekhawat",
                role2: "Rival Officer",
                mentor: "Keshava",
                role3: "Loyal Confidant",
                closer: "Pushpa Raj",
                openingReply: "Every truck past the forest checkpost is counted, Pushpa!",
                closingAck: "Jhukega Nahi — every path verified!",
                artStylePrompt: "Pushpa Raj with tousled curly hair, thick beard, patterned shirt in red sandalwood forest",
            };
        case "three_idiots":
            return {
                worldName: "3 Idiots • ICE Campus",
                titleTheme: "All Is Well Debug Lab",
                openingLead: "On the sunlit steps of Imperial College of Engineering, Rancho simplifies chaos into brilliance...",
                catchphrase: "Aal Izz Well — chase excellence, not fear!",
                sfx1: "BINGO!",
                sfx2: "DING!",
                hero: "Rancho",
                role1: "Brilliant Innovator",
                villain: "Chatur Ramalingam",
                role2: "Rote Challenger",
                mentor: "Farhan Qureshi",
                role3: "Best Friend",
                closer: "Raju & Rancho",
                openingReply: "Hold on Rancho — explain how this even works!",
                closingAck: "Excellence wins — Aal Izz Well!",
                artStylePrompt: "Rancho, Farhan, and Raju on sunny brick college courtyard steps with chalkboard",
            };
        case "spiderman":
            return {
                worldName: "Spider-Man • Queens & NYC",
                titleTheme: "Spider-Man: Web-Slinger Chronicles",
                openingLead: "Swinging between neon Manhattan towers and Queens rooftops, Peter Parker's Spider-Sense fires!",
                catchphrase: "With great logic comes great responsibility!",
                sfx1: "THWIP!",
                sfx2: "ZING!",
                hero: "Peter Parker (Spider-Man)",
                role1: "Web-Slinger",
                villain: "Green Goblin",
                role2: "Goblin Glider Foe",
                mentor: "MJ & Ned Leeds",
                role3: "Queens Tech Desk",
                closer: "Doctor Strange",
                openingReply: "Peter, telemetry just lit up across Midtown!",
                closingAck: "Neighborhood safe, timelines stitched cleanly!",
                artStylePrompt: "Spider-Man in classic red-and-blue webbed suit with expressive white eye lenses over NYC",
            };
        case "avengers":
            return {
                worldName: "Marvel Avengers • Stark Tower",
                titleTheme: "Avengers: Iron Man Protocol",
                openingLead: "Inside Avengers HQ hologram lab, Tony Stark & Steve Rogers spot an anomaly surging across the grid...",
                catchphrase: "JARVIS, isolate the core — Avengers Assemble!",
                sfx1: "REPULSOR!",
                sfx2: "WHIRR!",
                hero: "Tony Stark (Iron Man)",
                role1: "Armored Architect",
                villain: "Ultron",
                role2: "Rogue AI",
                mentor: "Steve Rogers",
                role3: "Captain America",
                closer: "Iron Man & Captain America",
                openingReply: "We hold the line together, Tony!",
                closingAck: "Earth's Mightiest Defenders keep the architecture intact!",
                artStylePrompt: "Tony Stark in red-and-gold Iron Man Mark armor beside Captain America's star shield",
            };
        case "matrix":
            return {
                worldName: "The Matrix • Zion Code",
                titleTheme: "Matrix: Red-Pill Debugger",
                openingLead: "Inside the cascading emerald Matrix construct, Neo and Morpheus bend pointers mid-air...",
                catchphrase: "Do not try to bend the code — realize the truth!",
                sfx1: "GLITCH!",
                sfx2: "RELOAD!",
                hero: "Neo",
                role1: "The One",
                villain: "Agent Smith",
                role2: "System Anomaly",
                mentor: "Morpheus",
                role3: "Zion Captain",
                closer: "Trinity & Neo",
                openingReply: "I see the green stream shifting, Neo!",
                closingAck: "Free from every corrupted reference in Zion!",
                artStylePrompt: "Neo and Morpheus in dark trench coats and sleek shades surrounded by emerald Matrix code rain",
            };
        case "interstellar":
            return {
                worldName: "Interstellar • Gargantua",
                titleTheme: "Endurance Event Horizon",
                openingLead: "Orbiting Gargantua black hole, Cooper & TARS adjust course before relativistic drift strikes...",
                catchphrase: "TARS, humor setting 75% — lock base case before horizon!",
                sfx1: "WARP!",
                sfx2: "THRUST!",
                hero: "Joseph Cooper",
                role1: "Endurance Pilot",
                villain: "Dr. Mann Anomaly",
                role2: "Orbital Sabotage",
                mentor: "TARS",
                role3: "AI Tactician",
                closer: "Murph & Cooper",
                openingReply: "Affirmative, Cooper — exit condition holds at 100%!",
                closingAck: "Across space and time, the equation resolves!",
                artStylePrompt: "Astronaut Cooper in NASA Endurance spacesuit with TARS monolith orbiting luminous black hole",
            };
        case "inception":
            return {
                worldName: "Inception • Dream Stack",
                titleTheme: "Inception: Dream Stack",
                openingLead: "Descending three dream layers beneath folding Parisian streets, Dom Cobb spins his brass totem...",
                catchphrase: "Stay awake — track every return back to reality!",
                sfx1: "KICK!",
                sfx2: "SPIN!",
                hero: "Dom Cobb",
                role1: "Extractor",
                villain: "Mal Projection",
                role2: "Stack Instability",
                mentor: "Arthur",
                role3: "Point Man",
                closer: "Cobb & Ariadne",
                openingReply: "We have ten seconds before the synchronized kick!",
                closingAck: "Totem still spins true — clean return from dream!",
                artStylePrompt: "Dom Cobb and Arthur in tailored suits amid surreal folding cityscapes and brass spinning top",
            };
        case "naruto":
            return {
                worldName: "Naruto Shippuden • Konoha",
                titleTheme: "Konoha Shinobi Chronicles",
                openingLead: "Standing atop Hokage Rock over Hidden Leaf Village, Naruto, Sasuke, and Kakashi sense trouble!",
                catchphrase: "That's my nindo — my ninja way! Believe it, Dattebayo!",
                sfx1: "RASENGAN!",
                sfx2: "CHIDORI!",
                hero: "Naruto Uzumaki",
                role1: "Nine-Tails Shinobi",
                villain: "Sasuke Uchiha",
                role2: "Sharingan Rival",
                mentor: "Kakashi Hatake",
                role3: "Copy Ninja Sensei",
                closer: "Team 7",
                openingReply: "Read the enemy's seal closely, Naruto — my Sharingan sees it!",
                closingAck: "Konoha's Will of Fire burns unbreakable!",
                artStylePrompt: "Naruto in orange-black Shippuden jacket, Kakashi with silver hair and mask, Sasuke with Sharingan",
            };
        case "onepiece":
            return {
                worldName: "One Piece • Grand Line",
                titleTheme: "Straw Hat Grand Line",
                openingLead: "Aboard the Thousand Sunny slicing rolling waves, Luffy, Zoro, and Nami chart the storm...",
                catchphrase: "I'm gonna be King of Clean Logic — Gomu Gomu!",
                sfx1: "GOMU!",
                sfx2: "DON!!",
                hero: "Monkey D. Luffy",
                role1: "Straw Hat Captain",
                villain: "Blackbeard",
                role2: "Yami Threat",
                mentor: "Roronoa Zoro",
                role3: "Three-Sword Warrior",
                closer: "Nami & Straw Hats",
                openingReply: "Keep your swords steady, Luffy — let me slice the obstacle!",
                closingAck: "Onward across the New World to the One Piece!",
                artStylePrompt: "Monkey D. Luffy in red vest and straw hat with Roronoa Zoro's three katanas on ship deck",
            };
        case "sololeveling":
            return {
                worldName: "Solo Leveling • Red Gate",
                titleTheme: "SYSTEM: Arise Monarch",
                openingLead: "Inside the towering Red Gate dungeon, the holographic [SYSTEM] warns Sung Jin-Woo...",
                catchphrase: "ARISE — step forth from the shadows!",
                sfx1: "ARISE!",
                sfx2: "SLASH!",
                hero: "Sung Jin-Woo",
                role1: "Shadow Monarch",
                villain: "Statue of God",
                role2: "Architect Boss",
                mentor: "Shadow Igris",
                role3: "Blood-Red Knight",
                closer: "Jin-Woo & Shadow Army",
                openingReply: "Your Monarch commands hold — the shadow knights are ready!",
                closingAck: "[QUEST COMPLETE] All dungeons cleared!",
                artStylePrompt: "Sung Jin-Woo with sharp glowing cyan eyes, Kasaka dagger, and crimson-plumed Igris knight",
            };
        case "deathnote":
            return {
                worldName: "Death Note • Deduction",
                titleTheme: "Kira vs. L Mind Game",
                openingLead: "Under midnight rain inside Task Force HQ, L locks eyes with Light while Ryuk laughs above...",
                catchphrase: "There is a 99.4% probability your move left a trace!",
                sfx1: "SHINIGAMI!",
                sfx2: "CHECKMATE!",
                hero: "L Lawliet",
                role1: "Master Detective",
                villain: "Light Yagami",
                role2: "Kira Strategist",
                mentor: "Ryuk",
                role3: "Shinigami",
                closer: "L & Near",
                openingReply: "Heh heh! Humans are so interesting when traps collide!",
                closingAck: "Logic wins the psychological chessboard!",
                artStylePrompt: "L Lawliet hunched barefoot, Light Yagami with brown hair & Death Note, Ryuk with spiky wings & apple",
            };
        case "demonslayer":
            return {
                worldName: "Demon Slayer • Taisho Arena",
                titleTheme: "Hinokami Breathing",
                openingLead: "Along mist-shrouded Taisho bamboo paths, Tanjiro draws his black Nichirin blade with Rengoku...",
                catchphrase: "Set your heart ablaze — Water & Sun Breathing!",
                sfx1: "HINOKAMI!",
                sfx2: "BREATH!",
                hero: "Tanjiro Kamado",
                role1: "Demon Slayer",
                villain: "Muzan Kibutsuji",
                role2: "Demon King",
                mentor: "Kyojuro Rengoku",
                role3: "Flame Hashira",
                closer: "Tanjiro & Nezuko",
                openingReply: "Focus your Total Concentration Breathing, young Kamado!",
                closingAck: "Sunlight breaks the longest night!",
                artStylePrompt: "Tanjiro in checkered green-black haori with forehead scar and flame-cloaked Rengoku",
            };
        case "aot":
            return {
                worldName: "Attack on Titan • Wall Maria",
                titleTheme: "Scout Regiment Defense",
                openingLead: "Soaring past Wall Maria on ODM gear, Captain Levi and Erwin confront the looming Titan breach...",
                catchphrase: "Give your hearts — Shinzo wo Sasageyo!",
                sfx1: "SWOOSH!",
                sfx2: "CLASH!",
                hero: "Levi Ackerman",
                role1: "Scout Captain",
                villain: "Colossal Titan",
                role2: "Wall Breacher",
                mentor: "Erwin Smith",
                role3: "Commander",
                closer: "Scout Regiment",
                openingReply: "Hold formation, Levi — strike only when the opening appears!",
                closingAck: "Beyond the walls lies hard-won clarity!",
                artStylePrompt: "Levi Ackerman in green Wings of Freedom cloak with dual blades beside Erwin Smith at Wall Maria",
            };
        default:
            return {
                worldName: "Mahishmati • Baahubali",
                titleTheme: "Chronicle of Mahishmati",
                openingLead: "Atop Mahishmati's golden sandstone ramparts, Amarendra Baahubali and Kattappa face a royal crisis!",
                catchphrase: "Guard every life and invariant of Mahishmati with honor!",
                sfx1: "THUD!",
                sfx2: "SHRAK!",
                hero: "Amarendra Baahubali",
                role1: "Mahishmati Crown",
                villain: "Bhallaladeva",
                role2: "Armored Rival",
                mentor: "Kattappa",
                role3: "Loyal Commander",
                closer: "Sivagami Devi",
                openingReply: "As you command, Maharaaj! Ramparts and guards stand ready!",
                closingAck: "Long live the unbreakable Dharma of Mahishmati!",
                artStylePrompt: "Amarendra Baahubali in golden armor & crown, Bhallaladeva with spiked mace, bald bearded Kattappa with sword",
            };
    }
}

function genreBeatFor(favoriteGenre) {
    switch ((favoriteGenre || "").toLowerCase()) {
        case "slice_of_life":
            return {
                tag: "COMEDY", sfx1: "HAHA!", sfxInspect: "BONK!", sfxBugMovie: "FACEPALM!", sfxBugAnime: "OOPS!", sfxFix: "CHILL!", sfxClean: "NICE!",
                p1Hook: "Wait—seriously?! Who wrote this without morning chai?!",
                p2Title: (sym) => `Step 1: ${sym}'s Comedy Setup`,
                p2Dialogue: (hero, sym, lang) => `${hero} laughs: Relax! \`${sym}\` in ${lang} looks totally harmless... right?`,
                p3BugDialogue: (v, t, e) => `${v} slips straight into ${t}! (${e})`,
                p3CleanDialogue: (h, sym, exp) => `${h} high-fives \`${sym}\`: zero bugs! ${exp}`,
                p4Dialogue: (m, exp) => `${m} grins closely: Here is the punchline behind this logic — ${exp}`,
                p5FixDialogue: (c, hint, fix) => `${c} chuckles: Easy fix! ${hint} -> \`${fix}\``,
                p5CleanDialogue: (c, sym, br) => `${c} grabs snacks: \`${sym}\` is spotless! ${br}`,
                finaleLead: "Moral of the sitcom:",
            };
        case "detective_noir":
            return {
                tag: "MYSTERY", sfx1: "CLUE!", sfxInspect: "SNAP!", sfxBugMovie: "SUSPECT!", sfxBugAnime: "GASP!", sfxFix: "SOLVED!", sfxClean: "VERIFIED!",
                p1Hook: "Every bug leaves fingerprints in the stack trace...",
                p2Title: (sym) => `1. Crime Scene: ${sym}`,
                p2Dialogue: (hero, sym, lang) => `${hero} opens the case file on ${lang} symbol \`${sym}\`.`,
                p3BugDialogue: (v, t, e) => `Suspect ${v} tampered with ${t}: ${e}`,
                p3CleanDialogue: (h, sym, exp) => `${h} clears \`${sym}\` of all suspicion: ${exp}`,
                p4Dialogue: (m, exp) => `${m} examines the forensic evidence up close: ${exp}`,
                p5FixDialogue: (c, hint, fix) => `${c} cracks the alibi: ${hint} (\`${fix}\`)`,
                p5CleanDialogue: (c, sym, br) => `${c} stamps Case Closed on \`${sym}\`: ${br}`,
                finaleLead: "Case Closed —",
            };
        case "cyberpunk_scifi":
            return {
                tag: "CYBER", sfx1: "BOOT!", sfxInspect: "PING!", sfxBugMovie: "GLITCH!", sfxBugAnime: "ALERT!", sfxFix: "PATCHED!", sfxClean: "ONLINE!",
                p1Hook: "Neural firewall online — scanning memory sectors...",
                p2Title: (sym) => `1. Neural Uplink: ${sym}`,
                p2Dialogue: (hero, sym, lang) => `${hero} jacks into the ${lang} matrix via \`${sym}\`.`,
                p3BugDialogue: (v, t, e) => `Rogue daemon ${v} triggers ${t}: ${e}`,
                p3CleanDialogue: (h, sym, exp) => `${h} syncs cyber-node \`${sym}\`: ${exp}`,
                p4Dialogue: (m, exp) => `${m} zooms into the telemetry core: ${exp}`,
                p5FixDialogue: (c, hint, fix) => `${c} deploys hot-patch: ${hint} -> \`${fix}\``,
                p5CleanDialogue: (c, sym, br) => `${c} locks the grid around \`${sym}\`: ${br}`,
                finaleLead: "System Hardened —",
            };
        case "fantasy_quest":
            return {
                tag: "EPIC", sfx1: "CLANG!", sfxInspect: "SWOOSH!", sfxBugMovie: "CURSE!", sfxBugAnime: "CRACK!", sfxFix: "WARD!", sfxClean: "BLESSED!",
                p1Hook: "By royal decree, no cursed instruction shall pass!",
                p2Title: (sym) => `1. Royal Scroll: ${sym}`,
                p2Dialogue: (hero, sym, lang) => `${hero} unrolls the ancient ${lang} scroll of \`${sym}\`.`,
                p3BugDialogue: (v, t, e) => `${v} unleashes the strike of ${t}: ${e}`,
                p3CleanDialogue: (h, sym, exp) => `${h} blesses \`${sym}\` with clean runes: ${exp}`,
                p4Dialogue: (m, exp) => `${m} studies the prophecy up close: ${exp}`,
                p5FixDialogue: (c, hint, fix) => `${c} forges the counter-ward: ${hint} (\`${fix}\`)`,
                p5CleanDialogue: (c, sym, br) => `${c} seals \`${sym}\` in gold: ${br}`,
                finaleLead: "Kingdom Decree —",
            };
        case "space_opera":
            return {
                tag: "COSMIC", sfx1: "WARP!", sfxInspect: "THRUST!", sfxBugMovie: "BREACH!", sfxBugAnime: "MAYDAY!", sfxFix: "STABLE!", sfxClean: "ORBIT!",
                p1Hook: "Telemetry check across the event horizon...",
                p2Title: (sym) => `1. Launch Pad: ${sym}`,
                p2Dialogue: (hero, sym, lang) => `${hero} ignites ${lang} thrusters for \`${sym}\`.`,
                p3BugDialogue: (v, t, e) => `Hull breach from ${v} (${t}): ${e}`,
                p3CleanDialogue: (h, sym, exp) => `${h} aligns orbital course for \`${sym}\`: ${exp}`,
                p4Dialogue: (m, exp) => `${m} inspects the warp equation up close: ${exp}`,
                p5FixDialogue: (c, hint, fix) => `${c} seals the airlock: ${hint} (\`${fix}\`)`,
                p5CleanDialogue: (c, sym, br) => `${c} confirms smooth orbit for \`${sym}\`: ${br}`,
                finaleLead: "Mission Log —",
            };
        default:
            return {
                tag: "ACTION", sfx1: null, sfxInspect: "FLASH!", sfxBugMovie: "CRASH!", sfxBugAnime: "ドゴォ!", sfxFix: "COUNTER!", sfxClean: "SHING!",
                p1Hook: "Full power! Time to crush every runtime threat!",
                p2Title: (sym) => `1. ${sym} Enters the Arena`,
                p2Dialogue: (hero, sym, lang) => `${hero} steps onto the ${lang} battlefield wielding \`${sym}\`!`,
                p3BugDialogue: (v, t, e) => `${v} strikes with ${t}: ${e}`,
                p3CleanDialogue: (h, sym, exp) => `${h} powers up \`${sym}\` cleanly: ${exp}`,
                p4Dialogue: (m, exp) => `${m} locks eyes on the winning technique: ${exp}`,
                p5FixDialogue: (c, hint, fix) => `${c} counters with precision: ${hint} -> \`${fix}\``,
                p5CleanDialogue: (c, sym, br) => `${c} masters \`${sym}\`: ${br}`,
                finaleLead: "Victory Lesson —",
            };
    }
}

export function buildPanels(analysis, spokenLanguage, storyFormat, favoriteGenre, storyUniverse = "auto") {
    const lang = normalizeLang(spokenLanguage);
    const isMovie = String(storyFormat || "").toLowerCase() === "movie_comic" || isCinemaUniverse(storyUniverse);
    const universe = resolveUniverse(analysis, isMovie, favoriteGenre, storyUniverse);
    const profile = profileForUniverse(universe);
    const mood = genreBeatFor(favoriteGenre);

    const det = String(analysis.detectedLanguage || "").toLowerCase();
    if (det === "story" || det === "topic") {
        return buildStoryModePanels(analysis, lang, universe, profile, mood);
    }

    const isClean = String(analysis.severity || "").toUpperCase() === "CLEAN";
    const isStack = analysis.logicConceptKey === "stack_and_lifo";
    const concept = conceptFor(analysis.logicConceptKey, lang);

    const heroSymbol = analysis.extractedSymbols && analysis.extractedSymbols.length > 0
        ? analysis.extractedSymbols[0]
        : "mainFlow";
    const topDiag = analysis.diagnostics && analysis.diagnostics.length > 0
        ? analysis.diagnostics[0]
        : null;
    const bugLine = topDiag ? topDiag.line : 1;
    const bugExcerpt = topDiag && topDiag.sourceExcerpt && topDiag.sourceExcerpt.trim()
        ? topDiag.sourceExcerpt
        : firstNonBlankLine(analysis.fixedCode);

    const worldLead = `${profile.openingLead} [${mood.tag}] A ${String(analysis.detectedLanguage || "").toUpperCase()} mission unfolds around \`${heroSymbol}\` — ${concept.title}!`;
    const worldEnd = `${mood.finaleLead} ${concept.title} in ${profile.worldName}: ${concept.metaphorBreakthrough}`;

    const p1Dialogue = isStack ? concept.metaphorSetup : `${mood.p1Hook} ${profile.catchphrase}`;
    const p1Reply = profile.openingReply;
    const p1Sfx = mood.sfx1 || profile.sfx1;

    const p2Title = isStack ? "1. PUSH() — Add to the Top" : mood.p2Title(heroSymbol, profile.worldName);
    const p2Dialogue = isStack
        ? `${profile.hero}: New element arrives in ${profile.worldName} — pushing cleanly onto the top!`
        : mood.p2Dialogue(profile.hero, heroSymbol, analysis.detectedLanguage);
    const p2Caption = isStack
        ? `${profile.hero} locks the latest element at the peak!`
        : uiText(lang, "narrator_setup", String(analysis.detectedLanguage || "").toUpperCase(), heroSymbol);

    const p3Title = isStack
        ? (isClean ? "2. POP() — Remove the Top" : `2. POP() / ${analysis.primaryErrorType}!`)
        : (isClean ? uiText(lang, "scene_2_clean") : uiText(lang, "scene_2_bug", analysis.primaryErrorType));
    const p3Dialogue = isStack
        ? `${profile.mentor} demonstrates LIFO pop on \`${heroSymbol}\` — last item in moves out first!`
        : (isClean
            ? mood.p3CleanDialogue(profile.hero, heroSymbol, concept.explanation)
            : `${profile.hero} tests \`${heroSymbol}\` around line ${bugLine} to trace \`${analysis.primaryErrorType}\`!`);
    const p3Caption = isClean
        ? (isStack ? `${profile.worldName}: Last-In First-Out invariant holds steady!` : `${profile.worldName}: \`${heroSymbol}\` runs cleanly with zero exceptions!`)
        : `${profile.hero} steps forward to inspect line ${bugLine} (\`${bugExcerpt}\`).`;

    const p4Title = isStack
        ? "3. PEEK() / TOP() — Close-Up"
        : uiText(lang, "scene_3", concept.title);
    const p4Dialogue = isStack
        ? `${profile.mentor}: Peek without popping! Looking closely at \`${heroSymbol}\` keeps every lower frame intact.`
        : mood.p4Dialogue(profile.mentor, concept.explanation);
    const p4Caption = `CLOSE-UP: ${uiText(lang, "narrator_concept", concept.title, concept.metaphorBreakthrough)}`;

    const p5Title = isClean
        ? "4. Stress-Test & Guard Check"
        : uiText(lang, "scene_2_bug", analysis.primaryErrorType);
    const p5Dialogue = topDiag
        ? mood.p3BugDialogue(profile.villain, topDiag.title, topDiag.explanation)
        : `${profile.villain}: Attempting edge-case ambush on \`${heroSymbol}\` — can your logic withstand the pressure?`;
    const p5Caption = isClean
        ? `${profile.villain} tests boundary load, but every assertion stands unbroken!`
        : uiText(lang, "narrator_climax", analysis.primaryErrorType, bugLine);
    const p5Sfx = isClean ? mood.sfxClean : (isMovie ? mood.sfxBugMovie : mood.sfxBugAnime);

    const p6Title = isStack ? "4. Overflow & Underflow Guards" : uiText(lang, "scene_4");
    const fixedPreview = firstDiffLine(analysis.fixedCode, bugLine);
    const p6Dialogue = topDiag
        ? mood.p5FixDialogue(profile.closer, topDiag.fixHint, fixedPreview)
        : (isStack
            ? `${profile.closer}: Push past capacity causes Overflow; popping an empty frame causes Underflow!`
            : mood.p5CleanDialogue(profile.closer, heroSymbol, concept.metaphorBreakthrough));
    const p6Reply = `${profile.hero}: Guard confirmed! \`${fixedPreview}\` holds firm!`;
    const p6Caption = isStack
        ? "Overflow (Full Capacity)  |  Underflow (Empty Frame)"
        : (isClean ? `Verified \`${heroSymbol}\`  |  Zero Runtime Risks` : `Line ${bugLine} Hazard (${analysis.primaryErrorType})  |  Guard Applied`);
    const p6Sfx = isStack ? "OVERFLOW!" : (isClean ? mood.sfxClean : mood.sfxFix);

    const p7Title = uiText(lang, "scene_6");
    const p7Sfx = isMovie ? "FINALE" : (lang === "ja" ? "完!" : "LEVEL UP!");

    return [
        buildPanel(1, isMovie, favoriteGenre, universe, analysis,
            isMovie ? "WIDE OPENING BANNER" : "ACT I • OPENING SPREAD",
            `${isMovie ? "REEL 01 // " : "CH.01 // "}${profile.worldName.toUpperCase()}`,
            uiText(lang, "scene_1"),
            profile.hero, profile.role1, p1Dialogue,
            profile.mentor, p1Reply,
            worldLead, p1Sfx, `${heroSymbol} (${analysis.detectedLanguage})`, null),

        buildPanel(2, isMovie, favoriteGenre, universe, analysis,
            "CHARACTER INTRO // DIALOGUE", "STEP 01", p2Title,
            profile.hero, profile.role1, p2Dialogue,
            null, null,
            p2Caption, profile.sfx2, `1: ${heroSymbol}`, null),

        buildPanel(3, isMovie, favoriteGenre, universe, analysis,
            "ACTION DEMONSTRATION", "STEP 02", p3Title,
            isStack ? profile.mentor : profile.hero, isStack ? profile.role3 : profile.role1, p3Dialogue,
            null, null,
            p3Caption, mood.sfxInspect, isStack ? "POP()" : `${heroSymbol}()`, null),

        buildPanel(4, isMovie, favoriteGenre, universe, analysis,
            "DRAMATIC CLOSE-UP", "INSIGHT", p4Title,
            profile.mentor, profile.role3, p4Dialogue,
            null, null,
            p4Caption, mood.sfxInspect, concept.title, null),

        buildPanel(5, isMovie, favoriteGenre, universe, analysis,
            "DYNAMIC CLIMAX ACTION", "CLASH", p5Title,
            profile.villain, profile.role2, p5Dialogue,
            null, null,
            p5Caption, p5Sfx, `L${bugLine}: ${bugExcerpt}`, null),

        buildPanel(6, isMovie, favoriteGenre, universe, analysis,
            "REACTION & SPLIT GUARD", "GUARD", p6Title,
            profile.closer, uiText(lang, "hero_role"), p6Dialogue,
            profile.hero, p6Reply,
            p6Caption, p6Sfx, isStack ? "Guard: !empty()" : fixedPreview, null),

        buildPanel(7, isMovie, favoriteGenre, universe, analysis,
            "CONCLUDING FINALE SCROLL", profile.worldName.toUpperCase(),
            p7Title,
            profile.closer, uiText(lang, "hero_role"), worldEnd,
            profile.mentor, profile.closingAck,
            uiText(lang, "narrator_victory"), p7Sfx, "VICTORY", null),
    ];
}

export function analyzeStoryTopic(rawTopic, spokenLanguage, storyUniverse, favoriteGenre) {
    const topic = rawTopic == null ? "" : rawTopic.trim();
    const universe = resolveUniverse(
        { detectedLanguage: "story", primaryErrorType: "Original Comic", severity: "CLEAN", errorSummary: "", diagnostics: [], fixedCode: "", logicConceptKey: "general_flow", logicConceptTitle: "Story", logicConceptExplanation: "", extractedSymbols: [] },
        isCinemaUniverse(storyUniverse),
        favoriteGenre,
        storyUniverse
    );
    const p = profileForUniverse(universe);
    const lower = topic.toLowerCase();
    const isBlank = !topic;

    const isEducational = !isBlank && (
        lower.includes("explain") || lower.includes("how ") || lower.includes("what is") ||
        lower.includes("learn") || lower.includes("teach") || lower.includes("algorithm") ||
        lower.includes("recursion") || lower.includes("stack") || lower.includes("queue") ||
        lower.includes("binary") || lower.includes("tree") || lower.includes("graph") ||
        lower.includes("database") || lower.includes("sql") || lower.includes("http") ||
        lower.includes("dns") || lower.includes("neural") || lower.includes("ai ") ||
        lower.includes("physics") || lower.includes("gravity") || lower.includes("photosynthesis") ||
        lower.includes("thread") || lower.includes("async") || lower.includes("cache") ||
        lower.includes("memory") || lower.includes("oop") || lower.includes("polymorphism") ||
        lower.includes("encryption") || lower.includes("api")
    );

    let effectiveTitle;
    let effectiveSummary;
    let conceptKey;
    let explanation;
    let referenceNote;
    let keywords;

    if (isBlank) {
        effectiveTitle = `${p.titleTheme} — ${genreBeatFor(favoriteGenre).tag} Special`;
        effectiveSummary = `An original cinematic adventure starring ${p.hero}, ${p.mentor}, and ${p.villain} inside ${p.worldName}.`;
        conceptKey = "general_flow";
        explanation = `${p.hero} and ${p.mentor} uncover a plot led by ${p.villain} across ${p.worldName} and triumph using teamwork and strategy.`;
        referenceNote = `// Auto-generated ${p.worldName} Comic Episode\n// Cast: ${p.hero}, ${p.mentor}, ${p.villain}`;
        keywords = [p.hero, p.villain, p.mentor];
    } else if (isEducational) {
        effectiveTitle = trimHeadline(topic);
        conceptKey = detectTopicConceptKey(lower);
        const localized = conceptFor(conceptKey, normalizeLang(spokenLanguage));
        explanation = explainEducationalTopic(topic, localized);
        effectiveSummary = `${p.hero} and ${p.mentor} teach "${effectiveTitle}" inside ${p.worldName}.`;
        referenceNote = `// Educational Walkthrough: ${effectiveTitle}\n// Key Rule: ${explanation}`;
        keywords = extractKeywords(topic, p.hero);
    } else {
        effectiveTitle = trimHeadline(topic);
        conceptKey = "general_flow";
        effectiveSummary = `Custom story inside ${p.worldName}: ${topic}`;
        explanation = `${p.hero} navigates "${effectiveTitle}" alongside ${p.mentor} while countering ${p.villain}.`;
        referenceNote = `// Story Premise: ${topic}\n// Starring: ${p.hero} & ${p.mentor} vs ${p.villain}`;
        keywords = extractKeywords(topic, p.hero);
    }

    return {
        detectedLanguage: isEducational ? "topic" : "story",
        primaryErrorType: isEducational ? "Educational Concept" : "Original Story",
        severity: "CLEAN",
        errorSummary: effectiveSummary,
        diagnostics: [],
        fixedCode: referenceNote,
        logicConceptKey: conceptKey,
        logicConceptTitle: effectiveTitle,
        logicConceptExplanation: explanation,
        extractedSymbols: keywords,
    };
}

function buildStoryModePanels(analysis, lang, universe, p, mood) {
    const isMovie = isCinemaUniverse(universe);
    const isEducational = String(analysis.detectedLanguage || "").toLowerCase() === "topic";
    const topic = analysis.logicConceptTitle;
    const guideConcept = analysis.logicConceptExplanation;
    const focusKeyword = analysis.extractedSymbols && analysis.extractedSymbols.length > 0
        ? analysis.extractedSymbols[0]
        : p.hero;

    const p1Lead = `${p.openingLead} [${mood.tag}] Theme: ${topic}`;
    const p1Dialogue = `${p.hero}: "${p.catchphrase}" Everyone focus — today's mission is ${topic}!`;
    const p1Reply = p.openingReply;

    const p2Title = isEducational ? `1. Core Premise: ${topic}` : "1. The Inciting Call";
    const p2Dialogue = isEducational
        ? `${p.hero}: Let's break down "${topic}" step by step — first, every piece needs a clear role!`
        : `${p.hero}: ${p.mentor}, here is what stands before us in ${p.worldName}: ${topic}!`;
    const p2Caption = isEducational
        ? `Concept Setup: Introducing "${topic}" inside ${p.worldName}.`
        : `${p.hero} sets the stage for the unfolding adventure (${mood.tag}).`;

    const p3Title = isEducational ? "2. Live Demonstration" : "2. Into the Action";
    const p3Dialogue = isEducational
        ? `${p.mentor}: Watch closely! ${guideConcept}`
        : `${p.mentor}: Move together! Remember why \`${focusKeyword}\` decides how this unfolds!`;
    const p3Caption = isEducational
        ? `Demonstration: ${p.mentor} puts "${topic}" directly into practice.`
        : `Dynamic momentum builds across ${p.worldName}!`;

    const p4Title = isEducational ? "3. Deep Insight — Close-Up" : "3. Turning Point — Close-Up";
    const p4Dialogue = isEducational
        ? `${p.hero}: That explains why it works! Look at the pattern — once you see the core rule, nothing breaks!`
        : `${p.hero}: Wait... look closer! Something about \`${focusKeyword}\` is about to shift!`;
    const p4Caption = `DRAMATIC CLOSE-UP: ${p.hero} locks onto the decisive detail.`;

    const p5Title = isEducational ? "4. The Challenge / Edge Case!" : `4. ${p.villain} Strikes!`;
    const p5Dialogue = isEducational
        ? `${p.villain}: Not so fast! What happens to "${topic}" when heavy load or confusion strikes?!`
        : `${p.villain}: You think "${topic}" ends in your favor?! Face me in ${p.worldName}!`;
    const p5Caption = `Climax collision! High tension forces ${p.hero} to prove every principle.`;

    const p6Title = isEducational ? "5. Verified Answer & Reaction" : "5. Tactical Counter & Reaction";
    const p6Dialogue = isEducational
        ? `${p.closer}: Simple! ${guideConcept}`
        : `${p.closer}: Now, together — execute the counter-move on \`${focusKeyword}\`!`;
    const p6Reply = `${p.hero}: Brilliant! That solves the crisis completely!`;
    const p6Caption = isEducational
        ? `Challenge vs Verified Rule — ${topic} mastered!`
        : `${p.villain} pushed back | ${p.hero} & ${p.mentor} hold the line!`;

    const p7Title = isEducational ? "6. Memorable Takeaway" : `6. Legend of ${p.worldName}`;
    const p7Dialogue = `${mood.finaleLead} ${p.hero} & ${p.mentor} seal "${topic}" cleanly!`;

    return [
        buildPanel(1, isMovie, "action", universe, analysis,
            isMovie ? "WIDE OPENING BANNER" : "ACT I • OPENING SPREAD",
            `${isMovie ? "REEL 01 // " : "CH.01 // "}${p.worldName.toUpperCase()}`,
            topic,
            p.hero, p.role1, p1Dialogue,
            p.mentor, p1Reply,
            p1Lead, p.sfx1, focusKeyword, null),

        buildPanel(2, isMovie, "action", universe, analysis,
            "CHARACTER INTRO // DIALOGUE", "BEAT 01", p2Title,
            p.hero, p.role1, p2Dialogue,
            null, null,
            p2Caption, p.sfx2, topic, null),

        buildPanel(3, isMovie, "action", universe, analysis,
            "ACTION DEMONSTRATION", "BEAT 02", p3Title,
            p.mentor, p.role3, p3Dialogue,
            null, null,
            p3Caption, mood.sfxInspect, focusKeyword, null),

        buildPanel(4, isMovie, "action", universe, analysis,
            "DRAMATIC CLOSE-UP", "CLOSE-UP", p4Title,
            p.hero, p.role1, p4Dialogue,
            null, null,
            p4Caption, mood.sfxInspect, focusKeyword, null),

        buildPanel(5, isMovie, "action", universe, analysis,
            "DYNAMIC CLIMAX ACTION", "CLIMAX", p5Title,
            p.villain, p.role2, p5Dialogue,
            null, null,
            p5Caption, isMovie ? mood.sfxBugMovie : mood.sfxBugAnime, p.villain, null),

        buildPanel(6, isMovie, "action", universe, analysis,
            "REACTION & COUNTER SPLIT", "COUNTER", p6Title,
            p.closer, p.role3, p6Dialogue,
            p.hero, p6Reply,
            p6Caption, mood.sfxFix, topic, null),

        buildPanel(7, isMovie, "action", universe, analysis,
            "CONCLUDING FINALE SCROLL", p.worldName.toUpperCase(), p7Title,
            p.closer, uiText(lang, "hero_role"), p7Dialogue,
            p.mentor, p.closingAck,
            uiText(lang, "narrator_victory"), isMovie ? "FINALE" : "VICTORY!", "FINALE", null),
    ];
}

export function buildComicTitle(analysis, storyFormat, favoriteGenre, storyUniverse = "auto") {
    const isMovie = String(storyFormat || "").toLowerCase() === "movie_comic" || isCinemaUniverse(storyUniverse);
    const universe = resolveUniverse(analysis, isMovie, favoriteGenre, storyUniverse);
    const p = profileForUniverse(universe);
    const det = String(analysis.detectedLanguage || "").toLowerCase();
    if (det === "story" || det === "topic") {
        const prefix = isMovie ? "CINEMA SPREAD: " : "MANGA SPECIAL: ";
        return `${prefix}${p.titleTheme} — ${analysis.logicConceptTitle}`;
    }
    const prefix = isMovie ? "CINEMA REEL: " : "MANGA CHAPTER: ";
    return `${prefix}${p.titleTheme} vs. ${analysis.primaryErrorType}`;
}

function buildPanel(
    num, isMovie, genre, universe, analysis,
    shotType, chapterLabel, sceneTitle,
    charName, charRole, dialogue,
    secondaryCharacterName, secondaryDialogue,
    narrator, sfx, codeOverlay, aiImageDataUrl
) {
    const svg = renderPanelSvg(
        num,
        isMovie ? "movie_comic" : "anime_manga",
        genre,
        universe,
        analysis.primaryErrorType,
        sfx,
        charName,
        codeOverlay,
        analysis.severity
    );
    const p = profileForUniverse(universe);
    let styleHint;
    switch (visualStyleForUniverse(universe)) {
        case "indian_graphic_novel":
            styleHint = "Cinematic photorealistic Indian epic graphic-novel illustration, warm golden-hour rim lighting, detailed metallic armor and rich textures, expressive heroic faces";
            break;
        case "western_comic":
            styleHint = "Cinematic semi-realistic superhero graphic-novel illustration, dramatic dynamic lighting, detailed costumes and bold comic framing";
            break;
        default:
            styleHint = "High-detail cinematic Japanese anime key-frame illustration, crisp cel shading, expressive character faces and dramatic lighting";
            break;
    }
    const actionBeat = narrator ? trimHeadline(narrator.replace(/`/g, "")) : "";
    const prompt = `${styleHint}, set in ${p.worldName}, ${p.artStylePrompt}, shot: ${shotType}, character focus: ${charName}${secondaryCharacterName ? ` with ${secondaryCharacterName}` : ""}, scene: ${sceneTitle}${actionBeat ? `, action: ${actionBeat}` : ""}. Preserve original costumes, hairstyles, weapons, and facial features. NO embedded speech text.`;
    return {
        panelNumber: num,
        shotType,
        chapterLabel,
        sceneTitle,
        characterName: charName,
        characterRole: charRole,
        dialogue,
        secondaryCharacterName,
        secondaryDialogue,
        narratorCaption: narrator,
        sfxText: sfx,
        codeOverlay,
        visualPrompt: prompt,
        svgArtwork: svg,
        aiImageDataUrl,
    };
}

function detectTopicConceptKey(lower) {
    if (lower.includes("stack") || lower.includes("lifo") || lower.includes("push") || lower.includes("pop")) {
        return "stack_and_lifo";
    }
    if (lower.includes("recursion") || lower.includes("tree") || lower.includes("binary") || lower.includes("search")) {
        return "recursion_and_trees";
    }
    if (lower.includes("loop") || lower.includes("array") || lower.includes("sort") || lower.includes("iteration")) {
        return "loops_and_iteration";
    }
    if (lower.includes("thread") || lower.includes("async") || lower.includes("concurrent")) {
        return "async_and_concurrency";
    }
    return "general_flow";
}

function explainEducationalTopic(rawTopic, fallback) {
    const lower = rawTopic.toLowerCase();
    if (lower.includes("binary search")) {
        return "Binary Search halves a sorted range each step (O(log n)): check middle, discard half, repeat until found.";
    }
    if (lower.includes("recursion")) {
        return "Recursion solves a big problem by breaking it into smaller identical subproblems ending at a base case.";
    }
    if (lower.includes("http") || lower.includes("api")) {
        return "HTTP works via client requests (method, headers, body) answered by stateless server status codes and payloads.";
    }
    if (lower.includes("dns")) {
        return "DNS translates human hostnames into IP addresses step-by-step across resolver, root, TLD, and authoritative servers.";
    }
    if (lower.includes("sql") || lower.includes("database") || lower.includes("index")) {
        return "Relational databases organize tables with keys and indexes (B-trees) so queries locate rows without full scans.";
    }
    if (lower.includes("neural") || lower.includes("ai")) {
        return "Neural networks transform inputs through layered weights and activations, adjusting weights via gradient descent.";
    }
    if (lower.includes("photosynthesis")) {
        return "Chloroplasts capture sunlight to convert water and carbon dioxide into glucose energy and released oxygen.";
    }
    if (lower.includes("gravity") || lower.includes("black hole") || lower.includes("relativity")) {
        return "Mass curves spacetime; objects follow geodesic paths while massive gravity slows passing time nearby.";
    }
    if (lower.includes("stack") || lower.includes("lifo")) {
        return "A Stack enforces Last-In First-Out (LIFO): push() adds on top, pop() removes the top, peek() inspects without removing.";
    }
    return `${trimHeadline(rawTopic)}: ${fallback.explanation}`;
}

function trimHeadline(text) {
    const clean = text ? text.trim().replace(/\s+/g, " ") : "";
    if (clean.length <= 68) return clean;
    return `${clean.slice(0, 65)}...`;
}

function extractKeywords(topic, defaultWord) {
    const tokens = topic.replace(/[^a-zA-Z0-9\s]/g, " ").trim().split(/\s+/);
    const out = [];
    for (const t of tokens) {
        if (t.length >= 4 && out.length < 3) {
            out.push(t);
        }
    }
    return out.length === 0 ? [defaultWord] : out;
}

function firstNonBlankLine(text) {
    if (!text) return "";
    for (const line of text.split(/\r?\n/)) {
        const t = line.trim();
        if (t && !t.startsWith("import ") && !t.startsWith("package ") && !t.startsWith("public class ") && !t.startsWith("//")) {
            return t;
        }
    }
    return "";
}

function firstDiffLine(fixedCode, lineNumber) {
    if (!fixedCode) return "";
    const lines = fixedCode.split(/\r?\n/);
    const idx = Math.max(0, Math.min(lines.length - 1, lineNumber - 1));
    const candidate = (lines[idx] || "").trim();
    if (!candidate || candidate.startsWith("import ") || candidate.startsWith("package ") || candidate.startsWith("public class ")) {
        return firstNonBlankLine(fixedCode);
    }
    return candidate;
}
