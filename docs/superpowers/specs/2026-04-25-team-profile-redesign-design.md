# Team Profile Redesign — Design Spec

**Date:** 2026-04-25
**Status:** Approved (pending writing-plans handoff)
**Reference design:** Stitch project `866541978189537394`, screen "Team Profile"

## Goal

Replace the existing minimal `/teams/:id` page (`frontend/src/pages/TeamProfile.tsx`) with a richer, broadcast-style team profile that matches the Stitch mock: hero block, marquee player card, upcoming matches widget, full squad table, team tactics card, predicted win % gauge.

## Approach

**Approach B (visual redesign + cheap derivations).** Frontend-only change. No backend, schema, or seed changes. Data we don't have (player clubs, stadium imagery, full per-player photos) is omitted or replaced with computed/curated alternatives:

- **FIFA rank** — derived from sorted team ratings.
- **Predicted win %** — ELO-style formula vs next opponent.
- **Tactics text** — confederation-keyed static lookup.
- **Marquee player photos** — curated static map (48 entries, one per WC2026 qualified team) using Wikimedia Commons URLs.
- **Player overall rating** — computed from existing attribute data.

Approach C (backend club field, regenerated seed, etc.) is explicitly out of scope.

## Layout

```
┌──────────────────────────────────────────────────────────┐
│  HERO (h-96)                                             │
│  flag-color gradient bg + flag emoji watermark           │
│  ┌─────────────────────────┐    ┌─────┐ ┌─────┐ ┌─────┐  │
│  │ 🇺🇸 [QUALIFIED badge]    │    │FIFA │ │GROUP│ │RATNG│  │
│  │ USA                     │    │ #11 │ │  B  │ │ 82  │  │
│  │ United States MNT       │    └─────┘ └─────┘ └─────┘  │
│  └─────────────────────────┘                              │
└──────────────────────────────────────────────────────────┘

┌─────────────────┐  ┌──────────────────────────────────────┐
│ MARQUEE PLAYER  │  │ 26-MAN SQUAD LIST                    │
│ ┌────┐          │  │ avatar/name/age | POS | OVR          │
│ │photo│ Pulisic │  │ (all 26 rows, sorted by OVR desc)   │
│ └────┘          │  │                                      │
│ stat bars × 3   │  │                                      │
└─────────────────┘  └──────────────────────────────────────┘
┌─────────────────┐  ┌────────────────┐  ┌────────────────┐
│ UPCOMING        │  │ TEAM TACTICS   │  │ PREDICTED WIN %│
│ next 2-3 matches│  │ formation+tags │  │ next-match prob│
└─────────────────┘  └────────────────┘  └────────────────┘
```

- Desktop: `lg:grid-cols-12` bento — left col `lg:col-span-4` (marquee, schedule), right col `lg:col-span-8` (squad table, then 2-col nested for tactics + win%).
- Mobile (< lg): single-column vertical stack.

## Components

All in `frontend/src/pages/TeamProfile.tsx`. No deeper splits — file stays under ~300 lines.

### Hero
- Full-width banner, ~h-80 to h-96 with vertical gradient (confederation-tinted top → `surface-dim` bottom).
- Flag emoji watermark, ~12rem, opacity 10%, right-aligned.
- Left content: flag emoji chip + `QUALIFIED` pill (only if `team.groupId != null`), team `code` (display-hero), team `name` (headline-md).
- Right content: 3 stat cards (`glass-card`) — `FIFA RANK`, `GROUP`, `RATING`.

### MarqueePlayerCard
- Header label: `MARQUEE PLAYER` (label-caps, primary green).
- Avatar (128×128, rounded-2xl, slight rotate-3 on hover→0):
  - If `MARQUEE_PLAYERS[team.code]` exists AND a player matching `nameMatch` is found in the squad: show `<img src={photoUrl}>` with `onError` falling back to initials.
  - Else: initials avatar (background `bg-primary/20`, border `border-primary/30`, primary-colored letters).
- Player name (uppercase headline-lg).
- Sub-title: `<sub-position> · Age <n>` (no club — data not available). Age computed via existing `computeAge(player.birthDate)` from `frontend/src/utils/age.ts`.
- 3 stat bars: top 3 attribute values for that player, with primary-to-tertiary gradient fill.

### ScheduleCard
- Header: dynamic label keyed on `tournament.stage` (enum values from `Tournament` type in `client.ts`):

  | `tournament.stage` | label |
  |---|---|
  | `GROUP` | `GROUP STAGE` |
  | `R32` | `ROUND OF 32` |
  | `R16` | `ROUND OF 16` |
  | `QF` | `QUARTER-FINAL` |
  | `SF` | `SEMI-FINAL` |
  | `FINAL` | `FINAL` |
  | `SETUP` / `COMPLETE` | `FIXTURES` |
- Body: up to 3 next matches involving this team where `match.status === 'PENDING'`. Filter from `api.matches({ teamId })`. Order by `(matchday ?? 0, kickoffOrder)`.
- Each row: month/day box (left), home flag+code, "VS", away flag+code. Whole row is a `<Link to={'/match/'+match.id}>`.
- Empty state (no PENDING matches): "No upcoming matches" muted text.

### SquadTable
- Header: `26-MAN SQUAD LIST` (headline-md). No filter/sort buttons in v1 (Stitch shows them but they're decorative — drop until we have a real use case).
- Columns:
  - PLAYER — circular avatar (initials fallback, 40×40) + name (uppercase) + `Age <n>` (from `computeAge(player.birthDate)`)
  - POSITION — colored pill: GK = blue, DEF = orange, MID = primary green, ATT = red. Uses `subPosition` text inside.
  - OVR — `floor(avg(position-key-attrs of player) × 5)`, displayed in stat-value font.
- Rows hover: `bg-white/[0.03]`. No row-level click action in v1.
- Sort: default `OVR desc`. All 26 visible (no pagination, no inner scroll).

### TacticsCard
Static lookup keyed by `team.confederation`:

| Confederation | Style text | Tags |
|---|---|---|
| UEFA | `Possession-Based 4-3-3` | `TIKI-TAKA`, `OVERLAP` |
| CONMEBOL | `Skillful Attacking 4-2-3-1` | `DRIBBLE`, `FLAIR` |
| CONCACAF | `High-Press Verticality 4-3-3` | `COUNTER-ATTACK`, `OVERLAP` |
| AFC | `Disciplined Block 4-4-2` | `COMPACT`, `COUNTER` |
| CAF | `Athletic Pressing 4-3-3` | `PRESSURE`, `WING-PLAY` |
| OFC | `Direct Play 4-4-2` | `LONG-BALL`, `PHYSICAL` |

If `confederation` is missing/unrecognized: hide the card body, show "—".

### PredictedWinCard
- Find this team's next PENDING match. If none, hide the card.
- Compute opponent's rating from `api.teams()` lookup.
- ELO formula: `winProb = 1 / (1 + 10^((oppRating - teamRating) / 400))`.
- Display: `(winProb × 100).toFixed(1)` + `%`, with green-glow horizontal bar at the same width.
- Subtitle: `vs <OPP_CODE>` (label-caps).
- Confidence index text: `HIGH` if `|teamRating − oppRating| > 5`, `MEDIUM` if `> 2`, else `LOW`.

## Data Derivations

| Field | Source / Formula |
|---|---|
| FIFA Rank | `api.teams()` sorted by `rating` desc; rank = index + 1 of this team |
| Group Letter | `api.groups()` → `groups.find(g => g.id === team.groupId)?.name ?? "—"` |
| Qualified Badge | `team.groupId != null` |
| Player Overall | `Math.min(99, Math.floor((sum / count) × 5))` over the position's KEY_ATTRS already defined in the existing TeamProfile.tsx (carry forward the same map) |
| Marquee Player | See Marquee Selection below |
| Predicted Win % | ELO: `1 / (1 + 10^((oppRating - teamRating) / 400))`, hidden if no PENDING match |
| Schedule Label | `tournament.stage` → label string (mapping above) |
| Tactics | Confederation lookup table (above) |

### Marquee Selection (precise logic)

```ts
function pickMarquee(squad: Player[], teamCode: string) {
  const curated = MARQUEE_PLAYERS[teamCode]
  if (curated) {
    const match = squad.find((p) =>
      p.name.toLowerCase().includes(curated.nameMatch.toLowerCase())
    )
    if (match) return { player: match, photoUrl: curated.photoUrl }
  }
  // Fallback: highest overall computed across all positions
  const ranked = [...squad].sort(
    (a, b) => overallRating(b) - overallRating(a)
  )
  return { player: ranked[0], photoUrl: null }
}
```

## Marquee Photos Data File

New file: `frontend/src/data/marqueePlayers.ts`

```ts
export type MarqueePlayer = {
  nameMatch: string  // substring (case-insensitive) matched against player.name
  photoUrl: string   // Wikimedia Commons or other stable URL
}

export const MARQUEE_PLAYERS: Record<string, MarqueePlayer> = {
  // 48 WC2026 qualified team codes mapped to a notable player + photo URL
  // Sourced from Wikipedia/Wikimedia Commons.
}
```

**Sourcing:** Wikipedia/Wikimedia Commons URLs. The implementation phase will populate all 48 entries by looking up the most notable squad member for each team. URL pattern: `https://upload.wikimedia.org/wikipedia/commons/...`.

**Failure modes handled:**
- Curated team code not in MARQUEE_PLAYERS → fallback to computed marquee + initials avatar.
- `nameMatch` not found in squad (player not selected for this tournament) → fallback to computed marquee + initials avatar.
- Image URL returns 404 / network failure → `<img onError>` swaps to initials avatar.

**Maintenance:** Manual edits to the TS file. Acceptable since this is a personal project.

## Files to Touch

| Path | Action | Notes |
|---|---|---|
| `frontend/src/pages/TeamProfile.tsx` | Modify (full replace) | New layout + components |
| `frontend/src/data/marqueePlayers.ts` | Add | 48-entry curated photo map |

No backend changes. No new dependencies (Material Symbols icons in the Stitch mock are replaced with plain text labels or unicode where decorative).

## Out of Scope

- Adding a `club` field to the player schema or seed regeneration (Approach C).
- Stadium hero imagery (replaced by flag-color gradient).
- Player photos for non-marquee squad members (initials avatars only).
- Filter/Sort buttons in squad table (decorative in mock; add only if a real use case appears).
- Squad table action column (the analytics icon button has no destination yet).
- A top-level "Teams" index page in the sidebar nav (out of scope; existing nav stays Dashboard / Bracket / Groups).

## Risks & Mitigations

| Risk | Mitigation |
|---|---|
| Wikimedia URLs rot | `<img onError>` fallback to initials; URLs are easy to swap in the TS file |
| Predicted Win % is misleading for teams with one match data point | Confidence indicator (HIGH/MEDIUM/LOW) shown below number |
| Tactics text is generic | Acceptable for v1; users can revise the lookup table if needed |
| Page rendering when team has no squad players | Use existing `Loading…` while query is pending; if empty array after load, show "No squad data" placeholder |
| Tournament `stage` is `COMPLETE` and team played all its matches | Schedule label becomes "FIXTURES"; ScheduleCard shows empty-state |

## Testing Approach

Manual smoke-test via browser (no frontend test infrastructure exists yet — out of scope to add it for this feature):
- Navigate to a qualified team (e.g., USA from Groups page) → verify hero, marquee with photo, schedule, squad, tactics, win %.
- Navigate to a team mid-tournament (after group stage) → verify schedule label flips to "ROUND OF 32"/etc.
- Navigate to a team after elimination (no PENDING matches) → verify ScheduleCard shows empty state, PredictedWinCard hidden.
- Test with `MARQUEE_PLAYERS[code]` missing → verify initials fallback.
- Test with broken photo URL (manually corrupt one) → verify onError fallback works.

Backend tests untouched — this is a frontend-only change.
