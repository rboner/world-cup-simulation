package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GroupStageFixtures {

    private final GroupRepository groupRepository;
    private final TeamRepository teamRepository;
    private final MatchRepository matchRepository;

    public GroupStageFixtures(GroupRepository groupRepository,
                              TeamRepository teamRepository,
                              MatchRepository matchRepository) {
        this.groupRepository = groupRepository;
        this.teamRepository = teamRepository;
        this.matchRepository = matchRepository;
    }

    @Transactional
    public void generate() {
        int kickoffOrder = 1;
        for (Group g : groupRepository.findAllByOrderByNameAsc()) {
            List<Team> members = teamRepository.findByGroupId(g.getId());
            if (members.size() != 4) {
                throw new IllegalStateException(
                        "Group " + g.getName() + " has " + members.size() + " teams (expected 4)");
            }
            Team t1 = members.get(0), t2 = members.get(1), t3 = members.get(2), t4 = members.get(3);
            kickoffOrder = emit(g.getId(), t1, t2, 1, kickoffOrder);
            kickoffOrder = emit(g.getId(), t3, t4, 1, kickoffOrder);
            kickoffOrder = emit(g.getId(), t1, t3, 2, kickoffOrder);
            kickoffOrder = emit(g.getId(), t2, t4, 2, kickoffOrder);
            kickoffOrder = emit(g.getId(), t1, t4, 3, kickoffOrder);
            kickoffOrder = emit(g.getId(), t2, t3, 3, kickoffOrder);
        }
    }

    private int emit(Long groupId, Team home, Team away, int matchday, int kickoffOrder) {
        Match m = new Match();
        m.setStage(MatchStage.GROUP);
        m.setHomeTeamId(home.getId());
        m.setAwayTeamId(away.getId());
        m.setGroupId(groupId);
        m.setMatchday(matchday);
        m.setKickoffOrder(kickoffOrder);
        m.setStatus(MatchStatus.PENDING);
        matchRepository.save(m);
        return kickoffOrder + 1;
    }
}
