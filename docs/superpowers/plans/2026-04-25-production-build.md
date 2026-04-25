# Production Build (Plan 12 — partial)

**Goal:** `make build` produces a single self-contained `wcsim.jar` containing backend + frontend. Run with `java -jar` and the app serves the React UI on `:8080`.

**Strategy:** Vite's `dist/` is copied into `backend/src/main/resources/static/` so Spring Boot serves it from classpath. A WebMvc controller forwards non-`/api/*` and non-`/ws/*` paths to `index.html` so React Router's client-side routes survive page refreshes.

**Out of scope here (deferred):** Playwright E2E smoke test — needs a fresh session.

**Tasks:**
1. SPA fallback controller (forwards `/`, `/bracket`, `/groups`, `/teams/*`, `/match/*` to `index.html`)
2. Gradle task `:backend:bundleFrontend` that runs `npm run build` and copies `frontend/dist/` → `backend/src/main/resources/static/`
3. Wire `bundleFrontend` into `processResources` so `bootJar` always includes the latest frontend
4. Update Makefile: `make build` produces the single JAR
5. Verify: `./gradlew :backend:bootJar` works, `java -jar` runs and serves the UI

**Out of scope:** SSR, code splitting, asset optimization beyond Vite defaults.

---

## Completion note

**Plan 12 verified (2026-04-25).** End-to-end production build proven:
- `./gradlew :backend:bootJar` builds frontend (Vite), copies to static/, bundles 51 MB single JAR
- `make run-jar` (with JDK 21) boots it; `/api/health` returns UP and `GET /` serves the React index.html (HTTP 200)

**Remaining (deferred to a future session):** Playwright E2E test that drives the running JAR through reset → group sim → bracket draw → final → champion. Manual verification works today.
