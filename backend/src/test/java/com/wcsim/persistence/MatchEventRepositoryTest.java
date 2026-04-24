package com.wcsim.persistence;

import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.EventType;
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
class MatchEventRepositoryTest {

    @Autowired private MatchEventRepository eventRepo;
    @Autowired private MatchRepository matchRepo;
    @Autowired private TeamRepository teamRepo;

    @Test
    void savesAndLoadsGoalEvent() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(brazil.getId());
        m.setAwayTeamId(france.getId());
        m.setMatchday(1);
        m.setKickoffOrder(1);
        m.setStatus(MatchStatus.COMPLETED);
        m = matchRepo.save(m);

        MatchEvent goal = new MatchEvent();
        goal.setMatchId(m.getId());
        goal.setMinute(34);
        goal.setType(EventType.GOAL);
        goal.setTeamId(brazil.getId());
        goal.setDescription("Test Scorer finishes from the box");

        MatchEvent saved = eventRepo.save(goal);
        eventRepo.flush();

        MatchEvent loaded = eventRepo.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getType()).isEqualTo(EventType.GOAL);
        assertThat(loaded.getMinute()).isEqualTo(34);
        assertThat(loaded.getTeamId()).isEqualTo(brazil.getId());
    }

    @Test
    void findByMatchIdOrderByMinuteReturnsChronologically() {
        Team brazil = teamRepo.findByCode("BRA").orElseThrow();
        Team france = teamRepo.findByCode("FRA").orElseThrow();

        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(brazil.getId());
        m.setAwayTeamId(france.getId());
        m.setMatchday(1);
        m.setKickoffOrder(1);
        m.setStatus(MatchStatus.COMPLETED);
        m = matchRepo.save(m);

        for (int min : new int[]{67, 12, 1, 45}) {
            MatchEvent e = new MatchEvent();
            e.setMatchId(m.getId());
            e.setMinute(min);
            e.setType(EventType.GOAL);
            e.setTeamId(brazil.getId());
            eventRepo.save(e);
        }
        eventRepo.flush();

        List<MatchEvent> events = eventRepo.findByMatchIdOrderByMinuteAsc(m.getId());
        assertThat(events).extracting(MatchEvent::getMinute)
                .containsExactly(1, 12, 45, 67);
    }
}
