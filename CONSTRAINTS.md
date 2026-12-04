# CONSTRAINTS.md — Non-Negotiable Quality Bar

1. **100% Java Backend & Single-Runtime Simplicity:** All server logic, code analysis, comic generation, AI integration, and static serving run on Java 21 + Spring Boot 3. No Node/Python server processes in production.
2. **Any Programming Language Input:** Must support Java (real `javax.tools.JavaCompiler` + heuristic analysis) plus Python, JavaScript, TypeScript, C, C++, Go, Rust, SQL, and auto-detection.
3. **Zero Arbitrary Code Execution:** Never pass user-submitted code to OS shells (`ProcessBuilder`/`Runtime.exec`) or `ScriptEngine` eval. Static + JDK `JavaCompiler` (compile-only, no classloading/execution) keeps the server sandboxed and safe.
4. **Zero XSS / Injection:** All user code, variable names, and error messages rendered inside HTML or SVG panels must be strictly XML/HTML-escaped.
5. **Latency Budget:** Deterministic debug + storyboard + SVG comic generation must complete in `< 500ms` server-side (`< 2000ms` page interactivity). Gemini AI calls run with bounded timeouts and graceful fallback.
6. **Zero Suppressions / Skipped Tests:** Never skip tests (`@Disabled`, `test.skip`) or weaken assertions to force a green build.
7. **Accessibility & Mobile Responsiveness:** WCAG 2.1 AA contrast, semantic landmarks, keyboard-navigable comic panels, and zero horizontal overflow at `375px` width.
8. **Secret Hygiene:** `GEMINI_API_KEY` and Supabase keys are never logged, persisted to DB, or leaked in API error responses.
