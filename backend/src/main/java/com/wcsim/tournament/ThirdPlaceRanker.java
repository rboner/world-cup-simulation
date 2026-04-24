package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class ThirdPlaceRanker {

    private final GroupRepository groupRepository;
    private final StandingsCalculator standings;
    private final TeamRepository teamRepo;

    public ThirdPlaceRanker(GroupRepository groupRepository,
                             StandingsCalculator standings,
                             TeamRepository teamRepo) {
        this.groupRepository = groupRepository;
        this.standings = standings;
        this.teamRepo = teamRepo;
    }

    public List<Long> bestEightThirdPlacers() {
        List<StandingsCalculator.Row> thirdRows = new ArrayList<>();
        for (Group g : groupRepository.findAllByOrderByNameAsc()) {
            List<StandingsCalculator.Row> rows = standings.forGroup(g.getId());
            if (rows.size() >= 3) thirdRows.add(rows.get(2));
        }
        thirdRows.sort(Comparator
                .<StandingsCalculator.Row>comparingInt(r -> r.points()).reversed()
                .thenComparing(Comparator.<StandingsCalculator.Row>comparingInt(StandingsCalculator.Row::goalDiff).reversed())
                .thenComparing(Comparator.<StandingsCalculator.Row>comparingInt(StandingsCalculator.Row::goalsFor).reversed())
                .thenComparing(Comparator.comparingInt(StandingsCalculator.Row::yellows))
                .thenComparing(r -> teamCodeFor(r.teamId())));
        return thirdRows.subList(0, Math.min(8, thirdRows.size())).stream()
                .map(StandingsCalculator.Row::teamId).toList();
    }

    private String teamCodeFor(Long teamId) {
        return teamRepo.findById(teamId).map(t -> t.getCode()).orElse("ZZZ");
    }
}
