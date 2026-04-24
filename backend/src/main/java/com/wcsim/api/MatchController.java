package com.wcsim.api;

import com.wcsim.api.dto.MatchDetailResponse;
import com.wcsim.api.dto.MatchEventResponse;
import com.wcsim.api.dto.MatchResponse;
import com.wcsim.api.dto.ResimResponse;
import com.wcsim.domain.Match;
import com.wcsim.domain.Player;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.match.MatchSimulationService;
import com.wcsim.match.ResimCascadeService;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.PlayerRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final PlayerRepository playerRepo;
    private final Mapper mapper;
    private final MatchSimulationService simulationService;
    private final ResimCascadeService cascadeService;

    public MatchController(MatchRepository matchRepo, MatchEventRepository eventRepo,
                           PlayerRepository playerRepo, Mapper mapper,
                           MatchSimulationService simulationService,
                           ResimCascadeService cascadeService) {
        this.matchRepo = matchRepo; this.eventRepo = eventRepo;
        this.playerRepo = playerRepo; this.mapper = mapper;
        this.simulationService = simulationService;
        this.cascadeService = cascadeService;
    }

    @GetMapping
    public List<MatchResponse> list(
            @RequestParam(required = false) MatchStage stage,
            @RequestParam(required = false) MatchStatus status,
            @RequestParam(required = false) Integer matchday,
            @RequestParam(required = false) Long teamId) {
        return matchRepo.findAll().stream()
                .filter(m -> stage == null || m.getStage() == stage)
                .filter(m -> status == null || m.getStatus() == status)
                .filter(m -> matchday == null || matchday.equals(m.getMatchday()))
                .filter(m -> teamId == null
                        || teamId.equals(m.getHomeTeamId())
                        || teamId.equals(m.getAwayTeamId()))
                .sorted(Comparator.comparingInt(Match::getKickoffOrder))
                .map(mapper::match).toList();
    }

    @GetMapping("/{id}")
    public MatchDetailResponse get(@PathVariable Long id) {
        Match m = matchRepo.findById(id).orElseThrow(() ->
                new NotFoundException("Match not found: " + id));
        var events = eventRepo.findByMatchIdOrderByMinuteAsc(id);
        Set<Long> playerIds = new HashSet<>();
        events.forEach(e -> {
            if (e.getPrimaryPlayerId() != null) playerIds.add(e.getPrimaryPlayerId());
            if (e.getSecondaryPlayerId() != null) playerIds.add(e.getSecondaryPlayerId());
        });
        Map<Long, Player> byId = playerRepo.findAllById(playerIds).stream()
                .collect(Collectors.toMap(Player::getId, p -> p));
        List<MatchEventResponse> dtoEvents = events.stream().map(e -> mapper.event(e, byId)).toList();
        return new MatchDetailResponse(mapper.match(m), dtoEvents);
    }

    @PostMapping("/{id}/sim-instant")
    public MatchDetailResponse simInstant(@PathVariable Long id) {
        simulationService.simulateInstant(id);
        return get(id);
    }

    public record ResimRequest(boolean dryRun, boolean confirm) {}

    @PostMapping("/{id}/resim")
    public ResimResponse resim(@PathVariable Long id, @RequestBody ResimRequest body) {
        if (body.dryRun()) {
            var affected = cascadeService.previewAffected(id);
            return new ResimResponse(affected, null);
        }
        if (!body.confirm()) {
            throw new CascadeConfirmationRequired(cascadeService.previewAffected(id));
        }
        var affected = cascadeService.execute(id);
        return new ResimResponse(affected, null);
    }
}
