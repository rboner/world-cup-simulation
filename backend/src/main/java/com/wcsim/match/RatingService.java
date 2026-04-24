package com.wcsim.match;

import com.wcsim.domain.Team;
import com.wcsim.engine.EnginePlayer;
import com.wcsim.engine.Lineup;
import com.wcsim.engine.PositionScorer;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RatingService {

    private final LineupBuilder lineupBuilder;
    private final TeamRepository teamRepository;

    public RatingService(LineupBuilder lineupBuilder, TeamRepository teamRepository) {
        this.lineupBuilder = lineupBuilder;
        this.teamRepository = teamRepository;
    }

    @Transactional
    public int computeAndCache(Team team) {
        Lineup lineup = lineupBuilder.buildFor(team);
        int sum = 0;
        for (EnginePlayer p : lineup.starters()) {
            sum += PositionScorer.score(p, p.subPosition());
        }
        int rating = sum / 11;
        team.setRating((double) rating);
        teamRepository.save(team);
        return rating;
    }

    @Transactional
    public void recomputeAll() {
        teamRepository.findAll().forEach(this::computeAndCache);
    }
}
