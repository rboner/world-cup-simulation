# wcsim-seeder

Dev-only CLI that processes a Kaggle EA FC player CSV into `V4__seed_players.sql` for the backend.

## Why

The original plan scraped FMInside directly for 1-20 FM attribute values. FMInside's public attribute database was discontinued, and other FM community sites distribute data as binary editor files rather than scrapable HTML. We pivoted to Kaggle EA FC 25/26 CSV datasets (see `docs/superpowers/plans/2026-04-24-seeder.md` for the full history).

## One-time setup

1. Free Kaggle account at https://www.kaggle.com/
2. Download an EA FC 25 or 26 player dataset, e.g. the one used in this repo:
   https://www.kaggle.com/datasets/mexwell/ea-fc25-player-database
3. Unzip and place the CSV at `seeder/data/players.csv` (gitignored).

The default schema matches `male_players.csv` from mexwell's dataset (columns `Name`, `OVR`, `Nation`, `Position`, `PAC/SHO/PAS/DRI/DEF/PHY`, plus specific sub-attributes and `GK Diving/Handling/Kicking/Positioning/Reflexes`).

## Run

```bash
./gradlew :seeder:run --args="generate-sql \
  --input /Users/you/path/to/seeder/data/players.csv \
  --output /Users/you/path/to/backend/src/main/resources/db/migration/V4__seed_players.sql"
```

(Gradle's `run` task uses the subproject's working directory, so relative paths to the CSV get confusing. Easiest to pass absolute paths.)

Then:

```bash
make wipe-db && ./gradlew :backend:test
```

## Tuning

- `--per-nation N` (default 26) — cap players per nation.
- `--min-nation N` (default 15) — pad smaller nations to this count with Generic filler players.

## Different dataset, different columns?

Edit `@JsonProperty("...")` annotations in `src/main/java/com/wcsim/seeder/model/FifaPlayerRow.java` to match your CSV's header strings. `./gradlew :seeder:test` will catch mismatches immediately via the fixture-based parser tests.

If your dataset uses different nationality spellings (e.g. "South Korea" vs "Korea Republic"), add the variant to `src/main/resources/teams.yaml`.

## Terms of Service

Kaggle-hosted FC datasets are user-uploaded and live in a grey area re: EA Sports' data. This seeder processes data users already downloaded; its output is not redistributed as a dataset.
