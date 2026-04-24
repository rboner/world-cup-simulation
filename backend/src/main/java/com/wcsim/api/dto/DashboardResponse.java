package com.wcsim.api.dto;

import com.wcsim.domain.enums.TournamentStage;

import java.util.List;

public record DashboardResponse(
        TournamentStage stage,
        Long championTeamId,
        Long nextMatchId,
        List<TopScorerEntry> topScorers,
        int matchesPlayed,
        int matchesRemaining
) {
    public record TopScorerEntry(
            Long playerId, String playerName, String teamCode, int goals) {}
}
