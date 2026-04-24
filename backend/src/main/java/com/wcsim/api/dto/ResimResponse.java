package com.wcsim.api.dto;

import java.util.List;

public record ResimResponse(
        List<Long> affectedMatchIds,
        String invalidatedStage
) {}
