package com.wcsim.engine;

import java.util.List;

public record Lineup(
        Long teamId,
        List<EnginePlayer> starters,
        List<EnginePlayer> bench
) {
    public Lineup {
        if (starters.size() != 11) {
            throw new IllegalArgumentException("Lineup must have exactly 11 starters, got " + starters.size());
        }
    }
}
