package com.wcsim.match;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.tournament.TournamentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ResimCascadeService {

    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final MatchSimulationService simulationService;
    private final TournamentService tournamentService;

    public ResimCascadeService(MatchRepository matchRepo,
                                MatchEventRepository eventRepo,
                                MatchSimulationService simulationService,
                                TournamentService tournamentService) {
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
        this.simulationService = simulationService;
        this.tournamentService = tournamentService;
    }

    public List<Long> previewAffected(Long matchId) {
        Set<Long> visited = new LinkedHashSet<>();
        walk(matchId, visited);
        visited.remove(matchId);
        return new ArrayList<>(visited);
    }

    @Transactional
    public List<Long> execute(Long matchId) {
        Match target = matchRepo.findById(matchId).orElseThrow(() ->
                new IllegalArgumentException("Match not found: " + matchId));
        if (target.getStatus() == MatchStatus.LIVE) {
            throw new IllegalStateException("Cannot re-sim a LIVE match");
        }
        Set<Long> visited = new LinkedHashSet<>();
        walk(matchId, visited);
        for (Long id : visited) wipe(id);
        if (target.getHomeTeamId() != null && target.getAwayTeamId() != null) {
            simulationService.simulateInstant(matchId);
        }
        tournamentService.resolveBracketReferences();
        tournamentService.autoAdvanceIfStageComplete();
        return new ArrayList<>(visited);
    }

    private void walk(Long matchId, Set<Long> into) {
        if (into.contains(matchId)) return;
        into.add(matchId);
        String refWinner = "Winner of M" + matchId;
        String refLoser = "Loser of M" + matchId;
        for (Match m : matchRepo.findAll()) {
            if ((m.getHomeSource() != null && (m.getHomeSource().equals(refWinner) || m.getHomeSource().equals(refLoser)))
                    || (m.getAwaySource() != null && (m.getAwaySource().equals(refWinner) || m.getAwaySource().equals(refLoser)))) {
                walk(m.getId(), into);
            }
        }
    }

    private void wipe(Long id) {
        Match m = matchRepo.findById(id).orElse(null);
        if (m == null) return;
        eventRepo.deleteByMatchId(id);
        m.setStatus(MatchStatus.PENDING);
        m.setHomeScore(null);
        m.setAwayScore(null);
        m.setPlayedAt(null);
        if (m.getHomeSource() != null) m.setHomeTeamId(null);
        if (m.getAwaySource() != null) m.setAwayTeamId(null);
        matchRepo.save(m);
    }
}
