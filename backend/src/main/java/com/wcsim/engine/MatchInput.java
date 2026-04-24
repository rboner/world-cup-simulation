package com.wcsim.engine;

public record MatchInput(
        Lineup home,
        Lineup away,
        long seed
) {}
