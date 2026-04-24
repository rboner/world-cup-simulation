package com.wcsim.match;

import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.engine.EnginePlayer;
import com.wcsim.engine.Lineup;
import com.wcsim.engine.LineupSelector;
import com.wcsim.persistence.PlayerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LineupBuilder {

    private final PlayerRepository playerRepository;

    public LineupBuilder(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public Lineup buildFor(Team team) {
        List<Player> squad = playerRepository.findByTeamId(team.getId());
        if (squad.isEmpty()) {
            throw new IllegalStateException(
                    "Team " + team.getCode() + " has no players — run the seeder (Plan 2) first.");
        }
        List<EnginePlayer> engineSquad = squad.stream()
                .map(this::toEnginePlayer)
                .toList();
        return LineupSelector.select(team.getId(), engineSquad);
    }

    private EnginePlayer toEnginePlayer(Player p) {
        return new EnginePlayer(
                p.getId(), p.getName(), p.getPosition(),
                p.getSubPosition() == null ? "CM" : p.getSubPosition(),
                p.getAttributes());
    }
}
