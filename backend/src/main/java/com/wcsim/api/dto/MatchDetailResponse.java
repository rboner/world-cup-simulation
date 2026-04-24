package com.wcsim.api.dto;

import java.util.List;

public record MatchDetailResponse(
        MatchResponse match,
        List<MatchEventResponse> events
) {}
