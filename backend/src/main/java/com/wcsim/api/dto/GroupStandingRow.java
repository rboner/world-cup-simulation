package com.wcsim.api.dto;

public record GroupStandingRow(
        Long teamId,
        String teamCode,
        String teamName,
        String flagEmoji,
        int played, int won, int drawn, int lost,
        int goalsFor, int goalsAgainst, int goalDiff,
        int points
) {}
