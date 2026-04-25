package com.wcsim.api.dto;

import java.util.List;

public record SquadResponse(
        TeamResponse team,
        List<PlayerResponse> players
) {}
