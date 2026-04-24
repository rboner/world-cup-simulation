package com.wcsim.engine;

import com.wcsim.domain.enums.Position;

import java.util.Map;

public record EnginePlayer(
        Long id,
        String name,
        Position position,
        String subPosition,
        Map<String, Integer> attributes
) {}
