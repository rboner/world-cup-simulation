package com.wcsim.seeder.model;

import java.util.Map;

public record ScrapedPlayer(
        String teamCode,
        String name,
        String position,       // GK / DEF / MID / ATT
        String subPosition,    // GK / CB / FB / DM / CM / AM / WG / ST
        int age,
        Integer jerseyNumber,
        Map<String, Integer> attributes,
        String photoUrl
) {}
