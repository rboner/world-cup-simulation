# Page: Match Simulation — WebSocket live stream (Plan 11/12)

**Goal:** Real-time live match viewer. PENDING match shows a "Watch Live" button → POST /api/matches/{id}/watch → WS connection at /ws/matches/{streamId} → events stream in at 1×/2× speed → user can SKIP. Scoreboard ticks live. Event timeline appends.

**Frontend:**
1. `useMatchStream` hook (src/hooks/useMatchStream.ts):
   - Opens WS, accumulates events, exposes `{events, minute, score, status, setSpeed, skip}`
   - Cleans up on unmount
2. `api.client.ts`: `watch(matchId)` → POST + return `{streamId, wsUrl}`
3. `pages/MatchSim.tsx` rewrite:
   - Scoreboard bar (sticky top, big team codes + scores, live badge)
   - Watch Live button when PENDING (calls watch then connects WS)
   - Event timeline with motion entry per new event
   - Speed toggle (1× / 2×) + Skip button while LIVE
   - Static fallback: COMPLETED matches show all events from REST without WS

`npm run build` clean. No backend changes (Plan 5 already shipped the WS endpoints).
