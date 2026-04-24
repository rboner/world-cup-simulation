package com.wcsim;

import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.TournamentStage;
import com.wcsim.persistence.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FoundationSmokeTest {

    @Autowired private TournamentRepository tournamentRepo;
    @Autowired private TeamRepository teamRepo;
    @Autowired private GroupRepository groupRepo;
    @Autowired private PlayerRepository playerRepo;
    @Autowired private MatchRepository matchRepo;
    @Autowired private MatchEventRepository eventRepo;

    @Test
    void allSixRepositoriesAreWired() {
        assertThat(tournamentRepo).isNotNull();
        assertThat(teamRepo).isNotNull();
        assertThat(groupRepo).isNotNull();
        assertThat(playerRepo).isNotNull();
        assertThat(matchRepo).isNotNull();
        assertThat(eventRepo).isNotNull();
    }

    @Test
    void seedDataMatchesExpectedFoundationState() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        assertThat(t.getStage()).isEqualTo(TournamentStage.SETUP);
        assertThat(t.getTournamentVersion()).isEqualTo(1);

        assertThat(teamRepo.count()).isEqualTo(48);
        assertThat(groupRepo.count()).isEqualTo(12);

        // Plan 2 seeded players via V4.
        assertThat(playerRepo.count()).isGreaterThanOrEqualTo(500);
        // Matches and events come in Plans 4/5.
        assertThat(matchRepo.count()).isEqualTo(0);
        assertThat(eventRepo.count()).isEqualTo(0);
    }
}
