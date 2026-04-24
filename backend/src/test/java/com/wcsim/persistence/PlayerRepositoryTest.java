package com.wcsim.persistence;

import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Position;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
    void v4SeedsAtLeast500Players() {
        assertThat(repo.count()).isGreaterThanOrEqualTo(500);
    }

    @Test
    void everyTeamHasAtLeast15Players() {
        long total = teamRepo.count();
        assertThat(total).isEqualTo(48);
        long teamsWithEnough = teamRepo.findAll().stream()
                .filter(t -> repo.findByTeamId(t.getId()).size() >= 15)
                .count();
        assertThat(teamsWithEnough).isEqualTo(48);
    }

    @Test
    void brazilSquadHasJsonAttributesPopulated() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        List<Player> squad = repo.findByTeamId(brazil.getId());
        assertThat(squad).isNotEmpty();
        for (Player p : squad) {
            assertThat(p.getAttributes()).as("attrs for %s", p.getName()).isNotEmpty();
            p.getAttributes().values().forEach(v -> assertThat(v).isBetween(1, 20));
        }
    }
}
