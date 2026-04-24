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
