package com.wcsim.api;

import com.wcsim.tournament.TournamentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/controls")
public class ControlController {

    private final TournamentService tournamentService;
    private final TournamentController tournamentController;

    public ControlController(TournamentService tournamentService,
                              TournamentController tournamentController) {
        this.tournamentService = tournamentService;
        this.tournamentController = tournamentController;
    }

    @PostMapping("/sim-matchday")
    public Map<String, Object> simMatchday() {
        int n = tournamentService.simMatchday();
        return Map.of("simulated", n, "tournament", tournamentController.get());
    }

    @PostMapping("/sim-to-next-round")
    public Map<String, Object> simToNextRound() {
        int n = tournamentService.simToNextRound();
        return Map.of("simulated", n, "tournament", tournamentController.get());
    }
}
