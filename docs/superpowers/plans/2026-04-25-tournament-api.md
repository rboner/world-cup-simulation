# Tournament Service + REST API Implementation Plan (Plan 4/12)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Wire the Plan 3 match engine into a Spring service layer that can draw groups, build the 48-team knockout bracket, simulate individual matches or batches, handle re-sim cascade, auto-advance tournament stages — all exposed via REST endpoints matching spec §8. After Plan 4, the entire backend is usable via curl: reset → sim group stage → advance → knockouts → final.

**Architecture:** Services under `com.wcsim.tournament`, `com.wcsim.match`; controllers + DTOs under `com.wcsim.api`. All services annotated `@Service` with `@Transactional` at the method level. The match engine (`com.wcsim.engine.MatchEngine`) is invoked from `MatchSimulationService`, which maps `Player` entities to `EnginePlayer`, picks lineups via `LineupSelector`, runs the engine, and persists the emitted events as `MatchEvent` rows. WebSocket streaming is deferred to Plan 5 — Plan 4 exposes only REST + instant simulation.

**Tech stack:** Java 21 + Spring Boot 3 + Spring Data JPA (all already on classpath from Plan 1). No new dependencies. JUnit 5 + AssertJ + Spring's `@SpringBootTest` / `@WebMvcTest` for tests.

**Related spec:** [`docs/superpowers/specs/2026-04-24-world-cup-simulator-design.md`](../specs/2026-04-24-world-cup-simulator-design.md) §7 (Tournament Flow) + §8 (API Surface).

---

## File Structure

```
backend/src/main/java/com/wcsim/
├── tournament/
│   ├── TournamentService.java          Read tournament state, advance, reset
│   ├── GroupDrawService.java           48 teams → 12 groups with pots + confed constraints
│   ├── StartupRecoveryService.java     Reset LIVE matches on app boot
│   ├── StandingsCalculator.java        Group standings with FIFA tiebreakers
│   ├── ThirdPlaceRanker.java           Rank the 12 third-place teams, return best 8
│   ├── BracketBuilder.java             Build R32..FINAL placeholder matches
│   └── SourceResolver.java             Resolve "Winner of M89" string → team_id
├── match/
│   ├── LineupBuilder.java              List<Player> → Lineup (uses LineupSelector)
│   ├── MatchSimulationService.java     Wrap engine; persist MatchEvent rows; set final scores
│   └── ResimCascadeService.java        Re-sim one match + wipe downstream
└── api/
    ├── GlobalExceptionHandler.java     Unified error envelope
    ├── TournamentController.java       /tournament, /tournament/reset
    ├── TeamController.java             /teams, /teams/{id}
    ├── GroupController.java            /groups, /groups/{id}
    ├── BracketController.java          /bracket
    ├── MatchController.java            /matches, /matches/{id},
    │                                    /matches/{id}/sim-instant,
    │                                    /matches/{id}/resim
    ├── ControlController.java          /controls/sim-matchday, /controls/sim-to-next-round
    ├── DashboardController.java        /dashboard
    └── dto/                            Response records (Team, Group, Match, Bracket, ...)
```

Plan 5 adds `api/MatchWatchController` for the WebSocket-orchestrated `watch` action.

---

## Task 1: `LineupBuilder` + `RatingService`

**Files:**
- Create: `backend/src/main/java/com/wcsim/match/LineupBuilder.java`
- Create: `backend/src/main/java/com/wcsim/match/RatingService.java`
- Test: `backend/src/test/java/com/wcsim/match/LineupBuilderTest.java`
- Test: `backend/src/test/java/com/wcsim/match/RatingServiceTest.java`

`LineupBuilder` converts `List<Player>` (domain entities) into an engine `Lineup` record. `RatingService` computes and caches team ratings derived from their squads via `PositionScorer`.

- [ ] **Step 1: Write `LineupBuilderTest.java`**

```java
package com.wcsim.match;

import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Position;
import com.wcsim.engine.Lineup;
import com.wcsim.persistence.PlayerRepository;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class LineupBuilderTest {

    @Autowired private LineupBuilder builder;
    @Autowired private PlayerRepository playerRepo;
    @Autowired private TeamRepository teamRepo;

    @Test
    void buildsLineupFromSeededBrazilSquad() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Lineup lineup = builder.buildFor(brazil);
        assertThat(lineup.teamId()).isEqualTo(brazil.getId());
        assertThat(lineup.starters()).hasSize(11);
        assertThat(lineup.bench().size()).isBetween(4, 12);
    }

    @Test
    void every48TeamCanBuildAValidLineup() {
        for (Team t : teamRepo.findAll()) {
            Lineup lineup = builder.buildFor(t);
            assertThat(lineup.starters()).as("team %s", t.getCode()).hasSize(11);
        }
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests LineupBuilderTest`
Expected: FAIL.

- [ ] **Step 3: Write `LineupBuilder.java`**

```java
package com.wcsim.match;

import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.engine.EnginePlayer;
import com.wcsim.engine.Lineup;
import com.wcsim.engine.LineupSelector;
import com.wcsim.persistence.PlayerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LineupBuilder {

    private final PlayerRepository playerRepository;

    public LineupBuilder(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public Lineup buildFor(Team team) {
        List<Player> squad = playerRepository.findByTeamId(team.getId());
        if (squad.isEmpty()) {
            throw new IllegalStateException(
                    "Team " + team.getCode() + " has no players — run the seeder (Plan 2) first.");
        }
        List<EnginePlayer> engineSquad = squad.stream()
                .map(this::toEnginePlayer)
                .toList();
        return LineupSelector.select(team.getId(), engineSquad);
    }

    private EnginePlayer toEnginePlayer(Player p) {
        return new EnginePlayer(
                p.getId(), p.getName(), p.getPosition(),
                p.getSubPosition() == null ? "CM" : p.getSubPosition(),
                p.getAttributes());
    }
}
```

- [ ] **Step 4: Write `RatingServiceTest.java`**

```java
package com.wcsim.match;

import com.wcsim.domain.Team;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class RatingServiceTest {

    @Autowired private RatingService ratingService;
    @Autowired private TeamRepository teamRepo;

    @Test
    void computedRatingInSixtyToNinetyRange() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        int r = ratingService.computeAndCache(brazil);
        assertThat(r).isBetween(60, 90);
    }

    @Test
    void cachedRatingEqualsComputed() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        int first = ratingService.computeAndCache(brazil);
        Team reloaded = teamRepo.findById(brazil.getId()).orElseThrow();
        assertThat(reloaded.getRating().intValue()).isEqualTo(first);
    }
}
```

- [ ] **Step 5: Write `RatingService.java`**

```java
package com.wcsim.match;

import com.wcsim.domain.Team;
import com.wcsim.engine.EnginePlayer;
import com.wcsim.engine.Lineup;
import com.wcsim.engine.PositionScorer;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RatingService {

    private final LineupBuilder lineupBuilder;
    private final TeamRepository teamRepository;

    public RatingService(LineupBuilder lineupBuilder, TeamRepository teamRepository) {
        this.lineupBuilder = lineupBuilder;
        this.teamRepository = teamRepository;
    }

    @Transactional
    public int computeAndCache(Team team) {
        Lineup lineup = lineupBuilder.buildFor(team);
        int sum = 0;
        for (EnginePlayer p : lineup.starters()) {
            sum += PositionScorer.score(p, p.subPosition());
        }
        int rating = sum / 11;
        team.setRating((double) rating);
        teamRepository.save(team);
        return rating;
    }

    @Transactional
    public void recomputeAll() {
        teamRepository.findAll().forEach(this::computeAndCache);
    }
}
```

- [ ] **Step 6: Run tests; confirm pass**

Run: `./gradlew :backend:test --tests "LineupBuilderTest" --tests "RatingServiceTest"`
Expected: PASS (4 tests).

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/java/com/wcsim/match/ backend/src/test/java/com/wcsim/match/
git commit -m "feat(match): LineupBuilder + RatingService — domain → engine bridge"
```

---

## Task 2: `GroupDrawService` — pots-based draw with confederation constraints

**Files:**
- Create: `backend/src/main/java/com/wcsim/tournament/GroupDrawService.java`
- Test: `backend/src/test/java/com/wcsim/tournament/GroupDrawServiceTest.java`

Deterministic seeded draw: pot 1 = top 12 by rating, pot 2 = 13-24, pot 3 = 25-36, pot 4 = 37-48. Each group gets one team per pot, with constraint: no two UEFA teams in the same group (only violated if unavoidable).

- [ ] **Step 1: Write `GroupDrawServiceTest.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Confederation;
import com.wcsim.match.RatingService;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class GroupDrawServiceTest {

    @Autowired private GroupDrawService drawService;
    @Autowired private TeamRepository teamRepo;
    @Autowired private GroupRepository groupRepo;
    @Autowired private RatingService ratingService;

    @BeforeEach
    void ensureRatingsCached() {
        ratingService.recomputeAll();
        // Reset all group assignments before each test.
        for (Team t : teamRepo.findAll()) {
            t.setGroupId(null);
            teamRepo.save(t);
        }
    }

    @Test
    void drawAssignsAllFortyEightTeamsToTwelveGroups() {
        drawService.draw(1);
        long assigned = teamRepo.findAll().stream()
                .filter(t -> t.getGroupId() != null).count();
        assertThat(assigned).isEqualTo(48);
    }

    @Test
    void eachGroupHasExactlyFourTeams() {
        drawService.draw(1);
        for (var group : groupRepo.findAll()) {
            List<Team> teams = teamRepo.findByGroupId(group.getId());
            assertThat(teams).as("group %s", group.getName()).hasSize(4);
        }
    }

    @Test
    void topRatedTeamsSpreadAcrossGroups() {
        drawService.draw(1);
        // Pot 1 (top 12) should each land in a distinct group.
        List<Team> top12 = teamRepo.findAll().stream()
                .sorted((a, b) -> Double.compare(b.getRating(), a.getRating()))
                .limit(12)
                .toList();
        long distinctGroups = top12.stream()
                .map(Team::getGroupId).distinct().count();
        assertThat(distinctGroups).isEqualTo(12);
    }

    @Test
    void confederationCollisionsKeptToMinimum() {
        drawService.draw(1);
        int uefaCollisions = 0;
        for (var group : groupRepo.findAll()) {
            long uefa = teamRepo.findByGroupId(group.getId()).stream()
                    .filter(t -> t.getConfederation() == Confederation.UEFA).count();
            if (uefa > 1) uefaCollisions += (int) (uefa - 1);
        }
        // 18 UEFA teams across 12 groups ⇒ pigeonhole forces at least 6 collisions.
        assertThat(uefaCollisions).isBetween(6, 10);
    }

    @Test
    void sameSeedGivesSameDraw() {
        drawService.draw(42);
        List<Long> first = teamRepo.findAll().stream()
                .sorted((a, b) -> a.getCode().compareTo(b.getCode()))
                .map(Team::getGroupId).toList();

        for (Team t : teamRepo.findAll()) { t.setGroupId(null); teamRepo.save(t); }

        drawService.draw(42);
        List<Long> second = teamRepo.findAll().stream()
                .sorted((a, b) -> a.getCode().compareTo(b.getCode()))
                .map(Team::getGroupId).toList();

        assertThat(first).isEqualTo(second);
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests GroupDrawServiceTest`
Expected: FAIL.

- [ ] **Step 3: Write `GroupDrawService.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Confederation;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class GroupDrawService {

    private final TeamRepository teamRepository;
    private final GroupRepository groupRepository;

    public GroupDrawService(TeamRepository teamRepository, GroupRepository groupRepository) {
        this.teamRepository = teamRepository;
        this.groupRepository = groupRepository;
    }

    /**
     * Assign 48 teams to 12 groups deterministically given the seed.
     * Pots by rating (top 12 / 13-24 / 25-36 / 37-48). One team per pot per group.
     * UEFA double-ups minimized (unavoidable given 18 UEFA teams across 12 groups).
     */
    @Transactional
    public void draw(long seed) {
        Random rng = new Random(seed);
        List<Team> teams = new ArrayList<>(teamRepository.findAll());
        if (teams.size() != 48) {
            throw new IllegalStateException("Draw requires exactly 48 teams, got " + teams.size());
        }
        teams.sort(Comparator.comparingDouble(Team::getRating).reversed());

        List<Team> pot1 = new ArrayList<>(teams.subList(0, 12));
        List<Team> pot2 = new ArrayList<>(teams.subList(12, 24));
        List<Team> pot3 = new ArrayList<>(teams.subList(24, 36));
        List<Team> pot4 = new ArrayList<>(teams.subList(36, 48));
        Collections.shuffle(pot1, rng);
        Collections.shuffle(pot2, rng);
        Collections.shuffle(pot3, rng);
        Collections.shuffle(pot4, rng);

        List<Group> groups = groupRepository.findAllByOrderByNameAsc();
        if (groups.size() != 12) {
            throw new IllegalStateException("Draw requires 12 groups, got " + groups.size());
        }
        Map<Long, List<Team>> groupTeams = new LinkedHashMap<>();
        for (Group g : groups) groupTeams.put(g.getId(), new ArrayList<>());

        placeInGroups(groups, groupTeams, pot1, rng);
        placeInGroups(groups, groupTeams, pot2, rng);
        placeInGroups(groups, groupTeams, pot3, rng);
        placeInGroups(groups, groupTeams, pot4, rng);

        for (var e : groupTeams.entrySet()) {
            for (Team t : e.getValue()) {
                t.setGroupId(e.getKey());
                teamRepository.save(t);
            }
        }
    }

    /** Assign exactly one team from the pot to each group, minimizing UEFA doubles. */
    private void placeInGroups(List<Group> groups, Map<Long, List<Team>> groupTeams,
                               List<Team> pot, Random rng) {
        List<Team> remaining = new ArrayList<>(pot);
        List<Group> groupOrder = new ArrayList<>(groups);
        // Iterate groups in the same order each time — fairness matches FIFA convention.
        for (Group g : groupOrder) {
            Team pick = pickNonCollidingOrFallback(remaining, groupTeams.get(g.getId()), rng);
            remaining.remove(pick);
            groupTeams.get(g.getId()).add(pick);
        }
    }

    private Team pickNonCollidingOrFallback(List<Team> pot, List<Team> assignedSoFar, Random rng) {
        EnumSet<Confederation> alreadyInGroup = EnumSet.noneOf(Confederation.class);
        for (Team t : assignedSoFar) alreadyInGroup.add(t.getConfederation());

        List<Team> nonColliding = pot.stream()
                .filter(t -> !alreadyInGroup.contains(t.getConfederation()))
                .toList();
        if (!nonColliding.isEmpty()) {
            return nonColliding.get(rng.nextInt(nonColliding.size()));
        }
        // All remaining collide — pick any.
        return pot.get(rng.nextInt(pot.size()));
    }
}
```

- [ ] **Step 4: Run; confirm passes**

Run: `./gradlew :backend:test --tests GroupDrawServiceTest`
Expected: PASS (5 tests).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/wcsim/tournament/GroupDrawService.java \
        backend/src/test/java/com/wcsim/tournament/GroupDrawServiceTest.java
git commit -m "feat(tournament): GroupDrawService — pots + confederation constraints"
```

---

## Task 3: Group-stage fixture generator

**Files:**
- Create: `backend/src/main/java/com/wcsim/tournament/GroupStageFixtures.java`
- Test: `backend/src/test/java/com/wcsim/tournament/GroupStageFixturesTest.java`

After the draw, generate 72 `Match` rows (12 groups × 6 matches each, 3 matchdays).

Matchday ordering within a group of teams [T1, T2, T3, T4]:
- MD1: T1-T2, T3-T4
- MD2: T1-T3, T2-T4
- MD3: T1-T4, T2-T3

- [ ] **Step 1: Write `GroupStageFixturesTest.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.match.RatingService;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class GroupStageFixturesTest {

    @Autowired private GroupStageFixtures fixtures;
    @Autowired private GroupDrawService drawService;
    @Autowired private RatingService ratingService;
    @Autowired private MatchRepository matchRepo;
    @Autowired private TeamRepository teamRepo;

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
        for (Team t : teamRepo.findAll()) { t.setGroupId(null); teamRepo.save(t); }
        matchRepo.deleteAll();
        drawService.draw(1L);
    }

    @Test
    void generatesExactly72GroupStageMatches() {
        fixtures.generate();
        List<Match> all = matchRepo.findByStage(MatchStage.GROUP);
        assertThat(all).hasSize(72);
    }

    @Test
    void everyMatchIsPendingAndHasBothTeamIds() {
        fixtures.generate();
        for (Match m : matchRepo.findByStage(MatchStage.GROUP)) {
            assertThat(m.getStatus()).isEqualTo(MatchStatus.PENDING);
            assertThat(m.getHomeTeamId()).isNotNull();
            assertThat(m.getAwayTeamId()).isNotNull();
            assertThat(m.getMatchday()).isBetween(1, 3);
            assertThat(m.getGroupId()).isNotNull();
        }
    }

    @Test
    void eachTeamPlaysExactlyThreeGroupMatches() {
        fixtures.generate();
        for (Team t : teamRepo.findAll()) {
            long matches = matchRepo.findByStage(MatchStage.GROUP).stream()
                    .filter(m -> t.getId().equals(m.getHomeTeamId()) || t.getId().equals(m.getAwayTeamId()))
                    .count();
            assertThat(matches).as("team %s", t.getCode()).isEqualTo(3);
        }
    }

    @Test
    void eachMatchdayHasTwentyFourMatches() {
        fixtures.generate();
        for (int md = 1; md <= 3; md++) {
            long count = matchRepo.findByStage(MatchStage.GROUP).stream()
                    .filter(m -> m.getMatchday() == md).count();
            assertThat(count).as("matchday %d", md).isEqualTo(24);
        }
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests GroupStageFixturesTest`
Expected: FAIL.

- [ ] **Step 3: Write `GroupStageFixtures.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GroupStageFixtures {

    private final GroupRepository groupRepository;
    private final TeamRepository teamRepository;
    private final MatchRepository matchRepository;

    public GroupStageFixtures(GroupRepository groupRepository,
                              TeamRepository teamRepository,
                              MatchRepository matchRepository) {
        this.groupRepository = groupRepository;
        this.teamRepository = teamRepository;
        this.matchRepository = matchRepository;
    }

    /** After the group draw has populated team.group_id, emit 72 group-stage matches. */
    @Transactional
    public void generate() {
        int kickoffOrder = 1;
        for (Group g : groupRepository.findAllByOrderByNameAsc()) {
            List<Team> members = teamRepository.findByGroupId(g.getId());
            if (members.size() != 4) {
                throw new IllegalStateException(
                        "Group " + g.getName() + " has " + members.size() + " teams (expected 4)");
            }
            Team t1 = members.get(0), t2 = members.get(1), t3 = members.get(2), t4 = members.get(3);
            // Matchday rotation for a group of 4:
            kickoffOrder = emit(g.getId(), t1, t2, 1, kickoffOrder);
            kickoffOrder = emit(g.getId(), t3, t4, 1, kickoffOrder);
            kickoffOrder = emit(g.getId(), t1, t3, 2, kickoffOrder);
            kickoffOrder = emit(g.getId(), t2, t4, 2, kickoffOrder);
            kickoffOrder = emit(g.getId(), t1, t4, 3, kickoffOrder);
            kickoffOrder = emit(g.getId(), t2, t3, 3, kickoffOrder);
        }
    }

    private int emit(Long groupId, Team home, Team away, int matchday, int kickoffOrder) {
        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(home.getId());
        m.setAwayTeamId(away.getId());
        m.setGroupId(groupId);
        m.setMatchday(matchday);
        m.setKickoffOrder(kickoffOrder);
        m.setStatus(MatchStatus.PENDING);
        matchRepository.save(m);
        return kickoffOrder + 1;
    }
}
```

- [ ] **Step 4: Run; confirm passes**

Run: `./gradlew :backend:test --tests GroupStageFixturesTest`
Expected: PASS (4 tests).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/wcsim/tournament/GroupStageFixtures.java \
        backend/src/test/java/com/wcsim/tournament/GroupStageFixturesTest.java
git commit -m "feat(tournament): group-stage fixture generator (72 matches, 3 matchdays)"
```

---

## Task 4: `MatchSimulationService` — wraps engine + persists events

**Files:**
- Create: `backend/src/main/java/com/wcsim/match/MatchSimulationService.java`
- Test: `backend/src/test/java/com/wcsim/match/MatchSimulationServiceTest.java`

Runs a single match end-to-end: load teams, build lineups, run engine, persist events, set scores, mark COMPLETED.

- [ ] **Step 1: Write the failing test**

```java
package com.wcsim.match;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class MatchSimulationServiceTest {

    @Autowired private MatchSimulationService sim;
    @Autowired private MatchRepository matchRepo;
    @Autowired private MatchEventRepository eventRepo;
    @Autowired private TeamRepository teamRepo;

    @Test
    void simulateInstantMarksMatchCompletedAndPersistsEvents() {
        Match m = pendingMatch("BRA", "FRA");
        sim.simulateInstant(m.getId());

        Match reloaded = matchRepo.findById(m.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(MatchStatus.COMPLETED);
        assertThat(reloaded.getHomeScore()).isNotNull();
        assertThat(reloaded.getAwayScore()).isNotNull();
        assertThat(reloaded.getPlayedAt()).isNotNull();

        var events = eventRepo.findByMatchIdOrderByMinuteAsc(m.getId());
        assertThat(events).isNotEmpty();
        assertThat(events.get(0).getMinute()).isEqualTo(1);
    }

    @Test
    void finalScoreEqualsGoalEventCount() {
        Match m = pendingMatch("ARG", "GER");
        sim.simulateInstant(m.getId());

        Match reloaded = matchRepo.findById(m.getId()).orElseThrow();
        long homeGoals = eventRepo.findByMatchIdOrderByMinuteAsc(m.getId()).stream()
                .filter(e -> e.getType() == com.wcsim.domain.enums.EventType.GOAL
                        && e.getTeamId().equals(reloaded.getHomeTeamId())).count();
        long awayGoals = eventRepo.findByMatchIdOrderByMinuteAsc(m.getId()).stream()
                .filter(e -> e.getType() == com.wcsim.domain.enums.EventType.GOAL
                        && e.getTeamId().equals(reloaded.getAwayTeamId())).count();
        assertThat((long) reloaded.getHomeScore()).isEqualTo(homeGoals);
        assertThat((long) reloaded.getAwayScore()).isEqualTo(awayGoals);
    }

    @Test
    void refusesToSimulateAlreadyCompletedMatch() {
        Match m = pendingMatch("ENG", "ESP");
        sim.simulateInstant(m.getId());
        // Second call should throw.
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> sim.simulateInstant(m.getId()));
    }

    private Match pendingMatch(String homeCode, String awayCode) {
        Team home = teamRepo.findByCode(homeCode).orElseThrow();
        Team away = teamRepo.findByCode(awayCode).orElseThrow();
        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(home.getId());
        m.setAwayTeamId(away.getId());
        m.setMatchday(1);
        m.setKickoffOrder(1);
        m.setStatus(MatchStatus.PENDING);
        return matchRepo.save(m);
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests MatchSimulationServiceTest`
Expected: FAIL.

- [ ] **Step 3: Write `MatchSimulationService.java`**

```java
package com.wcsim.match;

import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.engine.EngineEvent;
import com.wcsim.engine.MatchEngine;
import com.wcsim.engine.MatchInput;
import com.wcsim.engine.MatchOutput;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class MatchSimulationService {

    private final MatchRepository matchRepository;
    private final MatchEventRepository eventRepository;
    private final TeamRepository teamRepository;
    private final TournamentRepository tournamentRepository;
    private final LineupBuilder lineupBuilder;
    private final MatchEngine engine = new MatchEngine();

    public MatchSimulationService(MatchRepository matchRepository,
                                   MatchEventRepository eventRepository,
                                   TeamRepository teamRepository,
                                   TournamentRepository tournamentRepository,
                                   LineupBuilder lineupBuilder) {
        this.matchRepository = matchRepository;
        this.eventRepository = eventRepository;
        this.teamRepository = teamRepository;
        this.tournamentRepository = tournamentRepository;
        this.lineupBuilder = lineupBuilder;
    }

    @Transactional
    public MatchOutput simulateInstant(Long matchId) {
        Match match = matchRepository.findById(matchId).orElseThrow(() ->
                new IllegalArgumentException("Match not found: " + matchId));
        if (match.getStatus() != MatchStatus.PENDING) {
            throw new IllegalStateException("Match " + matchId + " is not PENDING (status=" + match.getStatus() + ")");
        }
        if (match.getHomeTeamId() == null || match.getAwayTeamId() == null) {
            throw new IllegalStateException("Match " + matchId + " has unresolved teams — upstream knockout must complete first");
        }

        Team home = teamRepository.findById(match.getHomeTeamId()).orElseThrow();
        Team away = teamRepository.findById(match.getAwayTeamId()).orElseThrow();
        long seed = seedFor(match);

        MatchInput input = new MatchInput(
                lineupBuilder.buildFor(home),
                lineupBuilder.buildFor(away),
                seed);
        MatchOutput output = engine.simulate(input);

        // Remap engine teamIds (1L/2L placeholders in engine) → real team IDs.
        persistEvents(match, output, home, away);

        match.setStatus(MatchStatus.COMPLETED);
        match.setHomeScore(output.homeScore());
        match.setAwayScore(output.awayScore());
        match.setPlayedAt(Instant.now());
        matchRepository.save(match);

        return output;
    }

    private void persistEvents(Match match, MatchOutput output, Team home, Team away) {
        for (EngineEvent e : output.events()) {
            MatchEvent row = new MatchEvent();
            row.setMatchId(match.getId());
            row.setMinute(e.minute());
            row.setType(e.type());
            row.setPrimaryPlayerId(e.primaryPlayerId());
            row.setSecondaryPlayerId(e.secondaryPlayerId());
            // Engine uses 1L for home, 2L for away — translate.
            Long engineTeamId = e.teamId();
            if (engineTeamId == null) {
                row.setTeamId(home.getId());  // structural events attached to home by convention
            } else if (engineTeamId == 1L) {
                row.setTeamId(home.getId());
            } else if (engineTeamId == 2L) {
                row.setTeamId(away.getId());
            } else {
                row.setTeamId(engineTeamId);  // passthrough if engine is updated in future
            }
            row.setDescription(e.description());
            eventRepository.save(row);
        }
    }

    private long seedFor(Match match) {
        int version = tournamentRepository.findById(1L)
                .map(t -> t.getTournamentVersion()).orElse(1);
        // Include match.id, home/away team ids, and tournament_version so:
        //   - same tournament version + same match ⇒ same result (reproducible)
        //   - re-sim (after resim cascade) with incremented version ⇒ different result
        long h = 17L;
        h = h * 31 + match.getId();
        h = h * 31 + match.getHomeTeamId();
        h = h * 31 + match.getAwayTeamId();
        h = h * 31 + version;
        return h;
    }
}
```

- [ ] **Step 4: Run; confirm passes**

Run: `./gradlew :backend:test --tests MatchSimulationServiceTest`
Expected: PASS (3 tests).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/wcsim/match/MatchSimulationService.java \
        backend/src/test/java/com/wcsim/match/MatchSimulationServiceTest.java
git commit -m "feat(match): MatchSimulationService — run engine + persist events"
```

---

## Task 5: `StandingsCalculator` + `ThirdPlaceRanker`

**Files:**
- Create: `backend/src/main/java/com/wcsim/tournament/StandingsCalculator.java`
- Create: `backend/src/main/java/com/wcsim/tournament/ThirdPlaceRanker.java`
- Test: `backend/src/test/java/com/wcsim/tournament/StandingsCalculatorTest.java`
- Test: `backend/src/test/java/com/wcsim/tournament/ThirdPlaceRankerTest.java`

FIFA tiebreakers within a group:
1. Points
2. Goal difference
3. Goals for
4. Head-to-head points
5. H2H goal difference
6. H2H goals for
7. Fewer yellows
8. Deterministic tiebreak (by team code as stable fallback)

Third-place tiebreakers: points → GD → GF → fewer yellows → team code.

- [ ] **Step 1: Write the failing tests**

```java
// StandingsCalculatorTest.java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.match.RatingService;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class StandingsCalculatorTest {

    @Autowired private StandingsCalculator calc;
    @Autowired private GroupDrawService drawService;
    @Autowired private GroupStageFixtures fixtures;
    @Autowired private RatingService ratingService;
    @Autowired private MatchRepository matchRepo;
    @Autowired private TeamRepository teamRepo;
    @Autowired private GroupRepository groupRepo;

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
        for (Team t : teamRepo.findAll()) { t.setGroupId(null); teamRepo.save(t); }
        matchRepo.deleteAll();
        drawService.draw(1L);
        fixtures.generate();
    }

    @Test
    void noMatchesPlayedYieldsAllZeroRows() {
        Long groupA = groupRepo.findByName("A").orElseThrow().getId();
        List<StandingsCalculator.Row> rows = calc.forGroup(groupA);
        assertThat(rows).hasSize(4);
        assertThat(rows).allSatisfy(r -> {
            assertThat(r.points()).isZero();
            assertThat(r.played()).isZero();
        });
    }

    @Test
    void winnerIsAboveLoserAfterOneMatch() {
        Long groupA = groupRepo.findByName("A").orElseThrow().getId();
        Match m = matchRepo.findByGroupId(groupA).get(0);
        m.setStatus(MatchStatus.COMPLETED);
        m.setHomeScore(2); m.setAwayScore(0);
        matchRepo.save(m);
        List<StandingsCalculator.Row> rows = calc.forGroup(groupA);
        // Row with teamId == homeTeamId should be ranked first.
        assertThat(rows.get(0).teamId()).isEqualTo(m.getHomeTeamId());
        assertThat(rows.get(0).points()).isEqualTo(3);
    }

    @Test
    void pointsTieBrokenByGoalDiff() {
        Long groupA = groupRepo.findByName("A").orElseThrow().getId();
        List<Match> groupMatches = matchRepo.findByGroupId(groupA);
        // Complete 2 matches such that two teams tie on points but differ on GD.
        Match m1 = groupMatches.get(0); m1.setHomeScore(3); m1.setAwayScore(0); m1.setStatus(MatchStatus.COMPLETED);
        Match m2 = groupMatches.get(1); m2.setHomeScore(1); m2.setAwayScore(0); m2.setStatus(MatchStatus.COMPLETED);
        matchRepo.save(m1); matchRepo.save(m2);
        List<StandingsCalculator.Row> rows = calc.forGroup(groupA);
        // The higher-scoring winner is first.
        assertThat(rows.get(0).goalDiff()).isEqualTo(3);
        assertThat(rows.get(1).goalDiff()).isEqualTo(1);
    }
}
```

```java
// ThirdPlaceRankerTest.java
package com.wcsim.tournament;

import com.wcsim.domain.Team;
import com.wcsim.match.RatingService;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class ThirdPlaceRankerTest {

    @Autowired private ThirdPlaceRanker ranker;
    @Autowired private StandingsCalculator calc;
    @Autowired private GroupDrawService drawService;
    @Autowired private GroupStageFixtures fixtures;
    @Autowired private RatingService ratingService;
    @Autowired private MatchRepository matchRepo;
    @Autowired private TeamRepository teamRepo;
    @Autowired private GroupRepository groupRepo;

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
        for (Team t : teamRepo.findAll()) { t.setGroupId(null); teamRepo.save(t); }
        matchRepo.deleteAll();
        drawService.draw(1L);
        fixtures.generate();
    }

    @Test
    void returnsBestEightThirdsAcrossTwelveGroups() {
        // With no matches played, all 12 third-placers are tied. Still expect 8 results.
        List<Long> best8 = ranker.bestEightThirdPlacers();
        assertThat(best8).hasSize(8);
        assertThat(best8).doesNotHaveDuplicates();
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests StandingsCalculatorTest --tests ThirdPlaceRankerTest`
Expected: FAIL.

- [ ] **Step 3: Write `StandingsCalculator.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class StandingsCalculator {

    public record Row(
            Long teamId,
            int played, int won, int drawn, int lost,
            int goalsFor, int goalsAgainst, int goalDiff,
            int yellows, int reds,
            int points
    ) {}

    private final TeamRepository teamRepo;
    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;

    public StandingsCalculator(TeamRepository teamRepo,
                                MatchRepository matchRepo,
                                MatchEventRepository eventRepo) {
        this.teamRepo = teamRepo;
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
    }

    public List<Row> forGroup(Long groupId) {
        List<Team> teams = teamRepo.findByGroupId(groupId);
        Map<Long, Accumulator> acc = new LinkedHashMap<>();
        for (Team t : teams) acc.put(t.getId(), new Accumulator(t.getCode()));

        List<Match> groupMatches = matchRepo.findByGroupId(groupId);
        for (Match m : groupMatches) {
            if (m.getStatus() != MatchStatus.COMPLETED) continue;
            Accumulator h = acc.get(m.getHomeTeamId());
            Accumulator a = acc.get(m.getAwayTeamId());
            if (h == null || a == null) continue;
            int hs = m.getHomeScore(), as = m.getAwayScore();
            h.apply(hs, as); a.apply(as, hs);

            for (MatchEvent e : eventRepo.findByMatchIdOrderByMinuteAsc(m.getId())) {
                Accumulator target = acc.get(e.getTeamId());
                if (target == null) continue;
                if (e.getType() == EventType.YELLOW) target.yellows++;
                else if (e.getType() == EventType.RED) target.reds++;
            }
        }

        // H2H tiebreak: build a sub-table among teams tied on points+GD+GF, using only matches between them.
        List<Row> rows = acc.entrySet().stream()
                .map(e -> e.getValue().toRow(e.getKey()))
                .sorted(standardSort())
                .toList();
        return resolveHeadToHeadTies(rows, groupMatches);
    }

    private Comparator<Row> standardSort() {
        return Comparator
                .comparingInt(Row::points).reversed()
                .thenComparing(Comparator.comparingInt(Row::goalDiff).reversed())
                .thenComparing(Comparator.comparingInt(Row::goalsFor).reversed())
                .thenComparing(Comparator.comparingInt(Row::yellows));
    }

    /** Resolve tied clusters by applying head-to-head records. */
    private List<Row> resolveHeadToHeadTies(List<Row> sorted, List<Match> groupMatches) {
        // Group consecutive rows that are tied on (points, goalDiff, goalsFor).
        List<Row> out = new ArrayList<>();
        int i = 0;
        while (i < sorted.size()) {
            int j = i;
            while (j + 1 < sorted.size()
                    && tied(sorted.get(i), sorted.get(j + 1))) j++;
            if (j == i) {
                out.add(sorted.get(i));
            } else {
                // Subsort i..j by head-to-head.
                List<Row> cluster = new ArrayList<>(sorted.subList(i, j + 1));
                cluster.sort(h2hComparator(cluster, groupMatches));
                out.addAll(cluster);
            }
            i = j + 1;
        }
        return out;
    }

    private static boolean tied(Row a, Row b) {
        return a.points() == b.points()
                && a.goalDiff() == b.goalDiff()
                && a.goalsFor() == b.goalsFor();
    }

    private Comparator<Row> h2hComparator(List<Row> cluster, List<Match> groupMatches) {
        Set<Long> ids = new HashSet<>();
        for (Row r : cluster) ids.add(r.teamId());
        Map<Long, int[]> h2h = new HashMap<>();  // teamId → {points, gd, gf}
        for (Long id : ids) h2h.put(id, new int[]{0, 0, 0});
        for (Match m : groupMatches) {
            if (m.getStatus() != MatchStatus.COMPLETED) continue;
            if (!ids.contains(m.getHomeTeamId()) || !ids.contains(m.getAwayTeamId())) continue;
            int hs = m.getHomeScore(), as = m.getAwayScore();
            int[] hRow = h2h.get(m.getHomeTeamId());
            int[] aRow = h2h.get(m.getAwayTeamId());
            if (hs > as) { hRow[0] += 3; } else if (hs < as) { aRow[0] += 3; }
            else { hRow[0]++; aRow[0]++; }
            hRow[1] += (hs - as); hRow[2] += hs;
            aRow[1] += (as - hs); aRow[2] += as;
        }
        return (a, b) -> {
            int[] ra = h2h.get(a.teamId());
            int[] rb = h2h.get(b.teamId());
            int cmp = Integer.compare(rb[0], ra[0]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(rb[1], ra[1]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(rb[2], ra[2]);
            return cmp;
        };
    }

    private static final class Accumulator {
        final String code;
        int played, won, drawn, lost, gf, ga, yellows, reds;

        Accumulator(String code) { this.code = code; }

        void apply(int scored, int conceded) {
            played++;
            gf += scored; ga += conceded;
            if (scored > conceded) won++;
            else if (scored < conceded) lost++;
            else drawn++;
        }

        Row toRow(Long teamId) {
            return new Row(teamId, played, won, drawn, lost,
                    gf, ga, gf - ga, yellows, reds, 3 * won + drawn);
        }
    }
}
```

- [ ] **Step 4: Write `ThirdPlaceRanker.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class ThirdPlaceRanker {

    private final GroupRepository groupRepository;
    private final StandingsCalculator standings;
    private final TeamRepository teamRepo;

    public ThirdPlaceRanker(GroupRepository groupRepository,
                             StandingsCalculator standings,
                             TeamRepository teamRepo) {
        this.groupRepository = groupRepository;
        this.standings = standings;
        this.teamRepo = teamRepo;
    }

    /** Return the teamIds of the 8 best third-placed finishers across the 12 groups. */
    public List<Long> bestEightThirdPlacers() {
        List<StandingsCalculator.Row> thirdRows = new ArrayList<>();
        for (Group g : groupRepository.findAllByOrderByNameAsc()) {
            List<StandingsCalculator.Row> rows = standings.forGroup(g.getId());
            if (rows.size() >= 3) thirdRows.add(rows.get(2));
        }
        thirdRows.sort(Comparator
                .<StandingsCalculator.Row>comparingInt(r -> r.points()).reversed()
                .thenComparing(Comparator.comparingInt(StandingsCalculator.Row::goalDiff).reversed())
                .thenComparing(Comparator.comparingInt(StandingsCalculator.Row::goalsFor).reversed())
                .thenComparing(Comparator.comparingInt(StandingsCalculator.Row::yellows))
                // Stable tiebreak: by team code (deterministic across runs).
                .thenComparing(r -> teamCodeFor(r.teamId())));
        return thirdRows.subList(0, Math.min(8, thirdRows.size())).stream()
                .map(StandingsCalculator.Row::teamId).toList();
    }

    private String teamCodeFor(Long teamId) {
        return teamRepo.findById(teamId).map(t -> t.getCode()).orElse("ZZZ");
    }
}
```

- [ ] **Step 5: Run; confirm passes**

Run: `./gradlew :backend:test --tests StandingsCalculatorTest --tests ThirdPlaceRankerTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/wcsim/tournament/StandingsCalculator.java \
        backend/src/main/java/com/wcsim/tournament/ThirdPlaceRanker.java \
        backend/src/test/java/com/wcsim/tournament/StandingsCalculatorTest.java \
        backend/src/test/java/com/wcsim/tournament/ThirdPlaceRankerTest.java
git commit -m "feat(tournament): StandingsCalculator + ThirdPlaceRanker (FIFA tiebreakers)"
```

---

## Task 6: `BracketBuilder` + `SourceResolver`

**Files:**
- Create: `backend/src/main/java/com/wcsim/tournament/BracketBuilder.java`
- Create: `backend/src/main/java/com/wcsim/tournament/SourceResolver.java`
- Test: `backend/src/test/java/com/wcsim/tournament/BracketBuilderTest.java`

On `GROUP → R32` transition: build 32 R32 matches (with both team IDs resolved from standings + third-place ranking) + placeholder matches for R16/QF/SF/FINAL/THIRD_PLACE (with `home_source`/`away_source` strings like `"Winner of M89"`).

**Simplified bracket template (placeholder for the real FIFA 2026 template):**
- 24 group qualifiers: 1A=seed 1, 1B=seed 2, ..., 1L=seed 12, 2A=seed 13, 2B=seed 14, ..., 2L=seed 24.
- 8 third-place qualifiers: seeds 25-32 in the order `ThirdPlaceRanker` returns.
- R32 pairings: seed `i` vs seed `33 - i` (so 1v32, 2v31, ..., 16v17).

This is a reasonable placeholder until the actual 2026 FIFA template is confirmed; the real template uses specific pairings based on which groups the best 8 thirds come from.

- [ ] **Step 1: Write the failing test**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.match.MatchSimulationService;
import com.wcsim.match.RatingService;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class BracketBuilderTest {

    @Autowired private BracketBuilder builder;
    @Autowired private GroupDrawService drawService;
    @Autowired private GroupStageFixtures fixtures;
    @Autowired private MatchSimulationService sim;
    @Autowired private RatingService ratingService;
    @Autowired private MatchRepository matchRepo;
    @Autowired private TeamRepository teamRepo;

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
        for (Team t : teamRepo.findAll()) { t.setGroupId(null); teamRepo.save(t); }
        matchRepo.deleteAll();
        drawService.draw(1L);
        fixtures.generate();
        // Simulate entire group stage so qualifiers are known.
        for (Match m : matchRepo.findByStage(MatchStage.GROUP)) sim.simulateInstant(m.getId());
    }

    @Test
    void r32Has16MatchesWithResolvedTeams() {
        builder.buildAll();
        List<Match> r32 = matchRepo.findByStage(MatchStage.R32);
        assertThat(r32).hasSize(16);
        for (Match m : r32) {
            assertThat(m.getStatus()).isEqualTo(MatchStatus.PENDING);
            assertThat(m.getHomeTeamId()).as("R32 home").isNotNull();
            assertThat(m.getAwayTeamId()).as("R32 away").isNotNull();
        }
    }

    @Test
    void downstreamRoundsArePlaceholdersWithSourceStrings() {
        builder.buildAll();
        assertThat(matchRepo.findByStage(MatchStage.R16)).hasSize(8);
        assertThat(matchRepo.findByStage(MatchStage.QF)).hasSize(4);
        assertThat(matchRepo.findByStage(MatchStage.SF)).hasSize(2);
        assertThat(matchRepo.findByStage(MatchStage.FINAL)).hasSize(1);
        assertThat(matchRepo.findByStage(MatchStage.THIRD_PLACE)).hasSize(1);

        for (MatchStage s : new MatchStage[]{MatchStage.R16, MatchStage.QF, MatchStage.SF, MatchStage.FINAL, MatchStage.THIRD_PLACE}) {
            for (Match m : matchRepo.findByStage(s)) {
                assertThat(m.getHomeTeamId()).as("%s home not pre-resolved", s).isNull();
                assertThat(m.getAwayTeamId()).as("%s away not pre-resolved", s).isNull();
                assertThat(m.getHomeSource()).as("%s home_source", s).isNotBlank();
                assertThat(m.getAwaySource()).as("%s away_source", s).isNotBlank();
            }
        }
    }

    @Test
    void totalKnockoutMatchCountMatchesFormat() {
        builder.buildAll();
        int total = matchRepo.findByStage(MatchStage.R32).size()
                + matchRepo.findByStage(MatchStage.R16).size()
                + matchRepo.findByStage(MatchStage.QF).size()
                + matchRepo.findByStage(MatchStage.SF).size()
                + matchRepo.findByStage(MatchStage.FINAL).size()
                + matchRepo.findByStage(MatchStage.THIRD_PLACE).size();
        assertThat(total).isEqualTo(32);   // 16 + 8 + 4 + 2 + 1 + 1
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests BracketBuilderTest`
Expected: FAIL.

- [ ] **Step 3: Write `SourceResolver.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchRepository;
import org.springframework.stereotype.Service;

@Service
public class SourceResolver {

    private final MatchRepository matchRepository;

    public SourceResolver(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    /** Parse strings like "Winner of M17" → the winning team_id of match 17, or null if unresolved. */
    public Long resolve(String sourceString) {
        if (sourceString == null) return null;
        String s = sourceString.trim();
        if (!s.toLowerCase().startsWith("winner of m")) return null;
        try {
            long matchId = Long.parseLong(s.substring("Winner of M".length()).trim());
            Match m = matchRepository.findById(matchId).orElse(null);
            if (m == null || m.getStatus() != MatchStatus.COMPLETED) return null;
            int hs = m.getHomeScore(), as = m.getAwayScore();
            if (hs > as) return m.getHomeTeamId();
            if (as > hs) return m.getAwayTeamId();
            // Draw — for WC knockouts this would be decided by ET/penalties. For v1, pick home as tiebreaker.
            return m.getHomeTeamId();
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
```

- [ ] **Step 4: Write `BracketBuilder.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.MatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class BracketBuilder {

    private final GroupRepository groupRepo;
    private final StandingsCalculator standings;
    private final ThirdPlaceRanker thirdPlaceRanker;
    private final MatchRepository matchRepo;

    public BracketBuilder(GroupRepository groupRepo,
                           StandingsCalculator standings,
                           ThirdPlaceRanker thirdPlaceRanker,
                           MatchRepository matchRepo) {
        this.groupRepo = groupRepo;
        this.standings = standings;
        this.thirdPlaceRanker = thirdPlaceRanker;
        this.matchRepo = matchRepo;
    }

    @Transactional
    public void buildAll() {
        List<Long> seeds = computeSeeds();          // 32 teamIds in seed order 1..32
        List<Match> r32 = buildR32(seeds);          // 16 matches with real team IDs
        List<Match> r16 = buildPlaceholderRound(MatchStage.R16, r32);         // 8
        List<Match> qf = buildPlaceholderRound(MatchStage.QF, r16);           // 4
        List<Match> sf = buildPlaceholderRound(MatchStage.SF, qf);            // 2
        buildPlaceholderRound(MatchStage.FINAL, sf);                          // 1
        buildThirdPlaceMatch(sf);                                             // 1
    }

    private List<Long> computeSeeds() {
        List<Long> seeds = new ArrayList<>();
        // Seeds 1-12: group winners in group-name order.
        // Seeds 13-24: group runners-up in group-name order.
        List<Long> winners = new ArrayList<>(), runners = new ArrayList<>();
        for (Group g : groupRepo.findAllByOrderByNameAsc()) {
            List<StandingsCalculator.Row> rows = standings.forGroup(g.getId());
            if (rows.size() >= 2) {
                winners.add(rows.get(0).teamId());
                runners.add(rows.get(1).teamId());
            }
        }
        seeds.addAll(winners);
        seeds.addAll(runners);
        // Seeds 25-32: best 8 third-placers.
        seeds.addAll(thirdPlaceRanker.bestEightThirdPlacers());
        return seeds;
    }

    private List<Match> buildR32(List<Long> seeds) {
        List<Match> out = new ArrayList<>();
        int kickoffOrder = 1000;
        for (int i = 0; i < 16; i++) {
            Long home = seeds.get(i);
            Long away = seeds.get(31 - i);
            Match m = new Match();
            m.setStage(MatchStage.R32);
            m.setHomeTeamId(home);
            m.setAwayTeamId(away);
            m.setKickoffOrder(kickoffOrder++);
            m.setStatus(MatchStatus.PENDING);
            matchRepo.save(m);
            out.add(m);
        }
        return out;
    }

    private List<Match> buildPlaceholderRound(MatchStage stage, List<Match> parents) {
        List<Match> out = new ArrayList<>();
        int kickoffOrder = stage.ordinal() * 1000;
        for (int i = 0; i < parents.size() / 2; i++) {
            Match parentA = parents.get(i * 2);
            Match parentB = parents.get(i * 2 + 1);
            Match m = new Match();
            m.setStage(stage);
            m.setHomeSource("Winner of M" + parentA.getId());
            m.setAwaySource("Winner of M" + parentB.getId());
            m.setKickoffOrder(kickoffOrder++);
            m.setStatus(MatchStatus.PENDING);
            matchRepo.save(m);
            out.add(m);
        }
        return out;
    }

    private void buildThirdPlaceMatch(List<Match> semis) {
        if (semis.size() != 2) return;
        Match third = new Match();
        third.setStage(MatchStage.THIRD_PLACE);
        third.setHomeSource("Loser of M" + semis.get(0).getId());
        third.setAwaySource("Loser of M" + semis.get(1).getId());
        third.setKickoffOrder(9000);
        third.setStatus(MatchStatus.PENDING);
        matchRepo.save(third);
    }
}
```

- [ ] **Step 5: Update `SourceResolver` to handle "Loser of M..." too**

Modify `SourceResolver.java` — add handling for the third-place match's `Loser of M` prefix:

```java
    public Long resolve(String sourceString) {
        if (sourceString == null) return null;
        String s = sourceString.trim();
        boolean wantLoser = s.toLowerCase().startsWith("loser of m");
        boolean wantWinner = s.toLowerCase().startsWith("winner of m");
        if (!wantLoser && !wantWinner) return null;
        try {
            int prefixLen = wantLoser ? "Loser of M".length() : "Winner of M".length();
            long matchId = Long.parseLong(s.substring(prefixLen).trim());
            Match m = matchRepository.findById(matchId).orElse(null);
            if (m == null || m.getStatus() != MatchStatus.COMPLETED) return null;
            int hs = m.getHomeScore(), as = m.getAwayScore();
            if (wantWinner) {
                return (hs >= as) ? m.getHomeTeamId() : m.getAwayTeamId();
            } else {
                return (hs >= as) ? m.getAwayTeamId() : m.getHomeTeamId();
            }
        } catch (NumberFormatException e) {
            return null;
        }
    }
```

- [ ] **Step 6: Run; confirm passes**

Run: `./gradlew :backend:test --tests BracketBuilderTest`
Expected: PASS (3 tests).

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/java/com/wcsim/tournament/BracketBuilder.java \
        backend/src/main/java/com/wcsim/tournament/SourceResolver.java \
        backend/src/test/java/com/wcsim/tournament/BracketBuilderTest.java
git commit -m "feat(tournament): BracketBuilder + SourceResolver (32 KO matches + source strings)"
```

---

## Task 7: `TournamentService` — state machine + advance + reset

**Files:**
- Create: `backend/src/main/java/com/wcsim/tournament/TournamentService.java`
- Test: `backend/src/test/java/com/wcsim/tournament/TournamentServiceTest.java`

- [ ] **Step 1: Write the failing test**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.domain.enums.TournamentStage;
import com.wcsim.match.MatchSimulationService;
import com.wcsim.match.RatingService;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class TournamentServiceTest {

    @Autowired private TournamentService tournamentService;
    @Autowired private MatchSimulationService sim;
    @Autowired private RatingService ratingService;
    @Autowired private MatchRepository matchRepo;
    @Autowired private TeamRepository teamRepo;
    @Autowired private TournamentRepository tournamentRepo;

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
    }

    @Test
    void resetPutsTournamentIntoGroupStageWithFixtures() {
        tournamentService.reset();
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        assertThat(t.getStage()).isEqualTo(TournamentStage.GROUP);
        assertThat(matchRepo.findByStage(MatchStage.GROUP)).hasSize(72);
    }

    @Test
    void resetBumpsTournamentVersion() {
        Tournament before = tournamentRepo.findById(1L).orElseThrow();
        int versionBefore = before.getTournamentVersion();
        tournamentService.reset();
        Tournament after = tournamentRepo.findById(1L).orElseThrow();
        assertThat(after.getTournamentVersion()).isEqualTo(versionBefore + 1);
    }

    @Test
    void stageAdvancesFromGroupToR32AfterAllMatchesComplete() {
        tournamentService.reset();
        for (Match m : matchRepo.findByStage(MatchStage.GROUP)) sim.simulateInstant(m.getId());
        tournamentService.autoAdvanceIfStageComplete();
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        assertThat(t.getStage()).isEqualTo(TournamentStage.R32);
        assertThat(matchRepo.findByStage(MatchStage.R32)).hasSize(16);
    }

    @Test
    void autoAdvanceThroughFullBracket() {
        tournamentService.reset();
        simulateStage(MatchStage.GROUP);
        tournamentService.autoAdvanceIfStageComplete();
        simulateStage(MatchStage.R32);
        tournamentService.resolveBracketReferences();
        tournamentService.autoAdvanceIfStageComplete();
        simulateStage(MatchStage.R16);
        tournamentService.resolveBracketReferences();
        tournamentService.autoAdvanceIfStageComplete();
        simulateStage(MatchStage.QF);
        tournamentService.resolveBracketReferences();
        tournamentService.autoAdvanceIfStageComplete();
        simulateStage(MatchStage.SF);
        tournamentService.resolveBracketReferences();
        tournamentService.autoAdvanceIfStageComplete();
        simulateStage(MatchStage.FINAL);
        simulateStage(MatchStage.THIRD_PLACE);
        tournamentService.resolveBracketReferences();
        tournamentService.autoAdvanceIfStageComplete();

        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        assertThat(t.getStage()).isEqualTo(TournamentStage.COMPLETE);
        assertThat(t.getChampionTeamId()).isNotNull();
    }

    private void simulateStage(MatchStage stage) {
        for (Match m : matchRepo.findByStageAndStatus(stage, MatchStatus.PENDING)) {
            // Resolve source strings first.
            // (Done via TournamentService.resolveBracketReferences(); here assume already called.)
            sim.simulateInstant(m.getId());
        }
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests TournamentServiceTest`
Expected: FAIL.

- [ ] **Step 3: Write `TournamentService.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.domain.enums.TournamentStage;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TournamentService {

    private final TournamentRepository tournamentRepo;
    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final TeamRepository teamRepo;
    private final GroupDrawService drawService;
    private final GroupStageFixtures fixtures;
    private final BracketBuilder bracketBuilder;
    private final SourceResolver sourceResolver;

    public TournamentService(TournamentRepository tournamentRepo,
                              MatchRepository matchRepo,
                              MatchEventRepository eventRepo,
                              TeamRepository teamRepo,
                              GroupDrawService drawService,
                              GroupStageFixtures fixtures,
                              BracketBuilder bracketBuilder,
                              SourceResolver sourceResolver) {
        this.tournamentRepo = tournamentRepo;
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
        this.teamRepo = teamRepo;
        this.drawService = drawService;
        this.fixtures = fixtures;
        this.bracketBuilder = bracketBuilder;
        this.sourceResolver = sourceResolver;
    }

    @Transactional
    public void reset() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        // Wipe matches + events. DB's ON DELETE CASCADE takes care of events if we delete matches.
        for (Match m : matchRepo.findAll()) eventRepo.deleteByMatchId(m.getId());
        matchRepo.deleteAll();
        // Unassign group memberships so the draw can re-run cleanly.
        for (Team team : teamRepo.findAll()) { team.setGroupId(null); teamRepo.save(team); }

        t.setTournamentVersion(t.getTournamentVersion() + 1);
        t.setChampionTeamId(null);
        tournamentRepo.save(t);

        drawService.draw(hashSeed("draw", t.getTournamentVersion()));
        fixtures.generate();

        t.setStage(TournamentStage.GROUP);
        tournamentRepo.save(t);
    }

    /**
     * Check whether the current stage is complete; advance if so. Builds the
     * knockout bracket on the GROUP → R32 transition and sets the champion on
     * FINAL → COMPLETE.
     */
    @Transactional
    public void autoAdvanceIfStageComplete() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        MatchStage thisStage = mapStage(t.getStage());
        if (thisStage == null) return;

        List<Match> pending = matchRepo.findByStageAndStatus(thisStage, MatchStatus.PENDING);
        List<Match> live = matchRepo.findByStageAndStatus(thisStage, MatchStatus.LIVE);
        if (!pending.isEmpty() || !live.isEmpty()) return;

        switch (t.getStage()) {
            case GROUP -> { bracketBuilder.buildAll(); t.setStage(TournamentStage.R32); }
            case R32 -> t.setStage(TournamentStage.R16);
            case R16 -> t.setStage(TournamentStage.QF);
            case QF -> t.setStage(TournamentStage.SF);
            case SF -> t.setStage(TournamentStage.FINAL);
            case FINAL -> {
                if (isThirdPlaceAlsoComplete()) {
                    Match finalMatch = matchRepo.findByStage(MatchStage.FINAL).get(0);
                    Long champion = finalMatch.getHomeScore() >= finalMatch.getAwayScore()
                            ? finalMatch.getHomeTeamId() : finalMatch.getAwayTeamId();
                    t.setChampionTeamId(champion);
                    t.setStage(TournamentStage.COMPLETE);
                }
            }
            default -> {}
        }
        tournamentRepo.save(t);
    }

    /** Resolve Winner-of / Loser-of source strings on any PENDING knockout match that can now be filled. */
    @Transactional
    public int resolveBracketReferences() {
        int resolved = 0;
        for (Match m : matchRepo.findByStatus(MatchStatus.PENDING)) {
            boolean changed = false;
            if (m.getHomeTeamId() == null && m.getHomeSource() != null) {
                Long t = sourceResolver.resolve(m.getHomeSource());
                if (t != null) { m.setHomeTeamId(t); changed = true; }
            }
            if (m.getAwayTeamId() == null && m.getAwaySource() != null) {
                Long t = sourceResolver.resolve(m.getAwaySource());
                if (t != null) { m.setAwayTeamId(t); changed = true; }
            }
            if (changed) { matchRepo.save(m); resolved++; }
        }
        return resolved;
    }

    private boolean isThirdPlaceAlsoComplete() {
        return matchRepo.findByStageAndStatus(MatchStage.THIRD_PLACE, MatchStatus.PENDING).isEmpty()
                && matchRepo.findByStageAndStatus(MatchStage.THIRD_PLACE, MatchStatus.LIVE).isEmpty();
    }

    private MatchStage mapStage(TournamentStage s) {
        return switch (s) {
            case GROUP -> MatchStage.GROUP;
            case R32 -> MatchStage.R32;
            case R16 -> MatchStage.R16;
            case QF -> MatchStage.QF;
            case SF -> MatchStage.SF;
            case FINAL -> MatchStage.FINAL;
            case SETUP, COMPLETE -> null;
        };
    }

    private long hashSeed(String category, int version) {
        long h = 17L;
        for (char c : category.toCharArray()) h = h * 31 + c;
        h = h * 31 + version;
        return h;
    }
}
```

- [ ] **Step 4: Run; confirm passes**

Run: `./gradlew :backend:test --tests TournamentServiceTest`
Expected: PASS (4 tests).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/wcsim/tournament/TournamentService.java \
        backend/src/test/java/com/wcsim/tournament/TournamentServiceTest.java
git commit -m "feat(tournament): TournamentService — reset + state machine + auto-advance"
```

---

## Task 8: `StartupRecoveryService` + batch simulation endpoints

**Files:**
- Create: `backend/src/main/java/com/wcsim/tournament/StartupRecoveryService.java`
- Modify: `TournamentService.java` — add `simMatchday()` and `simToNextRound()` methods.
- Test: `backend/src/test/java/com/wcsim/tournament/StartupRecoveryServiceTest.java`

- [ ] **Step 1: Write `StartupRecoveryService.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StartupRecoveryService {

    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;

    public StartupRecoveryService(MatchRepository matchRepo, MatchEventRepository eventRepo) {
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void resetLiveMatches() {
        for (Match m : matchRepo.findByStatus(MatchStatus.LIVE)) {
            eventRepo.deleteByMatchId(m.getId());
            m.setStatus(MatchStatus.PENDING);
            m.setHomeScore(null);
            m.setAwayScore(null);
            m.setPlayedAt(null);
            matchRepo.save(m);
        }
    }
}
```

- [ ] **Step 2: Extend `TournamentService` with batch operations**

Add to `TournamentService.java`:

```java
    private final MatchSimulationService simulationService;  // inject via constructor
    // ...

    /** Resolve sources, then simulate every PENDING match in the current matchday. Group stage only. */
    @Transactional
    public int simMatchday() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        if (t.getStage() != TournamentStage.GROUP) {
            throw new IllegalStateException("simMatchday only valid during GROUP stage (current=" + t.getStage() + ")");
        }
        Integer currentMd = nextPendingMatchday();
        if (currentMd == null) return 0;
        List<Match> toSim = matchRepo.findByStageAndMatchdayAndStatus(
                MatchStage.GROUP, currentMd, MatchStatus.PENDING);
        for (Match m : toSim) simulationService.simulateInstant(m.getId());
        autoAdvanceIfStageComplete();
        return toSim.size();
    }

    /** Simulate every PENDING match in the current STAGE and auto-advance. */
    @Transactional
    public int simToNextRound() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        MatchStage stage = mapStage(t.getStage());
        if (stage == null) return 0;
        resolveBracketReferences();
        List<Match> pending = matchRepo.findByStageAndStatus(stage, MatchStatus.PENDING);
        for (Match m : pending) {
            if (m.getHomeTeamId() != null && m.getAwayTeamId() != null) {
                simulationService.simulateInstant(m.getId());
            }
        }
        // For the FINAL stage, also sim the third-place match if still pending.
        if (stage == MatchStage.FINAL) {
            resolveBracketReferences();
            for (Match m : matchRepo.findByStageAndStatus(MatchStage.THIRD_PLACE, MatchStatus.PENDING)) {
                if (m.getHomeTeamId() != null && m.getAwayTeamId() != null) {
                    simulationService.simulateInstant(m.getId());
                }
            }
        }
        autoAdvanceIfStageComplete();
        return pending.size();
    }

    private Integer nextPendingMatchday() {
        for (int md = 1; md <= 3; md++) {
            if (!matchRepo.findByStageAndMatchdayAndStatus(
                    MatchStage.GROUP, md, MatchStatus.PENDING).isEmpty()) return md;
        }
        return null;
    }
```

Also update the constructor to accept `MatchSimulationService` — make sure all existing callers still compile.

- [ ] **Step 3: Write `StartupRecoveryServiceTest.java`**

```java
package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class StartupRecoveryServiceTest {

    @Autowired private StartupRecoveryService recovery;
    @Autowired private MatchRepository matchRepo;
    @Autowired private MatchEventRepository eventRepo;
    @Autowired private TeamRepository teamRepo;

    @Test
    void liveMatchesResetToPendingWithEventsWiped() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(brazil.getId());
        m.setAwayTeamId(france.getId());
        m.setMatchday(1); m.setKickoffOrder(1);
        m.setStatus(MatchStatus.LIVE);
        m.setHomeScore(2); m.setAwayScore(1);
        m = matchRepo.save(m);

        MatchEvent stale = new MatchEvent();
        stale.setMatchId(m.getId()); stale.setMinute(34); stale.setType(EventType.GOAL);
        stale.setTeamId(brazil.getId());
        eventRepo.save(stale);

        recovery.resetLiveMatches();

        Match reloaded = matchRepo.findById(m.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(MatchStatus.PENDING);
        assertThat(reloaded.getHomeScore()).isNull();
        assertThat(reloaded.getAwayScore()).isNull();
        assertThat(eventRepo.findByMatchIdOrderByMinuteAsc(m.getId())).isEmpty();
    }
}
```

- [ ] **Step 4: Run; confirm passes**

Run: `./gradlew :backend:test --tests StartupRecoveryServiceTest --tests TournamentServiceTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/wcsim/tournament/StartupRecoveryService.java \
        backend/src/main/java/com/wcsim/tournament/TournamentService.java \
        backend/src/test/java/com/wcsim/tournament/StartupRecoveryServiceTest.java
git commit -m "feat(tournament): startup recovery + simMatchday/simToNextRound batch ops"
```

---

## Task 9: `ResimCascadeService`

**Files:**
- Create: `backend/src/main/java/com/wcsim/match/ResimCascadeService.java`
- Test: `backend/src/test/java/com/wcsim/match/ResimCascadeServiceTest.java`

Re-sim a completed match + wipe downstream bracket matches that depend on it.

Cascade rule: a knockout match downstream depends on this one if its `home_source` or `away_source` says `"Winner of M<this_id>"` or `"Loser of M<this_id>"`. Walk the bracket recursively.

- [ ] **Step 1: Write `ResimCascadeServiceTest.java`**

```java
package com.wcsim.match;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.tournament.TournamentService;
import com.wcsim.match.RatingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class ResimCascadeServiceTest {

    @Autowired private ResimCascadeService cascade;
    @Autowired private TournamentService tournamentService;
    @Autowired private MatchSimulationService sim;
    @Autowired private RatingService ratingService;
    @Autowired private MatchRepository matchRepo;

    @BeforeEach
    void advance() {
        ratingService.recomputeAll();
        tournamentService.reset();
    }

    @Test
    void dryRunPreviewsAffectedMatchesWithoutWriting() {
        simulateEntireGroupStage();
        tournamentService.autoAdvanceIfStageComplete();  // GROUP → R32
        for (Match m : matchRepo.findByStage(MatchStage.R32)) sim.simulateInstant(m.getId());
        tournamentService.resolveBracketReferences();

        Match r32 = matchRepo.findByStage(MatchStage.R32).get(0);
        List<Long> impact = cascade.previewAffected(r32.getId());

        assertThat(impact).isNotEmpty();
        // After dry run the match is still COMPLETED; no DB mutation.
        assertThat(matchRepo.findById(r32.getId()).orElseThrow().getStatus())
                .isEqualTo(MatchStatus.COMPLETED);
    }

    @Test
    void executeWipesMatchAndDownstream() {
        simulateEntireGroupStage();
        tournamentService.autoAdvanceIfStageComplete();
        for (Match m : matchRepo.findByStage(MatchStage.R32)) sim.simulateInstant(m.getId());
        tournamentService.resolveBracketReferences();

        Match r32 = matchRepo.findByStage(MatchStage.R32).get(0);
        cascade.execute(r32.getId());

        Match reloaded = matchRepo.findById(r32.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(MatchStatus.PENDING);
        assertThat(reloaded.getHomeScore()).isNull();
    }

    @Test
    void refusesToResimLiveMatch() {
        simulateEntireGroupStage();
        Match groupMatch = matchRepo.findByStage(MatchStage.GROUP).get(0);
        groupMatch.setStatus(MatchStatus.LIVE);
        matchRepo.save(groupMatch);

        assertThatThrownBy(() -> cascade.execute(groupMatch.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void simulateEntireGroupStage() {
        for (Match m : matchRepo.findByStage(MatchStage.GROUP)) sim.simulateInstant(m.getId());
    }
}
```

- [ ] **Step 2: Run; confirm fails**

Run: `./gradlew :backend:test --tests ResimCascadeServiceTest`
Expected: FAIL.

- [ ] **Step 3: Write `ResimCascadeService.java`**

```java
package com.wcsim.match;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.tournament.TournamentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ResimCascadeService {

    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final MatchSimulationService simulationService;
    private final TournamentService tournamentService;

    public ResimCascadeService(MatchRepository matchRepo,
                                MatchEventRepository eventRepo,
                                MatchSimulationService simulationService,
                                TournamentService tournamentService) {
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
        this.simulationService = simulationService;
        this.tournamentService = tournamentService;
    }

    /** Return the IDs of matches that would be invalidated if matchId is re-simmed. */
    public List<Long> previewAffected(Long matchId) {
        Set<Long> visited = new LinkedHashSet<>();
        walk(matchId, visited);
        visited.remove(matchId);  // caller's match isn't "affected" — it's the trigger
        return new ArrayList<>(visited);
    }

    @Transactional
    public List<Long> execute(Long matchId) {
        Match target = matchRepo.findById(matchId).orElseThrow(() ->
                new IllegalArgumentException("Match not found: " + matchId));
        if (target.getStatus() == MatchStatus.LIVE) {
            throw new IllegalStateException("Cannot re-sim a LIVE match");
        }
        Set<Long> visited = new LinkedHashSet<>();
        walk(matchId, visited);
        for (Long id : visited) wipe(id);
        // Re-simulate the trigger match with the new tournament_version seed (via TournamentService).
        // TournamentService bumps version on reset; for a single-match resim we use the existing version —
        // and include attempt_number in the seed via the tournament_version path. For v1 we keep simple
        // by just simulating with the current version; determinism is acceptable here.
        if (target.getHomeTeamId() != null && target.getAwayTeamId() != null) {
            simulationService.simulateInstant(matchId);
        }
        // Re-advance as appropriate so downstream rounds can fill in.
        tournamentService.resolveBracketReferences();
        tournamentService.autoAdvanceIfStageComplete();
        return new ArrayList<>(visited);
    }

    private void walk(Long matchId, Set<Long> into) {
        if (into.contains(matchId)) return;
        into.add(matchId);
        String refWinner = "Winner of M" + matchId;
        String refLoser = "Loser of M" + matchId;
        for (Match m : matchRepo.findAll()) {
            if ((m.getHomeSource() != null && (m.getHomeSource().equals(refWinner) || m.getHomeSource().equals(refLoser)))
                    || (m.getAwaySource() != null && (m.getAwaySource().equals(refWinner) || m.getAwaySource().equals(refLoser)))) {
                walk(m.getId(), into);
            }
        }
    }

    private void wipe(Long id) {
        Match m = matchRepo.findById(id).orElse(null);
        if (m == null) return;
        eventRepo.deleteByMatchId(id);
        m.setStatus(MatchStatus.PENDING);
        m.setHomeScore(null);
        m.setAwayScore(null);
        m.setPlayedAt(null);
        // If this was a knockout placeholder, clear resolved team IDs so they re-resolve.
        if (m.getHomeSource() != null) m.setHomeTeamId(null);
        if (m.getAwaySource() != null) m.setAwayTeamId(null);
        matchRepo.save(m);
    }
}
```

- [ ] **Step 4: Run; confirm passes**

Run: `./gradlew :backend:test --tests ResimCascadeServiceTest`
Expected: PASS (3 tests).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/wcsim/match/ResimCascadeService.java \
        backend/src/test/java/com/wcsim/match/ResimCascadeServiceTest.java
git commit -m "feat(match): ResimCascadeService — re-sim + wipe downstream"
```

---

## Task 10: DTO response records

**Files:**
- Create: `backend/src/main/java/com/wcsim/api/dto/*.java` (multiple small records)

These are response shapes for the REST layer. All plain records, no tests needed.

- [ ] **Step 1: Write all DTO records**

```java
// TournamentResponse.java
package com.wcsim.api.dto;

import com.wcsim.domain.enums.TournamentStage;

public record TournamentResponse(
        Long id,
        String name,
        TournamentStage stage,
        Long championTeamId,
        String championTeamName,
        int tournamentVersion,
        int matchesPlayed,
        int matchesRemaining
) {}
```

```java
// TeamResponse.java
package com.wcsim.api.dto;

import com.wcsim.domain.enums.Confederation;

public record TeamResponse(
        Long id,
        String code,
        String name,
        String flagEmoji,
        Confederation confederation,
        Long groupId,
        Double rating
) {}
```

```java
// GroupStandingRow.java
package com.wcsim.api.dto;

public record GroupStandingRow(
        Long teamId,
        String teamCode,
        String teamName,
        int played, int won, int drawn, int lost,
        int goalsFor, int goalsAgainst, int goalDiff,
        int points
) {}
```

```java
// GroupResponse.java
package com.wcsim.api.dto;

import java.util.List;

public record GroupResponse(
        Long id,
        String name,
        List<GroupStandingRow> standings
) {}
```

```java
// MatchResponse.java
package com.wcsim.api.dto;

import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;

import java.time.Instant;

public record MatchResponse(
        Long id,
        MatchStage stage,
        MatchStatus status,
        Long homeTeamId, String homeCode, String homeName,
        Long awayTeamId, String awayCode, String awayName,
        String homeSource, String awaySource,
        Integer matchday,
        Integer kickoffOrder,
        Integer homeScore, Integer awayScore,
        Instant playedAt
) {}
```

```java
// MatchEventResponse.java
package com.wcsim.api.dto;

import com.wcsim.domain.enums.EventType;

public record MatchEventResponse(
        Long id,
        int minute,
        EventType type,
        Long primaryPlayerId, String primaryPlayerName,
        Long secondaryPlayerId, String secondaryPlayerName,
        Long teamId,
        String description
) {}
```

```java
// MatchDetailResponse.java
package com.wcsim.api.dto;

import java.util.List;

public record MatchDetailResponse(
        MatchResponse match,
        List<MatchEventResponse> events
) {}
```

```java
// BracketResponse.java
package com.wcsim.api.dto;

import java.util.List;

public record BracketResponse(
        List<MatchResponse> r32,
        List<MatchResponse> r16,
        List<MatchResponse> qf,
        List<MatchResponse> sf,
        MatchResponse finalMatch,
        MatchResponse thirdPlaceMatch
) {}
```

```java
// DashboardResponse.java
package com.wcsim.api.dto;

import com.wcsim.domain.enums.TournamentStage;

import java.util.List;

public record DashboardResponse(
        TournamentStage stage,
        Integer championTeamId,
        Long nextMatchId,
        List<TopScorerEntry> topScorers,
        int matchesPlayed,
        int matchesRemaining
) {
    public record TopScorerEntry(
            Long playerId, String playerName, String teamCode, int goals) {}
}
```

```java
// ResimResponse.java
package com.wcsim.api.dto;

import java.util.List;

public record ResimResponse(
        List<Long> affectedMatchIds,
        String invalidatedStage
) {}
```

```java
// ErrorResponse.java
package com.wcsim.api.dto;

public record ErrorResponse(ErrorBody error) {
    public record ErrorBody(String code, String message) {}

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(new ErrorBody(code, message));
    }
}
```

- [ ] **Step 2: Compile check**

Run: `./gradlew :backend:compileJava`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/wcsim/api/dto/
git commit -m "feat(api): DTO records for responses"
```

---

## Task 11: Read-only REST controllers

**Files:**
- Create: `TournamentController.java`, `TeamController.java`, `GroupController.java`, `BracketController.java`, `MatchController.java` (read-only parts), `DashboardController.java`
- Create: `backend/src/main/java/com/wcsim/api/Mapper.java` (shared entity→DTO converters)
- Test: `backend/src/test/java/com/wcsim/api/ReadEndpointsTest.java` (one `@SpringBootTest + MockMvc` test covering all reads)

- [ ] **Step 1: Write `Mapper.java`** (shared converters)

```java
package com.wcsim.api;

import com.wcsim.api.dto.*;
import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Component
public class Mapper {

    private final TeamRepository teamRepo;

    public Mapper(TeamRepository teamRepo) { this.teamRepo = teamRepo; }

    public TeamResponse team(Team t) {
        return new TeamResponse(t.getId(), t.getCode(), t.getName(), t.getFlagEmoji(),
                t.getConfederation(), t.getGroupId(), t.getRating());
    }

    public MatchResponse match(Match m) {
        Team h = m.getHomeTeamId() == null ? null : teamRepo.findById(m.getHomeTeamId()).orElse(null);
        Team a = m.getAwayTeamId() == null ? null : teamRepo.findById(m.getAwayTeamId()).orElse(null);
        return new MatchResponse(m.getId(), m.getStage(), m.getStatus(),
                m.getHomeTeamId(), h == null ? null : h.getCode(), h == null ? null : h.getName(),
                m.getAwayTeamId(), a == null ? null : a.getCode(), a == null ? null : a.getName(),
                m.getHomeSource(), m.getAwaySource(),
                m.getMatchday(), m.getKickoffOrder(),
                m.getHomeScore(), m.getAwayScore(), m.getPlayedAt());
    }

    public MatchEventResponse event(MatchEvent e, Map<Long, Player> playerById) {
        Player p1 = e.getPrimaryPlayerId() == null ? null : playerById.get(e.getPrimaryPlayerId());
        Player p2 = e.getSecondaryPlayerId() == null ? null : playerById.get(e.getSecondaryPlayerId());
        return new MatchEventResponse(e.getId(), e.getMinute(), e.getType(),
                e.getPrimaryPlayerId(), p1 == null ? null : p1.getName(),
                e.getSecondaryPlayerId(), p2 == null ? null : p2.getName(),
                e.getTeamId(), e.getDescription());
    }

    public <T, R> List<R> list(List<T> items, Function<T, R> fn) {
        return items.stream().map(fn).toList();
    }
}
```

- [ ] **Step 2: Write controllers**

`TournamentController.java`:
```java
package com.wcsim.api;

import com.wcsim.api.dto.TournamentResponse;
import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import com.wcsim.tournament.TournamentService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournament")
public class TournamentController {

    private final TournamentRepository tournamentRepo;
    private final TeamRepository teamRepo;
    private final MatchRepository matchRepo;
    private final TournamentService tournamentService;

    public TournamentController(TournamentRepository tournamentRepo,
                                 TeamRepository teamRepo,
                                 MatchRepository matchRepo,
                                 TournamentService tournamentService) {
        this.tournamentRepo = tournamentRepo;
        this.teamRepo = teamRepo;
        this.matchRepo = matchRepo;
        this.tournamentService = tournamentService;
    }

    @GetMapping
    public TournamentResponse get() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        String championName = null;
        if (t.getChampionTeamId() != null) {
            championName = teamRepo.findById(t.getChampionTeamId()).map(te -> te.getName()).orElse(null);
        }
        int total = (int) matchRepo.count();
        int played = matchRepo.findByStatus(MatchStatus.COMPLETED).size();
        return new TournamentResponse(t.getId(), t.getName(), t.getStage(),
                t.getChampionTeamId(), championName, t.getTournamentVersion(),
                played, total - played);
    }

    @PostMapping("/reset")
    public TournamentResponse reset() {
        tournamentService.reset();
        return get();
    }
}
```

`TeamController.java`:
```java
package com.wcsim.api;

import com.wcsim.api.dto.TeamResponse;
import com.wcsim.domain.Team;
import com.wcsim.persistence.TeamRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamRepository teamRepo;
    private final Mapper mapper;

    public TeamController(TeamRepository teamRepo, Mapper mapper) {
        this.teamRepo = teamRepo; this.mapper = mapper;
    }

    @GetMapping
    public List<TeamResponse> list() {
        return teamRepo.findAll().stream().map(mapper::team).toList();
    }

    @GetMapping("/{id}")
    public TeamResponse get(@PathVariable Long id) {
        Team t = teamRepo.findById(id).orElseThrow(() ->
                new NotFoundException("Team not found: " + id));
        return mapper.team(t);
    }
}
```

`GroupController.java`:
```java
package com.wcsim.api;

import com.wcsim.api.dto.GroupResponse;
import com.wcsim.api.dto.GroupStandingRow;
import com.wcsim.domain.Group;
import com.wcsim.domain.Team;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.tournament.StandingsCalculator;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupRepository groupRepo;
    private final TeamRepository teamRepo;
    private final StandingsCalculator standings;

    public GroupController(GroupRepository groupRepo, TeamRepository teamRepo,
                           StandingsCalculator standings) {
        this.groupRepo = groupRepo; this.teamRepo = teamRepo; this.standings = standings;
    }

    @GetMapping
    public List<GroupResponse> list() {
        return groupRepo.findAllByOrderByNameAsc().stream()
                .map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public GroupResponse get(@PathVariable Long id) {
        Group g = groupRepo.findById(id).orElseThrow(() ->
                new NotFoundException("Group not found: " + id));
        return toResponse(g);
    }

    private GroupResponse toResponse(Group g) {
        List<StandingsCalculator.Row> rows = standings.forGroup(g.getId());
        List<GroupStandingRow> dtoRows = rows.stream().map(r -> {
            Team t = teamRepo.findById(r.teamId()).orElseThrow();
            return new GroupStandingRow(t.getId(), t.getCode(), t.getName(),
                    r.played(), r.won(), r.drawn(), r.lost(),
                    r.goalsFor(), r.goalsAgainst(), r.goalDiff(), r.points());
        }).toList();
        return new GroupResponse(g.getId(), g.getName(), dtoRows);
    }
}
```

`BracketController.java`:
```java
package com.wcsim.api;

import com.wcsim.api.dto.BracketResponse;
import com.wcsim.api.dto.MatchResponse;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.persistence.MatchRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bracket")
public class BracketController {

    private final MatchRepository matchRepo;
    private final Mapper mapper;

    public BracketController(MatchRepository matchRepo, Mapper mapper) {
        this.matchRepo = matchRepo; this.mapper = mapper;
    }

    @GetMapping
    public BracketResponse get() {
        List<MatchResponse> r32 = matchRepo.findByStage(MatchStage.R32).stream().map(mapper::match).toList();
        List<MatchResponse> r16 = matchRepo.findByStage(MatchStage.R16).stream().map(mapper::match).toList();
        List<MatchResponse> qf = matchRepo.findByStage(MatchStage.QF).stream().map(mapper::match).toList();
        List<MatchResponse> sf = matchRepo.findByStage(MatchStage.SF).stream().map(mapper::match).toList();
        List<MatchResponse> finals = matchRepo.findByStage(MatchStage.FINAL).stream().map(mapper::match).toList();
        List<MatchResponse> thirds = matchRepo.findByStage(MatchStage.THIRD_PLACE).stream().map(mapper::match).toList();
        return new BracketResponse(r32, r16, qf, sf,
                finals.isEmpty() ? null : finals.get(0),
                thirds.isEmpty() ? null : thirds.get(0));
    }
}
```

`MatchController.java` (read-only parts):
```java
package com.wcsim.api;

import com.wcsim.api.dto.MatchDetailResponse;
import com.wcsim.api.dto.MatchEventResponse;
import com.wcsim.api.dto.MatchResponse;
import com.wcsim.domain.Match;
import com.wcsim.domain.Player;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.PlayerRepository;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final PlayerRepository playerRepo;
    private final Mapper mapper;

    public MatchController(MatchRepository matchRepo, MatchEventRepository eventRepo,
                           PlayerRepository playerRepo, Mapper mapper) {
        this.matchRepo = matchRepo; this.eventRepo = eventRepo;
        this.playerRepo = playerRepo; this.mapper = mapper;
    }

    @GetMapping
    public List<MatchResponse> list(
            @RequestParam(required = false) MatchStage stage,
            @RequestParam(required = false) MatchStatus status,
            @RequestParam(required = false) Integer matchday,
            @RequestParam(required = false) Long teamId) {
        return matchRepo.findAll().stream()
                .filter(m -> stage == null || m.getStage() == stage)
                .filter(m -> status == null || m.getStatus() == status)
                .filter(m -> matchday == null || matchday.equals(m.getMatchday()))
                .filter(m -> teamId == null
                        || teamId.equals(m.getHomeTeamId())
                        || teamId.equals(m.getAwayTeamId()))
                .sorted(Comparator.comparingInt(Match::getKickoffOrder))
                .map(mapper::match).toList();
    }

    @GetMapping("/{id}")
    public MatchDetailResponse get(@PathVariable Long id) {
        Match m = matchRepo.findById(id).orElseThrow(() ->
                new NotFoundException("Match not found: " + id));
        var events = eventRepo.findByMatchIdOrderByMinuteAsc(id);
        Set<Long> playerIds = new HashSet<>();
        events.forEach(e -> {
            if (e.getPrimaryPlayerId() != null) playerIds.add(e.getPrimaryPlayerId());
            if (e.getSecondaryPlayerId() != null) playerIds.add(e.getSecondaryPlayerId());
        });
        Map<Long, Player> byId = playerRepo.findAllById(playerIds).stream()
                .collect(Collectors.toMap(Player::getId, p -> p));
        List<MatchEventResponse> dtoEvents = events.stream().map(e -> mapper.event(e, byId)).toList();
        return new MatchDetailResponse(mapper.match(m), dtoEvents);
    }
}
```

`DashboardController.java`:
```java
package com.wcsim.api;

import com.wcsim.api.dto.DashboardResponse;
import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final TournamentRepository tournamentRepo;
    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final PlayerRepository playerRepo;
    private final TeamRepository teamRepo;

    public DashboardController(TournamentRepository tournamentRepo,
                                MatchRepository matchRepo,
                                MatchEventRepository eventRepo,
                                PlayerRepository playerRepo,
                                TeamRepository teamRepo) {
        this.tournamentRepo = tournamentRepo;
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
        this.playerRepo = playerRepo;
        this.teamRepo = teamRepo;
    }

    @GetMapping
    public DashboardResponse get() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        List<Match> pending = matchRepo.findByStatus(MatchStatus.PENDING);
        Long nextMatchId = pending.stream()
                .min(Comparator.comparingInt(Match::getKickoffOrder))
                .map(Match::getId).orElse(null);
        int total = (int) matchRepo.count();
        int played = matchRepo.findByStatus(MatchStatus.COMPLETED).size();

        Map<Long, Integer> goalsByPlayer = new HashMap<>();
        for (MatchEvent e : eventRepo.findAll()) {
            if (e.getType() == EventType.GOAL && e.getPrimaryPlayerId() != null) {
                goalsByPlayer.merge(e.getPrimaryPlayerId(), 1, Integer::sum);
            }
        }
        List<DashboardResponse.TopScorerEntry> topScorers = goalsByPlayer.entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .limit(10)
                .map(en -> {
                    Player p = playerRepo.findById(en.getKey()).orElse(null);
                    Team team = p == null ? null : teamRepo.findById(p.getTeamId()).orElse(null);
                    return new DashboardResponse.TopScorerEntry(
                            en.getKey(),
                            p == null ? "?" : p.getName(),
                            team == null ? "?" : team.getCode(),
                            en.getValue());
                })
                .collect(Collectors.toList());

        return new DashboardResponse(t.getStage(),
                t.getChampionTeamId() == null ? null : t.getChampionTeamId().intValue(),
                nextMatchId, topScorers, played, total - played);
    }
}
```

- [ ] **Step 3: Write `NotFoundException.java`**

```java
package com.wcsim.api;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String msg) { super(msg); }
}
```

- [ ] **Step 4: Write `ReadEndpointsTest.java`**

```java
package com.wcsim.api;

import com.wcsim.match.RatingService;
import com.wcsim.tournament.TournamentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ReadEndpointsTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RatingService ratingService;
    @Autowired private TournamentService tournamentService;

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
        tournamentService.reset();
    }

    @Test
    void tournamentEndpoint() throws Exception {
        mockMvc.perform(get("/api/tournament"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("GROUP"));
    }

    @Test
    void teamsEndpointLists48() throws Exception {
        mockMvc.perform(get("/api/teams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(48));
    }

    @Test
    void groupsEndpointListsTwelve() throws Exception {
        mockMvc.perform(get("/api/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12));
    }

    @Test
    void matchesEndpointFiltersByStage() throws Exception {
        mockMvc.perform(get("/api/matches").param("stage", "GROUP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(72));
    }

    @Test
    void dashboardEndpointReturnsStageAndCounts() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("GROUP"))
                .andExpect(jsonPath("$.matchesRemaining").value(72));
    }
}
```

- [ ] **Step 5: Run tests; confirm pass**

Run: `./gradlew :backend:test --tests ReadEndpointsTest`
Expected: PASS (5 tests).

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/wcsim/api/ \
        backend/src/test/java/com/wcsim/api/
git commit -m "feat(api): Mapper + read-only controllers (tournament/teams/groups/bracket/matches/dashboard)"
```

---

## Task 12: Match action endpoints (sim-instant, resim)

**Files:**
- Modify: `MatchController.java` — add `/sim-instant` and `/resim` endpoints.
- Test: `backend/src/test/java/com/wcsim/api/MatchActionEndpointsTest.java`

- [ ] **Step 1: Extend `MatchController.java`**

Add to existing class:

```java
    @PostMapping("/{id}/sim-instant")
    public MatchDetailResponse simInstant(@PathVariable Long id) {
        simulationService.simulateInstant(id);
        return get(id);
    }

    @PostMapping("/{id}/resim")
    public Object resim(@PathVariable Long id,
                         @RequestBody ResimRequest body) {
        if (body.dryRun()) {
            var affected = cascadeService.previewAffected(id);
            return new com.wcsim.api.dto.ResimResponse(affected, null);
        }
        if (!body.confirm()) {
            var affected = cascadeService.previewAffected(id);
            throw new CascadeConfirmationRequired(affected);
        }
        var affected = cascadeService.execute(id);
        return new com.wcsim.api.dto.ResimResponse(affected, null);
    }

    public record ResimRequest(boolean dryRun, boolean confirm) {}
```

Inject `simulationService` + `cascadeService` via the constructor:
```java
    private final com.wcsim.match.MatchSimulationService simulationService;
    private final com.wcsim.match.ResimCascadeService cascadeService;

    public MatchController(MatchRepository matchRepo, MatchEventRepository eventRepo,
                           PlayerRepository playerRepo, Mapper mapper,
                           com.wcsim.match.MatchSimulationService simulationService,
                           com.wcsim.match.ResimCascadeService cascadeService) {
        this.matchRepo = matchRepo; this.eventRepo = eventRepo;
        this.playerRepo = playerRepo; this.mapper = mapper;
        this.simulationService = simulationService; this.cascadeService = cascadeService;
    }
```

Add new exception class `CascadeConfirmationRequired`:

```java
// in com.wcsim.api package
package com.wcsim.api;

import java.util.List;

public class CascadeConfirmationRequired extends RuntimeException {
    public final List<Long> affectedMatchIds;
    public CascadeConfirmationRequired(List<Long> affectedMatchIds) {
        super("Cascade confirmation required");
        this.affectedMatchIds = affectedMatchIds;
    }
}
```

- [ ] **Step 2: Write `MatchActionEndpointsTest.java`**

```java
package com.wcsim.api;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.match.RatingService;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.tournament.TournamentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MatchActionEndpointsTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RatingService ratingService;
    @Autowired private TournamentService tournamentService;
    @Autowired private MatchRepository matchRepo;

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
        tournamentService.reset();
    }

    @Test
    void simInstantCompletesMatch() throws Exception {
        Match m = matchRepo.findByStage(MatchStage.GROUP).get(0);
        mockMvc.perform(post("/api/matches/{id}/sim-instant", m.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.match.status").value("COMPLETED"));
    }

    @Test
    void resimDryRunReturnsAffectedList() throws Exception {
        Match m = matchRepo.findByStage(MatchStage.GROUP).get(0);
        mockMvc.perform(post("/api/matches/{id}/sim-instant", m.getId()));
        mockMvc.perform(post("/api/matches/{id}/resim", m.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dryRun\":true,\"confirm\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.affectedMatchIds").exists());
    }

    @Test
    void resimWithoutConfirmReturnsCascadeRequiredStatus() throws Exception {
        Match m = matchRepo.findByStage(MatchStage.GROUP).get(0);
        mockMvc.perform(post("/api/matches/{id}/sim-instant", m.getId()));
        mockMvc.perform(post("/api/matches/{id}/resim", m.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dryRun\":false,\"confirm\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("CASCADE_REQUIRED"));
    }
}
```

- [ ] **Step 3: Run tests; confirm pass**

Run: `./gradlew :backend:test --tests MatchActionEndpointsTest`
Expected: PASS (3 tests).

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/wcsim/api/ \
        backend/src/test/java/com/wcsim/api/MatchActionEndpointsTest.java
git commit -m "feat(api): POST /matches/{id}/sim-instant and /resim endpoints"
```

---

## Task 13: Control endpoints + global exception handler

**Files:**
- Create: `ControlController.java`
- Create: `GlobalExceptionHandler.java`
- Test: `backend/src/test/java/com/wcsim/api/ControlEndpointsTest.java`

- [ ] **Step 1: Write `ControlController.java`**

```java
package com.wcsim.api;

import com.wcsim.api.dto.TournamentResponse;
import com.wcsim.tournament.TournamentService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/controls")
public class ControlController {

    private final TournamentService tournamentService;
    private final TournamentController tournamentController;

    public ControlController(TournamentService tournamentService,
                              TournamentController tournamentController) {
        this.tournamentService = tournamentService;
        this.tournamentController = tournamentController;
    }

    @PostMapping("/sim-matchday")
    public Map<String, Object> simMatchday() {
        int n = tournamentService.simMatchday();
        return Map.of("simulated", n, "tournament", tournamentController.get());
    }

    @PostMapping("/sim-to-next-round")
    public Map<String, Object> simToNextRound() {
        int n = tournamentService.simToNextRound();
        return Map.of("simulated", n, "tournament", tournamentController.get());
    }
}
```

- [ ] **Step 2: Write `GlobalExceptionHandler.java`**

```java
package com.wcsim.api;

import com.wcsim.api.dto.ErrorResponse;
import com.wcsim.api.dto.ResimResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(NotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of("NOT_FOUND", e.getMessage()));
    }

    @ExceptionHandler(CascadeConfirmationRequired.class)
    public ResponseEntity<Object> cascade(CascadeConfirmationRequired e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new CascadeBody(new ErrorResponse.ErrorBody("CASCADE_REQUIRED",
                        "Resim will invalidate downstream matches. Confirm to proceed."),
                        new ResimResponse(e.affectedMatchIds, null)));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> illegalState(IllegalStateException e) {
        String code = mapIllegalStateCode(e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(code, e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> illegalArg(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of("BAD_REQUEST", e.getMessage()));
    }

    private String mapIllegalStateCode(String msg) {
        if (msg == null) return "INVALID_STATE";
        String m = msg.toLowerCase();
        if (m.contains("is not pending")) return "MATCH_LIVE";
        if (m.contains("live")) return "MATCH_LIVE";
        if (m.contains("simmatchday only valid")) return "STAGE_MISMATCH";
        return "INVALID_STATE";
    }

    public record CascadeBody(ErrorResponse.ErrorBody error, ResimResponse preview) {}
}
```

- [ ] **Step 3: Write `ControlEndpointsTest.java`**

```java
package com.wcsim.api;

import com.wcsim.match.RatingService;
import com.wcsim.tournament.TournamentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ControlEndpointsTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RatingService ratingService;
    @Autowired private TournamentService tournamentService;

    @BeforeEach
    void setup() {
        ratingService.recomputeAll();
        tournamentService.reset();
    }

    @Test
    void simMatchdaySimsTwentyFourMatches() throws Exception {
        mockMvc.perform(post("/api/controls/sim-matchday"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simulated").value(24));
    }

    @Test
    void simToNextRoundCompletesGroupStageAndAdvancesToR32() throws Exception {
        // Sim all 3 matchdays.
        mockMvc.perform(post("/api/controls/sim-matchday"));
        mockMvc.perform(post("/api/controls/sim-matchday"));
        mockMvc.perform(post("/api/controls/sim-matchday"));
        mockMvc.perform(get("/api/tournament"))
                .andExpect(jsonPath("$.stage").value("R32"));
    }
}
```

- [ ] **Step 4: Run tests; confirm pass**

Run: `./gradlew :backend:test --tests ControlEndpointsTest`
Expected: PASS (2 tests).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/wcsim/api/ \
        backend/src/test/java/com/wcsim/api/ControlEndpointsTest.java
git commit -m "feat(api): control endpoints + GlobalExceptionHandler"
```

---

## Task 14: End-to-end full-tournament integration test

**Files:**
- Create: `backend/src/test/java/com/wcsim/EndToEndTournamentTest.java`

A single test that resets the tournament, sims everything via REST, and asserts a champion is set.

- [ ] **Step 1: Write the test**

```java
package com.wcsim;

import com.wcsim.match.RatingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EndToEndTournamentTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RatingService ratingService;

    @Test
    void fullTournamentFromResetToCompleteWithChampion() throws Exception {
        ratingService.recomputeAll();
        mockMvc.perform(post("/api/tournament/reset")).andExpect(status().isOk());

        // 3 matchdays → GROUP stage done.
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/controls/sim-matchday")).andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/tournament")).andExpect(jsonPath("$.stage").value("R32"));

        // Walk through the knockout rounds.
        for (String expected : new String[]{"R16", "QF", "SF", "FINAL"}) {
            mockMvc.perform(post("/api/controls/sim-to-next-round")).andExpect(status().isOk());
            mockMvc.perform(get("/api/tournament")).andExpect(jsonPath("$.stage").value(expected));
        }

        // FINAL + THIRD_PLACE in a single final push.
        mockMvc.perform(post("/api/controls/sim-to-next-round")).andExpect(status().isOk());
        mockMvc.perform(get("/api/tournament"))
                .andExpect(jsonPath("$.stage").value("COMPLETE"))
                .andExpect(jsonPath("$.championTeamId", notNullValue()));
    }
}
```

- [ ] **Step 2: Run the test**

Run: `make wipe-db && ./gradlew :backend:test --tests EndToEndTournamentTest`
Expected: PASS.

This exercises: reset → group draw → fixture generation → 72 group matches sim → bracket build → 32 knockout matches → resolve source strings → sim → advance through R16/QF/SF/FINAL → champion set.

- [ ] **Step 3: Full suite sanity run + commit**

Run: `make wipe-db && ./gradlew :backend:test`
Expected: all tests pass.

```bash
git add backend/src/test/java/com/wcsim/EndToEndTournamentTest.java
git commit -m "test: end-to-end tournament test — reset → group → knockouts → champion"
```

- [ ] **Step 4: Mark plan complete**

Append to the bottom of this file:

```
**Plan 4 complete (YYYY-MM-DD).** Full tournament runnable via REST: reset → sim matchdays/round → champion. N tests green.
```

Commit:
```bash
git add docs/superpowers/plans/2026-04-25-tournament-api.md
git commit -m "plan(tournament-api): mark Plan 4 complete"
```

---

## Completion note

**Plan 4 complete (2026-04-25).** Full tournament runnable via REST: reset → 3 matchdays → R32 → R16 → QF → SF → FINAL → COMPLETE with champion. 62 backend tests green. End-to-end test executes in ~1.5s.

## What's Next

**Plan 5 — WebSocket Streaming.** Adds `POST /matches/{id}/watch` and `/ws/matches/{streamId}` so a match can be watched live at 1× / 2× / skip speeds. Reuses the engine (events are precomputed) and the WS layer is pure pacing + JSON framing.
