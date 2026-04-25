package com.wcsim.engine;

public record MatchInput(
        Lineup home,
        Lineup away,
        long seed,
        boolean knockout
) {
    public MatchInput(Lineup home, Lineup away, long seed) {
        this(home, away, seed, false);
    }
}
