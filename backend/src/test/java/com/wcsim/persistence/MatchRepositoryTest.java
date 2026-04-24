package com.wcsim.persistence;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class MatchRepositoryTest {

    @Autowired private MatchRepository repo;
    @Autowired private TeamRepository teamRepo;

    @Test
    void savesGroupMatchWithBothTeams() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(brazil.getId());
        m.setAwayTeamId(france.getId());
        m.setMatchday(1);
        m.setKickoffOrder(1);
        m.setStatus(MatchStatus.PENDING);

        Match saved = repo.save(m);
        repo.flush();

        Match loaded = repo.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getStage()).isEqualTo(MatchStage.GROUP);
        assertThat(loaded.getStatus()).isEqualTo(MatchStatus.PENDING);
        assertThat(loaded.getHomeTeamId()).isEqualTo(brazil.getId());
        assertThat(loaded.getAwayTeamId()).isEqualTo(france.getId());
        assertThat(loaded.getHomeScore()).isNull();
        assertThat(loaded.getAwayScore()).isNull();
    }

    @Test
    void savesKnockoutMatchWithSourceReferences() {
        // Knockout match with unresolved teams (source strings only).
        Match m = new Match();
        m.setStage(MatchStage.QF);
        m.setHomeSource("Winner of M89");
        m.setAwaySource("Winner of M90");
        m.setKickoffOrder(97);
        m.setStatus(MatchStatus.PENDING);

        Match saved = repo.save(m);
        repo.flush();

        Match loaded = repo.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getHomeTeamId()).isNull();
        assertThat(loaded.getAwayTeamId()).isNull();
        assertThat(loaded.getHomeSource()).isEqualTo("Winner of M89");
        assertThat(loaded.getAwaySource()).isEqualTo("Winner of M90");
    }

    @Test
    void findByStageAndStatusFiltersCorrectly() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match pending = new Match();
        pending.setStage(MatchStage.GROUP);
        pending.setHomeTeamId(brazil.getId());
        pending.setAwayTeamId(france.getId());
        pending.setMatchday(1);
        pending.setKickoffOrder(10);
        pending.setStatus(MatchStatus.PENDING);
        repo.save(pending);

        Match completed = new Match();
        completed.setStage(MatchStage.GROUP);
        completed.setHomeTeamId(brazil.getId());
        completed.setAwayTeamId(france.getId());
        completed.setMatchday(1);
        completed.setKickoffOrder(11);
        completed.setStatus(MatchStatus.COMPLETED);
        completed.setHomeScore(2);
        completed.setAwayScore(1);
        repo.save(completed);
        repo.flush();

        List<Match> groupPending = repo.findByStageAndStatus(MatchStage.GROUP, MatchStatus.PENDING);
        // Assertions scoped to the matches we just created, not the seeded fixture set.
        boolean foundOurPending = groupPending.stream().anyMatch(x -> x.getId().equals(pending.getId()));
        boolean foundOurCompleted = groupPending.stream().anyMatch(x -> x.getId().equals(completed.getId()));
        assertThat(foundOurPending).isTrue();
        assertThat(foundOurCompleted).isFalse();
    }
}
