# Backend Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Working Spring Boot 3 monorepo that loads an H2 file-mode database via Flyway with all schema tables, 48 seeded national teams, 12 empty groups, and a singleton tournament row; exposes JPA entities and Spring Data repositories ready for consumption by the match engine and tournament service in later plans.

**Architecture:** Gradle Kotlin-DSL multi-module root with a single `:backend` module in this plan (`:seeder` is added in Plan 2, `frontend` is a sibling Node project added in Plan 6). Backend is a Spring Boot 3 application on Java 21 using H2 file-mode for persistence, Flyway for schema + seed migrations, JPA for entity mapping, and Spring Data repositories. All entities live in `com.wcsim.domain`; repositories in `com.wcsim.persistence`; enums in `com.wcsim.domain.enums`. No controllers (beyond `/api/health`), no business logic in this plan — foundation only, verified end-to-end by integration tests that boot the Spring context, confirm Flyway migrations applied, and query seed rows through repositories.

**Tech Stack:** Java 21 LTS, Spring Boot 3.3.5, Gradle 8.10 (Kotlin DSL), H2 2.3.x file-mode, Flyway 10.x, Hibernate 6.x (bundled with Boot), JUnit 5, AssertJ, Spring Boot Test, Jackson (JSON column converter).

**Related spec:** [`docs/superpowers/specs/2026-04-24-world-cup-simulator-design.md`](../specs/2026-04-24-world-cup-simulator-design.md) — Sections 4 (Architecture), 5 (Domain Model), 7 (Tournament Flow, state machine part), 10 (Flyway integration).

---

## File Structure

**Created by this plan:**

```
desktop_app/
├── .gitignore                              (NEW)
├── Makefile                                (NEW)
├── README.md                               (NEW)
├── settings.gradle.kts                     (NEW)
├── build.gradle.kts                        (NEW)
├── gradle.properties                       (NEW)
├── gradlew, gradlew.bat, gradle/wrapper/…  (NEW, via `gradle wrapper`)
└── backend/
    ├── build.gradle.kts                    (NEW)
    └── src/
        ├── main/
        │   ├── java/com/wcsim/
        │   │   ├── WcsimApplication.java   (NEW)
        │   │   ├── api/
        │   │   │   └── HealthController.java  (NEW)
        │   │   ├── domain/
        │   │   │   ├── enums/
        │   │   │   │   ├── Confederation.java
        │   │   │   │   ├── EventType.java
        │   │   │   │   ├── MatchStage.java
        │   │   │   │   ├── MatchStatus.java
        │   │   │   │   ├── Position.java
        │   │   │   │   └── TournamentStage.java
        │   │   │   ├── Tournament.java
        │   │   │   ├── Team.java
        │   │   │   ├── Player.java
        │   │   │   ├── Group.java
        │   │   │   ├── Match.java
        │   │   │   ├── MatchEvent.java
        │   │   │   └── PlayerAttributesConverter.java  (Map<String,Integer> ↔ JSON)
        │   │   └── persistence/
        │   │       ├── TournamentRepository.java
        │   │       ├── TeamRepository.java
        │   │       ├── PlayerRepository.java
        │   │       ├── GroupRepository.java
        │   │       ├── MatchRepository.java
        │   │       └── MatchEventRepository.java
        │   └── resources/
        │       ├── application.yml
        │       └── db/migration/
        │           ├── V1__schema.sql
        │           ├── V2__seed_teams.sql
        │           ├── V3__seed_groups.sql
        │           └── V5__init_tournament.sql   (V4 reserved for players — Plan 2)
        └── test/
            └── java/com/wcsim/
                ├── WcsimApplicationTests.java
                ├── api/HealthControllerTest.java
                └── persistence/
                    ├── SeedDataIntegrationTest.java
                    ├── TournamentRepositoryTest.java
                    ├── TeamRepositoryTest.java
                    ├── GroupRepositoryTest.java
                    ├── PlayerRepositoryTest.java
                    ├── MatchRepositoryTest.java
                    └── MatchEventRepositoryTest.java
```

**Not touched / not created in this plan:** `seeder/` module, `frontend/` project, `V4__seed_players.sql` (slot reserved, filled in Plan 2), any controllers beyond `/api/health`, any services.

---

## Prerequisites (one-time developer setup, outside this plan's TDD loop)

Install these on the developer machine before starting Task 1. Not tracked as plan steps because they are environment setup, not code changes.

- **JDK 21** (e.g. Temurin): `brew install --cask temurin@21`. Verify: `java --version` shows `21.*`.
- **Gradle 8.10**: `brew install gradle`. Verify: `gradle --version` shows `Gradle 8.10`. (Only needed to generate the wrapper in Task 2; `./gradlew` takes over after that.)
- **Git**: already present (repo initialized during brainstorming phase).

---

## Task 1: `.gitignore`

**Files:**
- Create: `.gitignore`

- [ ] **Step 1: Write `.gitignore`**

```gitignore
# ---- Gradle / build ----
.gradle/
build/
out/
**/build/

# ---- Java ----
*.class
*.log
hs_err_pid*.log

# ---- IDE ----
.idea/
*.iml
*.ipr
*.iws
.vscode/
*.code-workspace
.project
.classpath
.settings/

# ---- OS ----
.DS_Store
Thumbs.db

# ---- App-specific ----
# H2 file-mode DB file created at runtime
wcsim.mv.db
wcsim.trace.db
*.lock.db

# Seeder output (Plan 2): scraped JSON + Playwright cache
seeder/scraped/
seeder/.cache/
seeder/issues-*.log

# Frontend (Plan 6)
node_modules/
frontend/dist/
frontend/.vite/
frontend/reference/

# Planning artifacts are tracked — do not ignore docs/
```

- [ ] **Step 2: Verify no current files are affected**

Run: `git status`
Expected: only `.gitignore` (untracked) and the existing `docs/` files are visible. No spurious build artifacts.

- [ ] **Step 3: Commit**

```bash
git add .gitignore
git commit -m "chore: add project .gitignore"
```

---

## Task 2: Gradle wrapper + root build

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts` (root)
- Create: `gradle.properties`
- Create: `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat` (via the `gradle wrapper` command)

- [ ] **Step 1: Write `settings.gradle.kts`**

```kotlin
rootProject.name = "wcsim"

include(":backend")
```

- [ ] **Step 2: Write root `build.gradle.kts`**

```kotlin
plugins {
    java
}

group = "com.wcsim"
version = "0.1.0-SNAPSHOT"

allprojects {
    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "java")

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}
```

- [ ] **Step 3: Write `gradle.properties`**

```properties
org.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=512m
org.gradle.caching=true
org.gradle.parallel=true
```

- [ ] **Step 4: Generate the Gradle wrapper**

Run: `gradle wrapper --gradle-version 8.10`
Expected: creates `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`. No errors.

- [ ] **Step 5: Verify wrapper works**

Run: `./gradlew --version`
Expected: output shows `Gradle 8.10`, `JVM: 21`, no errors.

- [ ] **Step 6: Commit**

```bash
git add settings.gradle.kts build.gradle.kts gradle.properties gradlew gradlew.bat gradle/
git commit -m "build: add Gradle wrapper and root build script"
```

---

## Task 3: Backend module — Spring Boot application

**Files:**
- Create: `backend/build.gradle.kts`
- Create: `backend/src/main/java/com/wcsim/WcsimApplication.java`
- Create: `backend/src/main/resources/application.yml`
- Test: `backend/src/test/java/com/wcsim/WcsimApplicationTests.java`

- [ ] **Step 1: Write the failing Spring context test**

Create `backend/src/test/java/com/wcsim/WcsimApplicationTests.java`:

```java
package com.wcsim;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class WcsimApplicationTests {

    @Test
    void contextLoads() {
        // Intentionally empty: success means the full Spring context booted.
    }
}
```

- [ ] **Step 2: Run the test to confirm it fails (no app yet)**

Run: `./gradlew :backend:test`
Expected: FAIL — backend module isn't configured yet, or `WcsimApplication` class doesn't exist.

- [ ] **Step 3: Write `backend/build.gradle.kts`**

```kotlin
plugins {
    id("org.springframework.boot") version "3.3.5"
    id("io.spring.dependency-management") version "1.1.6"
    java
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")

    implementation("com.h2database:h2")
    implementation("org.flywaydb:flyway-core")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.assertj:assertj-core")
}
```

- [ ] **Step 4: Write `WcsimApplication.java`**

Create `backend/src/main/java/com/wcsim/WcsimApplication.java`:

```java
package com.wcsim;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class WcsimApplication {

    public static void main(String[] args) {
        SpringApplication.run(WcsimApplication.class, args);
    }
}
```

- [ ] **Step 5: Write a minimal `application.yml`**

Create `backend/src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: wcsim
  datasource:
    url: jdbc:h2:file:./data/wcsim;AUTO_SERVER=TRUE;MODE=LEGACY
    driver-class-name: org.h2.Driver
    username: sa
    password: ""
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.H2Dialect
        format_sql: true
    open-in-view: false
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: false

server:
  port: 8080

logging:
  level:
    org.hibernate.SQL: INFO
    org.flywaydb: INFO
```

Note: `ddl-auto: validate` means Hibernate will refuse to start if entity classes don't match the Flyway-managed schema — we catch mismatches early. The DB file lives at `./data/wcsim.mv.db` relative to the working directory.

- [ ] **Step 6: Re-run `contextLoads`**

Run: `./gradlew :backend:test --tests WcsimApplicationTests`
Expected: PASS. There are no entities yet (so `ddl-auto: validate` has nothing to validate) and Flyway has no migrations to apply (empty `db/migration/` directory is fine — Flyway logs that it found nothing and continues). Spring context boots.

- [ ] **Step 7: Do NOT commit yet.** `/api/health` is still missing. Combine Tasks 3–7 into one "backend boots" commit at the end of Task 7.

---

## Task 4: `/api/health` endpoint (MockMvc TDD)

**Files:**
- Create: `backend/src/main/java/com/wcsim/api/HealthController.java`
- Test: `backend/src/test/java/com/wcsim/api/HealthControllerTest.java`

- [ ] **Step 1: Write the failing controller test**

Create `backend/src/test/java/com/wcsim/api/HealthControllerTest.java`:

```java
package com.wcsim.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HealthController.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
```

- [ ] **Step 2: Run the test to confirm it fails**

Run: `./gradlew :backend:test --tests HealthControllerTest`
Expected: FAIL — `HealthController` class does not exist, so `@WebMvcTest` cannot wire it.

- [ ] **Step 3: Write `HealthController.java`**

Create `backend/src/main/java/com/wcsim/api/HealthController.java`:

```java
package com.wcsim.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
```

- [ ] **Step 4: Run the test to confirm it passes**

Run: `./gradlew :backend:test --tests HealthControllerTest`
Expected: PASS.

- [ ] **Step 5: Do NOT commit yet.** Commit happens after Task 6 when `contextLoads()` can also pass.

---

## Task 5: Shared enums

**Files:**
- Create: `backend/src/main/java/com/wcsim/domain/enums/TournamentStage.java`
- Create: `backend/src/main/java/com/wcsim/domain/enums/MatchStage.java`
- Create: `backend/src/main/java/com/wcsim/domain/enums/MatchStatus.java`
- Create: `backend/src/main/java/com/wcsim/domain/enums/EventType.java`
- Create: `backend/src/main/java/com/wcsim/domain/enums/Position.java`
- Create: `backend/src/main/java/com/wcsim/domain/enums/Confederation.java`

Enums have no behavior and don't need per-enum TDD. One consolidated verification test at the end of Task 5 confirms they compile.

- [ ] **Step 1: Write `TournamentStage.java`**

```java
package com.wcsim.domain.enums;

public enum TournamentStage {
    SETUP,
    GROUP,
    R32,
    R16,
    QF,
    SF,
    FINAL,
    COMPLETE
}
```

- [ ] **Step 2: Write `MatchStage.java`**

```java
package com.wcsim.domain.enums;

public enum MatchStage {
    GROUP,
    R32,
    R16,
    QF,
    SF,
    FINAL,
    THIRD_PLACE
}
```

- [ ] **Step 3: Write `MatchStatus.java`**

```java
package com.wcsim.domain.enums;

public enum MatchStatus {
    PENDING,
    LIVE,
    COMPLETED
}
```

- [ ] **Step 4: Write `EventType.java`**

```java
package com.wcsim.domain.enums;

public enum EventType {
    KICKOFF,
    HALFTIME,
    FULLTIME,
    GOAL,
    SHOT_OFF_TARGET,
    SAVE,
    YELLOW,
    RED,
    SUB
}
```

- [ ] **Step 5: Write `Position.java`**

```java
package com.wcsim.domain.enums;

public enum Position {
    GK,
    DEF,
    MID,
    ATT
}
```

- [ ] **Step 6: Write `Confederation.java`**

```java
package com.wcsim.domain.enums;

public enum Confederation {
    UEFA,
    CONMEBOL,
    CONCACAF,
    CAF,
    AFC,
    OFC
}
```

- [ ] **Step 7: Verify all enums compile**

Run: `./gradlew :backend:compileJava`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 8: Do NOT commit yet.** (Still building up to the Task 6 + Task 7 commit.)

---

## Task 6: Schema migration (`V1__schema.sql`)

**Files:**
- Create: `backend/src/main/resources/db/migration/V1__schema.sql`

- [ ] **Step 1: Write the full schema migration**

Create `backend/src/main/resources/db/migration/V1__schema.sql`:

```sql
-- World Cup 2026 Simulator — schema v1
-- Physical table names use plurals where SQL reserved words would collide
-- (MATCH, GROUP are reserved in H2 / SQL-standard).

CREATE TABLE tournament (
    id                 BIGINT       NOT NULL PRIMARY KEY,
    name               VARCHAR(255) NOT NULL,
    stage              VARCHAR(32)  NOT NULL,
    champion_team_id   BIGINT,
    tournament_version INT          NOT NULL DEFAULT 1
);

CREATE TABLE groups (
    id            BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(8)  NOT NULL,
    tournament_id BIGINT      NOT NULL,
    CONSTRAINT uk_groups_name UNIQUE (name),
    CONSTRAINT fk_groups_tournament
        FOREIGN KEY (tournament_id) REFERENCES tournament(id)
);

CREATE TABLE team (
    id            BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(128) NOT NULL,
    code          VARCHAR(8)  NOT NULL,
    flag_emoji    VARCHAR(16),
    confederation VARCHAR(32) NOT NULL,
    group_id      BIGINT,
    rating        DOUBLE,
    CONSTRAINT uk_team_code UNIQUE (code),
    CONSTRAINT fk_team_group
        FOREIGN KEY (group_id) REFERENCES groups(id)
);

-- Now that team exists, wire up tournament's champion FK.
ALTER TABLE tournament
    ADD CONSTRAINT fk_tournament_champion
    FOREIGN KEY (champion_team_id) REFERENCES team(id);

CREATE TABLE player (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    team_id       BIGINT       NOT NULL,
    name          VARCHAR(128) NOT NULL,
    position      VARCHAR(16)  NOT NULL,
    sub_position  VARCHAR(16),
    age           INT          NOT NULL,
    jersey_number INT,
    attributes    CLOB         NOT NULL,
    photo_url     VARCHAR(512),
    CONSTRAINT fk_player_team
        FOREIGN KEY (team_id) REFERENCES team(id)
);
CREATE INDEX idx_player_team ON player(team_id);

CREATE TABLE matches (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    stage          VARCHAR(16)  NOT NULL,
    home_team_id   BIGINT,
    away_team_id   BIGINT,
    home_source    VARCHAR(128),
    away_source    VARCHAR(128),
    matchday       INT,
    group_id       BIGINT,
    kickoff_order  INT          NOT NULL,
    status         VARCHAR(16)  NOT NULL,
    home_score     INT,
    away_score     INT,
    played_at      TIMESTAMP,
    CONSTRAINT fk_matches_home
        FOREIGN KEY (home_team_id) REFERENCES team(id),
    CONSTRAINT fk_matches_away
        FOREIGN KEY (away_team_id) REFERENCES team(id),
    CONSTRAINT fk_matches_group
        FOREIGN KEY (group_id) REFERENCES groups(id)
);
CREATE INDEX idx_matches_stage     ON matches(stage);
CREATE INDEX idx_matches_status    ON matches(status);
CREATE INDEX idx_matches_matchday  ON matches(matchday);

CREATE TABLE match_event (
    id                   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    match_id             BIGINT       NOT NULL,
    match_minute         INT          NOT NULL,  -- `minute` is an H2 2.x reserved keyword
    type                 VARCHAR(32)  NOT NULL,
    primary_player_id    BIGINT,
    secondary_player_id  BIGINT,
    team_id              BIGINT       NOT NULL,
    description          VARCHAR(512),
    CONSTRAINT fk_me_match
        FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE,
    CONSTRAINT fk_me_primary
        FOREIGN KEY (primary_player_id) REFERENCES player(id),
    CONSTRAINT fk_me_secondary
        FOREIGN KEY (secondary_player_id) REFERENCES player(id),
    CONSTRAINT fk_me_team
        FOREIGN KEY (team_id) REFERENCES team(id)
);
CREATE INDEX idx_match_event_match ON match_event(match_id);
```

- [ ] **Step 2: Run `contextLoads` to check Flyway runs cleanly**

Run: `./gradlew :backend:test --tests WcsimApplicationTests.contextLoads`
Expected: PASS. Flyway applies V1, Hibernate validates (nothing to validate yet — no entities — but `ddl-auto: validate` is lenient when no @Entity classes exist), Spring context boots.

If this fails with an H2 reserved-word error (e.g. around `matches` or `groups`), verify the table names match exactly as written above.

- [ ] **Step 3: Verify the DB file was created**

Run: `ls -la data/`
Expected: `data/wcsim.mv.db` (and optionally `wcsim.trace.db`) exists.

- [ ] **Step 4: Do NOT commit yet.** One more task (the initial Git ledger for Spring Boot) then we bundle all of Tasks 2–6 into one commit.

---

## Task 7: First green commit — backend boots with migrations

**Files:** no new files; this task is the commit point.

- [ ] **Step 1: Run the full test suite**

Run: `./gradlew :backend:test`
Expected: PASS. Both `WcsimApplicationTests.contextLoads` and `HealthControllerTest.healthEndpointReturnsOk`.

- [ ] **Step 2: Confirm no uncommitted files are being missed**

Run: `git status`
Expected list of new / untracked files to be staged:
```
backend/build.gradle.kts
backend/src/main/java/com/wcsim/WcsimApplication.java
backend/src/main/java/com/wcsim/api/HealthController.java
backend/src/main/java/com/wcsim/domain/enums/*.java  (6 files)
backend/src/main/resources/application.yml
backend/src/main/resources/db/migration/V1__schema.sql
backend/src/test/java/com/wcsim/WcsimApplicationTests.java
backend/src/test/java/com/wcsim/api/HealthControllerTest.java
```

`data/` should NOT appear (it's in `.gitignore` via `*.mv.db`).

- [ ] **Step 3: Stage and commit**

```bash
git add backend/
git commit -m "feat(backend): scaffold Spring Boot 3 app with H2 + Flyway V1 schema

- Java 21 toolchain, Spring Boot 3.3.5, H2 file-mode at ./data/wcsim.mv.db
- Flyway V1__schema.sql creates tournament, groups, team, player, matches,
  match_event with FKs and indices
- /api/health smoke endpoint + MockMvc test
- Domain enums (TournamentStage, MatchStage, MatchStatus, EventType,
  Position, Confederation)
- @SpringBootTest contextLoads confirms full boot"
```

---

## Task 8: `V2__seed_teams.sql` — 48 national teams

**Files:**
- Create: `backend/src/main/resources/db/migration/V2__seed_teams.sql`
- Test: `backend/src/test/java/com/wcsim/persistence/SeedDataIntegrationTest.java` (extend in later tasks)

This task seeds the 48 qualified WC 2026 teams with hand-maintained names, ISO codes, flag emojis, confederations, and a rough initial `rating` (will be recomputed from squads in Plan 3 once players are seeded). `group_id` stays null — groups get assigned by the draw (Plan 4).

The list below uses the confirmed qualifiers as of 2026-04-24: 3 hosts (USA, CAN, MEX) + 45 qualifiers via confederation qualifying. If a late qualifier changes between now and execution, update `teams.yaml` + this file consistently.

- [ ] **Step 1: Write the failing integration test**

Create `backend/src/test/java/com/wcsim/persistence/SeedDataIntegrationTest.java`:

```java
package com.wcsim.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SeedDataIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seedsExactly48Teams() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM team", Integer.class);
        assertThat(count).isEqualTo(48);
    }

    @Test
    void everyTeamHasUniqueCode() {
        Integer distinctCodes = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT code) FROM team", Integer.class);
        assertThat(distinctCodes).isEqualTo(48);
    }

    @Test
    void confederationDistributionMatchesWc2026() {
        // FIFA 2026 allocation: UEFA 16, CAF 9, AFC 8, CONMEBOL 6, CONCACAF 6 (incl. 3 hosts), OFC 1 + 2 play-off spots.
        // Post-play-off the exact counts vary slightly — assert each confederation has at least 1 and totals 48.
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM team", Integer.class);
        assertThat(total).isEqualTo(48);

        for (String conf : new String[]{"UEFA", "CAF", "AFC", "CONMEBOL", "CONCACAF", "OFC"}) {
            Integer n = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM team WHERE confederation = ?", Integer.class, conf);
            assertThat(n).as("confederation %s", conf).isGreaterThanOrEqualTo(1);
        }
    }
}
```

- [ ] **Step 2: Run the test to confirm it fails**

Run: `./gradlew :backend:test --tests SeedDataIntegrationTest`
Expected: FAIL — `team` table has 0 rows (V2 not applied yet).

- [ ] **Step 3: Write `V2__seed_teams.sql`**

Create `backend/src/main/resources/db/migration/V2__seed_teams.sql`:

```sql
-- 48 qualified teams for FIFA World Cup 2026
-- Ratings are initial estimates, recomputed from player squads in Plan 3.

-- CONCACAF (6, includes 3 hosts)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('United States', 'USA', '🇺🇸', 'CONCACAF', 72.0),
  ('Canada',        'CAN', '🇨🇦', 'CONCACAF', 70.0),
  ('Mexico',        'MEX', '🇲🇽', 'CONCACAF', 74.0),
  ('Panama',        'PAN', '🇵🇦', 'CONCACAF', 65.0),
  ('Jamaica',       'JAM', '🇯🇲', 'CONCACAF', 63.0),
  ('Costa Rica',    'CRC', '🇨🇷', 'CONCACAF', 64.0);

-- CONMEBOL (6)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('Brazil',    'BRA', '🇧🇷', 'CONMEBOL', 86.0),
  ('Argentina', 'ARG', '🇦🇷', 'CONMEBOL', 88.0),
  ('Uruguay',   'URU', '🇺🇾', 'CONMEBOL', 80.0),
  ('Colombia',  'COL', '🇨🇴', 'CONMEBOL', 79.0),
  ('Ecuador',   'ECU', '🇪🇨', 'CONMEBOL', 74.0),
  ('Paraguay',  'PAR', '🇵🇾', 'CONMEBOL', 70.0);

-- UEFA (16)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('France',         'FRA', '🇫🇷', 'UEFA', 87.0),
  ('Spain',          'ESP', '🇪🇸', 'UEFA', 86.0),
  ('England',        'ENG', '🇬🇧', 'UEFA', 85.0),
  ('Germany',        'GER', '🇩🇪', 'UEFA', 83.0),
  ('Portugal',       'POR', '🇵🇹', 'UEFA', 84.0),
  ('Netherlands',    'NED', '🇳🇱', 'UEFA', 82.0),
  ('Italy',          'ITA', '🇮🇹', 'UEFA', 80.0),
  ('Belgium',        'BEL', '🇧🇪', 'UEFA', 79.0),
  ('Croatia',        'CRO', '🇭🇷', 'UEFA', 78.0),
  ('Switzerland',    'SUI', '🇨🇭', 'UEFA', 75.0),
  ('Denmark',        'DEN', '🇩🇰', 'UEFA', 74.0),
  ('Austria',        'AUT', '🇦🇹', 'UEFA', 73.0),
  ('Poland',         'POL', '🇵🇱', 'UEFA', 72.0),
  ('Serbia',         'SRB', '🇷🇸', 'UEFA', 71.0),
  ('Scotland',       'SCO', '🏴󠁧󠁢󠁳󠁣󠁴󠁿', 'UEFA', 70.0),
  ('Norway',         'NOR', '🇳🇴', 'UEFA', 72.0);

-- AFC (8)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('Japan',          'JPN', '🇯🇵', 'AFC', 76.0),
  ('Korea Republic', 'KOR', '🇰🇷', 'AFC', 75.0),
  ('Iran',           'IRN', '🇮🇷', 'AFC', 73.0),
  ('Australia',      'AUS', '🇦🇺', 'AFC', 71.0),
  ('Saudi Arabia',   'KSA', '🇸🇦', 'AFC', 68.0),
  ('Qatar',          'QAT', '🇶🇦', 'AFC', 66.0),
  ('Uzbekistan',     'UZB', '🇺🇿', 'AFC', 65.0),
  ('Iraq',           'IRQ', '🇮🇶', 'AFC', 64.0);

-- CAF (9)
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('Morocco',      'MAR', '🇲🇦', 'CAF', 76.0),
  ('Senegal',      'SEN', '🇸🇳', 'CAF', 74.0),
  ('Egypt',        'EGY', '🇪🇬', 'CAF', 73.0),
  ('Nigeria',      'NGA', '🇳🇬', 'CAF', 72.0),
  ('Algeria',      'ALG', '🇩🇿', 'CAF', 72.0),
  ('Tunisia',      'TUN', '🇹🇳', 'CAF', 70.0),
  ('Ivory Coast',  'CIV', '🇨🇮', 'CAF', 71.0),
  ('Ghana',        'GHA', '🇬🇭', 'CAF', 69.0),
  ('Cameroon',     'CMR', '🇨🇲', 'CAF', 69.0);

-- OFC (1) + remaining play-off slots filled via UEFA/AFC/CONCACAF (adjust totals above if spec updated).
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('New Zealand',  'NZL', '🇳🇿', 'OFC', 62.0);

-- Play-off winners (2) — placeholders using plausible qualifiers; revise when final draws are confirmed.
INSERT INTO team (name, code, flag_emoji, confederation, rating) VALUES
  ('Hungary',      'HUN', '🇭🇺', 'UEFA', 69.0),
  ('Türkiye',      'TUR', '🇹🇷', 'UEFA', 71.0);
```

**Note on totals:** 6 + 6 + 16 + 8 + 9 + 1 + 2 = 48. ✓ Confederation fields exactly match the `Confederation` enum values.

- [ ] **Step 4: Drop the existing DB file before rerunning tests**

Since Flyway does not re-apply V2 on an already-migrated schema and `ddl-auto: validate` caches the migration history, the easiest path during development is to wipe the local H2 DB.

Run: `rm -rf data/ && rm -rf backend/build/test-results/`
Expected: directories removed.

(For production flows we would use `flyway:repair` / proper immutable migrations; during early dev, wipe is faster.)

- [ ] **Step 5: Run the seed integration test**

Run: `./gradlew :backend:test --tests SeedDataIntegrationTest`
Expected: PASS (all three assertions).

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/resources/db/migration/V2__seed_teams.sql \
        backend/src/test/java/com/wcsim/persistence/SeedDataIntegrationTest.java
git commit -m "feat(backend): V2 seed — 48 WC 2026 qualified national teams"
```

---

## Task 9: `V3__seed_groups.sql` — 12 empty groups

**Files:**
- Create: `backend/src/main/resources/db/migration/V3__seed_groups.sql`
- Modify: `backend/src/test/java/com/wcsim/persistence/SeedDataIntegrationTest.java` (add one assertion)

- [ ] **Step 1: Extend the integration test (TDD)**

Append to `backend/src/test/java/com/wcsim/persistence/SeedDataIntegrationTest.java` inside the existing class:

```java
    @Test
    void seedsExactly12Groups() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM groups", Integer.class);
        assertThat(count).isEqualTo(12);
    }

    @Test
    void groupsAreNamedAThroughL() {
        java.util.List<String> names = jdbc.queryForList(
                "SELECT name FROM groups ORDER BY name", String.class);
        assertThat(names).containsExactly(
                "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L");
    }
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests SeedDataIntegrationTest`
Expected: FAIL — `groups` table is empty (V3 not applied). Also note that V2 requires a `tournament` row for the FK, but groups reference tournament — which we'll handle by having V3 seed the tournament row inline first (and V5 being a no-op on tournament? no — let's read §10 carefully).

Wait: §10 of the spec says migrations are V1 schema, V2 teams, V3 groups, V4 players (Plan 2), V5 tournament row. Groups reference tournament via `tournament_id` FK. So V3 cannot run before V5 seeds the tournament row.

**Decision:** move the singleton tournament row into V3 *before* groups (same migration, two statements), and leave V5 to handle any additional tournament setup if needed. Simpler: merge tournament row into V3, rename to `V3__seed_tournament_and_groups.sql`, and drop V5 from the plan for this phase.

Revised approach — rewrite this task's V3 to insert tournament first, then groups, and drop the V5 task.

- [ ] **Step 3: Write `V3__seed_tournament_and_groups.sql`**

Create `backend/src/main/resources/db/migration/V3__seed_tournament_and_groups.sql`:

```sql
-- Singleton tournament row (stage=SETUP; group draw happens on first backend boot, see §7 of spec).
INSERT INTO tournament (id, name, stage, tournament_version)
VALUES (1, 'FIFA World Cup 2026', 'SETUP', 1);

-- 12 empty groups, one per letter A–L. Teams assigned by the group-draw service (Plan 4).
INSERT INTO groups (name, tournament_id) VALUES
  ('A', 1), ('B', 1), ('C', 1), ('D', 1), ('E', 1), ('F', 1),
  ('G', 1), ('H', 1), ('I', 1), ('J', 1), ('K', 1), ('L', 1);
```

- [ ] **Step 4: Wipe DB and re-run tests**

Run: `rm -rf data/ && ./gradlew :backend:test --tests SeedDataIntegrationTest`
Expected: PASS (all 5 assertions).

- [ ] **Step 5: Add tournament-row assertion to the test**

Append to `SeedDataIntegrationTest`:

```java
    @Test
    void singletonTournamentRowExistsInSetupStage() {
        String stage = jdbc.queryForObject(
                "SELECT stage FROM tournament WHERE id = 1", String.class);
        assertThat(stage).isEqualTo("SETUP");

        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM tournament", Integer.class);
        assertThat(count).isEqualTo(1);
    }
```

- [ ] **Step 6: Re-run**

Run: `./gradlew :backend:test --tests SeedDataIntegrationTest`
Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/resources/db/migration/V3__seed_tournament_and_groups.sql \
        backend/src/test/java/com/wcsim/persistence/SeedDataIntegrationTest.java
git commit -m "feat(backend): V3 seed — singleton tournament row + 12 empty groups

Tournament row is inserted before groups to satisfy the groups.tournament_id
FK. Groups are empty (name only); team assignment happens in the group draw
service (Plan 4)."
```

**Note:** V4 slot remains reserved for the Plan-2 seeder output (players). Previous V5 plan is dropped — tournament row was folded into V3.

---

## Task 10: `Tournament` entity + repository

**Files:**
- Create: `backend/src/main/java/com/wcsim/domain/Tournament.java`
- Create: `backend/src/main/java/com/wcsim/persistence/TournamentRepository.java`
- Test: `backend/src/test/java/com/wcsim/persistence/TournamentRepositoryTest.java`

- [ ] **Step 1: Write the failing repository test**

Create `backend/src/test/java/com/wcsim/persistence/TournamentRepositoryTest.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.TournamentStage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class TournamentRepositoryTest {

    @Autowired
    private TournamentRepository repo;

    @Test
    void seededTournamentLoadsWithSetupStageAndVersion1() {
        Tournament t = repo.findById(1L).orElseThrow();
        assertThat(t.getName()).isEqualTo("FIFA World Cup 2026");
        assertThat(t.getStage()).isEqualTo(TournamentStage.SETUP);
        assertThat(t.getTournamentVersion()).isEqualTo(1);
        assertThat(t.getChampionTeamId()).isNull();
    }

    @Test
    void exactlyOneTournamentRowExists() {
        assertThat(repo.count()).isEqualTo(1);
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests TournamentRepositoryTest`
Expected: FAIL — `Tournament` class and `TournamentRepository` don't exist.

- [ ] **Step 3: Write `Tournament.java`**

Create `backend/src/main/java/com/wcsim/domain/Tournament.java`:

```java
package com.wcsim.domain;

import com.wcsim.domain.enums.TournamentStage;
import jakarta.persistence.*;

@Entity
@Table(name = "tournament")
public class Tournament {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TournamentStage stage;

    @Column(name = "champion_team_id")
    private Long championTeamId;

    @Column(name = "tournament_version", nullable = false)
    private int tournamentVersion = 1;

    protected Tournament() {}

    public Tournament(Long id, String name, TournamentStage stage, int tournamentVersion) {
        this.id = id;
        this.name = name;
        this.stage = stage;
        this.tournamentVersion = tournamentVersion;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public TournamentStage getStage() { return stage; }
    public Long getChampionTeamId() { return championTeamId; }
    public int getTournamentVersion() { return tournamentVersion; }

    public void setName(String name) { this.name = name; }
    public void setStage(TournamentStage stage) { this.stage = stage; }
    public void setChampionTeamId(Long championTeamId) { this.championTeamId = championTeamId; }
    public void setTournamentVersion(int v) { this.tournamentVersion = v; }
}
```

- [ ] **Step 4: Write `TournamentRepository.java`**

Create `backend/src/main/java/com/wcsim/persistence/TournamentRepository.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Tournament;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {
}
```

- [ ] **Step 5: Run; confirm passes**

Run: `./gradlew :backend:test --tests TournamentRepositoryTest`
Expected: PASS.

- [ ] **Step 6: Run full suite to ensure no regression**

Run: `./gradlew :backend:test`
Expected: PASS (all tests green).

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/java/com/wcsim/domain/Tournament.java \
        backend/src/main/java/com/wcsim/persistence/TournamentRepository.java \
        backend/src/test/java/com/wcsim/persistence/TournamentRepositoryTest.java
git commit -m "feat(backend): Tournament entity + repository"
```

---

## Task 11: `Team` entity + repository

**Files:**
- Create: `backend/src/main/java/com/wcsim/domain/Team.java`
- Create: `backend/src/main/java/com/wcsim/persistence/TeamRepository.java`
- Test: `backend/src/test/java/com/wcsim/persistence/TeamRepositoryTest.java`

- [ ] **Step 1: Write the failing test**

Create `backend/src/test/java/com/wcsim/persistence/TeamRepositoryTest.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Confederation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class TeamRepositoryTest {

    @Autowired
    private TeamRepository repo;

    @Test
    void loadsAll48SeededTeams() {
        assertThat(repo.count()).isEqualTo(48);
    }

    @Test
    void findByCodeReturnsBrazil() {
        Optional<Team> brazil = repo.findByCode("BRA");
        assertThat(brazil).isPresent();
        assertThat(brazil.get().getName()).isEqualTo("Brazil");
        assertThat(brazil.get().getConfederation()).isEqualTo(Confederation.CONMEBOL);
    }

    @Test
    void findByConfederationUefaReturns18Teams() {
        // 16 main UEFA qualifiers + 2 UEFA play-off winners (HUN, TUR) in V2 seed = 18
        List<Team> uefa = repo.findByConfederation(Confederation.UEFA);
        assertThat(uefa).hasSize(18);
    }

    @Test
    void allTeamsInitiallyHaveNoGroupAssigned() {
        List<Team> all = repo.findAll();
        assertThat(all).allSatisfy(t -> assertThat(t.getGroupId()).isNull());
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests TeamRepositoryTest`
Expected: FAIL.

- [ ] **Step 3: Write `Team.java`**

Create `backend/src/main/java/com/wcsim/domain/Team.java`:

```java
package com.wcsim.domain;

import com.wcsim.domain.enums.Confederation;
import jakarta.persistence.*;

@Entity
@Table(name = "team")
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true, length = 8)
    private String code;

    @Column(name = "flag_emoji", length = 16)
    private String flagEmoji;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Confederation confederation;

    @Column(name = "group_id")
    private Long groupId;

    private Double rating;

    protected Team() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public String getFlagEmoji() { return flagEmoji; }
    public Confederation getConfederation() { return confederation; }
    public Long getGroupId() { return groupId; }
    public Double getRating() { return rating; }

    public void setName(String name) { this.name = name; }
    public void setCode(String code) { this.code = code; }
    public void setFlagEmoji(String s) { this.flagEmoji = s; }
    public void setConfederation(Confederation c) { this.confederation = c; }
    public void setGroupId(Long g) { this.groupId = g; }
    public void setRating(Double r) { this.rating = r; }
}
```

- [ ] **Step 4: Write `TeamRepository.java`**

Create `backend/src/main/java/com/wcsim/persistence/TeamRepository.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Confederation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByCode(String code);

    List<Team> findByConfederation(Confederation confederation);

    List<Team> findByGroupId(Long groupId);
}
```

- [ ] **Step 5: Run; confirm passes**

Run: `./gradlew :backend:test --tests TeamRepositoryTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/wcsim/domain/Team.java \
        backend/src/main/java/com/wcsim/persistence/TeamRepository.java \
        backend/src/test/java/com/wcsim/persistence/TeamRepositoryTest.java
git commit -m "feat(backend): Team entity + repository with findByCode/Confederation"
```

---

## Task 12: `Group` entity + repository

**Files:**
- Create: `backend/src/main/java/com/wcsim/domain/Group.java`
- Create: `backend/src/main/java/com/wcsim/persistence/GroupRepository.java`
- Test: `backend/src/test/java/com/wcsim/persistence/GroupRepositoryTest.java`

- [ ] **Step 1: Write the failing test**

Create `backend/src/test/java/com/wcsim/persistence/GroupRepositoryTest.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Group;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class GroupRepositoryTest {

    @Autowired
    private GroupRepository repo;

    @Test
    void loadsAll12SeededGroups() {
        assertThat(repo.count()).isEqualTo(12);
    }

    @Test
    void findByNameReturnsGroupA() {
        Optional<Group> groupA = repo.findByName("A");
        assertThat(groupA).isPresent();
        assertThat(groupA.get().getTournamentId()).isEqualTo(1L);
    }

    @Test
    void groupsAreOrderedAThroughLByName() {
        List<Group> ordered = repo.findAllByOrderByNameAsc();
        assertThat(ordered).extracting(Group::getName)
                .containsExactly("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L");
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests GroupRepositoryTest`
Expected: FAIL.

- [ ] **Step 3: Write `Group.java`**

Create `backend/src/main/java/com/wcsim/domain/Group.java`:

```java
package com.wcsim.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "groups")
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 8, unique = true)
    private String name;

    @Column(name = "tournament_id", nullable = false)
    private Long tournamentId;

    protected Group() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public Long getTournamentId() { return tournamentId; }

    public void setName(String n) { this.name = n; }
    public void setTournamentId(Long t) { this.tournamentId = t; }
}
```

- [ ] **Step 4: Write `GroupRepository.java`**

Create `backend/src/main/java/com/wcsim/persistence/GroupRepository.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Group;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GroupRepository extends JpaRepository<Group, Long> {

    Optional<Group> findByName(String name);

    List<Group> findAllByOrderByNameAsc();
}
```

- [ ] **Step 5: Run; confirm passes**

Run: `./gradlew :backend:test --tests GroupRepositoryTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/wcsim/domain/Group.java \
        backend/src/main/java/com/wcsim/persistence/GroupRepository.java \
        backend/src/test/java/com/wcsim/persistence/GroupRepositoryTest.java
git commit -m "feat(backend): Group entity + repository"
```

---

## Task 13: `PlayerAttributesConverter` + `Player` entity + repository

**Files:**
- Create: `backend/src/main/java/com/wcsim/domain/PlayerAttributesConverter.java`
- Create: `backend/src/main/java/com/wcsim/domain/Player.java`
- Create: `backend/src/main/java/com/wcsim/persistence/PlayerRepository.java`
- Test: `backend/src/test/java/com/wcsim/persistence/PlayerRepositoryTest.java`

This is the most involved entity because of the JSON attributes map. We store `Map<String,Integer>` (attribute name → 1–20 rating) as a JSON string in a CLOB via a JPA `AttributeConverter`.

- [ ] **Step 1: Write the failing test**

Create `backend/src/test/java/com/wcsim/persistence/PlayerRepositoryTest.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Position;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional  // rolls back so state doesn't pollute other tests
class PlayerRepositoryTest {

    @Autowired
    private PlayerRepository repo;

    @Autowired
    private TeamRepository teamRepo;

    @Test
    void savesAndLoadsPlayerWithJsonAttributes() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();

        Player p = new Player();
        p.setTeamId(brazil.getId());
        p.setName("Test Player");
        p.setPosition(Position.ATT);
        p.setSubPosition("ST");
        p.setAge(25);
        p.setJerseyNumber(9);
        p.setAttributes(Map.of(
                "shooting", 18,
                "finishing", 17,
                "pace", 16,
                "passing", 14
        ));

        Player saved = repo.save(p);
        repo.flush();

        Optional<Player> loaded = repo.findById(saved.getId());
        assertThat(loaded).isPresent();
        assertThat(loaded.get().getName()).isEqualTo("Test Player");
        assertThat(loaded.get().getAttributes())
                .containsEntry("shooting", 18)
                .containsEntry("finishing", 17)
                .containsEntry("pace", 16)
                .containsEntry("passing", 14);
    }

    @Test
    void findByTeamIdReturnsEmptyListUntilPlayersAreSeeded() {
        // Plan 2 seeds ~1250 players via V4. For now, no players exist.
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        assertThat(repo.findByTeamId(brazil.getId())).isEmpty();
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests PlayerRepositoryTest`
Expected: FAIL.

- [ ] **Step 3: Write `PlayerAttributesConverter.java`**

Create `backend/src/main/java/com/wcsim/domain/PlayerAttributesConverter.java`:

```java
package com.wcsim.domain;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Map;

@Converter(autoApply = false)
public class PlayerAttributesConverter implements AttributeConverter<Map<String, Integer>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, Integer>> TYPE = new TypeReference<>() {};

    @Override
    public String convertToDatabaseColumn(Map<String, Integer> attributes) {
        if (attributes == null) {
            return "{}";
        }
        try {
            return MAPPER.writeValueAsString(attributes);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize player attributes", e);
        }
    }

    @Override
    public Map<String, Integer> convertToEntityAttribute(String dbValue) {
        if (dbValue == null || dbValue.isBlank()) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(dbValue, TYPE);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialize player attributes: " + dbValue, e);
        }
    }
}
```

- [ ] **Step 4: Write `Player.java`**

Create `backend/src/main/java/com/wcsim/domain/Player.java`:

```java
package com.wcsim.domain;

import com.wcsim.domain.enums.Position;
import jakarta.persistence.*;

import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "player")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Position position;

    @Column(name = "sub_position", length = 16)
    private String subPosition;

    @Column(nullable = false)
    private int age;

    @Column(name = "jersey_number")
    private Integer jerseyNumber;

    @Convert(converter = PlayerAttributesConverter.class)
    @Column(nullable = false, columnDefinition = "CLOB")
    private Map<String, Integer> attributes = new HashMap<>();

    @Column(name = "photo_url", length = 512)
    private String photoUrl;

    public Player() {}

    public Long getId() { return id; }
    public Long getTeamId() { return teamId; }
    public String getName() { return name; }
    public Position getPosition() { return position; }
    public String getSubPosition() { return subPosition; }
    public int getAge() { return age; }
    public Integer getJerseyNumber() { return jerseyNumber; }
    public Map<String, Integer> getAttributes() { return attributes; }
    public String getPhotoUrl() { return photoUrl; }

    public void setTeamId(Long t) { this.teamId = t; }
    public void setName(String n) { this.name = n; }
    public void setPosition(Position p) { this.position = p; }
    public void setSubPosition(String s) { this.subPosition = s; }
    public void setAge(int a) { this.age = a; }
    public void setJerseyNumber(Integer j) { this.jerseyNumber = j; }
    public void setAttributes(Map<String, Integer> a) { this.attributes = a; }
    public void setPhotoUrl(String p) { this.photoUrl = p; }
}
```

- [ ] **Step 5: Write `PlayerRepository.java`**

Create `backend/src/main/java/com/wcsim/persistence/PlayerRepository.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Player;
import com.wcsim.domain.enums.Position;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    List<Player> findByTeamId(Long teamId);

    List<Player> findByTeamIdAndPosition(Long teamId, Position position);
}
```

- [ ] **Step 6: Run; confirm passes**

Run: `./gradlew :backend:test --tests PlayerRepositoryTest`
Expected: PASS.

- [ ] **Step 7: Run the full suite**

Run: `./gradlew :backend:test`
Expected: PASS.

- [ ] **Step 8: Commit**

```bash
git add backend/src/main/java/com/wcsim/domain/Player.java \
        backend/src/main/java/com/wcsim/domain/PlayerAttributesConverter.java \
        backend/src/main/java/com/wcsim/persistence/PlayerRepository.java \
        backend/src/test/java/com/wcsim/persistence/PlayerRepositoryTest.java
git commit -m "feat(backend): Player entity with JSON attributes + repository"
```

---

## Task 14: `Match` entity + repository

**Files:**
- Create: `backend/src/main/java/com/wcsim/domain/Match.java`
- Create: `backend/src/main/java/com/wcsim/persistence/MatchRepository.java`
- Test: `backend/src/test/java/com/wcsim/persistence/MatchRepositoryTest.java`

- [ ] **Step 1: Write the failing test**

Create `backend/src/test/java/com/wcsim/persistence/MatchRepositoryTest.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class MatchRepositoryTest {

    @Autowired private MatchRepository repo;
    @Autowired private TeamRepository teamRepo;

    @Test
    void savesGroupMatchWithBothTeams() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(brazil.getId());
        m.setAwayTeamId(france.getId());
        m.setMatchday(1);
        m.setKickoffOrder(1);
        m.setStatus(MatchStatus.PENDING);

        Match saved = repo.save(m);
        repo.flush();

        Match loaded = repo.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getStage()).isEqualTo(MatchStage.GROUP);
        assertThat(loaded.getStatus()).isEqualTo(MatchStatus.PENDING);
        assertThat(loaded.getHomeTeamId()).isEqualTo(brazil.getId());
        assertThat(loaded.getAwayTeamId()).isEqualTo(france.getId());
        assertThat(loaded.getHomeScore()).isNull();
        assertThat(loaded.getAwayScore()).isNull();
    }

    @Test
    void savesKnockoutMatchWithSourceReferences() {
        // Knockout match with unresolved teams (source strings only).
        Match m = new Match();
        m.setStage(MatchStage.QF);
        m.setHomeSource("Winner of M89");
        m.setAwaySource("Winner of M90");
        m.setKickoffOrder(97);
        m.setStatus(MatchStatus.PENDING);

        Match saved = repo.save(m);
        repo.flush();

        Match loaded = repo.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getHomeTeamId()).isNull();
        assertThat(loaded.getAwayTeamId()).isNull();
        assertThat(loaded.getHomeSource()).isEqualTo("Winner of M89");
        assertThat(loaded.getAwaySource()).isEqualTo("Winner of M90");
    }

    @Test
    void findByStageAndStatusFiltersCorrectly() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match pending = new Match();
        pending.setStage(MatchStage.GROUP);
        pending.setHomeTeamId(brazil.getId());
        pending.setAwayTeamId(france.getId());
        pending.setMatchday(1);
        pending.setKickoffOrder(10);
        pending.setStatus(MatchStatus.PENDING);
        repo.save(pending);

        Match completed = new Match();
        completed.setStage(MatchStage.GROUP);
        completed.setHomeTeamId(brazil.getId());
        completed.setAwayTeamId(france.getId());
        completed.setMatchday(1);
        completed.setKickoffOrder(11);
        completed.setStatus(MatchStatus.COMPLETED);
        completed.setHomeScore(2);
        completed.setAwayScore(1);
        repo.save(completed);
        repo.flush();

        List<Match> groupPending = repo.findByStageAndStatus(MatchStage.GROUP, MatchStatus.PENDING);
        assertThat(groupPending).extracting(Match::getKickoffOrder).contains(10).doesNotContain(11);
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests MatchRepositoryTest`
Expected: FAIL.

- [ ] **Step 3: Write `Match.java`**

Create `backend/src/main/java/com/wcsim/domain/Match.java`:

```java
package com.wcsim.domain;

import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MatchStage stage;

    @Column(name = "home_team_id")
    private Long homeTeamId;

    @Column(name = "away_team_id")
    private Long awayTeamId;

    @Column(name = "home_source", length = 128)
    private String homeSource;

    @Column(name = "away_source", length = 128)
    private String awaySource;

    private Integer matchday;

    @Column(name = "group_id")
    private Long groupId;

    @Column(name = "kickoff_order", nullable = false)
    private int kickoffOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MatchStatus status;

    @Column(name = "home_score")
    private Integer homeScore;

    @Column(name = "away_score")
    private Integer awayScore;

    @Column(name = "played_at")
    private Instant playedAt;

    public Match() {}

    public Long getId() { return id; }
    public MatchStage getStage() { return stage; }
    public Long getHomeTeamId() { return homeTeamId; }
    public Long getAwayTeamId() { return awayTeamId; }
    public String getHomeSource() { return homeSource; }
    public String getAwaySource() { return awaySource; }
    public Integer getMatchday() { return matchday; }
    public Long getGroupId() { return groupId; }
    public int getKickoffOrder() { return kickoffOrder; }
    public MatchStatus getStatus() { return status; }
    public Integer getHomeScore() { return homeScore; }
    public Integer getAwayScore() { return awayScore; }
    public Instant getPlayedAt() { return playedAt; }

    public void setStage(MatchStage s) { this.stage = s; }
    public void setHomeTeamId(Long h) { this.homeTeamId = h; }
    public void setAwayTeamId(Long a) { this.awayTeamId = a; }
    public void setHomeSource(String s) { this.homeSource = s; }
    public void setAwaySource(String s) { this.awaySource = s; }
    public void setMatchday(Integer m) { this.matchday = m; }
    public void setGroupId(Long g) { this.groupId = g; }
    public void setKickoffOrder(int k) { this.kickoffOrder = k; }
    public void setStatus(MatchStatus s) { this.status = s; }
    public void setHomeScore(Integer h) { this.homeScore = h; }
    public void setAwayScore(Integer a) { this.awayScore = a; }
    public void setPlayedAt(Instant p) { this.playedAt = p; }
}
```

- [ ] **Step 4: Write `MatchRepository.java`**

Create `backend/src/main/java/com/wcsim/persistence/MatchRepository.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findByStage(MatchStage stage);

    List<Match> findByStatus(MatchStatus status);

    List<Match> findByStageAndStatus(MatchStage stage, MatchStatus status);

    List<Match> findByStageAndMatchdayAndStatus(MatchStage stage, Integer matchday, MatchStatus status);

    List<Match> findByGroupId(Long groupId);
}
```

- [ ] **Step 5: Run; confirm passes**

Run: `./gradlew :backend:test --tests MatchRepositoryTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/wcsim/domain/Match.java \
        backend/src/main/java/com/wcsim/persistence/MatchRepository.java \
        backend/src/test/java/com/wcsim/persistence/MatchRepositoryTest.java
git commit -m "feat(backend): Match entity + repository with stage/status queries"
```

---

## Task 15: `MatchEvent` entity + repository

**Files:**
- Create: `backend/src/main/java/com/wcsim/domain/MatchEvent.java`
- Create: `backend/src/main/java/com/wcsim/persistence/MatchEventRepository.java`
- Test: `backend/src/test/java/com/wcsim/persistence/MatchEventRepositoryTest.java`

- [ ] **Step 1: Write the failing test**

Create `backend/src/test/java/com/wcsim/persistence/MatchEventRepositoryTest.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class MatchEventRepositoryTest {

    @Autowired private MatchEventRepository eventRepo;
    @Autowired private MatchRepository matchRepo;
    @Autowired private TeamRepository teamRepo;

    @Test
    void savesAndLoadsGoalEvent() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(brazil.getId());
        m.setAwayTeamId(france.getId());
        m.setMatchday(1);
        m.setKickoffOrder(1);
        m.setStatus(MatchStatus.COMPLETED);
        m = matchRepo.save(m);

        MatchEvent goal = new MatchEvent();
        goal.setMatchId(m.getId());
        goal.setMinute(34);
        goal.setType(EventType.GOAL);
        goal.setTeamId(brazil.getId());
        goal.setDescription("Test Scorer finishes from the box");

        MatchEvent saved = eventRepo.save(goal);
        eventRepo.flush();

        MatchEvent loaded = eventRepo.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getType()).isEqualTo(EventType.GOAL);
        assertThat(loaded.getMinute()).isEqualTo(34);
        assertThat(loaded.getTeamId()).isEqualTo(brazil.getId());
    }

    @Test
    void findByMatchIdOrderByMinuteReturnsChronologically() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(brazil.getId());
        m.setAwayTeamId(france.getId());
        m.setMatchday(1);
        m.setKickoffOrder(1);
        m.setStatus(MatchStatus.COMPLETED);
        m = matchRepo.save(m);

        for (int min : new int[]{67, 12, 1, 45}) {
            MatchEvent e = new MatchEvent();
            e.setMatchId(m.getId());
            e.setMinute(min);
            e.setType(EventType.GOAL);
            e.setTeamId(brazil.getId());
            eventRepo.save(e);
        }
        eventRepo.flush();

        List<MatchEvent> events = eventRepo.findByMatchIdOrderByMinuteAsc(m.getId());
        assertThat(events).extracting(MatchEvent::getMinute)
                .containsExactly(1, 12, 45, 67);
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests MatchEventRepositoryTest`
Expected: FAIL.

- [ ] **Step 3: Write `MatchEvent.java`**

Create `backend/src/main/java/com/wcsim/domain/MatchEvent.java`:

```java
package com.wcsim.domain;

import com.wcsim.domain.enums.EventType;
import jakarta.persistence.*;

@Entity
@Table(name = "match_event")
public class MatchEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private Long matchId;

    @Column(name = "match_minute", nullable = false)
    private int minute;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private EventType type;

    @Column(name = "primary_player_id")
    private Long primaryPlayerId;

    @Column(name = "secondary_player_id")
    private Long secondaryPlayerId;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(length = 512)
    private String description;

    public MatchEvent() {}

    public Long getId() { return id; }
    public Long getMatchId() { return matchId; }
    public int getMinute() { return minute; }
    public EventType getType() { return type; }
    public Long getPrimaryPlayerId() { return primaryPlayerId; }
    public Long getSecondaryPlayerId() { return secondaryPlayerId; }
    public Long getTeamId() { return teamId; }
    public String getDescription() { return description; }

    public void setMatchId(Long m) { this.matchId = m; }
    public void setMinute(int m) { this.minute = m; }
    public void setType(EventType t) { this.type = t; }
    public void setPrimaryPlayerId(Long p) { this.primaryPlayerId = p; }
    public void setSecondaryPlayerId(Long s) { this.secondaryPlayerId = s; }
    public void setTeamId(Long t) { this.teamId = t; }
    public void setDescription(String d) { this.description = d; }
}
```

- [ ] **Step 4: Write `MatchEventRepository.java`**

Create `backend/src/main/java/com/wcsim/persistence/MatchEventRepository.java`:

```java
package com.wcsim.persistence;

import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.enums.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface MatchEventRepository extends JpaRepository<MatchEvent, Long> {

    List<MatchEvent> findByMatchIdOrderByMinuteAsc(Long matchId);

    List<MatchEvent> findByMatchIdAndType(Long matchId, EventType type);

    @Transactional
    void deleteByMatchId(Long matchId);
}
```

- [ ] **Step 5: Run; confirm passes**

Run: `./gradlew :backend:test --tests MatchEventRepositoryTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/wcsim/domain/MatchEvent.java \
        backend/src/main/java/com/wcsim/persistence/MatchEventRepository.java \
        backend/src/test/java/com/wcsim/persistence/MatchEventRepositoryTest.java
git commit -m "feat(backend): MatchEvent entity + repository with chrono queries"
```

---

## Task 16: `Makefile` convenience targets

**Files:**
- Create: `Makefile`

- [ ] **Step 1: Write `Makefile`**

Create `Makefile` at the repo root:

```makefile
.PHONY: dev test clean test-backend build-backend wipe-db

# Run the backend in watch mode for now — frontend added in Plan 6.
dev: test-backend
	@echo "Backend dev server starting on :8080 (Ctrl-C to stop)"
	./gradlew :backend:bootRun

# Run all tests
test: test-backend

test-backend:
	./gradlew :backend:test

# Build the backend JAR
build-backend:
	./gradlew :backend:bootJar

# Wipe the local H2 database file (when migrations change during dev)
wipe-db:
	rm -rf data/

clean:
	./gradlew clean
	rm -rf data/
```

- [ ] **Step 2: Verify `make test` runs**

Run: `make test`
Expected: all backend tests pass (green).

- [ ] **Step 3: Verify `make wipe-db` works**

Run: `make wipe-db`
Expected: no error; `data/` directory is removed.

- [ ] **Step 4: Commit**

```bash
git add Makefile
git commit -m "chore: add Makefile (dev / test / build-backend / wipe-db)"
```

---

## Task 17: Top-level `README.md`

**Files:**
- Create: `README.md`

- [ ] **Step 1: Write `README.md`**

Create `README.md` at the repo root:

````markdown
# wcsim — FIFA World Cup 2026 Simulator

A single-user desktop web application that simulates the entire 2026 World Cup — group stage, knockouts, player-level events — with a broadcast-style UI.

## Status

Under active development. See [`docs/superpowers/specs/`](docs/superpowers/specs/) for the full design and [`docs/superpowers/plans/`](docs/superpowers/plans/) for implementation plans.

## Stack

- **Backend:** Java 21, Spring Boot 3, H2 file-mode, Flyway, JPA, WebSocket (raw)
- **Seeder:** Playwright-Java (scrapes FM-community site once; output committed)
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
seeder/     Playwright-Java CLI that scrapes FM 2026 player attributes (Plan 2)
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
````

- [ ] **Step 2: Verify renders well**

Run: `cat README.md | head -40`
Expected: clean markdown, no broken syntax.

- [ ] **Step 3: Commit**

```bash
git add README.md
git commit -m "docs: add top-level README"
```

---

## Task 18: End-to-end integration smoke test

**Files:**
- Create: `backend/src/test/java/com/wcsim/FoundationSmokeTest.java`

Goal: a single test that exercises the whole foundation: app boots, migrations apply, all 6 repositories are wired and return expected seed counts. If this test passes on a fresh checkout, Plan 1 is verified.

- [ ] **Step 1: Write the smoke test**

Create `backend/src/test/java/com/wcsim/FoundationSmokeTest.java`:

```java
package com.wcsim;

import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.TournamentStage;
import com.wcsim.persistence.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FoundationSmokeTest {

    @Autowired private TournamentRepository tournamentRepo;
    @Autowired private TeamRepository teamRepo;
    @Autowired private GroupRepository groupRepo;
    @Autowired private PlayerRepository playerRepo;
    @Autowired private MatchRepository matchRepo;
    @Autowired private MatchEventRepository eventRepo;

    @Test
    void allSixRepositoriesAreWired() {
        assertThat(tournamentRepo).isNotNull();
        assertThat(teamRepo).isNotNull();
        assertThat(groupRepo).isNotNull();
        assertThat(playerRepo).isNotNull();
        assertThat(matchRepo).isNotNull();
        assertThat(eventRepo).isNotNull();
    }

    @Test
    void seedDataMatchesExpectedFoundationState() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        assertThat(t.getStage()).isEqualTo(TournamentStage.SETUP);
        assertThat(t.getTournamentVersion()).isEqualTo(1);

        assertThat(teamRepo.count()).isEqualTo(48);
        assertThat(groupRepo.count()).isEqualTo(12);

        // Plan 2 will populate these, but Plan 1 leaves them empty.
        assertThat(playerRepo.count()).isEqualTo(0);
        assertThat(matchRepo.count()).isEqualTo(0);
        assertThat(eventRepo.count()).isEqualTo(0);
    }
}
```

- [ ] **Step 2: Run the smoke test**

Run: `./gradlew :backend:test --tests FoundationSmokeTest`
Expected: PASS.

- [ ] **Step 3: Run the whole suite one more time**

Run: `make wipe-db && make test`
Expected: PASS — all ~20+ tests green.

- [ ] **Step 4: Commit**

```bash
git add backend/src/test/java/com/wcsim/FoundationSmokeTest.java
git commit -m "test(backend): foundation smoke — all repos wired, seed counts correct"
```

---

## Task 19: Final verification & handoff

**Files:** none — this is a verification task.

- [ ] **Step 1: Fresh-clone simulation**

Run:
```bash
make clean && ls data/ 2>/dev/null || echo "data/ gone — good"
make test
```

Expected: tests pass from scratch. No cached state in `data/`.

- [ ] **Step 2: Check git log is clean and linear**

Run: `git log --oneline`
Expected: a clean series of focused commits starting from the design spec commits and ending with the foundation smoke test. No fix-up commits, no "WIP".

- [ ] **Step 3: Boot the app interactively**

Run (in one terminal): `make dev`
Expected: logs show "Started WcsimApplication", Flyway applied V1/V2/V3, Tomcat on port 8080.

In another terminal: `curl -s http://localhost:8080/api/health | jq .`
Expected: `{"status":"UP"}`.

- [ ] **Step 4: Stop the app** (Ctrl-C in the `make dev` terminal). No commit — this was runtime verification only.

- [ ] **Step 5: Verify you can resume from this state in the next plan**

- `data/wcsim.mv.db` persists across boots.
- All 6 repositories are exposed.
- Player table is ready for the Plan 2 seeder (V4 slot reserved).
- Match and MatchEvent tables are ready for the Plan 3 engine.

**Plan 1 is complete when all 19 tasks are checked off and `make test` passes cleanly on a fresh checkout.**

---

## What's Next

Plan 2 (Seeder) picks up here: it adds `:seeder` as a Gradle module, builds a Playwright-Java CLI that scrapes FMInside for the 48 teams' WC 2026 squads, and generates `V4__seed_players.sql`. Plan 3 (Match Engine) then consumes the seeded players to compute team ratings and simulate matches.
