package com.wcsim.api;

import com.wcsim.api.dto.GroupResponse;
import com.wcsim.api.dto.GroupStandingRow;
import com.wcsim.domain.Group;
import com.wcsim.domain.Team;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.tournament.StandingsCalculator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupRepository groupRepo;
    private final TeamRepository teamRepo;
    private final StandingsCalculator standings;

    public GroupController(GroupRepository groupRepo, TeamRepository teamRepo,
                           StandingsCalculator standings) {
        this.groupRepo = groupRepo; this.teamRepo = teamRepo; this.standings = standings;
    }

    @GetMapping
    public List<GroupResponse> list() {
        return groupRepo.findAllByOrderByNameAsc().stream()
                .map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public GroupResponse get(@PathVariable Long id) {
        Group g = groupRepo.findById(id).orElseThrow(() ->
                new NotFoundException("Group not found: " + id));
        return toResponse(g);
    }

    private GroupResponse toResponse(Group g) {
        List<StandingsCalculator.Row> rows = standings.forGroup(g.getId());
        List<GroupStandingRow> dtoRows = rows.stream().map(r -> {
            Team t = teamRepo.findById(r.teamId()).orElseThrow();
            return new GroupStandingRow(t.getId(), t.getCode(), t.getName(), t.getFlagEmoji(),
                    r.played(), r.won(), r.drawn(), r.lost(),
                    r.goalsFor(), r.goalsAgainst(), r.goalDiff(), r.points());
        }).toList();
        return new GroupResponse(g.getId(), g.getName(), dtoRows);
    }
}
