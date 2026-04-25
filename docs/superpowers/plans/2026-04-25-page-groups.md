# Page: Group Standings — Stitch-fidelity (Plan 9/12)

**Goal:** 12 group cards in a 3-column grid (responsive). Each card shows the group letter as display typography, full standings table (P / W / D / L / GF / GA / GD / Pts), with positional highlighting: top 2 in primary (qualifies), 3rd in tertiary (potential best-third), 4th muted. Click team row → `/teams/:id`.

**Tasks:**

1. Rewrite `pages/Groups.tsx`:
   - Header (display-hero "Group Standings")
   - 3-column responsive grid of group cards
   - Each card: glass-card with letter "A" sized in display-hero, standings table
   - Row coloring by qualification status
   - Click team code/name → `/teams/:id`
2. Framer Motion stagger reveal (30ms cascade across 12 groups)
3. 2s refetchInterval

**Completion:** `npm run build` clean. No backend changes.
