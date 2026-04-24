package com.wcsim.api.dto;

import com.wcsim.domain.enums.Confederation;

public record TeamResponse(
        Long id,
        String code,
        String name,
        String flagEmoji,
        Confederation confederation,
        Long groupId,
        Double rating
) {}
