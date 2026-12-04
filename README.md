# CodeComic Studio (Java)

> **Debug any programming language & turn error diagnostics + programming logic into Anime/Manga or Movie Comics — built completely on Java 21 + Spring Boot.**

## Features
- **Any Programming Language Input:** Auto-detects or explicitly analyzes **Java** (real in-process `javax.tools.JavaCompiler`), **Python**, **JavaScript**, **TypeScript**, **C**, **C++**, **Go**, **Rust**, **SQL**, and generic code.
- **Personalized Storyteller Onboarding:** Asks the user's preferred **explanation language** (English, Hindi, Japanese, Tamil, Telugu, Spanish, French, German), **code language**, **Anime/Manga vs. Movie Comic** format, **mood**, and favorite **Movie / Anime Universe** (Indian Cinema: *Baahubali, RRR, KGF, Kalki 2898 AD, Pushpa/Jawan, 3 Idiots*; Hollywood: *Avengers, The Matrix, Interstellar, Inception*; Anime Legends: *Naruto, One Piece, Solo Leveling, Death Note, Demon Slayer, Attack on Titan*).
- **Instant Animated 6-Panel Comic & Manga Spread Engine:** Generates a full 6-panel graphic-novel page spread (Wide Establishing Banner → 2x2 Action Panels → Finale Scroll Banner) with live animated SMIL/CSS SVG artwork (`< 100ms`), code-line overlays, Before/After diffs, 1-click Apply Fix, Theater Focus Mode, Auto-Play, Web Speech narration, Shareable Links, and HTML Export.
- **Optional Gemini AI Upgrade:** Integrates the official **Google GenAI Java SDK (`com.google.genai:google-genai:2.6.0`)** with a Free-Tier cascade (`gemini-4-hydrogen` → `gemini-3.8-flash` → `gemini-3.5-flash-lite`) for custom story + animated SVG scenes, plus `gemini-nano-banana-2.1` raster art when billing is enabled (configured via `GEMINI_API_KEY` or the UI Settings modal).
- **Supabase PostgreSQL Persistence:** Saves preferences and shareable debug comic runs with Row Level Security (RLS).

## Clean Separated Repository Structure
```text
├── backend/       # Java 21 + Spring Boot 3 Maven server, compiler/analyzers, Gemini SDK, Supabase client
├── frontend/      # Separated modular HTML5 + Tailwind + ES6 JavaScript UI
├── database/      # Supabase PostgreSQL migrations & RLS policies
├── e2e/           # Playwright end-to-end test suite (desktop + 375px mobile)
└── railway.toml   # Railway deployment config
```

## Quick Start (Local)
### Prerequisites
- **Java 21 (JDK)** (must be a JDK so `javax.tools.JavaCompiler` is available)
- **Maven 3.9+** (or `./mvnw` wrapper inside `backend/`)

### Run Tests & Start Server
```bash
cd backend
mvn test
mvn spring-boot:run
```
Then open `http://localhost:8080`.

### Optional Environment Variables (see `.env.example`)
- `GEMINI_API_KEY` — enables live `gemini-4-hydrogen` debugging & `gemini-nano-banana-2.1` panel artwork (can also be supplied per session in the UI settings modal)
- `SUPABASE_URL` / `SUPABASE_KEY` / `SUPABASE_RPC_SECRET` — connects to your Supabase project for persistent preferences & comic history (apply migrations in `database/migrations/` in order)

### Run Playwright E2E Tests
```bash
cd e2e
npm install
npx playwright test
```
