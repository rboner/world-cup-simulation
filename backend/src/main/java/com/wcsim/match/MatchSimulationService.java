package com.wcsim.match;

import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.engine.EngineEvent;
import com.wcsim.engine.MatchEngine;
import com.wcsim.engine.MatchInput;
import com.wcsim.engine.MatchOutput;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class MatchSimulationService {

    private final MatchRepository matchRepository;
    private final MatchEventRepository eventRepository;
    private final TeamRepository teamRepository;
    private final TournamentRepository tournamentRepository;
    private final LineupBuilder lineupBuilder;
    private final MatchEngine engine = new MatchEngine();

    public MatchSimulationService(MatchRepository matchRepository,
                                   MatchEventRepository eventRepository,
                                   TeamRepository teamRepository,
                                   TournamentRepository tournamentRepository,
                                   LineupBuilder lineupBuilder) {
        this.matchRepository = matchRepository;
        this.eventRepository = eventRepository;
        this.teamRepository = teamRepository;
        this.tournamentRepository = tournamentRepository;
        this.lineupBuilder = lineupBuilder;
    }

    @Transactional
    public MatchOutput simulateInstant(Long matchId) {
        Match match = matchRepository.findById(matchId).orElseThrow(() ->
                new IllegalArgumentException("Match not found: " + matchId));
        if (match.getStatus() != MatchStatus.PENDING) {
            throw new IllegalStateException("Match " + matchId + " is not PENDING (status=" + match.getStatus() + ")");
        }
        if (match.getHomeTeamId() == null || match.getAwayTeamId() == null) {
            throw new IllegalStateException("Match " + matchId + " has unresolved teams");
        }

        Team home = teamRepository.findById(match.getHomeTeamId()).orElseThrow();
        Team away = teamRepository.findById(match.getAwayTeamId()).orElseThrow();
        long seed = seedFor(match);

        boolean knockout = match.getStage() != MatchStage.GROUP;
        MatchInput input = new MatchInput(
                lineupBuilder.buildFor(home),
                lineupBuilder.buildFor(away),
                seed,
                knockout);
        MatchOutput output = engine.simulate(input);

        persistEvents(match, output, home, away);

        match.setStatus(MatchStatus.COMPLETED);
        match.setHomeScore(output.homeScore());
        match.setAwayScore(output.awayScore());
        match.setPlayedAt(Instant.now());
        matchRepository.save(match);

        return output;
    }

    private void persistEvents(Match match, MatchOutput output, Team home, Team away) {
        for (EngineEvent e : output.events()) {
            MatchEvent row = new MatchEvent();
            row.setMatchId(match.getId());
            row.setMinute(e.minute());
            row.setType(e.type());
            row.setPrimaryPlayerId(e.primaryPlayerId());
            row.setSecondaryPlayerId(e.secondaryPlayerId());
            Long engineTeamId = e.teamId();
            if (engineTeamId == null) {
                row.setTeamId(home.getId());
            } else if (engineTeamId == 1L) {
                row.setTeamId(home.getId());
            } else if (engineTeamId == 2L) {
                row.setTeamId(away.getId());
            } else {
                row.setTeamId(engineTeamId);
            }
            row.setDescription(e.description());
            eventRepository.save(row);
        }
    }

    private long seedFor(Match match) {
        int version = tournamentRepository.findById(1L)
                .map(t -> t.getTournamentVersion()).orElse(1);
        long h = 17L;
        h = h * 31 + match.getId();
        h = h * 31 + match.getHomeTeamId();
        h = h * 31 + match.getAwayTeamId();
        h = h * 31 + version;
        return h;
    }
}
