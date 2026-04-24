package com.wcsim.api.dto;

import java.util.List;

public record BracketResponse(
        List<MatchResponse> r32,
        List<MatchResponse> r16,
        List<MatchResponse> qf,
        List<MatchResponse> sf,
        MatchResponse finalMatch,
        MatchResponse thirdPlaceMatch
) {}
