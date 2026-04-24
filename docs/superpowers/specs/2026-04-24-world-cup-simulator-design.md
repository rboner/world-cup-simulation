# World Cup 2026 Simulator — Design Spec

**Date:** 2026-04-24
**Status:** Draft (pre-implementation)
**Source design:** [Stitch project 866541978189537394](https://stitch.withgoogle.com/projects/866541978189537394) — "World Cup 2026 Simulator" ("Pitch Velocity" theme)

---

## 1. Purpose

A single-user desktop web application that lets the user control, watch, and explore a full simulation of the FIFA World Cup 2026 (48 teams, 104 matches) with a broadcast-style UI. The user is a **tournament controller**: they can watch any match live, fast-forward matchdays and rounds, and re-simulate any completed match to explore alternate histories.

## 2. Scope (v1)

**In:** 5 desktop screens — Dashboard, Tournament Bracket, Group Standings, Team Profile, Match Simulation. Full group stage + knockout flow. Live match streaming via WebSocket. Re-sim with cascade. Instant batch simulation (matchday / round). Seeded real data for 48 teams and ~1,250 players.

**Out (deferred):** Mobile, Web Push notifications, tactics/formations/fatigue, multi-user or authentication, multiple tournament saves, accessibility/i18n, responsive design, public hosting.

## 3. Core UX Flow

1. User opens the app → lands on Dashboard showing current tournament stage.
2. User clicks **Watch Match** → live WebSocket stream of 90 game-minutes mapped to 90 wall-seconds (1×) with speed controls (1× / 2× / skip).
3. User clicks **Sim Matchday** → all 24 matches on current group-stage matchday resolve instantly; standings cascade update.
4. User clicks **Sim to Next Round** → full current stage resolves instantly; stage advances; bracket draws automatically when group stage completes.
5. User clicks a match in Bracket/Group view → Match Simulation page; can re-sim completed matches (with cascade confirmation).
6. User clicks a team → Team Profile page with full squad, fixtures, aggregate stats.
7. On any stage completion, stage advances automatically. On `FINAL` completion, `Tournament.stage = COMPLETE` and champion is displayed on Dashboard.

---

## 4. Architecture Overview

**Monorepo layout** (single Gradle root with two JVM modules + a Node frontend):

```
desktop_app/
├── backend/             Spring Boot 3.x, Java 21
│   └── src/main/java/com/wcsim/
│       ├── engine/      Pure-function match engine (no Spring deps)
│       ├── domain/      JPA entities
│       ├── tournament/  Tournament orchestration service
│       ├── match/       Match service + WebSocket handler
│       ├── api/         REST controllers + DTOs
│       └── persistence/ Spring Data repositories
├── seeder/              Standalone JVM CLI (Playwright-Java + picocli)
├── frontend/            Vite + React 18 + TypeScript
│   └── src/
│       ├── pages/       Dashboard, Bracket, Groups, TeamProfile, MatchSim
│       ├── components/  GlassCard, StatGauge, ScoreboardBar, …
│       ├── hooks/       useTournament, useMatchStream
│       └── api/         REST + WS clients
├── tools/               (reserved for future dev scripts)
├── docs/superpowers/specs/
└── settings.gradle.kts  includes :backend, :seeder
```

**Backend.** Java 21, Spring Boot 3.x, Gradle Kotlin DSL, H2 file-mode DB (zero-config, single-JAR deploy), Flyway for schema + seed data, raw `WebSocketHandler` (no STOMP — single-subscriber per match). The `engine/` package is pure Java with no Spring imports; testable standalone.

**Seeder.** Separate Gradle module, stack-consistent JVM CLI. Playwright-Java for browser automation, JSoup for HTML parsing, Jackson for serialization, picocli for the CLI interface. Scrapes once during dev, outputs a Flyway migration SQL committed to `backend/src/main/resources/db/migration/`.

**Frontend.** Vite + React 18 + TypeScript. TailwindCSS styled against design tokens ported from the Stitch project. Zustand (UI state) + TanStack Query (server state) + Framer Motion (transitions/reveals). React Router 6.

**Dev experience.** `make dev` runs backend on `:8080` and Vite on `:5173` with `/api` and `/ws` proxied. **Production build** bundles the Vite output into `backend/src/main/resources/static/` and ships as one `java -jar`.

**Desktop-only viewport.** Minimum width 1280px assumed everywhere. No responsive work.

---

## 5. Domain Model

### Entities

| Entity | Key fields | Notes |
|---|---|---|
| `Tournament` | `id=1` (singleton), `name`, `stage` (SETUP / GROUP / R32 / R16 / QF / SF / FINAL / COMPLETE), `champion_team_id` (nullable), `tournament_version` (int, starts at 1, increments on reset) | Exactly one row. "Reset tournament" re-seeds and bumps `tournament_version` so successive resets produce different group draws. |
| `Team` | `id`, `name`, `code`, `flag_emoji`, `confederation`, `group_id` (nullable), `rating` (derived) | 48 rows, seeded from FM data. |
| `Player` | `id`, `team_id`, `name`, `position`, `sub_position`, `age`, `jersey_number`, `attributes` (JSON) | ~1,250 rows. `attributes` holds ~40 FM fields on a 1–20 scale. |
| `Group` | `id`, `name` (A–L), `tournament_id` | 12 groups of 4. |
| `Match` | `id`, `stage`, `home_team_id`, `away_team_id`, `matchday` (nullable for knockouts), `kickoff_order`, `status` (PENDING / LIVE / COMPLETED), `home_score`, `away_score`, `home_source`, `away_source` (nullable text, e.g. "Winner of M89") | `*_source` allows persisting unresolved knockout matches. |
| `MatchEvent` | `id`, `match_id`, `minute`, `type` (GOAL / YELLOW / RED / SUB / KICKOFF / HALFTIME / FULLTIME / SHOT_OFF_TARGET / SAVE), `primary_player_id`, `secondary_player_id` (nullable), `team_id`, `description` | Event log = source of truth. Match stats (possession, shots) aggregated from events at read time. `description` is a short rendered sentence built from a per-event-type template at generation time (e.g. `GOAL` → "{scorer} finishes from the {zone} — assist by {assister}"). Templates live in `engine.EventDescriptionTemplates` (Phase 4). Frontend uses it directly on the EventTimeline; no client-side rendering of event data. |

### Re-sim cascade

Re-simming a completed match:

1. DELETE that match's `MatchEvent` rows; reset its `status` to PENDING with null scores.
2. Walk the knockout bracket: any downstream match whose `home_source` or `away_source` transitively references this match's winner is also reset (recursive, via bracket traversal).
3. Rollback `Tournament.stage` to the earliest affected stage.
4. Cannot re-sim a match currently `LIVE`. User sees a confirmation modal showing the count of invalidated downstream matches.
5. Group-stage re-sims during group stage don't cascade (bracket not yet drawn). If bracket is already drawn, a group-stage re-sim invalidates the bracket and re-enters the draw flow upon next stage advance.

### H2 file-mode

Zero external daemon, one process, file persists across restarts. Swap to Postgres later by changing JDBC URL and one dependency.

### Player attributes shape

Stored as a JSON column (H2 + Hibernate supports cleanly). Engine reads a curated subset (~12 fields: shooting, finishing, pace, passing, tackling, heading, positioning, composure, stamina, handling, aerial_ability, aggression). The full ~40-field set is stored for Team Profile display but doesn't drive the engine.

---

## 6. Match Engine

### Interface

Pure Java. No Spring. No I/O. Takes `MatchInput(homeLineup, awayLineup, seed)` where each `Lineup` contains 11 starters + up to 12 bench players with their full attribute records. Returns `List<MatchEvent>` — the **entire match is precomputed synchronously**; the WebSocket layer is responsible for pacing delivery to the client. Seeded `Random` → reproducible outcomes, unit-testable as plain Java.

**Why precompute and pace, rather than live-tick the engine in sync with WS sends?** Simpler engine (no threading, no WS coupling), simpler disconnect handling (events already exist in memory; server flushes to DB and closes), and the engine remains a pure function testable without a container. User-visible behavior is identical — events arrive at the client minute-by-minute either way.

**Starting-XI selection.** The 11 starters per team per match are chosen deterministically from the 23–26-player squad: top 11 by position-weighted composite score (same formula as team rating) fitting a 4-4-2 quota (1 GK / 4 DEF / 4 MID / 2 ATT). Next 12 ranked players form the bench (used for subs). Selection is stable per `(match_id, attempt_number)` so the same seed always yields the same lineup; re-sim increments `attempt_number` and may pick a slightly different bench ordering but the XI stays stable unless the squad itself changes.

### Team rating

Computed once and cached on `Team.rating`:

- Each player gets a position-weighted composite score from their attributes (ST: finishing + pace + positioning; CB: tackling + heading + strength; GK: handling + reflexes + aerial; etc.).
- Team rating = mean of top 11 composites selected to fit a 4-4-2 quota (1 GK / 4 DEF / 4 MID / 2 ATT), scaled to 0–100.

### Minute-by-minute loop

```
for minute in 1..95:
  emit KICKOFF at 1, HALFTIME at 45, FULLTIME at 95
  possession_team = weighted_random(home_rating, away_rating)

  if roll < P_shot(possession_team):
    shooter = pick_weighted(lineup, attr="shooting")
    if roll < P_on_target(shooter.shooting):
      if roll < P_goal(shooter.finishing, opponent_GK.handling):
        emit GOAL(scorer=shooter, assist=pick_weighted(lineup, attr="vision", exclude=shooter))
      else:
        emit SAVE(shooter, opponent_GK)
    else:
      emit SHOT_OFF_TARGET(shooter)

  if roll < P_foul:
    fouler = pick_weighted(lineup, attr="aggression")
    if roll < P_yellow: emit YELLOW(fouler)
    if roll < P_red_given_yellow: emit RED(fouler)

  if (minute == 46 or (60 <= minute <= 80)) and subs_remaining > 0:
    if roll < P_sub_this_minute: emit SUBSTITUTION
```

### Per-minute probabilities (initial values, tuned in Phase 4)

- `P_shot` ≈ 0.12 × (team_rating / avg_rating). Target avg match ≈ 22 shots total.
- `P_goal | on_target` ≈ 0.30 × (shooter.finishing / 15) × (13 / keeper.handling).
- `P_foul` ≈ 0.25. `P_yellow | foul` ≈ 0.15. `P_red | yellow` ≈ 0.03.
- Tunable constants live in `engine.MatchConstants` for calibration.

### Player attribution

Every "who did it" decision = weighted random pick from the currently-on-pitch lineup, weighted by the relevant attribute. No match-specific state beyond lineup + subs remaining + score.

### Determinism

`seed = hash(match_id + attempt_number)`. Each re-sim increments `attempt_number` → different outcome but reproducible. Given a seed the engine is 100% deterministic (for regression tests).

### Non-goals (v1)

- Tactics / formations (everyone plays 4-4-2)
- Fatigue across tournament (each match starts fresh)
- Injury subs distinct from tactical
- Set-piece specialists (corners/free-kicks = normal shots)
- Weather, crowd, VAR

---

## 7. Tournament Flow

### 2026 format

- 48 teams, 12 groups of 4 (A–L), 3 matchdays per group, 2 matches per group per matchday.
- **Group stage: 72 matches** (12 × 6).
- **Qualifiers:** top 2 from each group (24) + 8 best third-place finishers = 32 → Round of 32.
- **Knockouts: 32 matches** (16 R32 + 8 R16 + 4 QF + 2 SF + 1 third-place + 1 final).
- **Total: 104 matches.**

### State machine

```
SETUP → GROUP → R32 → R16 → QF → SF → FINAL → COMPLETE
```

Each transition fires automatically when all matches in the current stage are `COMPLETED`. Controllers cannot skip stages.

**Startup recovery.** On backend startup, any `Match` with `status=LIVE` (left over from a JVM crash mid-stream) is reset: events for that match are deleted, `status` → `PENDING`, scores nulled. `Tournament.stage` is unchanged. User sees the match as pending again on page load — no ghost LIVE state.

### Bracket seeding

When `GROUP → R32` fires, a `BracketBuilder` applies FIFA's published 2026 bracket template (exact pairings: 1A vs best-third-X, 1C vs 2D, etc.) to create the 16 R32 matches with resolved teams. R16/QF/SF/F/3rd-place are pre-created as placeholder matches with `home_source`/`away_source` strings that resolve as upstream matches complete.

### Group-stage ranking within a group (FIFA tiebreak order)

1. Points across all 3 group matches
2. Goal difference in the group
3. Goals for in the group
4. Points in head-to-head matches between tied teams
5. Goal difference in head-to-head matches
6. Goals for in head-to-head matches
7. Fair play (fewer yellows, then fewer reds)
8. Seeded-random deterministic tiebreak

### Third-place ranking across groups (for selecting best 8 of 12 third-placers)

Third-place finishers are in different groups, so only group-wide stats apply:

1. Points → 2. Goal difference → 3. Goals for → 4. Fewer yellow cards → 5. Seeded-random deterministic tiebreak.

### Three control actions (REST)

| Action | Scope | Behavior |
|---|---|---|
| **Watch Match** | one PENDING match | Spawns WS stream; events stream live at current speed. |
| **Sim Matchday** | all PENDING matches on current matchday (group stage only) | All 24 matches resolved instantly in a single transaction. Results push to connected clients via `/ws/tournament`. |
| **Sim to Next Round** | all PENDING matches in current stage | Entire stage resolved instantly. On `GROUP` completion, triggers auto bracket draw. Stage advances. |

### Reset

One click: DELETE all matches + events, set all `Team.group_id = null`, run fresh group draw in the same transaction, emit all group-stage fixtures, set `Tournament.stage = GROUP`. Team/player seed data unaffected.

### Group draw

Triggered in exactly two places: (1) backend startup when `Tournament.stage = SETUP` (first-ever run after seeding, before any user interaction), and (2) `POST /tournament/reset`. Deterministic pots-based draw — pot 1 = top 12 teams by rating, pot 2 = 13–24, pot 3 = 25–36, pot 4 = 37–48 — with confederation constraints (no two UEFA teams in the same group except when unavoidable, no two teams from any other confederation in the same group). Seeded random (`seed = hash("draw" + tournament_version)`) for reproducibility. After the draw, 72 group-stage fixtures are created with `matchday` ∈ {1, 2, 3} and `kickoff_order` assigned deterministically.

---

## 8. API Surface

### REST (under `/api`)

| Method | Path | Purpose |
|---|---|---|
| GET | `/tournament` | Current state — stage, champion, counts |
| POST | `/tournament/reset` | Wipe + redraw groups + back to GROUP |
| GET | `/teams` | All 48 teams (summary) |
| GET | `/teams/{id}` | Full team — squad, fixtures, aggregate stats, form |
| GET | `/groups` | All 12 groups + live-computed standings |
| GET | `/groups/{id}` | Single group — standings + 6 fixtures + results |
| GET | `/bracket` | All 32 knockout matches with statuses + team references |
| GET | `/matches?stage=&matchday=&teamId=&status=` | Filterable match list |
| GET | `/matches/{id}` | Single match — teams, lineups, events, stats |
| POST | `/matches/{id}/watch` | Start WS stream → `{streamId, wsUrl}` |
| POST | `/matches/{id}/sim-instant` | Resolve single match instantly (no stream) |
| POST | `/matches/{id}/resim` | Re-sim completed match. See contract below. |
| POST | `/controls/sim-matchday` | Resolve current matchday instantly |
| POST | `/controls/sim-to-next-round` | Resolve current stage instantly; auto-advance |
| GET | `/dashboard` | Aggregated — top scorers, next scheduled match, title contenders |

### WebSocket (under `/ws`)

| Path | Server → Client | Client → Server |
|---|---|---|
| `/ws/matches/{streamId}` | `{type: "EVENT", event: MatchEvent}` per event<br>`{type: "CLOCK", minute: N}` per game-minute<br>`{type: "FINISHED", finalScore, stats}` | `{type: "SET_SPEED", speed: 1\|2}`<br>`{type: "SKIP"}` → server computes rest, bursts events, sends FINISHED, closes |
| `/ws/tournament` | `{type: "MATCH_COMPLETED", matchId}`<br>`{type: "STAGE_ADVANCED", stage}` | — |

### Protocol details

- Raw WebSocket + JSON. Spring's native `WebSocketHandler`.
- **Server-driven pacing.** Backend sleeps between ticks per current speed. Client only renders.
- One match = one stream = one subscriber at a time (singleton tournament). `POST /matches/{id}/watch` on an already-LIVE match returns the existing `streamId`.
- Client disconnect mid-stream: backend completes the sim in background and persists events; client reconnecting can fetch the completed match via `GET /matches/{id}`. No stream resume in v1.

### Re-sim contract (`POST /matches/{id}/resim`)

Request body:
```json
{ "dryRun": true | false, "confirm": true | false }
```

- `{"dryRun": true}` → returns `{"affectedMatchIds": [...], "invalidatedStage": "QF"}` without modifying state. Safe to call any time.
- `{"dryRun": false, "confirm": true}` → executes the re-sim and cascade. Returns the same shape as a completed match plus the list of downstream matches that were reset.
- `{"dryRun": false, "confirm": false}` → returns `400 CASCADE_REQUIRED` with the dry-run payload, forcing the client to show the confirmation modal.
- If the target match is currently LIVE → returns `409 MATCH_LIVE`.

### Error envelope (all non-2xx)

```json
{ "error": { "code": "MATCH_LIVE", "message": "Match is currently being streamed" } }
```

Codes: `MATCH_NOT_FOUND`, `MATCH_LIVE`, `STAGE_MISMATCH`, `CASCADE_REQUIRED`, `TOURNAMENT_COMPLETE`.

### No auth

Single-user assumed. CORS open to `localhost:5173` for Vite dev.

---

## 9. Frontend Architecture

**Stack.** Vite + React 18 + TypeScript + TailwindCSS + Framer Motion + React Router 6 + Zustand + TanStack Query + custom WS hook.

### Stitch design-system port

Stitch design tokens map 1:1 to `tailwind.config.ts`:

```ts
colors: {
  surface: '#0b1326',
  'surface-container': '#171f33',
  primary: '#00FF41',
  tertiary: '#FFD700',
  // ...full Stitch token set
},
fontFamily: {
  sans: ['Lexend', 'sans-serif'],
  display: ['"Space Grotesk"', 'monospace'],
},
fontSize: {
  'display-hero': ['64px', { lineHeight: '1.1', fontWeight: '800', letterSpacing: '-0.04em' }],
  'headline-lg': ['32px', '...'],
  'stat-value': ['48px', '...'],
  // ...
},
borderRadius: { DEFAULT: '0.5rem', xl: '1.5rem' /* ... */ },
```

Stitch HTML (`htmlCode.downloadUrl` per screen) is downloaded into `frontend/reference/` (git-ignored) as **structural reference only** — not copied verbatim. Pages are rewritten as React components against our token system.

### Routing

```
/                 Dashboard
/bracket          Tournament Bracket
/groups           Group Standings (all 12)
/teams/:id        Team Profile
/match/:id        Match Simulation (live viewer)
```

### Component atoms

- `<GlassCard>` — translucent navy + 20px backdrop blur + 1px frost border
- `<ScoreboardBar>` — fixed-top broadcast bar (Match Simulation page)
- `<TeamChip>` / `<PlayerChip>` — flag+code / name+rating
- `<StatGauge>` — dual-tone gradient (green → gold) horizontal bar
- `<LiveBadge>` — pulsing red with `backdrop-blur`
- `<BracketNode>` — knockout fixture with Framer-Motion reveal
- `<EventTimeline>` — vertical minute-by-minute feed

### State strategy

- **Server state** → TanStack Query. One hook per REST resource: `useTournament()`, `useBracket()`, `useGroups()`, `useTeam(id)`, `useMatch(id)`. Mutations (`resim`, `simMatchday`, `simToNextRound`) invalidate relevant queries. `/ws/tournament` messages also trigger targeted invalidation.
- **UI state** → Zustand. Active stream id, playback speed preference, modal flags.
- **Live match state** → custom hook `useMatchStream(matchId)`:
  - Opens `/ws/matches/{streamId}`, reduces `EVENT`/`CLOCK`/`FINISHED` into local state.
  - Exposes `{events, minute, score, status, setSpeed(n), skip()}`.
  - Cleans up on unmount. Disconnect before FINISHED → "stream interrupted" UI with "Resume" button (refetches via REST).

### Page layout

```
<AppShell>       // persistent sidebar: Dashboard / Bracket / Groups / Teams
  <TopBar>       // stage indicator + Sim Matchday / Sim to Next Round controls
  <PageContent>  // route-specific
```

### Motion choices

- Page transitions: 200ms fade + 8px slide.
- Bracket reveals: stagger children 50ms when a stage advances.
- Goal event: score number scales 1→1.3→1 over 200ms; card pulses gold for 1s.
- Live badge: infinite 1.5s pulse.

### Non-goals

Accessibility, i18n, mobile/responsive deferred to post-v1.

---

## 10. Data Seeding

### Scope

One-time dev-time scrape → commit output → ship as Flyway migrations. Scraper never runs in CI or production. No runtime dependency on any external site.

### Tooling (Java)

Separate `seeder/` Gradle module. **Playwright-Java** (browser automation) + **JSoup** (HTML parsing fallback) + **Jackson** (serialization) + **picocli** (CLI interface). Same toolchain as backend — no Python, no extra runtime.

### Target site + adapter pattern

Primary: **FMInside** (fminside.net) — usually accessible without auth, consistent player-page structure. Scraper is built around a `SiteAdapter` interface (`listTeamPlayers(teamUrl)`, `extractPlayer(playerUrl)`) so alternates (SortITOutSI, FM Scout) can be added later without changing the driver.

### Inputs

```
seeder/src/main/resources/teams.yaml   # 48 WC 2026 qualified nations
# Each entry: { code: "BRA", name: "Brazil", confederation: "CONMEBOL",
#               fminsideUrl: "https://fminside.net/teams/..." }
```

Team list is canonical and hand-maintained (3 hosts + 45 qualifiers, known at build time).

### Flow

```
./gradlew :seeder:run --args="scrape --site fminside"
  → for each of 48 teams in teams.yaml:
      → open team page (Playwright), extract 23–26 player URLs
      → for each player:
          → open player page, extract ~40 attributes + position + age + jersey + photoUrl
          → validate via Jackson-bound record
          → rate-limit: 1.5s between requests
  → write scraped/players-{YYYY-MM-DD}.json

./gradlew :seeder:run --args="generate-sql --input scraped/players-{date}.json --output ../backend/src/main/resources/db/migration/V4__seed_players.sql"
```

### Flyway integration

```
V1__schema.sql           Tables + FKs + indices
V2__seed_teams.sql       48 teams (hand-written, canonical)
V3__seed_groups.sql      12 empty groups A–L
V4__seed_players.sql     ~1,250 players (scraper output)
V5__init_tournament.sql  singleton Tournament row, stage=SETUP
```

Backend starts with all seed data present. On the very first startup (when `Tournament.stage = SETUP`), the backend runs the group draw automatically and transitions stage to `GROUP` — user lands on a fully-drawn tournament on first page load. Subsequent restarts preserve state. See §7 for draw logic.

### Missing/malformed data handling

Scraper logs issues to `scraped/issues-{date}.log`:

- Player has fewer than expected attributes → fill missing from position defaults (`defaults.yaml`).
- Team has < 23 players → fill gaps with generated "Generic <Position> N" players at position-median attributes.
- Team page 404 / layout changed → hard fail, manual intervention required.

### Ethics / robustness

- 1.5s delay between requests (full run ~30 min, respectful).
- Transparent User-Agent (`wcsim-seeder/0.1 (personal project)`).
- Playwright browser session persisted to `.cache/` — resuming is cheap after interruption.
- Single run during dev → output committed → zero ongoing load on the site.

### ToS note

Scraping FM-community sites violates their Terms of Service the same way Transfermarkt would. Explicitly accepted by the project owner. Output is not redistributed as a standalone dataset — it lives inside a personal simulation app.

---

## 11. Testing Strategy

| Layer | Tools | What we test |
|---|---|---|
| **Engine** (pure Java) | JUnit 5 + AssertJ | Determinism (same seed → same events), per-minute distribution plausibility, player attribution weights. "10k match harness" asserts mean goals per match ≈ 2.5 and rating diff correlates with win rate. |
| **Tournament service** | `@SpringBootTest` + H2 in-memory | State transitions, bracket-drawing logic, re-sim cascade correctness across all stages, group-standings tiebreakers. |
| **REST API** | `@WebMvcTest` + MockMvc | Happy paths + error envelope for every endpoint. |
| **WebSocket** | Spring's `StandardWebSocketClient` | One full stream-and-receive for a 90s match at max speed; SKIP message; disconnect behavior. |
| **Frontend components** | Vitest + React Testing Library + MSW | Shared atoms (GlassCard, StatGauge, EventTimeline); page-level interactions (Sim Matchday → query invalidation). |
| **E2E smoke (v1)** | Playwright (frontend) | One scenario: fresh reset → sim group stage → draw bracket → watch one R32 match → final. |

Coverage targets: engine > 80%, every REST/WS endpoint covered by at least one happy-path test.

---

## 12. Build Sequence

Rough phasing (details defined in implementation plan):

1. **Monorepo scaffold.** Gradle root + `:backend` + `:seeder` modules, Vite `frontend`, `make dev`.
2. **Domain model + persistence.** JPA entities, repositories, Flyway V1–V3 hand-written.
3. **Seeder.** Playwright-Java + FMInside adapter → V4 SQL.
4. **Match engine.** Pure Java, unit-tested, calibrated via 10k-match harness.
5. **Tournament service.** Group draw, bracket builder, state machine, re-sim cascade.
6. **REST API.** All endpoints from §8.
7. **WebSocket streaming.** `/ws/matches/{streamId}` live loop, speed/skip/clock messages.
8. **Frontend scaffold + design-system port.** Tailwind tokens, shared component atoms, routing, app shell.
9. **Frontend pages.** One per sub-phase: Dashboard → Bracket → Groups → Team Profile → Match Simulation.
10. **Motion + polish + E2E smoke.**
11. **Production build.** Vite → `backend/static/`, single-JAR.

---

## 13. Risks & Open Items

- **FMInside data model mismatch.** Pre-flight check before Phase 3: confirm FMInside exposes national-team squad pages with WC 2026 call-up rosters. If the site is organized by club teams only (with players tagged by nationality), the seeder becomes a two-stage operation: (1) source "who was called up" from FIFA.com / news sources (hand-maintained list in `teams.yaml`), (2) FMInside for per-player attributes. 15-minute browser check; if confirmed, update §10 and this risks list.
- **FMInside structure drift.** Scraper breaks if site re-themes. Mitigation: committed output means breakage only hurts re-seeding, not runtime.
- **FM 2026 data availability.** Confirm in Phase 3 that the site has 2026-version data. Fallback: latest-available FM attributes, age-adjusted.
- **Stitch screen complexity.** The spec treats the 5 Stitch screens as layouts of glass cards, tables, and event timelines. If any screen turns out to have materially more complex components (e.g. an interactive pitch heatmap, a 3D bracket animation), Phase 8/9 scope expands. Download and inspect the Stitch HTML early in Phase 8 to detect this before estimating.
- **2026 bracket template.** Spec assumes FIFA's published structure (12 groups → top 2 + best 8 thirds → R32). Exact pairing source confirmed in Phase 5 before BracketBuilder is coded.
- **Engine realism tuning.** Per-minute constants in §6 are initial estimates; Phase 4 calibrates against a 10k-match harness until distributions match historical WC data.
- **WebSocket reconnection.** No stream resume in v1. Documented in §8.
- **No auth, single-user.** Fine for local use; unsafe for public hosting (anyone can reset tournament).
- **Accessibility / i18n / mobile.** Deferred to post-v1.
- **Public hosting.** Out of scope for v1.
- **Third-party ToS.** Scraping FM-community sites violates their ToS. Explicitly user-accepted; not redistributed.

---

## 14. Success Criteria (v1)

- Fresh clone + `make setup && make dev` → working app in < 10 min.
- Full WC 2026 simulatable end-to-end from reset button.
- All 5 screens render at Stitch-level visual fidelity.
- Match watchable live at 1× / 2× with skip-to-end.
- Re-sim with cascade works correctly across any stage.
- Engine coverage > 80%; every REST/WS endpoint has at least one happy-path test.
- End-to-end Playwright smoke test passes from reset to final.
