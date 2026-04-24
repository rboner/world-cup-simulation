package com.wcsim.api;

import com.wcsim.api.dto.TournamentResponse;
import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import com.wcsim.tournament.TournamentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tournament")
public class TournamentController {

    private final TournamentRepository tournamentRepo;
    private final TeamRepository teamRepo;
    private final MatchRepository matchRepo;
    private final TournamentService tournamentService;

    public TournamentController(TournamentRepository tournamentRepo,
                                 TeamRepository teamRepo,
                                 MatchRepository matchRepo,
                                 TournamentService tournamentService) {
        this.tournamentRepo = tournamentRepo;
        this.teamRepo = teamRepo;
        this.matchRepo = matchRepo;
        this.tournamentService = tournamentService;
    }

    @GetMapping
    public TournamentResponse get() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        String championName = null;
        if (t.getChampionTeamId() != null) {
            championName = teamRepo.findById(t.getChampionTeamId()).map(te -> te.getName()).orElse(null);
        }
        int total = (int) matchRepo.count();
        int played = matchRepo.findByStatus(MatchStatus.COMPLETED).size();
        return new TournamentResponse(t.getId(), t.getName(), t.getStage(),
                t.getChampionTeamId(), championName, t.getTournamentVersion(),
                played, total - played);
    }

    @PostMapping("/reset")
    public TournamentResponse reset() {
        tournamentService.reset();
        return get();
    }
}
