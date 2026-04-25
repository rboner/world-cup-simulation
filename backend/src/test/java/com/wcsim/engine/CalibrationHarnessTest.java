package com.wcsim.engine;

import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.Position;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("slow")
class CalibrationHarnessTest {

    private static final int MATCHES = 10_000;

    @Test
    void meanGoalsPerMatchIsReasonable() {
        MatchEngine engine = new MatchEngine();
        Lineup a = uniformLineup(1L, 13);
        Lineup b = uniformLineup(2L, 13);

        long totalGoals = 0;
        for (int i = 0; i < MATCHES; i++) {
            MatchOutput out = engine.simulate(new MatchInput(a, b, i));
            totalGoals += out.homeScore() + out.awayScore();
        }
        double mean = (double) totalGoals / MATCHES;
        assertThat(mean).isBetween(1.5, 4.0);
    }

    @Test
    void strongerTeamWinsMajorityOfMatches() {
        MatchEngine engine = new MatchEngine();
        Lineup strong = uniformLineup(1L, 17);
        Lineup weak = uniformLineup(2L, 10);
        int strongWins = 0, weakWins = 0;
        for (int i = 0; i < MATCHES; i++) {
            MatchOutput out = engine.simulate(new MatchInput(strong, weak, i));
            if (out.homeScore() > out.awayScore()) strongWins++;
            else if (out.homeScore() < out.awayScore()) weakWins++;
        }
        assertThat(strongWins).isGreaterThan(weakWins * 2);
    }

    @Test
    void allEventTypesAppearAcrossSample() {
        MatchEngine engine = new MatchEngine();
        Lineup a = uniformLineup(1L, 14);
        Lineup b = uniformLineup(2L, 14);
        EnumSet<EventType> seen = EnumSet.noneOf(EventType.class);
        // Run as knockout matches so EXTRA_TIME / PENALTY_* event paths can fire on ties.
        for (int i = 0; i < 500 && seen.size() < EventType.values().length; i++) {
            for (EngineEvent e : engine.simulate(new MatchInput(a, b, i, true)).events()) {
                seen.add(e.type());
            }
        }
        for (EventType t : EventType.values()) {
            assertThat(seen).as("event %s should appear in 500 matches", t).contains(t);
        }
    }

    private Lineup uniformLineup(long teamId, int level) {
        List<EnginePlayer> squad = new ArrayList<>();
        for (int i = 0; i < 3; i++) squad.add(player(teamId * 100 + i, Position.GK, "GK", level));
        for (int i = 0; i < 5; i++) squad.add(player(teamId * 100 + 10 + i, Position.DEF, "CB", level));
        for (int i = 0; i < 7; i++) squad.add(player(teamId * 100 + 20 + i, Position.MID, "CM", level));
        for (int i = 0; i < 5; i++) squad.add(player(teamId * 100 + 30 + i, Position.ATT, "ST", level));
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
