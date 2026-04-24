package com.wcsim.engine;

import com.wcsim.domain.enums.Position;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PositionScorerTest {

    @Test
    void stWithHighShootingOutranksStWithLowShooting() {
        EnginePlayer hot = new EnginePlayer(1L, "Hot ST", Position.ATT, "ST",
                Map.of("shooting", 18, "finishing", 18, "positioning", 17, "pace", 17, "composure", 16, "heading", 14, "stamina", 15));
        EnginePlayer mid = new EnginePlayer(2L, "Mid ST", Position.ATT, "ST",
                Map.of("shooting", 12, "finishing", 12, "positioning", 12, "pace", 13, "composure", 12, "heading", 11, "stamina", 13));
        assertThat(PositionScorer.score(hot, "ST")).isGreaterThan(PositionScorer.score(mid, "ST"));
    }

    @Test
    void gkScoreDrivenByHandlingReflexes() {
        EnginePlayer topGk = new EnginePlayer(1L, "Top GK", Position.GK, "GK",
                Map.of("handling", 19, "reflexes", 19, "aerial_ability", 16, "positioning", 16, "composure", 15));
        EnginePlayer weakGk = new EnginePlayer(2L, "Weak GK", Position.GK, "GK",
                Map.of("handling", 9, "reflexes", 9, "aerial_ability", 10, "positioning", 10, "composure", 9));
        assertThat(PositionScorer.score(topGk, "GK")).isGreaterThan(70);
        assertThat(PositionScorer.score(weakGk, "GK")).isLessThan(60);
    }

    @Test
    void scoreAlwaysInOneToHundred() {
        EnginePlayer p = new EnginePlayer(1L, "P", Position.MID, "CM", Map.of("passing", 15));
        for (String sub : new String[]{"GK", "CB", "FB", "DM", "CM", "AM", "WG", "ST"}) {
            int s = PositionScorer.score(p, sub);
            assertThat(s).as("score at %s", sub).isBetween(1, 100);
        }
    }

    @Test
    void missingAttributesTreatedAsTen() {
        EnginePlayer bare = new EnginePlayer(1L, "Bare", Position.MID, "CM", Map.of());
        assertThat(PositionScorer.score(bare, "CM")).isBetween(40, 60);
    }

    @Test
    void mismatchedSubPositionLowersScore() {
        EnginePlayer striker = new EnginePlayer(1L, "ST", Position.ATT, "ST",
                Map.of("shooting", 18, "finishing", 18, "positioning", 17, "pace", 17,
                        "tackling", 4, "heading", 10));
        assertThat(PositionScorer.score(striker, "CB")).isLessThan(PositionScorer.score(striker, "ST"));
    }
}
