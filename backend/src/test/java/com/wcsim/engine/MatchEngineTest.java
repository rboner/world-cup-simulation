package com.wcsim.engine;

import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.Position;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MatchEngineTest {

    @Test
    void emitsKickoffHalftimeAndFulltime() {
        MatchOutput out = simulate(42L);
        List<EventType> types = out.events().stream().map(EngineEvent::type).toList();
        assertThat(types).contains(EventType.KICKOFF, EventType.HALFTIME, EventType.FULLTIME);
    }

    @Test
    void firstEventIsKickoffAtMinute1() {
        EngineEvent first = simulate(1L).events().get(0);
        assertThat(first.type()).isEqualTo(EventType.KICKOFF);
        assertThat(first.minute()).isEqualTo(1);
    }

    @Test
    void lastEventIsFulltime() {
        List<EngineEvent> events = simulate(1L).events();
        EngineEvent last = events.get(events.size() - 1);
        assertThat(last.type()).isEqualTo(EventType.FULLTIME);
        assertThat(last.minute()).isGreaterThanOrEqualTo(90);
    }

    @Test
    void allEventsAreInChronologicalOrder() {
        List<EngineEvent> events = simulate(2L).events();
        int prev = -1;
        for (EngineEvent e : events) {
            assertThat(e.minute()).as("chrono at %s", e).isGreaterThanOrEqualTo(prev);
            prev = e.minute();
        }
    }

    @Test
    void sameSeedProducesIdenticalOutput() {
        MatchOutput a = simulate(99L);
        MatchOutput b = simulate(99L);
        assertThat(a.events()).isEqualTo(b.events());
        assertThat(a.homeScore()).isEqualTo(b.homeScore());
        assertThat(a.awayScore()).isEqualTo(b.awayScore());
    }

    @Test
    void differentSeedsProduceDifferentOutput() {
        MatchOutput a = simulate(1L);
        MatchOutput b = simulate(2L);
        assertThat(a.events()).isNotEqualTo(b.events());
    }

    @Test
    void goalEventsHaveScorerAndTeam() {
        MatchOutput out = simulate(12345L);
        for (EngineEvent e : out.events()) {
            if (e.type() == EventType.GOAL) {
                assertThat(e.primaryPlayerId()).isNotNull();
                assertThat(e.teamId()).isIn(1L, 2L);
            }
        }
    }

    @Test
    void finalScoreMatchesGoalEventCounts() {
        MatchOutput out = simulate(42L);
        long home = out.events().stream()
                .filter(e -> e.type() == EventType.GOAL && e.teamId().equals(1L)).count();
        long away = out.events().stream()
                .filter(e -> e.type() == EventType.GOAL && e.teamId().equals(2L)).count();
        assertThat((long) out.homeScore()).isEqualTo(home);
        assertThat((long) out.awayScore()).isEqualTo(away);
    }

    private MatchOutput simulate(long seed) {
        return new MatchEngine().simulate(new MatchInput(buildLineup(1L), buildLineup(2L), seed));
    }

    private Lineup buildLineup(long teamId) {
        List<EnginePlayer> squad = new ArrayList<>();
        for (int i = 0; i < 3; i++) squad.add(player(teamId * 100 + i, Position.GK, "GK", 14));
        for (int i = 0; i < 5; i++) squad.add(player(teamId * 100 + 10 + i, Position.DEF, "CB", 13));
        for (int i = 0; i < 7; i++) squad.add(player(teamId * 100 + 20 + i, Position.MID, "CM", 13));
        for (int i = 0; i < 5; i++) squad.add(player(teamId * 100 + 30 + i, Position.ATT, "ST", 14));
        return LineupSelector.select(teamId, squad);
    }

    private EnginePlayer player(long id, Position pos, String sub, int level) {
        return new EnginePlayer(id, "P" + id, pos, sub, Map.ofEntries(
                Map.entry("handling", level),
                Map.entry("reflexes", level),
                Map.entry("aerial_ability", level),
                Map.entry("tackling", level),
                Map.entry("heading", level),
                Map.entry("positioning", level),
                Map.entry("composure", level),
                Map.entry("stamina", level),
                Map.entry("aggression", level),
                Map.entry("passing", level),
                Map.entry("pace", level),
                Map.entry("shooting", level),
                Map.entry("finishing", level)));
    }
}
