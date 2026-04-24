package com.wcsim.persistence;

import com.wcsim.domain.Group;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class GroupRepositoryTest {

    @Autowired
    private GroupRepository repo;

    @Test
    void loadsAll12SeededGroups() {
        assertThat(repo.count()).isEqualTo(12);
    }

    @Test
    void findByNameReturnsGroupA() {
        Optional<Group> groupA = repo.findByName("A");
        assertThat(groupA).isPresent();
        assertThat(groupA.get().getTournamentId()).isEqualTo(1L);
    }

    @Test
    void groupsAreOrderedAThroughLByName() {
        List<Group> ordered = repo.findAllByOrderByNameAsc();
        assertThat(ordered).extracting(Group::getName)
                .containsExactly("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L");
    }
}
