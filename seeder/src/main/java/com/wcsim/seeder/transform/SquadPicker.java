package com.wcsim.seeder.transform;

import com.wcsim.seeder.config.AttributeDefaults;
import com.wcsim.seeder.model.FifaPlayerRow;
import com.wcsim.seeder.model.ScrapedPlayer;
import com.wcsim.seeder.model.TeamSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SquadPicker {

    private final Map<String, TeamSpec> teamByNation;
    private final List<TeamSpec> allTeams;
    private final AttributeDefaults defaults;
    private final int perNation;
    private final int minNation;

    public SquadPicker(List<TeamSpec> teams, AttributeDefaults defaults,
                       int perNation, int minNation) {
        this.allTeams = teams;
        this.defaults = defaults;
        this.perNation = perNation;
        this.minNation = minNation;
        this.teamByNation = new HashMap<>();
        for (TeamSpec t : teams) {
            for (String variant : t.fifaNationStrings()) {
                teamByNation.put(variant.trim().toLowerCase(), t);
            }
        }
    }

    public List<ScrapedPlayer> pick(List<FifaPlayerRow> rows) {
        Map<String, List<FifaPlayerRow>> byTeam = new HashMap<>();
        for (FifaPlayerRow r : rows) {
            if (r.nation == null) continue;
            TeamSpec team = teamByNation.get(r.nation.trim().toLowerCase());
            if (team == null) continue;
            byTeam.computeIfAbsent(team.code(), k -> new ArrayList<>()).add(r);
        }
        for (List<FifaPlayerRow> list : byTeam.values()) {
            list.sort(Comparator.comparingInt((FifaPlayerRow r) ->
                    r.overall == null ? 0 : r.overall).reversed());
        }

        List<ScrapedPlayer> out = new ArrayList<>();
        for (TeamSpec team : allTeams) {
            List<FifaPlayerRow> real = byTeam.getOrDefault(team.code(), List.of());
            int realCount = Math.min(real.size(), perNation);
            for (int i = 0; i < realCount; i++) {
                out.add(toScraped(team.code(), real.get(i)));
            }
            for (int i = realCount; i < minNation; i++) {
                out.add(filler(team.code(), i + 1));
            }
        }
        return out;
    }

    private ScrapedPlayer toScraped(String teamCode, FifaPlayerRow r) {
        PositionMapper.Result posr = PositionMapper.map(r.primaryPosition);
        Map<String, Integer> attrs = AttributeRescaler.toAttributes(r, posr.position());
        return new ScrapedPlayer(
                teamCode,
                r.name,
                posr.position(),
                posr.subPosition(),
                r.age == null ? 25 : r.age,
                null,
                attrs,
                null
        );
    }

    private ScrapedPlayer filler(String teamCode, int slot) {
        String[] rotation = {"GK", "CB", "FB", "CB", "FB", "DM", "CM", "AM", "WG", "CM", "ST", "ST"};
        String sub = rotation[(slot - 1) % rotation.length];
        String position = switch (sub) {
            case "GK" -> "GK";
            case "CB", "FB" -> "DEF";
            case "DM", "CM", "AM" -> "MID";
            case "WG", "ST" -> "ATT";
            default -> "MID";
        };
        return new ScrapedPlayer(
                teamCode,
                "Generic " + sub + " " + slot,
                position,
                sub,
                24,
                null,
                defaults.forPosition(sub),
                null
        );
    }
}
