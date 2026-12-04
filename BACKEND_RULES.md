# BACKEND_RULES.md

1. **Stack & SDK:** Java 21 (Virtual Threads enabled), Spring Boot 3.4, Maven 3.9+, `com.google.genai:google-genai:2.6.0` (Official Google GenAI Java SDK).
2. **Package Architecture:**
   - `config/` — Spring Web MVC static resource mapping (`../frontend` + `classpath:/static`), CORS, security headers, in-memory token-bucket rate limiting per IP.
   - `controller/` — Thin REST controllers validating `@Valid` DTOs at the boundary.
   - `dto/` — Immutable Java `record` types with Jakarta Bean Validation (`@NotBlank`, `@Size`, `@Pattern`).
   - `service/` — Single-responsibility services (`LanguageDetector`, `JavaCompilerAnalyzer`, `MultiLanguageDebugger`, `ComicStoryboardEngine`, `ComicSvgArtRenderer`, `GeminiAiService`, `SupabasePersistenceService`).
   - `exception/` — Unified `@RestControllerAdvice` returning `{ "error": { "code", "message", "details" } }` with proper HTTP status codes (`400`, `404`, `422`, `429`, `500`) and zero stack traces.
3. **Database & Supabase Rules:**
   - All schema changes committed in `database/migrations/`.
   - UUID primary keys (`uuid_generate_v4()` / `gen_random_uuid()`), `created_at`, `updated_at`, `deleted_at` (soft delete).
   - Composite indexes on filtered/sorted columns (`(session_token, created_at DESC)`, `(share_slug)`).
   - RLS enabled on every public table; cross-session access returns `404 Not Found`.
4. **Gemini API Integration:**
   - Uses `Client.builder().apiKey(key).build()` per request when user supplies BYOK header `X-Gemini-Api-Key`, or singleton server `GEMINI_API_KEY`/`GOOGLE_API_KEY` when configured.
   - Uses current models only (`gemini-4-hydrogen`, `gemini-nano-banana-2.1` / `gemini-3.1-flash-image`). Never uses deprecated `gemini-2.5-*`, `gemini-2.0-*`, `gemini-1.5-*`.
   - Always falls back cleanly to the deterministic Java multi-language compiler & storyboard engine if no key is configured or on upstream quota/timeout errors.
5. **Testing Bar:** Every analyzer rule, compiler diagnostic, comic generator, localization pack, and REST endpoint must have JUnit 5 / MockMvc tests running cleanly with `mvn test`.
