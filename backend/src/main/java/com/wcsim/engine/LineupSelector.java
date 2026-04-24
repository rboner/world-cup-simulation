package com.wcsim.engine;

import com.wcsim.domain.enums.Position;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class LineupSelector {

    private LineupSelector() {}

    public static Lineup select(Long teamId, List<EnginePlayer> squad) {
        if (squad.size() < 11) {
            throw new IllegalArgumentException(
                    "Squad must have at least 11 players (got " + squad.size() + ")");
        }

        List<EnginePlayer> remaining = new ArrayList<>(squad);
        List<EnginePlayer> starters = new ArrayList<>();

        pickTopByPosition(remaining, starters, Position.GK, 1);
        pickTopByPosition(remaining, starters, Position.DEF, 4);
        pickTopByPosition(remaining, starters, Position.MID, 4);
        pickTopByPosition(remaining, starters, Position.ATT, 2);

        while (starters.size() < 11 && !remaining.isEmpty()) {
            EnginePlayer best = remaining.stream()
                    .max(Comparator.comparingInt(p -> PositionScorer.score(p, p.subPosition())))
                    .orElseThrow();
            remaining.remove(best);
            starters.add(best);
        }

        remaining.sort(Comparator.<EnginePlayer>comparingInt(
                p -> PositionScorer.score(p, p.subPosition())).reversed());
        List<EnginePlayer> bench = new ArrayList<>(remaining.subList(0, Math.min(12, remaining.size())));

        return new Lineup(teamId, starters, bench);
    }

    private static void pickTopByPosition(List<EnginePlayer> pool, List<EnginePlayer> into,
                                          Position position, int count) {
        List<EnginePlayer> candidates = pool.stream()
                .filter(p -> p.position() == position)
                .sorted(Comparator.<EnginePlayer>comparingInt(
                        p -> PositionScorer.score(p, p.subPosition())).reversed())
                .toList();
        for (int i = 0; i < count && i < candidates.size(); i++) {
            into.add(candidates.get(i));
            pool.remove(candidates.get(i));
        }
    }
}
