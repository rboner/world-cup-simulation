# Page: Dashboard — Stitch-fidelity (Plan 7/12)

**Goal:** Replace the placeholder Dashboard with a Stitch "Pitch Velocity"-styled hub: hero with tournament name + stage, stage progress indicator (8 stages), top-10 scorers leaderboard, next-match card, and a champion banner when COMPLETE.

**Architecture:** Single component file consuming `/api/dashboard` + `/api/tournament`. Layout via Tailwind grid + glass-card component class. Framer Motion for staggered fade-in on initial mount. `useQuery` with 2s `refetchInterval` so the dashboard updates as the user clicks Sim Matchday in the sidebar.

---

## Tasks

1. Add `dashboard()` to `src/api/client.ts` returning the `/api/dashboard` shape (TopScorerEntry list, nextMatchId, stage, championTeamId, played/remaining counts).
2. Rewrite `src/pages/Dashboard.tsx` with:
   - Hero header (tournament name, stage badge)
   - StageProgress strip (8-step pill row, current highlighted)
   - 2-column grid: Top scorers (10 rows w/ goals as stat values) + Next match card (linking to `/match/:id`)
   - Champion banner (gold gradient, animated entrance) when stage=COMPLETE
3. Framer Motion fade-in (200ms stagger 50ms).
4. Verify with `npm run build` (clean) + visual smoke test against running backend.

---

## Completion criteria

- `npm run build` clean
- Backend tests still 64/64 green (no backend changes anyway)
- Dashboard fetches `/api/dashboard` and renders top scorers + next match
