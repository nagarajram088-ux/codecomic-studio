# Spec: CodeComic Studio — V1

## Objective
**CodeComic Studio** is a 100% Java-powered debugging and visual storytelling platform. Users paste code in **any programming language**, select their **preferred spoken language** and **creative interest** (**Anime / Manga** or **Movie Comic**, plus genre), and the platform:
1. Accurately detects and classifies the error type (`SyntaxError`, `TypeError`, `NullReferenceError`, `LogicBug`, `OffByOneError`, `InfiniteLoop`, `ResourceLeak`, `SecurityVulnerability`, `CleanCode`) and produces exact line diagnostics + corrected code.
2. Explains the **underlying programming logic / CS concept** by transforming both the error and its solution into a tailored multi-panel **Anime Manga** or **Movie Comic** story in the user's preferred language.
3. Persists preferences, debug history, and shareable comic strips in Supabase PostgreSQL.

## Tech Stack
- **Backend:** Java 21 (OpenJDK 21), Spring Boot 3.4, Maven 3.9+, Google GenAI Java SDK (`com.google.genai:google-genai:2.6.0`), JDK `javax.tools.JavaCompiler`
- **Frontend:** Separated `frontend/` folder (HTML5, Tailwind CSS, modular ES6 JavaScript, zero Node runtime; bundled into Spring Boot `static/` at build time for single-origin deployment)
- **Database & Persistence:** Supabase PostgreSQL 17 (`dzscuushymcwvrujbzmm`) with Row Level Security (RLS)
- **Testing:** JUnit 5 + Spring MockMvc (unit & integration), Playwright (desktop + 375px mobile E2E), Chrome DevTools audit
- **Deployment & Hosting:** Railway + GitHub public repository

## Commands
- Build backend + sync frontend: `cd backend && mvn clean package`
- Run unit & integration tests: `cd backend && mvn test`
- Run locally: `cd backend && mvn spring-boot:run` (or `java -jar target/codecomic-studio-1.0.0.jar`)
- Run Playwright E2E suite: `cd e2e && npm test`

## Project Structure
```text
backend/        -> Java 21 Spring Boot application, compiler/multi-language analyzer, comic engine, Gemini SDK
frontend/       -> Cleanly separated browser UI (HTML, CSS, modular JS)
database/       -> Versioned Supabase SQL migrations
e2e/            -> Playwright end-to-end test suite
docs/           -> Architecture Decision Records (ADRs)
tasks/          -> Implementation plan & verification tracking
```

## Testing Strategy
- **Unit Tests (JUnit 5):** Language auto-detection, real `JavaCompiler` diagnostics, multi-language syntax/logic/runtime bug detection across Java, Python, JS/TS, C/C++, Go, Rust, SQL, spoken-language localization, Anime/Manga vs Movie Comic storyboard generation, SVG art sanitization/XSS escaping.
- **Integration Tests (Spring MockMvc):** `/api/health`, `/api/v1/analyze`, `/api/v1/preferences`, `/api/v1/history`, `/api/v1/share/{slug}`, validation 400/422 handling, rate-limit headers, error handling without stack traces.
- **E2E Tests (Playwright + Chrome DevTools):** Onboarding preference modal, language switching, Anime/Manga vs Movie Comic visual mode switching, multi-language debugging flows, panel reader controls, history/share round-trip, 375px mobile layout, zero console/page errors.

## Boundaries
- **Always:** Validate inputs at controller boundary; escape all untrusted code before embedding in HTML/SVG; enforce RLS in Supabase; return `404` on unauthorized/missing tenant records; keep `frontend/` and `backend/` cleanly separated.
- **Ask first:** Destructive DB drops or paid tier upgrades.
- **Never:** Execute untrusted user code via `Runtime.exec`; log `GEMINI_API_KEY` or tokens; expose stack traces to API callers; add `@SuppressWarnings` / skipped tests to pass gates.

## Success Criteria
1. All JUnit 5 unit + Spring integration tests pass (`0` failures, `0` skipped).
2. Playwright E2E tests pass across Chrome desktop (`1440x900`) and mobile (`375x812`).
3. Health endpoint `/api/health` returns `200 OK` with live DB & engine status.
4. Pasting buggy code in Java, Python, JavaScript, C++, Go, or SQL returns accurate error classification, fixed code, localized concept explanation, and a 4-panel Anime/Manga or Movie Comic in `< 1s` (deterministic core) with optional Gemini AI upgrade.
5. Public GitHub repository and live Railway URL are verified healthy.

## Out of Scope (Deferred to V2)
- Full multi-file repository debugging across zip uploads.
- Interactive live terminal shell / arbitrary untrusted code execution container.
- Video export (MP4) using Gemini Omni Flash.
