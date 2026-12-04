# ADR 001: Pure Java Backend with Separated Frontend

- **Status:** Accepted
- **Date:** 2026-12-04

## Context
The user requires:
1. The project to be built completely on Java.
2. A clean separation into `frontend/` and `backend/` folders in a public GitHub repository so teammates can inspect and alter the code easily.
3. Fast, error-free live deployment on Railway with a public link.

## Decision
- Keep `backend/` as a 100% Java 21 + Spring Boot 3 Maven project (`pom.xml` + Maven Wrapper), hosting all code debugging (`javax.tools.JavaCompiler` + multi-language analyzer), Google GenAI Java SDK orchestration, comic storyboard & SVG art generation, Supabase persistence, and rate-limited REST APIs.
- Keep `frontend/` as a cleanly separated zero-build-dependency HTML5 + Tailwind CSS + modular ES6 JavaScript application.
- Configure Spring Boot + `maven-resources-plugin` so `frontend/` files are served directly during local dev (`file:../frontend/`) and packaged cleanly into `classpath:/static/` inside the single production JAR—giving friends clear separation in GitHub while deploying as one fast Java service on Railway.
