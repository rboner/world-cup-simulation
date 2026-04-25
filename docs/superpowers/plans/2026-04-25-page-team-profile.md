# Page: Team Profile — Stitch-fidelity (Plan 10/12)

**Goal:** A team page with hero header (flag + name + rating + confederation), squad list grouped by position (GK / DEF / MID / ATT), each player as a card showing name + sub-position + age + key attributes as stat gauges. Click a player → no navigation in v1 (player profile is a future plan).

**Backend changes:**

1. New `PlayerResponse` DTO + `SquadResponse(team, players[])`
2. `GET /api/teams/{id}/squad` in `TeamController`

**Frontend changes:**

1. `api/client.ts`: `Player` / `Squad` types + `squad(teamId)`
2. `pages/TeamProfile.tsx` rewritten:
   - Hero with flag emoji as backdrop, team name in display-hero, rating + confederation
   - Squad section grouped by `position` enum, each group sorted by composite score
   - `PlayerCard` glass component: name + sub-position + age, top 4 attributes as labelled mini stat bars
   - Framer Motion stagger
3. 5s refetchInterval (squad doesn't change often)

**Completion:** `npm run build` clean. Backend tests still 64/64 (after a new test for /squad endpoint).
