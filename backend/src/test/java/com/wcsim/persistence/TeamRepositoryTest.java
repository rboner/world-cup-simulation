package com.wcsim.persistence;

import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Confederation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class TeamRepositoryTest {

    @Autowired
    private TeamRepository repo;

    @Test
    void loadsAll48SeededTeams() {
        assertThat(repo.count()).isEqualTo(48);
    }

    @Test
    void findByCodeReturnsBrazil() {
        Optional<Team> brazil = repo.findByCode("BRA");
        assertThat(brazil).isPresent();
        assertThat(brazil.get().getName()).isEqualTo("Brazil");
        assertThat(brazil.get().getConfederation()).isEqualTo(Confederation.CONMEBOL);
    }

    @Test
    void findByConfederationUefaReturns16Teams() {
        // V5 reshapes the seed to match the actual WC 2026 confederations:
        // UEFA loses 2 (SRB → JOR/AFC, HUN → COD/CAF) for net 16 UEFA qualifiers.
        List<Team> uefa = repo.findByConfederation(Confederation.UEFA);
        assertThat(uefa).hasSize(16);
    }

    @Test
    void allTeamsHaveValidGroupAssignmentOrNull() {
        List<Team> all = repo.findAll();
        assertThat(all).hasSize(48);
        all.forEach(t -> {
            if (t.getGroupId() != null) {
                assertThat(t.getGroupId()).isBetween(1L, 12L);
            }
        });
    }
}
