package com.wcsim.engine;

import com.wcsim.domain.enums.EventType;

public record EngineEvent(
        int minute,
        EventType type,
        Long primaryPlayerId,
        Long secondaryPlayerId,
        Long teamId,
        String description
) {}
