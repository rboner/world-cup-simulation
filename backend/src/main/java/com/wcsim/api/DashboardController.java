package com.wcsim.api;

import com.wcsim.api.dto.DashboardResponse;
import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Player;
import com.wcsim.domain.Team;
import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.PlayerRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final TournamentRepository tournamentRepo;
    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final PlayerRepository playerRepo;
    private final TeamRepository teamRepo;

    public DashboardController(TournamentRepository tournamentRepo,
                                MatchRepository matchRepo,
                                MatchEventRepository eventRepo,
                                PlayerRepository playerRepo,
                                TeamRepository teamRepo) {
        this.tournamentRepo = tournamentRepo;
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
        this.playerRepo = playerRepo;
        this.teamRepo = teamRepo;
    }

    @GetMapping
    public DashboardResponse get() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        List<Match> pending = matchRepo.findByStatus(MatchStatus.PENDING);
        Long nextMatchId = pending.stream()
                .min(Comparator.comparingInt(Match::getKickoffOrder))
                .map(Match::getId).orElse(null);
        int total = (int) matchRepo.count();
        int played = matchRepo.findByStatus(MatchStatus.COMPLETED).size();

        Map<Long, Integer> goalsByPlayer = new HashMap<>();
        for (MatchEvent e : eventRepo.findAll()) {
            if (e.getType() == EventType.GOAL && e.getPrimaryPlayerId() != null) {
                goalsByPlayer.merge(e.getPrimaryPlayerId(), 1, Integer::sum);
            }
        }
        List<DashboardResponse.TopScorerEntry> topScorers = goalsByPlayer.entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .limit(10)
                .map(en -> {
                    Player p = playerRepo.findById(en.getKey()).orElse(null);
                    Team team = p == null ? null : teamRepo.findById(p.getTeamId()).orElse(null);
                    return new DashboardResponse.TopScorerEntry(
                            en.getKey(),
                            p == null ? "?" : p.getName(),
                            team == null ? "?" : team.getCode(),
                            en.getValue());
                })
                .collect(Collectors.toList());

        return new DashboardResponse(t.getStage(), t.getChampionTeamId(),
                nextMatchId, topScorers, played, total - played);
    }
}
