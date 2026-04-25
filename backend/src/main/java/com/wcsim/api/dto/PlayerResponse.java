package com.wcsim.api.dto;

import com.wcsim.domain.enums.Position;

import java.time.LocalDate;
import java.util.Map;

public record PlayerResponse(
        Long id,
        String name,
        Position position,
        String subPosition,
        LocalDate birthDate,
        Integer jerseyNumber,
        Map<String, Integer> attributes,
        String photoUrl
) {}
