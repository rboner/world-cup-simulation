package com.wcsim.api;

import com.wcsim.api.dto.BracketResponse;
import com.wcsim.api.dto.MatchResponse;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.persistence.MatchRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bracket")
public class BracketController {

    private final MatchRepository matchRepo;
    private final Mapper mapper;

    public BracketController(MatchRepository matchRepo, Mapper mapper) {
        this.matchRepo = matchRepo; this.mapper = mapper;
    }

    @GetMapping
    public BracketResponse get() {
        List<MatchResponse> r32 = matchRepo.findByStage(MatchStage.R32).stream().map(mapper::match).toList();
        List<MatchResponse> r16 = matchRepo.findByStage(MatchStage.R16).stream().map(mapper::match).toList();
        List<MatchResponse> qf = matchRepo.findByStage(MatchStage.QF).stream().map(mapper::match).toList();
        List<MatchResponse> sf = matchRepo.findByStage(MatchStage.SF).stream().map(mapper::match).toList();
        List<MatchResponse> finals = matchRepo.findByStage(MatchStage.FINAL).stream().map(mapper::match).toList();
        List<MatchResponse> thirds = matchRepo.findByStage(MatchStage.THIRD_PLACE).stream().map(mapper::match).toList();
        return new BracketResponse(r32, r16, qf, sf,
                finals.isEmpty() ? null : finals.get(0),
                thirds.isEmpty() ? null : thirds.get(0));
    }
}
