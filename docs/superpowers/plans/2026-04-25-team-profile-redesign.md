# Team Profile Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the existing minimal `/teams/:id` page with a richer broadcast-style profile (bento grid: hero, marquee player with photo, schedule widget, squad table, tactics card, predicted win % gauge), matching the Stitch "Pitch Velocity" mock.

**Architecture:** Frontend-only change. Single-file rewrite of `frontend/src/pages/TeamProfile.tsx` with internal subcomponents (mirroring the existing `Groups.tsx` pattern). New static data file `frontend/src/data/marqueePlayers.ts` for curated marquee photos. All derivations (FIFA rank, player overall rating, ELO win %, tactics lookup) done client-side from existing API data. No backend, schema, or seed changes.

**Tech Stack:** React 19, TypeScript, TanStack Query, React Router 7, Tailwind v3 (existing tokens). No new dependencies. No frontend tests added (none exist; out of scope per spec).

**Spec:** [`docs/superpowers/specs/2026-04-25-team-profile-redesign-design.md`](../specs/2026-04-25-team-profile-redesign-design.md)

---

## File Structure

| Path | Action | Purpose |
|---|---|---|
| `frontend/src/data/marqueePlayers.ts` | Create | Curated `{teamCode → {nameMatch, photoUrl}}` map (48 entries) |
| `frontend/src/pages/TeamProfile.tsx` | Modify (rewrite) | New layout + 6 internal subcomponents |

Internal helpers/constants (all in `TeamProfile.tsx`, kept inline per `Groups.tsx` convention):

- `KEY_ATTRS` — position → attribute names (carried from existing file)
- `STAGE_LABEL` — tournament stage → schedule header label
- `TACTICS` — confederation → `{style, tags[]}`
- `POSITION_CHIP` — position → tailwind classes
- `overallRating(player)` — compute 0-99
- `eloWinProb(rating, oppRating)` — single arithmetic
- `pickMarquee(squad, teamCode)` — selection with fallback
- `initials(name)` — first letters of first + last word

---

## Verification Strategy (per task)

1. **Type-check** — `cd frontend && npx tsc --noEmit` must pass.
2. **Browser smoke-test** — `make dev` runs backend (:8080) + Vite (:5173). Navigate to `http://localhost:5173/teams/<id>` and visually verify the new component renders. Open the Groups page first to find a valid team id to navigate to (any team in any group).
3. **Network panel check** — for tasks involving new API calls, open DevTools → Network and verify the call fires and returns 200.

If type-check fails or smoke-test shows a regression, fix in place before committing.

---

## Task 1: Create marquee photos data file scaffold

**Files:**
- Create: `frontend/src/data/marqueePlayers.ts`

- [ ] **Step 1: Create the file**

```ts
// frontend/src/data/marqueePlayers.ts

export type MarqueePlayer = {
  /** Substring matched (case-insensitive) against player.name to find this marquee in the squad. */
  nameMatch: string
  /** Stable image URL — Wikimedia Commons preferred. */
  photoUrl: string
}

/**
 * Curated marquee per WC2026 qualifying team. Keyed by team.code (e.g. "USA").
 *
 * Selection logic (in TeamProfile.tsx):
 *   1. Look up MARQUEE_PLAYERS[team.code]
 *   2. Find player whose name includes nameMatch (case-insensitive)
 *   3. If matched → use that player + photoUrl (with onError → initials fallback)
 *   4. Else → highest-overall computed marquee + initials avatar
 *
 * Updating: visit https://en.wikipedia.org/wiki/<player_name>, right-click the
 * lead photo → "Copy image address". The upload.wikimedia.org URL is what to
 * paste into photoUrl. If a URL ever rots, the <img onError> handler shows
 * initials, so the page never breaks.
 */
export const MARQUEE_PLAYERS: Record<string, MarqueePlayer> = {
  // Populated in Task 7. Empty here so the rest of the page can build and
  // ship with graceful initials fallbacks while curation work is pending.
}
```

- [ ] **Step 2: Type-check**

```bash
cd /Users/baturoner/Desktop/desktop_app/frontend && npx tsc --noEmit
```

Expected: PASS, no output.

- [ ] **Step 3: Commit**

```bash
git add frontend/src/data/marqueePlayers.ts
git commit -m "feat(team-profile): add marquee players data file scaffold"
```

---

## Task 2: Rewrite TeamProfile.tsx — Hero + bento skeleton

Replaces the entire existing `TeamProfile.tsx`. After this task, the page shows the Hero section and an empty bento grid with placeholder cards. Subsequent tasks fill in each slot.

**Files:**
- Modify: `frontend/src/pages/TeamProfile.tsx` (full rewrite)

- [ ] **Step 1: Replace the whole file**

```tsx
import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api, type Team } from '../api/client'

export function TeamProfile() {
  const { id } = useParams<{ id: string }>()
  const teamId = Number(id)

  const { data: squadData, isLoading: squadLoading } = useQuery({
    queryKey: ['squad', teamId],
    queryFn: () => api.squad(teamId),
    enabled: !!teamId,
    refetchInterval: 5000,
  })
  const { data: allTeams } = useQuery({ queryKey: ['teams'], queryFn: api.teams })
  const { data: groups } = useQuery({ queryKey: ['groups'], queryFn: api.groups })

  if (squadLoading || !squadData) return <div>Loading…</div>
  const { team } = squadData

  const fifaRank = computeFifaRank(team, allTeams ?? [])
  const groupLetter = groups?.find((g) => g.id === team.groupId)?.name ?? '—'

  return (
    <div className="space-y-6 lg:space-y-8">
      <Hero team={team} fifaRank={fifaRank} groupLetter={groupLetter} />

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-8">
        <div className="lg:col-span-4 space-y-6 lg:space-y-8">
          <SlotPlaceholder label="MARQUEE PLAYER" />
          <SlotPlaceholder label="UPCOMING MATCHES" />
        </div>
        <div className="lg:col-span-8 space-y-6 lg:space-y-8">
          <SlotPlaceholder label="26-MAN SQUAD LIST" />
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6 lg:gap-8">
            <SlotPlaceholder label="TEAM TACTICS" />
            <SlotPlaceholder label="PREDICTED WIN %" />
          </div>
        </div>
      </div>
    </div>
  )
}

// ---------- helpers ----------

function computeFifaRank(team: Team, all: Team[]): number | null {
  if (team.rating == null) return null
  const sorted = [...all].sort((a, b) => (b.rating ?? 0) - (a.rating ?? 0))
  const idx = sorted.findIndex((t) => t.id === team.id)
  return idx >= 0 ? idx + 1 : null
}

// ---------- subcomponents ----------

function Hero({
  team,
  fifaRank,
  groupLetter,
}: {
  team: Team
  fifaRank: number | null
  groupLetter: string
}) {
  return (
    <section className="relative overflow-hidden rounded-3xl border border-white/10 h-72 md:h-96 flex items-end">
      <div
        aria-hidden
        className="absolute inset-0 bg-gradient-to-tr from-surface-dim via-surface-container/60 to-surface-container-low"
      />
      <div
        aria-hidden
        className="absolute inset-0 flex items-center justify-end pr-8 select-none pointer-events-none"
      >
        <span
          className="text-[14rem] md:text-[18rem] leading-none opacity-[0.08]"
          style={{ fontFamily: 'apple color emoji, segoe ui emoji, noto color emoji, sans-serif' }}
        >
          {team.flagEmoji ?? '🏳️'}
        </span>
      </div>
      <div className="relative z-10 p-6 md:p-12 w-full flex flex-col md:flex-row md:items-end justify-between gap-6">
        <div className="min-w-0">
          <div className="flex items-center gap-4 mb-3">
            <span
              aria-hidden
              className="inline-flex items-center justify-center w-12 h-8 rounded bg-white/5 text-xl leading-none border border-white/10 shrink-0"
              style={{ fontFamily: 'apple color emoji, segoe ui emoji, noto color emoji, sans-serif' }}
            >
              {team.flagEmoji ?? '🏳️'}
            </span>
            {team.groupId != null && (
              <span className="px-3 py-1 bg-primary/20 border border-primary/40 text-primary rounded text-label-caps uppercase">
                Qualified
              </span>
            )}
          </div>
          <h1 className="text-display-hero font-display tracking-tight leading-none">
            {team.code}
          </h1>
          <p className="text-headline-md text-on-surface-variant uppercase mt-2 truncate">
            {team.name}
          </p>
        </div>
        <div className="flex gap-3 md:gap-4 shrink-0">
          <StatPill label="FIFA Rank" value={fifaRank != null ? `#${fifaRank}` : '—'} accent="primary" />
          <StatPill label="Group" value={groupLetter} />
          <StatPill label="Rating" value={team.rating?.toFixed(0) ?? '—'} />
        </div>
      </div>
    </section>
  )
}

function StatPill({
  label,
  value,
  accent,
}: {
  label: string
  value: string
  accent?: 'primary'
}) {
  return (
    <div className="glass-card !rounded-xl !p-3 md:!p-4 text-center min-w-[80px] md:min-w-[100px]">
      <p className="text-label-caps uppercase text-on-surface-variant mb-1 whitespace-nowrap">
        {label}
      </p>
      <p
        className={`font-display tracking-tight tabular-nums ${
          accent === 'primary' ? 'text-primary' : 'text-on-surface'
        } text-headline-lg md:text-stat-value`}
      >
        {value}
      </p>
    </div>
  )
}

function SlotPlaceholder({ label }: { label: string }) {
  return (
    <div className="glass-card !rounded-2xl flex items-center justify-center min-h-[160px] text-on-surface-variant">
      <span className="text-label-caps uppercase tracking-widest opacity-60">{label}</span>
    </div>
  )
}
```

- [ ] **Step 2: Type-check**

```bash
cd /Users/baturoner/Desktop/desktop_app/frontend && npx tsc --noEmit
```

Expected: PASS.

- [ ] **Step 3: Smoke test**

In one terminal: `make dev`. Wait for both backend (`:8080`) and Vite (`:5173`) to start.

Navigate: `http://localhost:5173/groups`. Click any team name → should land on `/teams/<id>`.

Expected:
- Hero with flag emoji watermark on the right (low opacity).
- Flag chip + green "QUALIFIED" pill, big team code (e.g. "USA"), full team name in uppercase below.
- Three stat pills on the right: FIFA Rank (#11), Group (B), Rating (82).
- Below the hero, four "placeholder" cards labeled MARQUEE PLAYER, UPCOMING MATCHES, 26-MAN SQUAD LIST, TEAM TACTICS, PREDICTED WIN % — laid out as a bento grid on lg+, stacked on mobile.

- [ ] **Step 4: Commit**

```bash
git add frontend/src/pages/TeamProfile.tsx
git commit -m "refactor(team-profile): rewrite page shell — hero + bento grid skeleton"
```

---

## Task 3: MarqueePlayerCard with photo + initials fallback

**Files:**
- Modify: `frontend/src/pages/TeamProfile.tsx` (replace the marquee placeholder)

- [ ] **Step 1: Update imports + add constants**

Update the api/client import line to also export `Player` and add the three new imports below it:

```tsx
import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api, type Team, type Player } from '../api/client'
import { computeAge } from '../utils/age'
import { MARQUEE_PLAYERS } from '../data/marqueePlayers'
```

(Replace the existing `import { api, type Team }` line with the combined form above; add `useState`, `computeAge`, and `MARQUEE_PLAYERS` lines.)

After `computeFifaRank`, add these helpers (above the subcomponents block):

```tsx
const KEY_ATTRS: Record<Player['position'], string[]> = {
  GK: ['handling', 'reflexes', 'aerial_ability', 'positioning'],
  DEF: ['tackling', 'heading', 'positioning', 'pace'],
  MID: ['passing', 'composure', 'stamina', 'shooting'],
  ATT: ['shooting', 'finishing', 'pace', 'positioning'],
}

function avgKeyAttr(p: Player): number {
  const keys = KEY_ATTRS[p.position]
  let sum = 0
  let n = 0
  for (const k of keys) {
    if (p.attributes[k] != null) {
      sum += p.attributes[k]
      n++
    }
  }
  return n === 0 ? 0 : sum / n
}

function overallRating(p: Player): number {
  return Math.min(99, Math.floor(avgKeyAttr(p) * 5))
}

function topAttrs(p: Player, n: number): Array<{ key: string; value: number }> {
  return Object.entries(p.attributes)
    .filter(([, v]) => typeof v === 'number')
    .map(([key, value]) => ({ key, value: value as number }))
    .sort((a, b) => b.value - a.value)
    .slice(0, n)
}

function initials(name: string): string {
  const parts = name.trim().split(/\s+/)
  if (parts.length === 0) return '?'
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
}

function pickMarquee(
  squad: Player[],
  teamCode: string,
): { player: Player; photoUrl: string | null } | null {
  if (squad.length === 0) return null
  const curated = MARQUEE_PLAYERS[teamCode]
  if (curated) {
    const needle = curated.nameMatch.toLowerCase()
    const match = squad.find((p) => p.name.toLowerCase().includes(needle))
    if (match) return { player: match, photoUrl: curated.photoUrl }
  }
  const sorted = [...squad].sort((a, b) => overallRating(b) - overallRating(a))
  return { player: sorted[0], photoUrl: sorted[0].photoUrl ?? null }
}
```

- [ ] **Step 2: Update the body of `TeamProfile()` to compute and pass marquee**

Replace the existing destructure:

```tsx
  if (squadLoading || !squadData) return <div>Loading…</div>
  const { team } = squadData
```

With:

```tsx
  if (squadLoading || !squadData) return <div>Loading…</div>
  const { team, players } = squadData

  const marquee = pickMarquee(players, team.code)
```

Then in the bento grid, replace the first placeholder:

```tsx
          <SlotPlaceholder label="MARQUEE PLAYER" />
```

with:

```tsx
          {marquee && <MarqueePlayerCard player={marquee.player} photoUrl={marquee.photoUrl} />}
```

- [ ] **Step 3: Add the MarqueePlayerCard subcomponent**

Insert after `StatPill`:

```tsx
function MarqueePlayerCard({ player, photoUrl }: { player: Player; photoUrl: string | null }) {
  const [photoFailed, setPhotoFailed] = useState(false)
  const showPhoto = photoUrl != null && !photoFailed
  const top3 = topAttrs(player, 3)
  const age = computeAge(player.birthDate)

  return (
    <div className="glass-card !rounded-2xl !p-6 relative overflow-hidden group">
      <p className="text-label-caps uppercase text-primary mb-6">Marquee Player</p>
      <div
        className="w-32 h-32 rounded-2xl overflow-hidden mb-6 border-2 border-primary/30 rotate-2 group-hover:rotate-0 transition-transform bg-surface-container-high flex items-center justify-center"
      >
        {showPhoto ? (
          <img
            src={photoUrl ?? undefined}
            alt={player.name}
            className="w-full h-full object-cover"
            onError={() => setPhotoFailed(true)}
            referrerPolicy="no-referrer"
          />
        ) : (
          <span className="text-stat-value font-display text-primary">{initials(player.name)}</span>
        )}
      </div>
      <h3 className="text-headline-md font-display uppercase tracking-tight truncate">
        {player.name}
      </h3>
      <p className="text-on-surface-variant text-body-md mb-6">
        {player.subPosition}
        {age != null && ` · Age ${age}`}
        {player.jerseyNumber != null && ` · #${player.jerseyNumber}`}
      </p>
      <div className="space-y-3">
        {top3.map((a) => (
          <AttrBar key={a.key} label={a.key} value={a.value} />
        ))}
      </div>
    </div>
  )
}

function AttrBar({ label, value }: { label: string; value: number }) {
  const pct = Math.max(0, Math.min(100, (value / 20) * 100))
  return (
    <div>
      <div className="flex justify-between text-label-caps uppercase mb-1">
        <span className="text-on-surface tracking-widest">{label.replace(/_/g, ' ')}</span>
        <span className="text-primary tabular-nums">{value}</span>
      </div>
      <div className="h-1.5 w-full bg-white/5 rounded-full overflow-hidden">
        <div
          className="h-full bg-gradient-to-r from-primary to-tertiary"
          style={{ width: `${pct}%` }}
        />
      </div>
    </div>
  )
}
```

- [ ] **Step 4: Type-check**

```bash
cd /Users/baturoner/Desktop/desktop_app/frontend && npx tsc --noEmit
```

Expected: PASS.

- [ ] **Step 5: Smoke test**

Reload `/teams/<id>`. Expected:
- The MARQUEE PLAYER card shows the highest-rated squad player (since `MARQUEE_PLAYERS` is empty, fallback is in effect).
- Initials avatar in primary green (no photo yet).
- Player name in uppercase, sub-position + age + jersey below.
- 3 stat bars with primary→tertiary gradient.

- [ ] **Step 6: Commit**

```bash
git add frontend/src/pages/TeamProfile.tsx
git commit -m "feat(team-profile): add marquee player card with initials fallback"
```

---

## Task 4: ScheduleCard — upcoming matches widget

**Files:**
- Modify: `frontend/src/pages/TeamProfile.tsx`

- [ ] **Step 1: Update imports**

Update the existing imports — add `Link` to the react-router-dom import, and add `Match` + `Tournament` to the api/client import:

```tsx
import { Link, useParams } from 'react-router-dom'
import { api, type Team, type Player, type Match, type Tournament } from '../api/client'
```

(Replace the existing `useParams` and `api/client` import lines with the two combined forms above.)

- [ ] **Step 2: Add the stage label constant + helpers near other constants**

After `KEY_ATTRS`:

```tsx
const STAGE_LABEL: Record<Tournament['stage'], string> = {
  SETUP: 'FIXTURES',
  GROUP: 'GROUP STAGE',
  R32: 'ROUND OF 32',
  R16: 'ROUND OF 16',
  QF: 'QUARTER-FINAL',
  SF: 'SEMI-FINAL',
  FINAL: 'FINAL',
  COMPLETE: 'FIXTURES',
}

function formatMatchDate(iso: string | null): { mon: string; day: string } {
  if (!iso) return { mon: '—', day: '—' }
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return { mon: '—', day: '—' }
  return {
    mon: d.toLocaleString('en-US', { month: 'short' }).toUpperCase(),
    day: String(d.getDate()),
  }
}
```

- [ ] **Step 3: Fetch matches + tournament in `TeamProfile()`**

After the existing `useQuery` calls, add:

```tsx
  const { data: tournament } = useQuery({ queryKey: ['tournament'], queryFn: api.tournament })
  const { data: matches } = useQuery({
    queryKey: ['matches', { teamId }],
    queryFn: () => api.matches({ teamId }),
    enabled: !!teamId,
    refetchInterval: 5000,
  })
```

After `const marquee = pickMarquee(...)`, add:

```tsx
  const upcoming = (matches ?? [])
    .filter((m) => m.status === 'PENDING')
    .sort(
      (a, b) =>
        (a.matchday ?? 99) - (b.matchday ?? 99) || a.kickoffOrder - b.kickoffOrder,
    )
    .slice(0, 3)
  const stageLabel = tournament ? STAGE_LABEL[tournament.stage] : 'FIXTURES'
```

- [ ] **Step 4: Replace the schedule placeholder**

```tsx
          <SlotPlaceholder label="UPCOMING MATCHES" />
```

becomes:

```tsx
          <ScheduleCard label={stageLabel} matches={upcoming} />
```

- [ ] **Step 5: Add ScheduleCard subcomponent**

Insert below `AttrBar`:

```tsx
function ScheduleCard({ label, matches }: { label: string; matches: Match[] }) {
  return (
    <div className="glass-card !rounded-2xl !p-6">
      <div className="flex items-center justify-between mb-5">
        <h4 className="text-label-caps uppercase">{label}</h4>
      </div>
      {matches.length === 0 ? (
        <p className="text-on-surface-variant text-body-md text-center py-6">
          No upcoming matches
        </p>
      ) : (
        <div className="space-y-3">
          {matches.map((m) => (
            <ScheduleRow key={m.id} match={m} />
          ))}
        </div>
      )}
    </div>
  )
}

function ScheduleRow({ match }: { match: Match }) {
  const { mon, day } = formatMatchDate(match.playedAt)
  return (
    <Link
      to={`/match/${match.id}`}
      className="flex items-center gap-4 p-3 rounded-xl bg-white/5 hover:bg-white/10 transition-colors"
    >
      <div className="text-center min-w-[44px]">
        <p className="text-label-caps uppercase text-on-surface-variant">{mon}</p>
        <p className="text-headline-md font-display tracking-tight">{day}</p>
      </div>
      <div className="flex-1 flex items-center justify-between gap-2 min-w-0">
        <span className="text-body-md font-bold uppercase truncate">
          {match.homeCode ?? match.homeSource ?? '?'}
        </span>
        <span className="text-label-caps uppercase text-on-surface-variant">VS</span>
        <span className="text-body-md font-bold uppercase truncate text-right">
          {match.awayCode ?? match.awaySource ?? '?'}
        </span>
      </div>
    </Link>
  )
}
```

- [ ] **Step 6: Type-check**

```bash
cd /Users/baturoner/Desktop/desktop_app/frontend && npx tsc --noEmit
```

Expected: PASS.

- [ ] **Step 7: Smoke test**

Reload `/teams/<id>`. Expected:
- UPCOMING MATCHES card shows label "GROUP STAGE" (during groups) and lists up to 3 PENDING matches.
- Each row: day box on left (e.g., "JUN 12"), team codes in the middle.
- Click a row → navigates to `/match/<id>`.
- Test on a team with no PENDING matches (e.g., after eliminating them) → shows "No upcoming matches".

- [ ] **Step 8: Commit**

```bash
git add frontend/src/pages/TeamProfile.tsx
git commit -m "feat(team-profile): add upcoming matches widget with stage-aware label"
```

---

## Task 5: SquadTable — all 26 sorted by overall rating

**Files:**
- Modify: `frontend/src/pages/TeamProfile.tsx`

- [ ] **Step 1: Add the position-chip constant near KEY_ATTRS**

```tsx
const POSITION_CHIP: Record<Player['position'], string> = {
  GK: 'bg-blue-500/10 text-blue-400 border-blue-500/20',
  DEF: 'bg-orange-500/10 text-orange-400 border-orange-500/20',
  MID: 'bg-primary/10 text-primary border-primary/20',
  ATT: 'bg-red-500/10 text-red-400 border-red-500/20',
}
```

- [ ] **Step 2: Compute sorted squad in `TeamProfile()`**

After `const upcoming = …`:

```tsx
  const rankedSquad = [...players].sort((a, b) => overallRating(b) - overallRating(a))
```

- [ ] **Step 3: Replace the squad placeholder**

```tsx
          <SlotPlaceholder label="26-MAN SQUAD LIST" />
```

becomes:

```tsx
          <SquadTable players={rankedSquad} />
```

- [ ] **Step 4: Add SquadTable subcomponent**

Insert below `ScheduleRow`:

```tsx
function SquadTable({ players }: { players: Player[] }) {
  return (
    <div className="glass-card !rounded-2xl !p-0 overflow-hidden">
      <div className="px-6 md:px-8 py-5 border-b border-white/10 bg-white/5">
        <h4 className="text-headline-md font-display tracking-tight">
          {players.length}-MAN SQUAD LIST
        </h4>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="text-label-caps uppercase text-on-surface-variant border-b border-white/5">
              <th className="px-6 md:px-8 py-3">Player</th>
              <th className="px-3 py-3">Pos</th>
              <th className="px-3 py-3 text-right">OVR</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-white/5">
            {players.map((p) => (
              <SquadRow key={p.id} player={p} />
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

function SquadRow({ player }: { player: Player }) {
  const age = computeAge(player.birthDate)
  return (
    <tr className="hover:bg-white/[0.03] transition-colors">
      <td className="px-6 md:px-8 py-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-surface-container-high border border-white/10 flex items-center justify-center text-body-md font-display text-on-surface-variant shrink-0">
            {initials(player.name)}
          </div>
          <div className="min-w-0">
            <p className="text-body-md font-bold uppercase truncate">{player.name}</p>
            <p className="text-label-caps uppercase text-on-surface-variant">
              {age != null ? `Age: ${age}` : '—'}
              {player.jerseyNumber != null && ` · #${player.jerseyNumber}`}
            </p>
          </div>
        </div>
      </td>
      <td className="px-3 py-4">
        <span
          className={`inline-block px-2 py-1 rounded text-label-caps uppercase border ${POSITION_CHIP[player.position]}`}
        >
          {player.subPosition || player.position}
        </span>
      </td>
      <td className="px-3 py-4 text-right">
        <span className="text-headline-md font-display tabular-nums">
          {overallRating(player)}
        </span>
      </td>
    </tr>
  )
}
```

- [ ] **Step 5: Type-check**

```bash
cd /Users/baturoner/Desktop/desktop_app/frontend && npx tsc --noEmit
```

Expected: PASS.

- [ ] **Step 6: Smoke test**

Reload `/teams/<id>`. Expected:
- 26-MAN SQUAD LIST card shows all players in a table.
- Each row: 40px circular initials avatar, name in uppercase, age below, position chip color-coded by GK/DEF/MID/ATT, OVR rating right-aligned in display font.
- Rows hover with subtle white tint.
- Sort order: highest OVR first.

- [ ] **Step 7: Commit**

```bash
git add frontend/src/pages/TeamProfile.tsx
git commit -m "feat(team-profile): add squad table with position chips and overall rating"
```

---

## Task 6: TacticsCard + PredictedWinCard

Both small; combined into one task.

**Files:**
- Modify: `frontend/src/pages/TeamProfile.tsx`

- [ ] **Step 1: Add tactics + ELO helpers near other constants**

After `STAGE_LABEL`:

```tsx
const TACTICS: Record<string, { style: string; tags: [string, string] }> = {
  UEFA: { style: 'Possession-Based 4-3-3', tags: ['TIKI-TAKA', 'OVERLAP'] },
  CONMEBOL: { style: 'Skillful Attacking 4-2-3-1', tags: ['DRIBBLE', 'FLAIR'] },
  CONCACAF: { style: 'High-Press Verticality 4-3-3', tags: ['COUNTER-ATTACK', 'OVERLAP'] },
  AFC: { style: 'Disciplined Block 4-4-2', tags: ['COMPACT', 'COUNTER'] },
  CAF: { style: 'Athletic Pressing 4-3-3', tags: ['PRESSURE', 'WING-PLAY'] },
  OFC: { style: 'Direct Play 4-4-2', tags: ['LONG-BALL', 'PHYSICAL'] },
}

function eloWinProb(teamRating: number, oppRating: number): number {
  return 1 / (1 + Math.pow(10, (oppRating - teamRating) / 400))
}

function confidenceLabel(diff: number): 'HIGH' | 'MEDIUM' | 'LOW' {
  const abs = Math.abs(diff)
  if (abs > 5) return 'HIGH'
  if (abs > 2) return 'MEDIUM'
  return 'LOW'
}
```

- [ ] **Step 2: Compute next-opponent + win prob in `TeamProfile()`**

After `const rankedSquad = …`:

```tsx
  const nextMatch = upcoming[0] ?? null
  const opponentId =
    nextMatch != null
      ? nextMatch.homeTeamId === team.id
        ? nextMatch.awayTeamId
        : nextMatch.homeTeamId
      : null
  const opponent = opponentId != null ? allTeams?.find((t) => t.id === opponentId) ?? null : null

  let winInfo: { pct: number; oppCode: string; confidence: 'HIGH' | 'MEDIUM' | 'LOW' } | null = null
  if (team.rating != null && opponent?.rating != null && opponent.code) {
    const pct = eloWinProb(team.rating, opponent.rating) * 100
    winInfo = {
      pct,
      oppCode: opponent.code,
      confidence: confidenceLabel(team.rating - opponent.rating),
    }
  }

  const tactics = team.confederation ? TACTICS[team.confederation] : undefined
```

- [ ] **Step 3: Replace the two placeholders in the inner grid**

```tsx
            <SlotPlaceholder label="TEAM TACTICS" />
            <SlotPlaceholder label="PREDICTED WIN %" />
```

becomes:

```tsx
            <TacticsCard tactics={tactics} />
            {winInfo != null ? <PredictedWinCard {...winInfo} /> : <div />}
```

(`<div />` keeps the grid balanced if the win card is hidden.)

- [ ] **Step 4: Add TacticsCard + PredictedWinCard subcomponents**

Insert below `SquadRow`:

```tsx
function TacticsCard({
  tactics,
}: {
  tactics?: { style: string; tags: [string, string] }
}) {
  return (
    <div className="glass-card !rounded-2xl !p-6 flex flex-col justify-between min-h-[180px]">
      <div>
        <h4 className="text-label-caps uppercase text-on-surface-variant mb-3">Team Tactics</h4>
        {tactics ? (
          <p className="text-headline-md font-display tracking-tight mb-2">{tactics.style}</p>
        ) : (
          <p className="text-on-surface-variant">—</p>
        )}
      </div>
      {tactics && (
        <div className="mt-4 flex flex-wrap gap-2">
          {tactics.tags.map((tag) => (
            <span
              key={tag}
              className="px-3 py-1 bg-white/5 rounded text-label-caps uppercase border border-white/10"
            >
              {tag}
            </span>
          ))}
        </div>
      )}
    </div>
  )
}

function PredictedWinCard({
  pct,
  oppCode,
  confidence,
}: {
  pct: number
  oppCode: string
  confidence: 'HIGH' | 'MEDIUM' | 'LOW'
}) {
  const clamped = Math.max(0, Math.min(100, pct))
  return (
    <div className="glass-card !rounded-2xl !p-6 border-primary/20 relative overflow-hidden min-h-[180px]">
      <div
        aria-hidden
        className="absolute right-[-30px] top-[-30px] w-40 h-40 bg-primary/10 rounded-full blur-3xl"
      />
      <h4 className="text-label-caps uppercase text-on-surface-variant mb-3">Predicted Win %</h4>
      <p className="text-label-caps uppercase text-on-surface-variant mb-3">vs {oppCode}</p>
      <div className="flex items-end gap-2 mb-4">
        <span className="text-stat-value font-display text-primary tabular-nums">
          {clamped.toFixed(1)}
        </span>
        <span className="text-body-md font-bold text-on-surface-variant mb-2">%</span>
      </div>
      <p className="text-label-caps uppercase text-on-surface-variant mb-2">
        Confidence: {confidence}
      </p>
      <div className="h-2 w-full bg-white/5 rounded-full overflow-hidden">
        <div
          className="h-full bg-primary"
          style={{
            width: `${clamped}%`,
            boxShadow: '0 0 20px rgba(0, 255, 65, 0.4)',
          }}
        />
      </div>
    </div>
  )
}
```

- [ ] **Step 5: Type-check**

```bash
cd /Users/baturoner/Desktop/desktop_app/frontend && npx tsc --noEmit
```

Expected: PASS.

- [ ] **Step 6: Smoke test**

Reload `/teams/<id>`. Expected:
- TEAM TACTICS card shows confederation-specific style + 2 tags (e.g., for USA: "High-Press Verticality 4-3-3", tags COUNTER-ATTACK and OVERLAP).
- PREDICTED WIN % card shows next-opponent code + percentage + confidence + green-glow bar.
- Test on a team with no PENDING matches (eliminated) → PredictedWinCard hidden, TacticsCard remains.

- [ ] **Step 7: Commit**

```bash
git add frontend/src/pages/TeamProfile.tsx
git commit -m "feat(team-profile): add tactics card and predicted win % gauge"
```

---

## Task 7: Curate marquee photos (48 entries)

This task populates `frontend/src/data/marqueePlayers.ts` with one curated entry per qualified team. The page already works without these — this task is what makes the marquee photos appear.

**Files:**
- Modify: `frontend/src/data/marqueePlayers.ts`

- [ ] **Step 1: Get the list of qualified teams**

In one terminal: `make dev`. Then:

```bash
curl -s http://localhost:8080/api/teams | python3 -c "
import json, sys
teams = json.load(sys.stdin)
qual = [t for t in teams if t.get('groupId') is not None]
qual.sort(key=lambda t: (t['confederation'], t['code']))
for t in qual:
    print(f\"  {t['code']:4s}  {t['name']}\")
print(f'Total: {len(qual)}')
"
```

Expected: list of ~48 teams with codes (e.g., `USA  United States`, `ARG  Argentina`, …) and total count.

- [ ] **Step 2: For each qualified team, identify a notable player and source a photo URL**

For each team in the list above:

1. Open the team in browser: `http://localhost:5173/teams/<id>` (find the id by checking the Groups page or `curl -s http://localhost:8080/api/teams`).
2. Look at the highest-rated players in the squad table. Pick one that's a recognizable name (typically captain or top forward).
3. Open Wikipedia: `https://en.wikipedia.org/wiki/<player_name_url_encoded>` (e.g., `Christian_Pulisic`).
4. Right-click the lead photo → **Copy image address**. The URL must start with `https://upload.wikimedia.org/wikipedia/commons/`.
5. Verify the URL loads in a new browser tab.

If no good photo exists for any reasonably notable player on that team, **skip that entry** — the page falls back to initials gracefully.

- [ ] **Step 3: Replace the empty `MARQUEE_PLAYERS` object with all curated entries**

The object should look like the structure below. Replace example URLs with the ones you actually copied. At least 30 entries should be filled in; entries you skipped due to no photo can be omitted (initials will render).

```ts
export const MARQUEE_PLAYERS: Record<string, MarqueePlayer> = {
  // CONCACAF (host confederation)
  USA: {
    nameMatch: 'Pulisic',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/<verified-pulisic-url>',
  },
  MEX: {
    nameMatch: 'Lozano',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/<verified-lozano-url>',
  },
  CAN: {
    nameMatch: 'Davies',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/<verified-davies-url>',
  },

  // CONMEBOL
  ARG: {
    nameMatch: 'Messi',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/<verified-messi-url>',
  },
  BRA: {
    nameMatch: 'Vinicius',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/<verified-vinicius-url>',
  },
  // … continue for all qualified teams …

  // UEFA
  // FRA, ENG, ESP, GER, POR, ITA, NED, BEL, CRO, ...

  // AFC
  // JPN, KOR, AUS, IRN, SAU, ...

  // CAF
  // MAR, SEN, EGY, NGA, ...

  // OFC
  // NZL, ...
}
```

- [ ] **Step 4: Type-check**

```bash
cd /Users/baturoner/Desktop/desktop_app/frontend && npx tsc --noEmit
```

Expected: PASS.

- [ ] **Step 5: Smoke test all curated entries**

Reload `/teams/<id>` for at least 5 different curated teams (USA, ARG, BRA, FRA, JPN if curated). Expected:
- The MARQUEE PLAYER card shows the curated player's photo from Wikimedia.
- The player name on the card matches the squad list (i.e., `nameMatch` resolved correctly).
- For uncurated teams, initials fallback still works.

If a photo doesn't load (network panel shows 4xx), the `<img onError>` handler should swap to initials. Verify this by intentionally breaking one URL temporarily (add an "x" to the path), reloading, and confirming initials render. Restore the URL afterward.

- [ ] **Step 6: Commit**

```bash
git add frontend/src/data/marqueePlayers.ts
git commit -m "feat(team-profile): curate marquee player photos for qualified teams"
```

---

## Task 8: Final responsive + cross-team smoke test

Final QA across the page lifecycle. No code changes expected unless smoke tests reveal a defect.

- [ ] **Step 1: Start dev server**

```bash
make dev
```

- [ ] **Step 2: Desktop full-width test (≥1280px viewport)**

Visit `/groups`, click into 3 teams across different confederations and group positions:

- A team currently leading their group (e.g., favorite).
- A team mid-group.
- A team that has played all group matches and was eliminated.

For each, verify:
- Hero renders with correct rank/group/rating.
- Marquee card has either curated photo OR initials (no broken images).
- ScheduleCard label matches `tournament.stage` (e.g., "GROUP STAGE" during group phase).
- SquadTable shows all players, sorted by OVR desc.
- TacticsCard shows confederation-correct text.
- For eliminated team with no PENDING match: PredictedWinCard is hidden.

- [ ] **Step 3: Mobile test (resize DevTools to ~390px)**

Reload one team profile. Expected:
- Hero stacks vertically (team title above stat pills).
- Bento collapses to single column: Hero → Marquee → Schedule → Squad → Tactics → Win%.
- No horizontal overflow. Squad table scrolls horizontally inside its card if needed.
- Stat pills shrink to a smaller display size.

- [ ] **Step 4: Tournament-stage transition test**

Run a few matches:

```bash
curl -X POST http://localhost:8080/api/controls/sim-matchday
curl -X POST http://localhost:8080/api/controls/sim-to-next-round
```

Reload a team profile. Expected:
- ScheduleCard label changes if the stage advanced (e.g., "ROUND OF 32" instead of "GROUP STAGE").
- Predicted Win % updates against the new opponent.

- [ ] **Step 5: Production build sanity check**

```bash
cd /Users/baturoner/Desktop/desktop_app && make build
```

Expected: backend JAR builds without errors. (CSS bundle and JS bundle should both succeed.)

- [ ] **Step 6: Final commit (only if a fix was needed during smoke tests)**

If any defect required a fix, commit with a descriptive message. Otherwise this step is a no-op.

---

## Self-Review Checklist (run after writing the plan)

- [x] Spec coverage: Hero (T2), Marquee with photo+fallback (T3+T7), Schedule with stage label (T4), Squad table (T5), Tactics (T6), PredictedWin (T6), data file (T1+T7), responsive (T8), out-of-scope items confirmed not in plan.
- [x] No placeholders: every code step has full code; URL curation in T7 is documented as a procedure with verifiable output (URLs must load in browser).
- [x] Type consistency: `Player`, `Team`, `Match`, `Tournament` types from `client.ts`; `MarqueePlayer` shape matches between data file and selection logic; `STAGE_LABEL` keys match `Tournament['stage']` enum exactly.
- [x] Function signatures stable: `pickMarquee`, `overallRating`, `eloWinProb`, `formatMatchDate`, `initials`, `computeFifaRank` are defined once and reused consistently.
