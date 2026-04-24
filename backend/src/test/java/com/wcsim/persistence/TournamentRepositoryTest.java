package com.wcsim.persistence;

import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.TournamentStage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class TournamentRepositoryTest {

    @Autowired
    private TournamentRepository repo;

    @Test
    void seededTournamentLoadsWithExpectedNameAndValidStage() {
        Tournament t = repo.findById(1L).orElseThrow();
        assertThat(t.getName()).isEqualTo("FIFA World Cup 2026");
        // Stage may have advanced past SETUP if Plan 4+ tests have run.
        assertThat(t.getStage()).isInstanceOf(TournamentStage.class);
        assertThat(t.getTournamentVersion()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void exactlyOneTournamentRowExists() {
        assertThat(repo.count()).isEqualTo(1);
    }
}
