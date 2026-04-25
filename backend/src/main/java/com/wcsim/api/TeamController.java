package com.wcsim.api;

import com.wcsim.api.dto.PlayerResponse;
import com.wcsim.api.dto.SquadResponse;
import com.wcsim.api.dto.TeamResponse;
import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.persistence.PlayerRepository;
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
    private final PlayerRepository playerRepo;
    private final Mapper mapper;

    public TeamController(TeamRepository teamRepo, PlayerRepository playerRepo, Mapper mapper) {
        this.teamRepo = teamRepo; this.playerRepo = playerRepo; this.mapper = mapper;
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

    @GetMapping("/{id}/squad")
    public SquadResponse squad(@PathVariable Long id) {
        Team t = teamRepo.findById(id).orElseThrow(() ->
                new NotFoundException("Team not found: " + id));
        List<PlayerResponse> players = playerRepo.findByTeamId(id).stream()
                .map(this::toPlayerResponse).toList();
        return new SquadResponse(mapper.team(t), players);
    }

    private PlayerResponse toPlayerResponse(Player p) {
        return new PlayerResponse(
                p.getId(), p.getName(), p.getPosition(), p.getSubPosition(),
                p.getBirthDate(), p.getJerseyNumber(), p.getAttributes(), p.getPhotoUrl());
    }
}
