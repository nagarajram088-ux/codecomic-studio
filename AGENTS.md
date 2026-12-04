# AGENTS.md — Project Memory & Engineering Contract

- **Project:** CodeComic Studio (100% Java 21 + Spring Boot backend, separated `frontend/` UI, Supabase PostgreSQL, Railway deployment)
- **Linear Project:** `CodeComic Studio (Java)` (`P-RAJ-1`) — issues `RAJ-5`..`RAJ-9`
- **Supabase Project:** `codecomic-studio` (`dzscuushymcwvrujbzmm`, region `ap-south-1`)
- **Key Architectural Invariants:**
  - Single-source `frontend/` synced to `backend/target/classes/static` during Maven build (`maven-resources-plugin`) and served directly when developing locally (`file:../frontend/`).
  - Never execute arbitrary user code on the server; Java snippets use compile-only `javax.tools.JavaCompiler` with no `ClassLoader` execution; all other languages use deterministic pure-Java structural/semantic analyzers + optional Gemini AI reasoning.
  - All tests (`mvn test` and Playwright E2E) must pass with zero skipped assertions before pushing final release or declaring completion.
