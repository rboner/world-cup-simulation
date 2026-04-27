# wcsim — FIFA World Cup 2026 Simulator

A single-user desktop web application that simulates the entire 2026 World Cup — group stage, knockouts, player-level events — with a broadcast-style UI.

## Status

Under active development. See [`docs/superpowers/specs/`](docs/superpowers/specs/) for the full design and [`docs/superpowers/plans/`](docs/superpowers/plans/) for implementation plans.

## Stack

- **Backend:** Java 21, Spring Boot 3, H2 file-mode, Flyway, JPA, WebSocket (raw)
- **Seeder:** Java 21 + picocli + Jackson CSV (processes a Kaggle EA FC 25 dataset once; output committed as `V4__seed_players.sql`). See [seeder/README.md](seeder/README.md).
- **Frontend:** Vite + React 18 + TypeScript + TailwindCSS + TanStack Query + Zustand + Framer Motion

## Prerequisites

- JDK 21 (`brew install --cask temurin@21`)
- Gradle 8.10 is only required once to generate the wrapper. After that, use `./gradlew`.

## Running

```bash
make test        # run backend tests
make dev         # start backend on :8080
make wipe-db     # delete local H2 DB file (needed after changing migrations)
```

Verify: `curl http://localhost:8080/api/health` returns `{"status":"UP"}`.

## Project Layout

```
backend/    Spring Boot 3 app — API, persistence, engine (later phases)
seeder/     Java CLI that converts a Kaggle EA FC CSV → V4__seed_players.sql (Plan 2)
frontend/   Vite + React UI (Plan 6 onwards)
docs/       Specs + implementation plans
```

## Development

After changing a Flyway migration file during development, wipe the local DB:

```bash
make wipe-db && make test
```

## License

Personal project. Not for redistribution.
## Design
https://stitch.withgoogle.com/projects/866541978189537394?pli=1
