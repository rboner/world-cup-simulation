# WebSocket Streaming Implementation Plan (Plan 5/12)

**Goal:** Add live-watch capability — `POST /api/matches/{id}/watch` returns a streamId; the client connects to `/ws/matches/{streamId}` and receives `EVENT` / `CLOCK` / `FINISHED` frames paced by wall-clock time. Speed control (1× / 2×) and skip-to-end via client→server messages.

**Architecture:** The match engine already precomputes the full event list (Plan 3). The WS layer just paces delivery: an `ActiveStream` object holds the precomputed `MatchOutput` + a position cursor + a wall-clock scheduler, and emits frames as game-time wall-clock delays elapse. One match = one stream = one subscriber. On client disconnect, the backend immediately persists all events and marks the match COMPLETED — no streaming state is lost.

**Mapping:** 90 game-minutes ↔ 90 wall-seconds at 1× (spec §3 — user picked option B). At 2×, half. Skip → emit remaining events as a burst + FINISHED + close.

**Key tradeoff:** simpler than the spec's full reconnect/resume scheme. v1 doesn't resume mid-stream after disconnect — client just refetches the completed match via `GET /api/matches/{id}`.

---

## File Structure

```
backend/src/main/java/com/wcsim/match/
├── ActiveStream.java          In-memory per-stream state
├── StreamRegistry.java        @Component holding Map<streamId, ActiveStream>
└── MatchWatchService.java     Orchestrator: start, advance, complete

backend/src/main/java/com/wcsim/api/
├── WebSocketConfig.java       Registers the /ws/matches handler
├── MatchWebSocketHandler.java Handles WS lifecycle per session
├── WatchController.java       POST /api/matches/{id}/watch
└── dto/
    ├── WatchResponse.java     {streamId, wsUrl}
    └── WsMessages.java        EVENT/CLOCK/FINISHED + SET_SPEED/SKIP records
```

---

## Task 1: WS message DTOs + WebSocketConfig

Files:
- `dto/WatchResponse.java` — `{streamId, wsUrl}`
- `dto/WsMessages.java` — server-side and client-side message records (with a `type` discriminator so JSON serializes flat)
- `WebSocketConfig.java` — registers `MatchWebSocketHandler` at `/ws/matches/{streamId}` with allowed origins for dev

## Task 2: `ActiveStream` + `StreamRegistry`

`ActiveStream` holds: `streamId`, `matchId`, precomputed `MatchOutput`, current `cursor`, current `speed`, target `WebSocketSession`, scheduler future. Methods: `start(session)`, `setSpeed(int)`, `skip()`, `cancel()`, `tick()`.

`StreamRegistry` holds `Map<String, ActiveStream>` and a single-thread `ScheduledExecutorService` that drives the per-stream tick clock.

## Task 3: `MatchWatchService`

- `startWatch(matchId)`: load match, refuse if not PENDING (or if already LIVE — return existing streamId), build lineups, run engine to precompute events, set match status to LIVE, persist no events yet, register `ActiveStream`, return streamId.
- `attachSession(streamId, session)`: connect WS session to ActiveStream, kick off scheduler.
- `complete(streamId, completionReason)`: persist all events from `MatchOutput`, set match COMPLETED with final score, remove from registry. Called on natural completion, on SKIP, or on client disconnect.

## Task 4: `MatchWebSocketHandler`

Spring's `TextWebSocketHandler`. Extracts `streamId` from session URI. Calls `service.attachSession`. `handleTextMessage` parses incoming `SET_SPEED`/`SKIP`. `afterConnectionClosed` calls `service.complete` if not already done.

## Task 5: `WatchController`

`POST /api/matches/{id}/watch` → returns `WatchResponse(streamId, wsUrl)`.

## Task 6: Integration test

`@SpringBootTest(webEnvironment = RANDOM_PORT)` + `StandardWebSocketClient`. Reset tournament. Watch a group match. Connect WS. Send SKIP immediately. Expect at least one EVENT + FINISHED message. Verify match is COMPLETED.

## Task 7: Final verification + commit

`make wipe-db && make test` green. Mark plan complete.

---

## Completion criteria

- `POST /api/matches/{id}/watch` returns `{streamId, wsUrl}`
- WS connection to that URL streams events at 1×/2× speed
- `SKIP` message ends the match instantly
- Client disconnect persists all events + marks COMPLETED
- Plan 4's REST API and tests still pass

---

## Completion note

**Plan 5 complete (2026-04-25).** WS streaming operational. Integration test verifies REST → WS → SKIP → match COMPLETED end-to-end. 64 backend tests pass.

## What's Next

**Plan 6 — Frontend Foundation.** Vite + React 18 + TypeScript scaffold, Tailwind with Stitch design tokens, app shell, routing, placeholder pages.
