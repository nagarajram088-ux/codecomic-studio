# Implementation Plan: CodeComic Studio (Java)

Source spec: [SPEC.md](../SPEC.md)
External tracker: Linear project `CodeComic Studio (Java)` (`P-RAJ-1`, issues `RAJ-5`..`RAJ-9`)

## Overview
Build a separated full-stack Java 21 web platform (`backend/` + `frontend/` + `database/` + `e2e/`) that accepts code in any programming language, diagnoses errors & core programming concepts, and generates tailored Anime/Manga or Movie-style multi-panel comics in the user's chosen spoken language.

## Architecture Decisions
- **Pure Java Server + Separated Static UI:** `backend/` uses Java 21 + Spring Boot 3 + Maven Wrapper; `frontend/` contains clean modular HTML/CSS/ES6 JS synced into Spring Boot static resources on package build (`single-origin deployment on Railway`, cleanly editable independently on GitHub).
- **Hybrid Real Compiler + Multi-Language Analyzer + Gemini SDK:** Real `javax.tools.JavaCompiler` diagnostics for Java, pure-Java structural/semantic/runtime analyzers for Python, JS/TS, C/C++, Go, Rust, SQL, plus `com.google.genai:google-genai:2.6.0` (`gemini-4-hydrogen` + `gemini-nano-banana-2.1`) when `GEMINI_API_KEY` or `X-Gemini-Api-Key` is provided.
- **Instant SVG + Optional AI Artwork:** Custom Java SVG comic renderer renders crisp Anime/Manga (screentone, speed-lines, Japanese SFX) or Movie Comic (16:9 cinema shots) panels in `< 100ms`, upgradable with AI raster art via Java 21 virtual threads.
- **Supabase Postgres Persistence:** PostgREST HTTPS integration with strict `x-session-token` RLS policies and public shareable slugs.

## Task Index (Tracked in Linear `P-RAJ-1`)
- `RAJ-5` — Spec, rules docs, and Supabase schema with RLS
- `RAJ-6` — Java multi-language code debugger & error classifier
- `RAJ-7` — Comic & Manga storyboard engine in Java 21
- `RAJ-8` — Separated responsive Comic Studio frontend
- `RAJ-9` — Full test suite, CodeRabbit review, GitHub & Railway deploy

## Checkpoints
1. After `RAJ-5`: Supabase schema applied + zero Security/Performance advisor warnings.
2. After `RAJ-6` & `RAJ-7`: `mvn test` passes 100% of unit & MockMvc integration tests.
3. After `RAJ-8` & `RAJ-9`: Playwright E2E + Chrome DevTools pass on desktop & 375px mobile; CodeRabbit review clean; GitHub repo pushed; Railway live link returns `200 OK`.
