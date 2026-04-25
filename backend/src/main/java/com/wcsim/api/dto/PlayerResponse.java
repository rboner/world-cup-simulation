package com.wcsim.api.dto;

import com.wcsim.domain.enums.Position;

import java.util.Map;

public record PlayerResponse(
        Long id,
        String name,
        Position position,
        String subPosition,
        int age,
        Integer jerseyNumber,
        Map<String, Integer> attributes,
        String photoUrl
) {}
