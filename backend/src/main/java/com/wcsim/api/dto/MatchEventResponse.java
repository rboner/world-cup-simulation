package com.wcsim.api.dto;

import com.wcsim.domain.enums.EventType;

public record MatchEventResponse(
        Long id,
        int minute,
        EventType type,
        Long primaryPlayerId, String primaryPlayerName,
        Long secondaryPlayerId, String secondaryPlayerName,
        Long teamId,
        String description
) {}
