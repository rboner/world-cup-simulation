# Frontend Foundation Implementation Plan (Plan 6/12)

**Goal:** Vite + React 18 + TypeScript scaffold with Tailwind CSS configured against the Stitch "Pitch Velocity" design tokens, an `AppShell` layout, React Router with 5 placeholder pages, TanStack Query + Zustand wired up, and a typed API client that talks to the Plan 4 REST endpoints. After Plan 6, `make dev` runs frontend on `:5173` and backend on `:8080` together; `curl localhost:5173` shows a styled shell and the placeholder pages render.

**Architecture:** Single Vite app under `frontend/`. No SSR. TanStack Query for server state, Zustand for client state, React Router 6 for routing, Framer Motion for transitions (set up but not yet used). Vite dev-server proxies `/api/*` and `/ws/*` to `localhost:8080` so the frontend speaks to the backend directly without CORS headaches.

**Tech stack:** Node 22, npm 11, Vite 5, React 18, TypeScript 5, TailwindCSS 3, React Router 6, TanStack Query 5, Zustand 4, Framer Motion 11.

---

## File Structure (created by this plan)

```
frontend/
├── package.json
├── vite.config.ts
├── tsconfig.json + tsconfig.node.json
├── index.html
├── tailwind.config.ts
├── postcss.config.js
├── .eslintrc.cjs (Vite default)
└── src/
    ├── main.tsx, App.tsx, index.css, vite-env.d.ts
    ├── components/AppShell.tsx
    ├── pages/{Dashboard,Bracket,Groups,TeamProfile,MatchSim}.tsx
    ├── api/{client.ts,queries.ts}
    └── store/uiStore.ts
```

Root `Makefile` extended with `make frontend-dev` and `make dev` running both.

---

## Tasks

1. Scaffold via `npm create vite@latest frontend -- --template react-ts` (interactive flag avoidance via `-y` if needed).
2. Install Tailwind, React Router, TanStack Query, Zustand, Framer Motion.
3. `tailwind.config.ts` with Stitch design tokens (Pitch Velocity dark glass theme).
4. `index.css` — Tailwind imports + Lexend/Space Grotesk fonts via Google Fonts CDN.
5. `vite.config.ts` — proxy `/api/*` and `/ws/*` to backend `:8080`.
6. `App.tsx` — Router + QueryClient + AppShell wrapper.
7. `AppShell.tsx` — sidebar with nav links + main content slot.
8. 5 placeholder pages, each fetching real backend data so we can verify wiring.
9. Update root `Makefile` with `frontend-install`, `frontend-dev`, `dev` (parallel via background backend).
10. Smoke test: `make frontend-dev` boots, hit `http://localhost:5173` returns 200, page calls `/api/tournament` and renders the response.

---

## Completion criteria

- `npm run build` in `frontend/` produces a clean dist
- `npm run dev` starts on :5173 with the proxy
- `/api/tournament` request from the dashboard returns the actual tournament JSON
- Routing between all 5 pages works
- Backend tests still 64/64 green

---

**Plan 7 onwards** will turn each placeholder page into the real Stitch-fidelity UI.

---

## Completion note

**Plan 6 complete (2026-04-25).** `npm run build` produces a clean dist; routing, API client, AppShell, 5 placeholder pages all in place.
