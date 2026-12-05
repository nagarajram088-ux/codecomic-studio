package com.codecomic.service;

import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Localizes error summaries, programming concept lessons, scene headers, and comic story narration
 * across all 9 supported spoken languages (en, kn, hi, ja, ta, te, es, fr, de).
 */
@Service
public class LocalizationService {

    public record ConceptCopy(String title, String explanation, String metaphorSetup, String metaphorBreakthrough) {}

    private static final Map<String, Map<String, String>> UI_STRINGS = Map.of(
        "en", Map.ofEntries(
            Map.entry("setup_role", "Code Architect"),
            Map.entry("villain_role", "Bug Anomaly"),
            Map.entry("mentor_role", "Logic Sensei"),
            Map.entry("hero_role", "Clean Build"),
            Map.entry("clean_summary", "All syntax and static safety checks passed! Here is how your code's logic flows."),
            Map.entry("error_prefix", "Detected %s at line %d: %s"),
            Map.entry("narrator_setup", "Inside the runtime world of %s, data enters the arena through %s."),
            Map.entry("narrator_climax", "Suddenly, %s strikes on line %d! Execution freezes unless the invariant is restored."),
            Map.entry("narrator_concept", "Core Concept — %s: %s"),
            Map.entry("narrator_victory", "With the guard applied, the logic flows cleanly from start to finish!"),
            Map.entry("scene_1", "Opening Act: The Battlefield Strategy"),
            Map.entry("scene_2_clean", "2. Execution Flow In Motion"),
            Map.entry("scene_2_bug", "2. %s Strikes the Arena!"),
            Map.entry("scene_3", "3. Deep Inspect: %s"),
            Map.entry("scene_4", "4. Danger Trap vs. Clean Guard"),
            Map.entry("scene_5", "5. Edge Cases & Recovery"),
            Map.entry("scene_6", "Finale: Wisdom of Code")
        ),
        "kn", Map.ofEntries(
            Map.entry("setup_role", "ಕೋಡ್ ಶಿಲ್ಪಿ"),
            Map.entry("villain_role", "ಬಗ್ ದೋಷ"),
            Map.entry("mentor_role", "ತರ್ಕ ಗುರು"),
            Map.entry("hero_role", "ಶುದ್ಧ ಕೋಡ್"),
            Map.entry("clean_summary", "ಎಲ್ಲಾ ಸಿಂಟ್ಯಾಕ್ಸ್ ಮತ್ತು ಸುರಕ್ಷತಾ ಪರೀಕ್ಷೆಗಳು ಯಶಸ್ವಿಯಾಗಿವೆ! ನಿಮ್ಮ ಕೋಡ್ ತರ್ಕದ ಕಥೆಯನ್ನು ನೋಡೋಣ."),
            Map.entry("error_prefix", "ಸಾಲು %2$d ರಲ್ಲಿ %1$s ಕಂಡುಬಂದಿದೆ: %3$s"),
            Map.entry("narrator_setup", "%s ಡಿಜಿಟಲ್ ಜಗತ್ತಿನಲ್ಲಿ %s ಮೂಲಕ ಡೇಟಾ ಪಯಣ ಆರಂಭವಾಗುತ್ತದೆ."),
            Map.entry("narrator_climax", "ಹಠಾತ್ತನೆ ಸಾಲು %2$d ರಲ್ಲಿ %1$s ದಾಳಿ ಮಾಡುತ್ತದೆ! ಸರಿಪಡಿಸದಿದ್ದರೆ ಪ್ರೋಗ್ರಾಂ ನಿಲ್ಲುತ್ತದೆ."),
            Map.entry("narrator_concept", "ಮುಖ್ಯ ತತ್ವ — %s: %s"),
            Map.entry("narrator_victory", "ಸರಿಯಾದ ತಿದ್ದುಪಡಿಯ ನಂತರ ಕೋಡ್ ಯಾವುದೇ ದೋಷವಿಲ್ಲದೆ ವೇಗವಾಗಿ ಓಡುತ್ತದೆ!"),
            Map.entry("scene_1", "1. ಕಾರ್ಯಾಚರಣೆಯ ಆರಂಭ"),
            Map.entry("scene_2_clean", "2. ಕಾರ್ಯನಿರ್ವಹಣೆ ಯಶಸ್ವಿ"),
            Map.entry("scene_2_bug", "2. %s ದಾಳಿ!"),
            Map.entry("scene_3", "3. ತರ್ಕ ವಿಶ್ಲೇಷಣೆ: %s"),
            Map.entry("scene_4", "4. ಅಪಾಯ vs ರಕ್ಷಣೆ"),
            Map.entry("scene_5", "5. ತಿದ್ದುಪಡಿ ಮತ್ತು ಜಯ"),
            Map.entry("scene_6", "ಅಂತಿಮ ಸಂದೇಶ")
        ),
        "hi", Map.ofEntries(
            Map.entry("setup_role", "कोड आर्किटेक्ट"),
            Map.entry("villain_role", "बग विलेन"),
            Map.entry("mentor_role", "लॉजिक गुरु"),
            Map.entry("hero_role", "क्लीन बिल्ड"),
            Map.entry("clean_summary", "सभी सिंटैक्स और सेफ्टी जांच पास हो गईं! आइए आपके कोड का लॉजिक समझें।"),
            Map.entry("error_prefix", "लाइन %2$d पर %1$s मिला: %3$s"),
            Map.entry("narrator_setup", "%s की डिजिटल दुनिया में, %s के ज़रिए कोड का मिशन शुरू होता है।"),
            Map.entry("narrator_climax", "अचानक लाइन %2$d पर %1$s हमला करता है! बिना सही लॉजिक के सिस्टम रुक जाएगा।"),
            Map.entry("narrator_concept", "मुख्य कॉन्सेप्ट — %s: %s"),
            Map.entry("narrator_victory", "सही सुधार के बाद, कोड बिना किसी एरर के तेज़ी से चलता है!"),
            Map.entry("scene_1", "1. मिशन की शुरुआत"),
            Map.entry("scene_2_clean", "2. स्ट्रेस टेस्ट सफल"),
            Map.entry("scene_2_bug", "2. %s का हमला!"),
            Map.entry("scene_3", "3. लॉजिक: %s"),
            Map.entry("scene_4", "4. ख़तरा बनाम सुरक्षा"),
            Map.entry("scene_5", "5. सुधार और बचाव"),
            Map.entry("scene_6", "अंतिम शिक्षा और जीत")
        ),
        "ja", Map.ofEntries(
            Map.entry("setup_role", "コード設計者"),
            Map.entry("villain_role", "バグの脅威"),
            Map.entry("mentor_role", "ロジック師匠"),
            Map.entry("hero_role", "完全ビルド"),
            Map.entry("clean_summary", "構文と安全性チェックはすべてクリア！コードのロジックを物語で解説します。"),
            Map.entry("error_prefix", "%2$d行目で %1$s を検出: %3$s"),
            Map.entry("narrator_setup", "%sの電脳世界で、%s が物語の幕を開ける。"),
            Map.entry("narrator_climax", "突如、%2$d行目に %1$s が出現！このままでは実行が崩壊する！"),
            Map.entry("narrator_concept", "核心コンセプト — %s: %s"),
            Map.entry("narrator_victory", "修正コードが決まり、ロジックは見事に勝利を収めた！"),
            Map.entry("scene_1", "1. ミッション開始"),
            Map.entry("scene_2_clean", "2. ストレステスト突破"),
            Map.entry("scene_2_bug", "2. %s 襲来！"),
            Map.entry("scene_3", "3. ロジック: %s"),
            Map.entry("scene_4", "4. 限界突破 vs 防御"),
            Map.entry("scene_5", "5. 回避と修正"),
            Map.entry("scene_6", "終幕・ロジックの奥義")
        ),
        "ta", Map.ofEntries(
            Map.entry("setup_role", "குறியீட்டு சிற்பி"),
            Map.entry("villain_role", "பிழை வில்லன்"),
            Map.entry("mentor_role", "தர்க்க குரு"),
            Map.entry("hero_role", "தூய வெளியீடு"),
            Map.entry("clean_summary", "எல்லா இலக்கண மற்றும் பாதுகாப்பு சோதனைகளும் வெற்றி! இப்போது தர்க்கத்தை பார்க்கலாம்."),
            Map.entry("error_prefix", "வரி %2$d இல் %1$s கண்டறியப்பட்டது: %3$s"),
            Map.entry("narrator_setup", "%s உலகில் %s வழியாக நமது கதை தொடங்குகிறது."),
            Map.entry("narrator_climax", "திடீரென வரி %2$d இல் %1$s தாக்குகிறது! உடனே சரிசெய்ய வேண்டும்."),
            Map.entry("narrator_concept", "முக்கிய தத்துவம் — %s: %s"),
            Map.entry("narrator_victory", "சரியான தீர்வுடன் குறியீடு பிழையின்றி இயங்குகிறது!"),
            Map.entry("scene_1", "1. பணி தொடக்கம்"),
            Map.entry("scene_2_clean", "2. சோதனை வெற்றி"),
            Map.entry("scene_2_bug", "2. %s தாக்குதல்!"),
            Map.entry("scene_3", "3. தர்க்கம்: %s"),
            Map.entry("scene_4", "4. ஆபத்து vs பாதுகாப்பு"),
            Map.entry("scene_5", "5. தீர்வு மற்றும் வெற்றி"),
            Map.entry("scene_6", "நிறைவு நீதி")
        ),
        "te", Map.ofEntries(
            Map.entry("setup_role", "కోడ్ శిల్పి"),
            Map.entry("villain_role", "బగ్ విలన్"),
            Map.entry("mentor_role", "లాజిక్ గురు"),
            Map.entry("hero_role", "క్లీన్ బిల్డ్"),
            Map.entry("clean_summary", "అన్ని సింటాక్స్ మరియు సేఫ్టీ పరీక్షలు పాస్ అయ్యాయి! ఇప్పుడు లాజిక్ కథ చూద్దాం."),
            Map.entry("error_prefix", "లైన్ %2$d వద్ద %1$s గుర్తించబడింది: %3$s"),
            Map.entry("narrator_setup", "%s ప్రపంచంలో %s ద్వారా డేటా ప్రయాణం మొదలైంది."),
            Map.entry("narrator_climax", "హఠాత్తుగా లైన్ %2$d వద్ద %1$s దాడి చేసింది!"),
            Map.entry("narrator_concept", "ప్రధాన కాన్సెప్ట్ — %s: %s"),
            Map.entry("narrator_victory", "సరైన మార్పుతో కోడ్ ఎర్రర్ లేకుండా విజయవంతంగా రన్ అవుతుంది!"),
            Map.entry("scene_1", "1. మిషన్ ప్రారంభం"),
            Map.entry("scene_2_clean", "2. టెస్ట్ విజయం"),
            Map.entry("scene_2_bug", "2. %s దాడి!"),
            Map.entry("scene_3", "3. లాజిక్: %s"),
            Map.entry("scene_4", "4. ప్రమాదం vs రక్షణ"),
            Map.entry("scene_5", "5. సరిదిద్దిన విజయం"),
            Map.entry("scene_6", "ముగింపు సందేశం")
        ),
        "es", Map.ofEntries(
            Map.entry("setup_role", "Arquitecto"),
            Map.entry("villain_role", "Anomalía"),
            Map.entry("mentor_role", "Sensei Lógico"),
            Map.entry("hero_role", "Código Limpio"),
            Map.entry("clean_summary", "¡Todas las comprobaciones sintácticas y de seguridad pasaron! Veamos cómo fluye tu lógica."),
            Map.entry("error_prefix", "Se detectó %s en la línea %d: %s"),
            Map.entry("narrator_setup", "En el universo de %s, la misión comienza con %s."),
            Map.entry("narrator_climax", "¡De pronto aparece %s en la línea %d! El flujo amenaza con colapsar."),
            Map.entry("narrator_concept", "Concepto clave — %s: %s"),
            Map.entry("narrator_victory", "¡Con el escudo lógico aplicado, el programa ejecuta sin errores!"),
            Map.entry("scene_1", "1. Comienza la Misión"),
            Map.entry("scene_2_clean", "2. Prueba Superada"),
            Map.entry("scene_2_bug", "2. ¡Ataca %s!"),
            Map.entry("scene_3", "3. Concepto: %s"),
            Map.entry("scene_4", "4. Riesgo vs. Escudo"),
            Map.entry("scene_5", "5. Solución y Victoria"),
            Map.entry("scene_6", "Final: Moraleja del Código")
        ),
        "fr", Map.ofEntries(
            Map.entry("setup_role", "Architecte"),
            Map.entry("villain_role", "Anomalie"),
            Map.entry("mentor_role", "Maître Logique"),
            Map.entry("hero_role", "Build Parfait"),
            Map.entry("clean_summary", "Toutes les vérifications syntaxiques ont réussi ! Découvrons la logique en bande dessinée."),
            Map.entry("error_prefix", "%s détecté à la ligne %d : %s"),
            Map.entry("narrator_setup", "Dans l'arène %s, tout commence avec %s."),
            Map.entry("narrator_climax", "Soudain, %s frappe à la ligne %d ! Le programme risque de s'effondrer."),
            Map.entry("narrator_concept", "Concept clé — %s : %s"),
            Map.entry("narrator_victory", "Grâce au correctif, la logique retrouve toute sa puissance !"),
            Map.entry("scene_1", "1. Début de Mission"),
            Map.entry("scene_2_clean", "2. Test Réussi"),
            Map.entry("scene_2_bug", "2. %s Frappe !"),
            Map.entry("scene_3", "3. Concept : %s"),
            Map.entry("scene_4", "4. Piège vs. Garde"),
            Map.entry("scene_5", "5. Correctif & Victoire"),
            Map.entry("scene_6", "Conclusion du Code")
        ),
        "de", Map.ofEntries(
            Map.entry("setup_role", "Code-Architekt"),
            Map.entry("villain_role", "Bug-Anomalie"),
            Map.entry("mentor_role", "Logik-Meister"),
            Map.entry("hero_role", "Sauberer Build"),
            Map.entry("clean_summary", "Alle Syntax- und Sicherheitsprüfungen bestanden! Hier ist die Logik-Story."),
            Map.entry("error_prefix", "%s in Zeile %d erkannt: %s"),
            Map.entry("narrator_setup", "In der Welt von %s startet die Szene mit %s."),
            Map.entry("narrator_climax", "Plötzlich schlägt %s in Zeile %d zu! Ohne Fix stürzt die Ausführung ab."),
            Map.entry("narrator_concept", "Kernkonzept — %s: %s"),
            Map.entry("narrator_victory", "Mit dem Fix läuft die Logik sauber und fehlerfrei!"),
            Map.entry("scene_1", "1. Missionsstart"),
            Map.entry("scene_2_clean", "2. Stresstest Bestanden"),
            Map.entry("scene_2_bug", "2. %s Schlägt Zu!"),
            Map.entry("scene_3", "3. Konzept: %s"),
            Map.entry("scene_4", "4. Gefahr vs. Schutz"),
            Map.entry("scene_5", "5. Sauberer Fix"),
            Map.entry("scene_6", "Finale & Lehre")
        )
    );

    public String text(String lang, String key) {
        String code = normalizeLang(lang);
        return UI_STRINGS.getOrDefault(code, UI_STRINGS.get("en"))
            .getOrDefault(key, UI_STRINGS.get("en").getOrDefault(key, key));
    }

    public ConceptCopy conceptFor(String conceptKey, String spokenLanguage) {
        String lang = normalizeLang(spokenLanguage);
        return switch (conceptKey) {
            case "stack_and_lifo" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "ಸ್ಟ್ಯಾಕ್ (LIFO — ಕೊನೆಯಲ್ಲಿ ಬಂದದ್ದು ಮೊದಲು ಹೊರಗೆ)",
                    "PUSH ಮೇಲ್ಭಾಗದಲ್ಲಿ ಸೇರಿಸುತ್ತದೆ, POP ಮೇಲಿನದನ್ನು ತೆಗೆಯುತ್ತದೆ ಮತ್ತು PEEK ತೆಗೆಯದೆ ನೋಡುತ್ತದೆ. ಖಾಲಿ ಸ್ಟ್ಯಾಕ್ ಮೇಲೆ POP ಮಾಡಿದರೆ Underflow ದೋಷ ಬರುತ್ತದೆ.",
                    "ಮಹಿಷ್ಮತಿ ಕೋಟೆಯ ರಕ್ಷಣೆಗೆ ಬಂಗಾರದ ಗುರಾಣಿಗಳನ್ನು ಒಂದರ ಮೇಲೊಂದು ಜೋಡಿಸಲಾಗುತ್ತಿದೆ — ಮೇಲಿರುವ ಗುರಾಣಿ ಮೊದಲು ಹೊರಬರುತ್ತದೆ!",
                    "POP/PEEK ಮಾಡುವ ಮೊದಲು ಯಾವಾಗಲೂ !stack.isEmpty() ಪರೀಕ್ಷಿಸಿ!"
                );
                case "hi" -> new ConceptCopy(
                    "स्टैक (LIFO — Last In, First Out)",
                    "स्टैक Last-In First-Out नियम पर काम करता है: PUSH से ऊपर जोड़ा जाता है, POP से सबसे ऊपर का डेटा निकलता है, और PEEK से बिना निकाले शीर्ष को देखा जाता है। खाली स्टैक पर POP अंडरफ्लो लाता है।",
                    "योद्धाओं की रक्षा के लिए एक के ऊपर एक सुनहरी ढालें सजाई जा रही हैं — सबसे ऊपर रखी ढाल सबसे पहले निकलेगी!",
                    "खाली होने से पहले !stack.isEmpty() जांचें और क्षमता से अधिक PUSH न करें!"
                );
                case "ja" -> new ConceptCopy(
                    "スタック構造 (LIFO — 後入れ先出し)",
                    "スタックは一番上に積む PUSH、一番上から取り出す POP、見るだけの PEEK で動きます。満杯への PUSH は Stack Overflow、空での POP は Underflow を起こします。",
                    "黄金の盾が戦場に高く積み上げられていく — 最後に積んだ盾が最初に戦場へ出る！",
                    "POP/PEEK の前には必ず !stack.isEmpty() を確認しよう！"
                );
                case "ta" -> new ConceptCopy(
                    "ஸ்டாக் (LIFO — கடைசியில் வந்தது முதலில் செல்லும்)",
                    "PUSH மேலே சேர்க்கும், POP மேலிருப்பதை எடுக்கும், PEEK பார்க்க மட்டுமே செய்யும். காலி ஸ்டாக்கில் POP செய்தால் Underflow பிழை வரும்.",
                    "போர்க்களத்தில் தங்கக் கேடயங்கள் ஒன்றின் மேல் ஒன்றாக அடுக்கப்படுகின்றன — மேலே உள்ள கேடயம் முதலில் எடுக்கப்படும்!",
                    "POP/PEEK செய்யும் முன் !stack.isEmpty() எனச் சரிபார்க்கவும்!"
                );
                case "te" -> new ConceptCopy(
                    "స్టాక్ (LIFO — చివరిగా పెట్టింది మొదట వస్తుంది)",
                    "PUSH పైభాగాన చేర్చుతుంది, POP పైనుండి తీస్తుంది, PEEK చూడటానికి మాత్రమే. ఖాళీ స్టాక్‌పై POP చేస్తే Underflow ఎర్రర్ వస్తుంది.",
                    "మహిష్మతి కోట రక్షణకు బంగారు డాలులు ఒకదానిపై ఒకటి పేర్చబడుతున్నాయి — చివరిగా పెట్టిన డాలు మొదట బయటకు వస్తుంది!",
                    "POP/PEEK ముందు ఎల్లప్పుడూ !stack.isEmpty() చెక్ చేయండి!"
                );
                case "es" -> new ConceptCopy(
                    "Pila Stack (LIFO — Último en Entrar, Primero en Salir)",
                    "PUSH añade arriba, POP retira el elemento superior y PEEK lo inspecciona sin sacarlo. Desbordar causa Stack Overflow y sacar vacío causa Underflow.",
                    "Los escudos dorados se apilan uno sobre otro: ¡el último en colocarse sale primero!",
                    "Comprueba siempre !stack.isEmpty() antes de POP o PEEK."
                );
                case "fr" -> new ConceptCopy(
                    "Pile Stack (LIFO — Dernier Entré, Premier Sorti)",
                    "PUSH ajoute au sommet, POP retire le sommet et PEEK l'observe sans le retirer. Un débordement provoque un Overflow et une pile vide un Underflow.",
                    "Les boucliers dorés s'empilent : le dernier posé au sommet sort toujours le premier !",
                    "Vérifiez toujours !stack.isEmpty() avant POP ou PEEK."
                );
                case "de" -> new ConceptCopy(
                    "Stack-Prinzip (LIFO — Last In, First Out)",
                    "PUSH legt oben auf, POP nimmt das oberste Element und PEEK liest ohne Entfernen. Zu viel PUSH erzeugt Overflow, POP auf leerem Stack erzeugt Underflow.",
                    "Goldene Schilde werden gestapelt: Der zuletzt aufgelegte Schild verlässt den Turm zuerst!",
                    "Vor jedem POP oder PEEK immer !stack.isEmpty() prüfen."
                );
                default -> new ConceptCopy(
                    "The Stack — LIFO (Last In, First Out)",
                    "A Stack enforces Last-In, First-Out order: PUSH() places an item on top, POP() removes the topmost item, and PEEK() inspects without removing. Guard against Stack Overflow and Underflow on empty stacks.",
                    "Golden battle shields are stacked high on the citadel ramparts — only the topmost shield can be reached!",
                    "Always check !stack.isEmpty() before pop()/peek() and respect capacity limits!"
                );
            };
            case "null_safety" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "Null ಸುರಕ್ಷತೆ ಮತ್ತು ರಕ್ಷಣಾತ್ಮಕ ತಪಾಸಣೆ",
                    "null ಅಥವಾ None ಮೇಲೆ ಮೆಥಡ್ ಕರೆ ಮಾಡಿದರೆ ಮೆಮೊರಿಯಲ್ಲಿ ಆಬ್ಜೆಕ್ಟ್ ಇಲ್ಲದ ಕಾರಣ ಪ್ರೋಗ್ರಾಂ ಕ್ರ್ಯಾಶ್ ಆಗುತ್ತದೆ. ಬಳಸುವ ಮೊದಲು null ತಪಾಸಣೆ ಮಾಡಿ.",
                    "ಖಾಲಿ ಇರುವ ತಿಜೋರಿಯನ್ನು ತೆರೆಯಲು ದೂತನು ಪ್ರಯತ್ನಿಸುತ್ತಿದ್ದಾನೆ.",
                    "ಪ್ರತಿ ಬಾರಿ ಬಳಸುವ ಮೊದಲು ಸ್ಪಷ್ಟವಾದ null ಸುರಕ್ಷತಾ ಕಾವಲು ಹಾಕಿ."
                );
                case "hi" -> new ConceptCopy(
                    "नल सेफ्टी और डिफेंसिव गार्ड",
                    "null या None पर मेथड कॉल करने से क्रैश होता है क्योंकि मेमोरी में कोई ऑब्जेक्ट नहीं होता। उपयोग से पहले null चेक ज़रूर लगाएं।",
                    "एक संदेशवाहक खाली तिजोरी को खोलने की कोशिश कर रहा है।",
                    "किसी भी वैल्यू को इस्तेमाल करने से पहले हमेशा null गार्ड लगाएं।"
                );
                case "ja" -> new ConceptCopy(
                    "Null安全性と防御的ガード",
                    "null/None/undefined に対してメソッドや属性へアクセスすると、実体が存在しないため即座にクラッシュします。利用前に必ず存在チェックを行いましょう。",
                    "実体のない空の宝箱を開けようとしている。",
                    "アクセスする前に必ず null チェックの防壁を張るのが鉄則だ！"
                );
                case "ta" -> new ConceptCopy(
                    "Null பாதுகாப்பு மற்றும் தற்காப்பு சோதனை",
                    "null அல்லது None மதிப்பில் மெத்தடை அழைக்கும்போது நினைவகத்தில் பொருள் இல்லாததால் நிரல் செயலிழக்கும். பயன்படுத்துவதற்கு முன் null சோதனை செய்யவும்.",
                    "வெற்றுப் பெட்டகத்தைத் திறக்க ஒரு தூதர் முயல்கிறார்.",
                    "எப்போதும் null சோதனை காவலைச் சேர்த்த பிறகே மதிப்பைப் பயன்படுத்துங்கள்."
                );
                case "te" -> new ConceptCopy(
                    "Null భద్రత మరియు డిఫెన్సివ్ గార్డ్స్",
                    "null లేదా None విలువపై మెథడ్ కాల్ చేస్తే ఆబ్జెక్ట్ లేక ప్రోగ్రామ్ క్రాష్ అవుతుంది. వాడే ముందు తప్పక null చెక్ వేయండి.",
                    "ఖాళీగా ఉన్న పెట్టెను తెరవడానికి ఒక దూత ప్రయత్నిస్తున్నాడు.",
                    "ప్రతి యాక్సెస్ ముందు స్పష్టమైన null చెక్ గార్డ్ ఉంచండి."
                );
                case "es" -> new ConceptCopy(
                    "Seguridad Null y Guardas Defensivas",
                    "Acceder a un método o propiedad sobre null/None/undefined provoca un fallo porque no existe objeto en memoria. Verifica siempre antes de usar.",
                    "Un mensajero intenta abrir un cofre vacío sin revisar la cerradura.",
                    "Protege cada acceso con una comprobación explícita de nulidad."
                );
                case "fr" -> new ConceptCopy(
                    "Sécurité Null et Gardes Défensives",
                    "Appeler une méthode sur null/None/undefined provoque un crash faute d'objet en mémoire. Vérifiez toujours l'existence avant d'accéder.",
                    "Un messager tente d'ouvrir un coffre vide sans vérification.",
                    "Placez une garde explicite avant chaque accès critique."
                );
                case "de" -> new ConceptCopy(
                    "Null-Sicherheit & Defensive Guards",
                    "Der Zugriff auf null/None/undefined führt zum Absturz, da kein Objekt existiert. Vor jedem Zugriff explizit auf null prüfen.",
                    "Ein Bote versucht einen leeren Tresor ohne Prüfung zu öffnen.",
                    "Jeden kritischen Zugriff vorab mit einer Null-Prüfung absichern."
                );
                default -> new ConceptCopy(
                    "Null Safety & Defensive Guards",
                    "Accessing a method or property on null/None/undefined crashes the program because no object exists at that memory address. Always check for null before dereferencing.",
                    "A messenger tries to open a sealed vault that holds nothing inside.",
                    "Guard every doorway with an explicit null check before stepping inside."
                );
            };
            case "bounds_and_loops" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "ಅರೇ ಗಡಿಗಳು ಮತ್ತು Off-by-One ಲೂಪ್ ನಿಯಮ",
                    "ಅರೇಗಳು 0 ಯಿಂದ ಪ್ರಾರಂಭವಾಗುವುದರಿಂದ ಕೊನೆಯ ಮಾನ್ಯ ಇಂಡೆಕ್ಸ್ length - 1 ಆಗಿರುತ್ತದೆ. <= length ಬಳಸಿದರೆ ಗಡಿ ದಾಟಿ ಕ್ರ್ಯಾಶ್ ಆಗುತ್ತದೆ.",
                    "ಓಟಗಾರನು ಸೇತುವೆಯ ಕೊನೆಯ ಹಲಗೆಯನ್ನು ದಾಟಿ ಮುಂದೆ ಕಾಲಿಡುತ್ತಿದ್ದಾನೆ!",
                    "ಲೂಪ್ ಗಡಿಯೊಳಗೆ ಇರಲು ಯಾವಾಗಲೂ < length ಬಳಸಿ."
                );
                case "hi" -> new ConceptCopy(
                    "ऐरे बाउंड्स और ऑफ-बाय-वन लूप नियम",
                    "ऐरे और लिस्ट 0 से शुरू होते हैं, इसलिए आखिरी वैध इंडेक्स length - 1 होता है। <= length लगाने से लूप सीमा से बाहर चला जाता है।",
                    "धावक पुल के आखिरी तख्ते से एक कदम आगे छलांग लगा रहा है।",
                    "लूप में हमेशा < length का उपयोग करें ताकि इंडेक्स सीमा के अंदर रहे।"
                );
                case "ja" -> new ConceptCopy(
                    "配列境界とOff-by-Oneループ不変条件",
                    "配列は0始まりなので有効な添字は 0 〜 length-1 です。<= length を使うと存在しない最後の1歩先へ踏み出してしまいます。",
                    "橋の最後の板を超えて一歩先へ踏み出そうとしている！",
                    "条件は必ず < length にして境界の内側を守り抜け！"
                );
                case "ta" -> new ConceptCopy(
                    "அணி எல்லைகள் & Off-by-One சுழற்சி விதி",
                    "அணிகள் 0 முதல் தொடங்குவதால் கடைசி இடம் length - 1 ஆகும். <= length பயன்படுத்துவது எல்லைக்கு வெளியே செல்லும் பிழையை உருவாக்கும்.",
                    "பாலத்தின் கடைசிப் பலகையைத் தாண்டி வீரர் அடியெடுத்து வைக்கிறார்!",
                    "சுழற்சியில் எப்போதும் < length பயன்படுத்தி எல்லைக்குள் நிற்கவும்."
                );
                case "te" -> new ConceptCopy(
                    "అర్రే హద్దులు మరియు Off-by-One లూప్ నియమం",
                    "అర్రేలు 0తో మొదలవుతాయి కనుక చివరి ఇండెక్స్ length - 1. <= length వాడితే హద్దు దాటి క్రాష్ అవుతుంది.",
                    "వంతెన చివరి అడుగును దాటి పరుగుపందెం వీరుడు దూకుతున్నాడు!",
                    "లూప్ హద్దుల్లో ఉండటానికి ఎప్పుడూ < length ఉపయోగించండి."
                );
                case "es" -> new ConceptCopy(
                    "Límites de Arreglo y Bucles Off-by-One",
                    "Los arreglos inician en 0, por lo que el último índice válido es length - 1. Usar <= length desborda la memoria válida.",
                    "El corredor pisa más allá del último tablón del puente en el índice N.",
                    "Usa comparación estricta (< length) para mantener cada iteración segura."
                );
                case "fr" -> new ConceptCopy(
                    "Bornes de Tableau & Erreurs Off-by-One",
                    "Les tableaux commencent à l'indice 0 (dernier élément à length - 1). Utiliser <= length dépasse la limite autorisée.",
                    "Le coureur dépasse la dernière planche du pont à l'indice N.",
                    "Utilisez strictement < length pour rester dans les bornes."
                );
                case "de" -> new ConceptCopy(
                    "Array-Grenzen & Off-by-One-Schleifen",
                    "Arrays beginnen bei 0, sodass der letzte gültige Index length - 1 ist. Mit <= length wird die Grenze überschritten.",
                    "Der Läufer tritt hinter der letzten Planke der Brücke ins Leere.",
                    "Streng < length prüfen, damit jede Iteration innerhalb der Grenzen bleibt."
                );
                default -> new ConceptCopy(
                    "Array Bounds & Off-by-One Loop Invariants",
                    "Arrays and lists are 0-indexed, so valid indices run from 0 to length - 1. Using <= length or len + 1 steps off the cliff into out-of-bounds memory.",
                    "The runner sprints past the final bridge plank at index N.",
                    "Strict inequality (< length) keeps every iteration safely inside the bridge."
                );
            };
            case "equality_and_assignment" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "ಅಸೈನ್‌ಮೆಂಟ್ (=) ಮತ್ತು ಸಮಾನತೆ ಹೋಲಿಕೆ (== / .equals)",
                    "ಒಂದು '=' ವೇರಿಯಬಲ್ ಮೌಲ್ಯವನ್ನು ಬದಲಾಯಿಸುತ್ತದೆ, ಆದರೆ '==' ಅಥವಾ '.equals()' ಮೌಲ್ಯಗಳನ್ನು ಹೋಲಿಸುತ್ತದೆ. Java ಸ್ಟ್ರಿಂಗ್‌ಗಳಿಗೆ .equals() ಬಳಸಿ.",
                    "ಕಾವಲುಗಾರನು ಪಾಸ್‌ವರ್ಡ್ ಪರೀಕ್ಷಿಸುವ ಬದಲು ಹೊಸ ಹೆಸರನ್ನು ಬರೆದುಬಿಟ್ಟ!",
                    "ಸುರಕ್ಷಿತ ಹೋಲಿಕೆಗಾಗಿ ==/=== ಮತ್ತು Java ಸ್ಟ್ರಿಂಗ್‌ಗೆ .equals() ಬಳಸಿ."
                );
                case "hi" -> new ConceptCopy(
                    "असाइनमेंट (=) बनाम वैल्यू तुलना (== / .equals)",
                    "सिंगल '=' वैल्यू बदलता है, जबकि '==' या '.equals()' तुलना करता है। Java में स्ट्रिंग्स की तुलना हमेशा .equals() से करें।",
                    "गार्ड पासवर्ड जांचने के बजाय उस पर नया नाम लिख देता है!",
                    "तुलना के लिए ==/=== और Java स्ट्रिंग के लिए .equals() का प्रयोग करें।"
                );
                case "ja" -> new ConceptCopy(
                    "代入(=)と等価比較(== / .equals)の違い",
                    "1つの '=' は値を書き換えてしまいます。またJavaの文字列で '==' を使うと中身ではなく参照アドレスを比較してしまいます。",
                    "合言葉を確認するはずが、門番が看板を書き換えてしまった！",
                    "比較には == や .equals() を使い、状態破壊を防ごう！"
                );
                case "ta" -> new ConceptCopy(
                    "மதிப்பளிப்பு (=) vs சமநிலை ஒப்பீடு (== / .equals)",
                    "ஒற்றை '=' மதிப்பை மாற்றிவிடும்; '==' அல்லது '.equals()' மட்டுமே ஒப்பிடும். Java-வில் Strings ஒப்பிட .equals() அவசியம்.",
                    "காவலர் கடவுச்சொல்லைச் சோதிக்காமல் புதிதாக எழுதிவிடுகிறார்!",
                    "மதிப்பை மாற்றாமல் ஒப்பிட == / === மற்றும் .equals() பயன்படுத்தவும்."
                );
                case "te" -> new ConceptCopy(
                    "అసైన్‌మెంట్ (=) మరియు విలువ పోలిక (== / .equals)",
                    "ఒక '=' వేరియబుల్ విలువను మారుస్తుంది; '==' లేదా '.equals()' పోలిక చేస్తాయి. Javaలో స్ట్రింగ్స్‌కు .equals() వాడాలి.",
                    "ద్వారపాలకుడు పాస్‌వర్డ్ చెక్ చేయకుండా కొత్త పేరు రాసేస్తున్నాడు!",
                    "సురక్షితమైన పోలికకు ==/=== మరియు Javaలో .equals() ఉపయోగించండి."
                );
                case "es" -> new ConceptCopy(
                    "Asignación (=) vs Igualdad de Valor (== / .equals)",
                    "Un solo '=' sobrescribe la variable, mientras que '==' o '.equals()' compara valores. En Java compara Strings con .equals().",
                    "¡El guardián pinta una nueva insignia en lugar de comprobar la clave!",
                    "Usa == / === para primitivos y .equals() para objetos en Java."
                );
                case "fr" -> new ConceptCopy(
                    "Affectation (=) vs Égalité de Valeur (== / .equals)",
                    "Un simple '=' écrase la variable alors que '==' ou '.equals()' compare les valeurs. En Java, comparez les chaînes avec .equals().",
                    "Au lieu de vérifier le badge, le gardien repeint la valeur !",
                    "Utilisez == / === pour les primitifs et .equals() pour les objets Java."
                );
                case "de" -> new ConceptCopy(
                    "Zuweisung (=) vs. Wertgleichheit (== / .equals)",
                    "Ein einzelnes '=' überschreibt die Variable, während '==' oder '.equals()' Werte vergleicht. In Java Strings immer mit .equals() prüfen.",
                    "Statt das Passwort zu prüfen, überschreibt der Wächter es versehentlich!",
                    "Verwende == / === für Primitive und .equals() für Java-Strings."
                );
                default -> new ConceptCopy(
                    "Assignment (=) vs Value Equality (== / .equals)",
                    "Single '=' overwrites a variable, whereas '==' or '.equals()' compares values. In Java, '==' on Strings compares memory addresses instead of characters.",
                    "Instead of checking the password badge, the gatekeeper accidentally paints a new badge!",
                    "Use == / === for primitives and .equals() for Java objects so comparison never mutates state."
                );
            };
            case "arithmetic_safety" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "ಗಣಿತ ಸುರಕ್ಷತೆ ಮತ್ತು ಶೂನ್ಯ-ಭಾಜಕ ರಕ್ಷಣೆ",
                    "ಸೊನ್ನೆಯಿಂದ ಭಾಗಿಸುವುದು ಗಣಿತಶಾಸ್ತ್ರೀಯವಾಗಿ ಅಮಾನ್ಯವಾಗಿದ್ದು ತಕ್ಷಣ ರನ್‌ಟೈಮ್ ಕ್ರ್ಯಾಶ್ ಉಂಟುಮಾಡುತ್ತದೆ. ಭಾಗಿಸುವ ಮೊದಲು divisor != 0 ಪರೀಕ್ಷಿಸಿ.",
                    "ಶಕ್ತಿ ರಿಯಾಕ್ಟರ್ ಸೊನ್ನೆ ಚಾನಲ್‌ಗಳಿಗೆ ಶಕ್ತಿಯನ್ನು ಹಂಚಲು ಪ್ರಯತ್ನಿಸುತ್ತಿದೆ.",
                    "ಭಾಗಿಸುವ ಮೊದಲು ಯಾವಾಗಲೂ divisor != 0 ಎಂದು ಖಚಿತಪಡಿಸಿಕೊಳ್ಳಿ."
                );
                case "hi" -> new ConceptCopy(
                    "अंकगणितीय सुरक्षा और शून्य-भाजक गार्ड",
                    "शून्य से भाग देना गणितीय रूप से अमान्य है और तुरंत रनटाइम क्रैश का कारण बनता है। भाग देने से पहले जांच करें कि भाजक 0 न हो।",
                    "ऊर्जा रिएक्टर शून्य चैनलों में शक्ति बाँटने की कोशिश कर रहा है।",
                    "भाग देने से पहले हमेशा divisor != 0 की जांच करें।"
                );
                case "ja" -> new ConceptCopy(
                    "ゼロ除算ガードと数値計算の安全性",
                    "0で割る演算は定義できず、即座に例外クラッシュや異常値(Infinity/NaN)を引き起こします。除算前に必ず 0 でないか検証しましょう。",
                    "エネルギー炉が0個の回路へ出力を分割しようとして暴走！",
                    "divisor != 0 の事前チェックが炉心を守る！"
                );
                case "ta" -> new ConceptCopy(
                    "எண்கணித பாதுகாப்பு & பூஜ்ஜிய வகுத்தல் தடுப்பு",
                    "பூஜ்ஜியத்தால் வகுப்பது கணிதத்தில் வரையறுக்கப்படாதது மற்றும் உடனடி செயலிழப்பை ஏற்படுத்தும். வகுப்பதற்கு முன் divisor != 0 எனச் சரிபார்க்கவும்.",
                    "ஆற்றல் உலை பூஜ்ஜிய வழிகளில் மின்சாரத்தைப் பிரிக்க முயல்கிறது.",
                    "வகுப்பதற்கு முன் divisor != 0 என்பதை உறுதிசெய்யுங்கள்."
                );
                case "te" -> new ConceptCopy(
                    "అంకగణిత భద్రత & జీరో-డివిజన్ గార్డ్",
                    "సున్నాతో భాగించడం గణితపరంగా చెల్లదు మరియు వెంటనే రన్‌టైమ్ క్రాష్ కలిగిస్తుంది. భాగించే ముందు divisor != 0 చెక్ చేయండి.",
                    "ఎనర్జీ రియాక్టర్ సున్నా ఛానెళ్లలో శక్తిని విభజించడానికి ప్రయత్నిస్తోంది.",
                    "భాగించే ముందు ఎప్పుడూ divisor != 0 అని ధృవీకరించండి."
                );
                case "es" -> new ConceptCopy(
                    "Seguridad Aritmética y Guarda ante Cero",
                    "Dividir entre cero es matemáticamente indefinido y provoca fallos inmediatos o valores Infinity/NaN. Valida el divisor antes de calcular.",
                    "El reactor intenta dividir la energía entre cero canales activos.",
                    "Comprueba divisor != 0 antes de dividir para mantener el núcleo estable."
                );
                case "fr" -> new ConceptCopy(
                    "Sécurité Arithmétique & Division par Zéro",
                    "La division par zéro est indéfinie et déclenche un crash ou des valeurs Infinity/NaN. Validez le diviseur au préalable.",
                    "Le réacteur tente de répartir sa puissance sur zéro canal !",
                    "Vérifiez divisor != 0 avant de diviser."
                );
                case "de" -> new ConceptCopy(
                    "Arithmetische Sicherheit & Division durch Null",
                    "Division durch Null ist undefiniert und führt zu Abstürzen oder Infinity/NaN. Vor jeder Division den Divisor gegen 0 prüfen.",
                    "Der Reaktor versucht, Energie auf null Kanäle aufzuteilen!",
                    "Vor jeder Division divisor != 0 prüfen."
                );
                default -> new ConceptCopy(
                    "Arithmetic Safety & Zero-Divisor Guard",
                    "Dividing by zero is mathematically undefined and triggers an immediate arithmetic crash or NaN/Infinity corruption. Validate divisors before computing.",
                    "The energy reactor tries to split power across zero channels.",
                    "Check divisor != 0 before dividing so the core stays stable."
                );
            };
            case "syntax_structure" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "ಸಿಂಟ್ಯಾಕ್ಸ್ ವ್ಯಾಕರಣ ಮತ್ತು AST ಪಾರ್ಸಿಂಗ್",
                    "ಕೋಡ್ ಓಡುವ ಮೊದಲು ಕಂಪೈಲರ್ ಸಿಂಟ್ಯಾಕ್ಸ್ ಟ್ರೀ (AST) ರಚಿಸುತ್ತದೆ. ಸೆಮಿಕೋಲನ್, ಕೋಲನ್ ಅಥವಾ ಬ್ರಾಕೆಟ್ ತಪ್ಪಿದರೆ ಪಾರ್ಸಿಂಗ್ ನಿಲ್ಲುತ್ತದೆ.",
                    "ನೀಲನಕ್ಷೆಯ ಸುರುಳಿಯ ಮುದ್ರೆಗಳು ಮುರಿದುಹೋಗಿವೆ!",
                    "ಪ್ರತಿ ಬ್ರಾಕೆಟ್ ಮತ್ತು ಟರ್ಮಿನೇಟರ್ ಅನ್ನು ಸರಿಯಾಗಿ ಮುಚ್ಚಿ."
                );
                case "hi" -> new ConceptCopy(
                    "सिंटैक्स व्याकरण और पार्सिंग नियम",
                    "कोड चलने से पहले कंपाइलर सिंटैक्स ट्री (AST) बनाता है। अधूरे ब्रैकेट, कोलन या सेमीकोलन व्याकरण तोड़ देते हैं।",
                    "ब्लूप्रिंट के ब्रैकेट और सिरे खुले रह गए हैं!",
                    "हर ब्रैकेट, कोलन और सेमीकोलन को सही ढंग से बंद करें।"
                );
                case "ja" -> new ConceptCopy(
                    "構文木(AST)と文法ルール",
                    "実行前にコンパイラは構文木を組み立てます。セミコロン・コロン・括弧の閉じ忘れがあると文法解析が停止します。",
                    "設計図の封印（括弧や記号）が途中で途切れている！",
                    "すべての括弧と終端記号を揃えて構文木を完成させよう！"
                );
                case "ta" -> new ConceptCopy(
                    "தொடரியல் இலக்கணம் & AST பார்சிங்",
                    "நிரல் இயங்கும் முன் கம்பைலர் AST மரத்தை உருவாக்குகிறது. விடுபட்ட அரைப்புள்ளி, முக்காற்புள்ளி அல்லது அடைப்புக்குறிகள் இலக்கணத்தை உடைக்கும்.",
                    "வரைபட சுருளின் முத்திரைகள் உடைந்துள்ளன!",
                    "ஒவ்வொரு அடைப்புக்குறி மற்றும் முடிவுக் குறியையும் சரியாக மூடவும்."
                );
                case "te" -> new ConceptCopy(
                    "సింటాక్స్ వ్యాకరణం & AST పార్సింగ్",
                    "కోడ్ రన్ అయ్యే ముందు కంపైలర్ ASTని నిర్మిస్తుంది. సెమీకోలన్, కోలన్ లేదా బ్రాకెట్లు మర్చిపోతే పార్సింగ్ ఆగిపోతుంది.",
                    "బ్లూప్రింట్ స్క్రోల్‌లోని సీల్స్ విరిగిపోయాయి!",
                    "ప్రతి బ్రాకెట్ మరియు టెర్మినేటర్‌ను సరిగ్గా మూసివేయండి."
                );
                case "es" -> new ConceptCopy(
                    "Gramática Léxica y Árbol Sintáctico (AST)",
                    "Antes de ejecutar, el compilador construye un Árbol de Sintaxis Abstracta. Puntos y comas, dos puntos o llaves sin cerrar rompen el análisis.",
                    "¡El plano maestro tiene sellos rotos y no se puede ensamblar!",
                    "Cierra y equilibra cada delimitador para construir un AST válido."
                );
                case "fr" -> new ConceptCopy(
                    "Grammaire Lexicale & Arbre Syntaxique (AST)",
                    "Avant l'exécution, le compilateur construit l'AST. Les points-virgules, deux-points ou accolades manquants bloquent l'analyse.",
                    "Le parchemin du plan a des sceaux brisés : impossible d'assembler !",
                    "Équilibrez chaque délimiteur et terminateur."
                );
                case "de" -> new ConceptCopy(
                    "Syntaxgrammatik & Syntaxbaum (AST)",
                    "Vor der Ausführung baut der Compiler einen AST. Fehlende Semikolons, Doppelpunkte oder ungeschlossene Klammern stoppen den Parser.",
                    "Die Bauplan-Rolle hat gebrochene Siegel — der Bau stockt!",
                    "Alle Klammern und Satzzeichen sauber schließen."
                );
                default -> new ConceptCopy(
                    "Lexical Grammar & Syntax Tree Parsing",
                    "Before code can run, the compiler/interpreter builds an Abstract Syntax Tree (AST). Missing semicolons, colons, or mismatched brackets break the grammar rules.",
                    "The blueprint scroll has broken seals—the builder cannot assemble the frame.",
                    "Balance every delimiter and terminator so the compiler parses a clean AST."
                );
            };
            case "type_safety" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "ಸ್ಟ್ಯಾಟಿಕ್ ಟೈಪ್ ಒಪ್ಪಂದ ಮತ್ತು ಡೇಟಾ ಸುರಕ್ಷತೆ",
                    "ಪ್ರತಿ ವೇರಿಯಬಲ್ ಒಂದು ನಿರ್ದಿಷ್ಟ ಡೇಟಾ ಟೈಪ್ ಹೊಂದಿರುತ್ತದೆ. ಹೊಂದಿಕೆಯಾಗದ ಟೈಪ್ ನೀಡಿದರೆ ಕಂಪೈಲ್ ಸಮಯದಲ್ಲೇ ದೋಷ ಬರುತ್ತದೆ.",
                    "ನೀರಿನ ಸಾಕೆಟ್‌ನಲ್ಲಿ ಬೆಂಕಿಯ ಸ್ಫಟಿಕವನ್ನು ಬಲವಂತವಾಗಿ ಹಾಕಲಾಗುತ್ತಿದೆ!",
                    "ಸರಿಯಾದ ಟೈಪ್ ಹೊಂದಿಸಿ ಅಥವಾ ಸ್ಪಷ್ಟವಾಗಿ ಪರಿವರ್ತಿಸಿ."
                );
                case "hi" -> new ConceptCopy(
                    "स्टैटिक टाइप कॉन्ट्रैक्ट और डेटा सुरक्षा",
                    "हर वेरिएबल का एक डेटा टाइप होता है। गलत टाइप की वैल्यू डालने से कंपाइल टाइम पर कॉन्ट्रैक्ट टूट जाता है।",
                    "गलत सॉकेट में अलग डेटा टाइप का क्रिस्टल फिट करने की कोशिश!",
                    "वेरिएबल के टाइप को सही डेटा से मिलाएं या सुरक्षित रूपांतरण करें।"
                );
                case "ja" -> new ConceptCopy(
                    "静的型契約とデータ互換性",
                    "変数には型という契約があります。互換性のない型の値を代入するとコンパイル時に型エラーで拒絶されます。",
                    "属性の違うクリスタルを無理やりソケットに差し込もうとしている！",
                    "正しい型に合わせるか明示的な変換で契約を守ろう！"
                );
                case "ta" -> new ConceptCopy(
                    "நிலையான வகை ஒப்பந்தம் & தரவுப் பாதுகாப்பு",
                    "ஒவ்வொரு மாறியும் ஒரு தரவு வகையைக் கொண்டுள்ளது. பொருந்தாத வகையை இடுவது கம்பைல் நேரத்தில் பிழையைத் தரும்.",
                    "தண்ணீர் சாக்கெட்டில் நெருப்புப் படிகத்தைச் செருக முயற்சி!",
                    "சரியான வகையைப் பொருத்தவும் அல்லது பாதுகாப்பான மாற்றம் செய்யவும்."
                );
                case "te" -> new ConceptCopy(
                    "స్టాటిక్ టైప్ కాంట్రాక్ట్ & డేటా భద్రత",
                    "ప్రతి వేరియబుల్‌కు ఒక నిర్దిష్ట డేటా టైప్ ఉంటుంది. సరిపోని టైప్ విలువ ఇస్తే కంపైల్ సమయంలో ఎర్రర్ వస్తుంది.",
                    "నీటి సాకెట్‌లో అగ్ని క్రిస్టల్‌ను బలవంతంగా పెడుతున్నారు!",
                    "వేరియబుల్ టైప్‌కు తగిన విలువ లేదా స్పష్టమైన కన్వర్షన్ వాడండి."
                );
                case "es" -> new ConceptCopy(
                    "Contratos de Tipo Estático y Compatibilidad",
                    "Cada variable declara un contrato de tipo. Asignar tipos incompatibles falla en compilación antes de llegar a producción.",
                    "¡Intentan encajar un cristal de fuego en un zócalo de agua!",
                    "Alinea los tipos declarados o convierte explícitamente los datos."
                );
                case "fr" -> new ConceptCopy(
                    "Contrats de Types Statiques",
                    "Chaque variable porte un contrat de type strict. Affecter un type incompatible échoue dès la compilation.",
                    "On force un cristal de feu dans une prise d'eau !",
                    "Alignez les types ou utilisez une conversion explicite."
                );
                case "de" -> new ConceptCopy(
                    "Statische Typverträge & Kompatibilität",
                    "Jede Variable hat einen festen Typvertrag. Inkompatible Zuweisungen scheitern bereits zur Kompilierzeit.",
                    "Ein Feuer-Kristall wird in eine Wasser-Fassung gezwängt!",
                    "Typen sauber abstimmen oder explizit parsen."
                );
                default -> new ConceptCopy(
                    "Static Type Contracts & Data Compatibility",
                    "Every variable carries a type contract (int, String, boolean). Assigning incompatible types violates that contract at compile time before bugs reach users.",
                    "A fire-type crystal is forced into a water-type socket!",
                    "Align variable types or convert values explicitly with safe parsing."
                );
            };
            case "recursion_and_flow" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "ಕಂಟ್ರೋಲ್ ಫ್ಲೋ, ಬೇಸ್ ಕೇಸ್ ಮತ್ತು ಮುಕ್ತಾಯ",
                    "ಪ್ರತಿ ಲೂಪ್ ಮತ್ತು ರಿಕರ್ಷನ್‌ಗೆ ಸ್ಪಷ್ಟವಾದ ನಿರ್ಗಮನ ಷರತ್ತು (ಬೇಸ್ ಕೇಸ್) ಇರಬೇಕು, ಇಲ್ಲದಿದ್ದರೆ ಪ್ರೋಗ್ರಾಂ ಅನಂತವಾಗಿ ಸುತ್ತುತ್ತದೆ.",
                    "ಹೊರಹೋಗುವ ಬಾಗಿಲು ಇಲ್ಲದ ಅನಂತ ಕಾಲಚಕ್ರ ಆರಂಭವಾಗಿದೆ!",
                    "ಪ್ರತಿ ಲೂಪ್‌ಗೂ ಪ್ರಗತಿ ಹಂತ ಮತ್ತು break/ಬೇಸ್ ಕೇಸ್ ಸೇರಿಸಿ."
                );
                case "hi" -> new ConceptCopy(
                    "कंट्रोल फ्लो, बेस केस और टर्मिनेशन",
                    "हर लूप और रिकर्सन के पास बाहर निकलने की एक स्पष्ट शर्त (बेस केस) होनी चाहिए, वरना प्रोग्राम अनंत चक्र में फँस जाता है।",
                    "बिना निकास द्वार वाला एक अनंत समय-चक्र शुरू हो गया है!",
                    "हमेशा प्रगति का चरण और स्पष्ट ब्रेक/बेस केस जोड़ें।"
                );
                case "ja" -> new ConceptCopy(
                    "制御フロー・基底条件と停止性",
                    "ループや再帰関数は必ず終了条件（ベースケース）へ近づく必要があります。終了条件がないと無限ループやスタックオーバーフローを起こします。",
                    "出口のない無限のタイムループに閉じ込められた！",
                    "確実な終了条件と状態更新を組み込んでループを突破しよう！"
                );
                case "ta" -> new ConceptCopy(
                    "கட்டுப்பாட்டு ஓட்டம் & முடிவு நிபந்தனை",
                    "சுழற்சிகளும் மறுநிகழ்வும் (recursion) நிச்சயமான வெளியேறும் நிபந்தனையைக் கொண்டிருக்க வேண்டும்; இல்லையெனில் நிரல் முடிவின்றிச் சுழலும்.",
                    "வெளியேறும் வாசல் இல்லாத காலச் சுழற்சி தொடங்கிவிட்டது!",
                    "ஒவ்வொரு சுழற்சிக்கும் தெளிவான break அல்லது அடிப்படை நிபந்தனை சேர்க்கவும்."
                );
                case "te" -> new ConceptCopy(
                    "కంట్రోల్ ఫ్లో, బేస్ కేస్ & టెర్మినేషన్",
                    "ప్రతి లూప్ మరియు రికర్షన్‌కు స్పష్టమైన నిష్క్రమణ నియమం (బేస్ కేస్) ఉండాలి, లేకుంటే ప్రోగ్రామ్ అనంతంగా తిరుగుతుంది.",
                    "బయటకు వెళ్లే ద్వారం లేని అనంత కాలచక్రం మొదలైంది!",
                    "తప్పనిసరిగా ప్రోగ్రెస్ స్టెప్ మరియు break/బేస్ కేస్ జోడించండి."
                );
                case "es" -> new ConceptCopy(
                    "Flujo de Control, Caso Base y Terminación",
                    "Todo bucle o recursión debe avanzar hacia una condición de salida garantizada; de lo contrario se bloquea indefinidamente.",
                    "¡Un bucle temporal se repite sin portal de salida!",
                    "Añade siempre un paso de avance y una condición clara de salida."
                );
                case "fr" -> new ConceptCopy(
                    "Flux de Contrôle, Cas de Base & Terminaison",
                    "Toute boucle ou récursion doit progresser vers une condition d'arrêt garantie sous peine de boucle infinie.",
                    "Une boucle temporelle tourne sans aucune porte de sortie !",
                    "Ajoutez une condition d'arrêt et une progression claire."
                );
                case "de" -> new ConceptCopy(
                    "Kontrollfluss, Basisfall & Terminierung",
                    "Schleifen und Rekursion müssen sich einer garantierten Abbruchbedingung nähern, sonst drohen Endlosschleifen.",
                    "Eine Zeitschleife wiederholt sich ohne Ausgangsportal!",
                    "Klare Fortschrittsschritte und eine sichere Abbruchbedingung einbauen."
                );
                default -> new ConceptCopy(
                    "Control Flow, Base Cases & Termination",
                    "Loops and recursive functions must make steady progress toward a guaranteed exit condition (base case), otherwise execution spins forever or overflows the stack.",
                    "A time loop repeats endlessly with no exit portal!",
                    "Every loop or recursion needs a clear progress step and exit condition."
                );
            };
            case "query_safety" -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "SQL ಕ್ವೆರಿ ಸುರಕ್ಷತೆ ಮತ್ತು WHERE ಫಿಲ್ಟರ್",
                    "SQL ನಲ್ಲಿ NULL ಹೋಲಿಕೆಗೆ ಯಾವಾಗಲೂ IS NULL ಬಳಸಿ (= NULL ಅಲ್ಲ). UPDATE/DELETE ಹೇಳಿಕೆಗಳಲ್ಲಿ ಕಡ್ಡಾಯವಾಗಿ WHERE ಇರಬೇಕು.",
                    "WHERE ರಕ್ಷಣೆ ಇಲ್ಲದ ಕಾರಣ ಇಡೀ ಡೇಟಾಬೇಸ್ ಟೇಬಲ್ ಅಪಾಯದಲ್ಲಿದೆ!",
                    "IS NULL ಮತ್ತು ನಿಖರವಾದ WHERE ಷರತ್ತುಗಳಿಂದ ಡೇಟಾವನ್ನು ರಕ್ಷಿಸಿ."
                );
                case "hi" -> new ConceptCopy(
                    "SQL क्वेरी सुरक्षा और WHERE फिल्टर",
                    "SQL में NULL जांचने के लिए हमेशा IS NULL का उपयोग करें (= NULL नहीं), और UPDATE/DELETE में WHERE क्लॉज़ अवश्य लगाएं।",
                    "बिना WHERE सुरक्षा कवच के पूरी डेटाबेस तालिका खतरे में है!",
                    "IS NULL और सटीक WHERE शर्तों से अपने डेटा को सुरक्षित रखें।"
                );
                case "ja" -> new ConceptCopy(
                    "SQL述語と安全なデータ操作",
                    "SQLではNULLの比較に '= NULL' ではなく 'IS NULL' を使います。またWHERE句のないUPDATE/DELETEは全行を破壊します。",
                    "WHEREフィルターがないため全データへ一斉攻撃が飛んでしまう！",
                    "IS NULL と厳密な WHERE 条件で対象レコードだけを正確に狙おう！"
                );
                case "ta" -> new ConceptCopy(
                    "SQL வினவல் பாதுகாப்பு & WHERE வடிகட்டி",
                    "SQL-இல் NULL சரிபார்க்க IS NULL பயன்படுத்தவும் (= NULL அல்ல). UPDATE/DELETE கட்டளைகளில் WHERE நிபந்தனை கட்டாயம்.",
                    "WHERE பாதுகாப்பு இல்லாததால் முழு தரவுத்தளமும் அபாயத்தில் உள்ளது!",
                    "IS NULL மற்றும் துல்லியமான WHERE நிபந்தனைகளைப் பயன்படுத்தவும்."
                );
                case "te" -> new ConceptCopy(
                    "SQL క్వెరీ భద్రత మరియు WHERE ఫిల్టర్",
                    "SQLలో NULL పోలికకు ఎల్లప్పుడూ IS NULL వాడండి (= NULL కాదు). UPDATE/DELETE స్టేట్‌మెంట్లకు తప్పక WHERE ఉండాలి.",
                    "WHERE కవచం లేక మొత్తం డేటాబేస్ పట్టిక ప్రమాదంలో పడింది!",
                    "IS NULL మరియు ఖచ్చితమైన WHERE నిబంధనలతో డేటాను రక్షించండి."
                );
                case "es" -> new ConceptCopy(
                    "Predicados Relacionales y Seguridad SQL",
                    "SQL usa IS NULL (nunca = NULL) porque NULL es desconocido, y UPDATE/DELETE sin WHERE modifica toda la tabla.",
                    "¡Un disparo masivo amenaza todo el archivo sin escudo WHERE!",
                    "Usa IS NULL / IS NOT NULL y delimita cada mutación con WHERE."
                );
                case "fr" -> new ConceptCopy(
                    "Prédicats SQL & Sécurité des Requêtes",
                    "SQL exige IS NULL (jamais = NULL) et toute requête UPDATE/DELETE sans WHERE modifie chaque ligne de la table.",
                    "Une attaque globale frappe toute la table sans bouclier WHERE !",
                    "Utilisez IS NULL / IS NOT NULL et filtrez avec WHERE."
                );
                case "de" -> new ConceptCopy(
                    "SQL-Prädikate & Sichere Abfragen",
                    "SQL prüft NULL mit IS NULL (nie = NULL), und UPDATE/DELETE ohne WHERE verändert jede Zeile der Tabelle.",
                    "Ohne WHERE-Schutzschild trifft die Änderung das gesamte Archiv!",
                    "Stets IS NULL und präzise WHERE-Bedingungen einsetzen."
                );
                default -> new ConceptCopy(
                    "Relational Query Predicates & SQL Safety",
                    "SQL uses IS NULL (never = NULL) because NULL represents unknown, and UPDATE/DELETE statements without a WHERE predicate affect every single row in the table.",
                    "A sweeping blast hits the entire archive because no WHERE filter shield was raised!",
                    "Always use IS NULL / IS NOT NULL and scope mutations with explicit WHERE predicates."
                );
            };
            default -> switch (lang) {
                case "kn" -> new ConceptCopy(
                    "ಅಲ್ಗಾರಿದಮಿಕ್ ಹರಿವು ಮತ್ತು ಸ್ವಚ್ಛ ಕೋಡ್ ರಚನೆ",
                    "ಉತ್ತಮ ಕೋಡ್ ಇನ್‌ಪುಟ್, ಸಂಸ್ಕರಣೆ ಮತ್ತು ಔಟ್‌ಪುಟ್‌ಗಳನ್ನು ಸ್ಪಷ್ಟ ಹಂತಗಳಾಗಿ ವಿಂಗಡಿಸುತ್ತದೆ.",
                    "ಪ್ರತಿ ವೇರಿಯಬಲ್ ಮತ್ತು ಫಂಕ್ಷನ್ ಶಿಸ್ತಿನಿಂದ ಒಟ್ಟಾಗಿ ಕೆಲಸ ಮಾಡುತ್ತಿವೆ.",
                    "ಸ್ಪಷ್ಟ ಹೆಸರುಗಳು ಮತ್ತು ಸುರಕ್ಷಿತ ನಿಯಮಗಳನ್ನು ಮುಂದುವರಿಸಿ."
                );
                case "hi" -> new ConceptCopy(
                    "एल्गोरिदमिक फ्लो और साफ़ कोड संरचना",
                    "अच्छा कोड इनपुट, प्रोसेसिंग और आउटपुट को स्पष्ट चरणों में विभाजित करता है जिससे बग्स तुरंत पकड़ में आ जाते हैं।",
                    "हर वेरिएबल और फ़ंक्शन तालमेल के साथ अपना काम पूरा कर रहा है।",
                    "स्पष्ट नाम, छोटे फ़ंक्शन और सुरक्षित गार्ड बनाए रखें।"
                );
                case "ja" -> new ConceptCopy(
                    "アルゴリズムの流れとモジュール設計",
                    "優れたコードは入力・状態変換・出力検証を明確なステップに分離し、バグの入り込む余地をなくします。",
                    "すべての変数と関数が完璧なフォーメーションで連携している。",
                    "明確な不変条件と読みやすい構造を維持し続けよう！"
                );
                case "ta" -> new ConceptCopy(
                    "நெறிமுறை ஓட்டம் & தெளிவான அமைப்பு",
                    "சிறந்த குறியீடு உள்ளீடு, செயலாக்கம் மற்றும் வெளியீட்டைத் தெளிவான படிகளாகப் பிரித்து பிழைகளைத் தடுக்கிறது.",
                    "ஒவ்வொரு மாறியும் செயல்பாடும் ஒருங்கிணைந்த அணியாக இயங்குகின்றன.",
                    "தெளிவான பெயர்கள் மற்றும் பாதுகாப்பு விதிகளைத் தொடர்ந்து பேணுங்கள்."
                );
                case "te" -> new ConceptCopy(
                    "అల్గారిథమిక్ ఫ్లో & మాడ్యులర్ నిర్మాణం",
                    "మంచి కోడ్ ఇన్‌పుట్, ప్రాసెసింగ్ మరియు అవుట్‌పుట్‌ను స్పష్టమైన దశలుగా విభజిస్తుంది.",
                    "ప్రతి వేరియబుల్ మరియు ఫంక్షన్ క్రమశిక్షణతో కలసి పనిచేస్తున్నాయి.",
                    "స్పష్టమైన పేర్లు మరియు సురక్షితమైన గార్డ్స్ కొనసాగించండి."
                );
                case "es" -> new ConceptCopy(
                    "Flujo Algorítmico y Claridad Modular",
                    "El código limpio separa entradas, transformaciones y validación de salidas en pasos predecibles con límites claros.",
                    "Cada variable y función avanza al escenario en perfecta sincronía.",
                    "Mantén invariantes claros, guardas tempranas y nombres legibles."
                );
                case "fr" -> new ConceptCopy(
                    "Flux Algorithmique & Clarté Modulaire",
                    "Un code propre sépare les entrées, transformations et vérifications en étapes prévisibles et lisibles.",
                    "Chaque variable et fonction avance en formation synchronisée.",
                    "Préservez des invariants clairs et un découpage lisible."
                );
                case "de" -> new ConceptCopy(
                    "Algorithmischer Fluss & Modulare Klarheit",
                    "Sauberer Code trennt Eingaben, Verarbeitung und Prüfung in klare, nachvollziehbare Schritte.",
                    "Jede Variable und Funktion arbeitet in perfekter Formation zusammen.",
                    "Klare Invarianten und gut lesbare Struktur beibehalten."
                );
                default -> new ConceptCopy(
                    "Algorithmic Flow & Modular Clarity",
                    "Clean code separates inputs, state transformations, and output verification into predictable steps with clear boundaries.",
                    "Every variable and function steps onto the stage in synchronized formation.",
                    "Preserve clear invariants, early guards, and readable naming as the codebase grows."
                );
            };
        };
    }

    public String normalizeLang(String lang) {
        if (lang == null || lang.isBlank()) {
            return "en";
        }
        String lower = lang.trim().toLowerCase();
        return UI_STRINGS.containsKey(lower) ? lower : "en";
    }

    public String languageDisplayName(String lang) {
        return switch (normalizeLang(lang)) {
            case "kn" -> "Kannada (ಕನ್ನಡ)";
            case "hi" -> "Hindi (हिन्दी)";
            case "ja" -> "Japanese (日本語)";
            case "ta" -> "Tamil (தமிழ்)";
            case "te" -> "Telugu (తెలుగు)";
            case "es" -> "Spanish (Español)";
            case "fr" -> "French (Français)";
            case "de" -> "German (Deutsch)";
            default -> "English";
        };
    }
}
