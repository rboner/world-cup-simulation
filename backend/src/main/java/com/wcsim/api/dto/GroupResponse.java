package com.wcsim.api.dto;

import java.util.List;

public record GroupResponse(
        Long id,
        String name,
        List<GroupStandingRow> standings
) {}
