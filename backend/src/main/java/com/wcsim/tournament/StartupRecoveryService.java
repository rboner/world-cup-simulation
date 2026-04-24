package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StartupRecoveryService {

    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;

    public StartupRecoveryService(MatchRepository matchRepo, MatchEventRepository eventRepo) {
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void resetLiveMatches() {
        for (Match m : matchRepo.findByStatus(MatchStatus.LIVE)) {
            eventRepo.deleteByMatchId(m.getId());
            m.setStatus(MatchStatus.PENDING);
            m.setHomeScore(null);
            m.setAwayScore(null);
            m.setPlayedAt(null);
            matchRepo.save(m);
        }
    }
}
