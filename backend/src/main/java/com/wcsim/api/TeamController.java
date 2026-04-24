package com.wcsim.api;

import com.wcsim.api.dto.TeamResponse;
import com.wcsim.domain.Team;
import com.wcsim.persistence.TeamRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamRepository teamRepo;
    private final Mapper mapper;

    public TeamController(TeamRepository teamRepo, Mapper mapper) {
        this.teamRepo = teamRepo; this.mapper = mapper;
    }

    @GetMapping
    public List<TeamResponse> list() {
        return teamRepo.findAll().stream().map(mapper::team).toList();
    }

    @GetMapping("/{id}")
    public TeamResponse get(@PathVariable Long id) {
        Team t = teamRepo.findById(id).orElseThrow(() ->
                new NotFoundException("Team not found: " + id));
        return mapper.team(t);
    }
}
