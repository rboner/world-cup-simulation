package com.wcsim.engine;

import java.util.List;

public record MatchOutput(
        List<EngineEvent> events,
        int homeScore,
        int awayScore
) {}
