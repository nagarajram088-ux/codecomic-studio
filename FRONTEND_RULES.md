# FRONTEND_RULES.md

1. **Separated Clean Frontend:** All UI source lives in `frontend/` (`index.html`, `css/studio.css`, `js/*.js`) with clean modular ES6 separation (`api.js`, `state.js`, `samples.js`, `renderer.js`, `app.js`).
2. **Design Dialect — Dual Storyteller Studio:**
   - **Anime / Manga Mode:** High-contrast sumi-ink borders (`3px solid #111827`), diagonal halftone screentones, manga speed-lines, Japanese/localized SFX badges (`ドゴォ!`, `BOOM!`, `FLASH!`), crisp speech bubbles, crimson/ink accent (`#e11d48`).
   - **Movie Comic Mode:** Widescreen 16:9 cinema storyboard aspect ratio, director camera cue pills (`WIDE SHOT`, `CLOSE-UP`, `CLIMAX`), warm celluloid amber/cyan contrast (`#f59e0b` / `#0ea5e9`), dramatic caption boxes.
3. **Zero Generic AI Aesthetic:** Avoid generic purple-gradient templates. Use intentional comic-studio ink + paper/cinema dark workspace tokens with `Space Grotesk`, `Bangers` / comic display accents (loaded safely with clean system fallbacks), and `JetBrains Mono` for code.
4. **4 Required Data States:** Every async view (comic analysis, history gallery, shared comic) handles **loading skeleton**, **empty state**, **error state with retry**, and **success**.
5. **100% Functional Controls:** Every button, preference toggle, sample loader, panel stepper, TTS narrator, code diff tab, copy fix button, export button, and share link works end-to-end.
6. **Mobile First (375px+):** Single-column stacked workspace on mobile, split editor + comic theater on desktop (`lg:`), zero horizontal scroll, >= 44px touch targets.
7. **XSS Safe Rendering:** Render user code and AI output using `textContent` or dedicated escaping helpers; render server-validated SVG safely without executing inline `<script>`.
