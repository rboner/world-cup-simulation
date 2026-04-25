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
