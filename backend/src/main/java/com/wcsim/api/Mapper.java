package com.wcsim.api;

import com.wcsim.api.dto.MatchEventResponse;
import com.wcsim.api.dto.MatchResponse;
import com.wcsim.api.dto.TeamResponse;
import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class Mapper {

    private final TeamRepository teamRepo;

    public Mapper(TeamRepository teamRepo) { this.teamRepo = teamRepo; }

    public TeamResponse team(Team t) {
        return new TeamResponse(t.getId(), t.getCode(), t.getName(), t.getFlagEmoji(),
                t.getConfederation(), t.getGroupId(), t.getRating());
    }

    public MatchResponse match(Match m) {
        Team h = m.getHomeTeamId() == null ? null : teamRepo.findById(m.getHomeTeamId()).orElse(null);
        Team a = m.getAwayTeamId() == null ? null : teamRepo.findById(m.getAwayTeamId()).orElse(null);
        return new MatchResponse(m.getId(), m.getStage(), m.getStatus(),
                m.getHomeTeamId(), h == null ? null : h.getCode(), h == null ? null : h.getName(),
                m.getAwayTeamId(), a == null ? null : a.getCode(), a == null ? null : a.getName(),
                m.getHomeSource(), m.getAwaySource(),
                m.getMatchday(), m.getKickoffOrder(),
                m.getHomeScore(), m.getAwayScore(), m.getPlayedAt());
    }

    public MatchEventResponse event(MatchEvent e, Map<Long, Player> playerById) {
        Player p1 = e.getPrimaryPlayerId() == null ? null : playerById.get(e.getPrimaryPlayerId());
        Player p2 = e.getSecondaryPlayerId() == null ? null : playerById.get(e.getSecondaryPlayerId());
        return new MatchEventResponse(e.getId(), e.getMinute(), e.getType(),
                e.getPrimaryPlayerId(), p1 == null ? null : p1.getName(),
                e.getSecondaryPlayerId(), p2 == null ? null : p2.getName(),
                e.getTeamId(), e.getDescription());
    }
}
