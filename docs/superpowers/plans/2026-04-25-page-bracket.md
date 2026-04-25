# Page: Tournament Bracket — Stitch-fidelity (Plan 8/12)

**Goal:** Replace the placeholder Bracket with a proper knockout-tree visualization: 5 columns (R32 / R16 / QF / SF / FINAL), each match a clickable glass card linking to `/match/:id`, winner-row highlighted in primary, LIVE badge for active streams, third-place match shown separately, smooth Framer Motion reveals.

**Tasks:**

1. Rewrite `pages/Bracket.tsx` with:
   - Empty-state message when no knockout draw yet
   - 5-column grid laid out from R32 (left) to FINAL (right), spaced vertically to imply a tree
   - `BracketCard` component: 2 rows (home / away) with team code + score, winner row highlighted, LIVE badge for `status === 'LIVE'`, click → `/match/:id`
   - Source string fallback when `homeCode`/`awayCode` unresolved (e.g. `"Winner of M89"`)
   - Third-place match block below FINAL column
2. Framer Motion stagger reveal on initial mount (50ms cascade)
3. 2s refetch interval so bracket updates as user advances stages

**Completion:** `npm run build` clean. No backend changes.
