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
