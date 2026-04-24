package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchRepository;
import org.springframework.stereotype.Service;

@Service
public class SourceResolver {

    private final MatchRepository matchRepository;

    public SourceResolver(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    public Long resolve(String sourceString) {
        if (sourceString == null) return null;
        String s = sourceString.trim();
        boolean wantLoser = s.toLowerCase().startsWith("loser of m");
        boolean wantWinner = s.toLowerCase().startsWith("winner of m");
        if (!wantLoser && !wantWinner) return null;
        try {
            int prefixLen = wantLoser ? "Loser of M".length() : "Winner of M".length();
            long matchId = Long.parseLong(s.substring(prefixLen).trim());
            Match m = matchRepository.findById(matchId).orElse(null);
            if (m == null || m.getStatus() != MatchStatus.COMPLETED) return null;
            int hs = m.getHomeScore(), as = m.getAwayScore();
            if (wantWinner) {
                return (hs >= as) ? m.getHomeTeamId() : m.getAwayTeamId();
            } else {
                return (hs >= as) ? m.getAwayTeamId() : m.getHomeTeamId();
            }
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
