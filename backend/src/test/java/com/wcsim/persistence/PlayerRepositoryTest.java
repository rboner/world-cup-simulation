package com.wcsim.persistence;

import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Position;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional  // rolls back so state doesn't pollute other tests
class PlayerRepositoryTest {

    @Autowired
    private PlayerRepository repo;

    @Autowired
    private TeamRepository teamRepo;

    @Test
    void savesAndLoadsPlayerWithJsonAttributes() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();

        Player p = new Player();
        p.setTeamId(brazil.getId());
        p.setName("Test Player");
        p.setPosition(Position.ATT);
        p.setSubPosition("ST");
        p.setAge(25);
        p.setJerseyNumber(9);
        p.setAttributes(Map.of(
                "shooting", 18,
                "finishing", 17,
                "pace", 16,
                "passing", 14
        ));

        Player saved = repo.save(p);
        repo.flush();

        Optional<Player> loaded = repo.findById(saved.getId());
        assertThat(loaded).isPresent();
        assertThat(loaded.get().getName()).isEqualTo("Test Player");
        assertThat(loaded.get().getAttributes())
                .containsEntry("shooting", 18)
                .containsEntry("finishing", 17)
                .containsEntry("pace", 16)
                .containsEntry("passing", 14);
    }

    @Test
    void findByTeamIdReturnsEmptyListUntilPlayersAreSeeded() {
        // Plan 2 seeds ~1250 players via V4. For now, no players exist.
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        assertThat(repo.findByTeamId(brazil.getId())).isEmpty();
    }
}
