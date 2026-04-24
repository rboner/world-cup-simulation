package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.MatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class BracketBuilder {

    private final GroupRepository groupRepo;
    private final StandingsCalculator standings;
    private final ThirdPlaceRanker thirdPlaceRanker;
    private final MatchRepository matchRepo;

    public BracketBuilder(GroupRepository groupRepo,
                           StandingsCalculator standings,
                           ThirdPlaceRanker thirdPlaceRanker,
                           MatchRepository matchRepo) {
        this.groupRepo = groupRepo;
        this.standings = standings;
        this.thirdPlaceRanker = thirdPlaceRanker;
        this.matchRepo = matchRepo;
    }

    @Transactional
    public void buildAll() {
        List<Long> seeds = computeSeeds();
        List<Match> r32 = buildR32(seeds);
        List<Match> r16 = buildPlaceholderRound(MatchStage.R16, r32);
        List<Match> qf = buildPlaceholderRound(MatchStage.QF, r16);
        List<Match> sf = buildPlaceholderRound(MatchStage.SF, qf);
        buildPlaceholderRound(MatchStage.FINAL, sf);
        buildThirdPlaceMatch(sf);
    }

    private List<Long> computeSeeds() {
        List<Long> seeds = new ArrayList<>();
        List<Long> winners = new ArrayList<>(), runners = new ArrayList<>();
        for (Group g : groupRepo.findAllByOrderByNameAsc()) {
            List<StandingsCalculator.Row> rows = standings.forGroup(g.getId());
            if (rows.size() >= 2) {
                winners.add(rows.get(0).teamId());
                runners.add(rows.get(1).teamId());
            }
        }
        seeds.addAll(winners);
        seeds.addAll(runners);
        seeds.addAll(thirdPlaceRanker.bestEightThirdPlacers());
        return seeds;
    }

    private List<Match> buildR32(List<Long> seeds) {
        List<Match> out = new ArrayList<>();
        int kickoffOrder = 1000;
        for (int i = 0; i < 16; i++) {
            Long home = seeds.get(i);
            Long away = seeds.get(31 - i);
            Match m = new Match();
            m.setStage(MatchStage.R32);
            m.setHomeTeamId(home);
            m.setAwayTeamId(away);
            m.setKickoffOrder(kickoffOrder++);
            m.setStatus(MatchStatus.PENDING);
            matchRepo.save(m);
            out.add(m);
        }
        return out;
    }

    private List<Match> buildPlaceholderRound(MatchStage stage, List<Match> parents) {
        List<Match> out = new ArrayList<>();
        int kickoffOrder = stage.ordinal() * 1000;
        for (int i = 0; i < parents.size() / 2; i++) {
            Match parentA = parents.get(i * 2);
            Match parentB = parents.get(i * 2 + 1);
            Match m = new Match();
            m.setStage(stage);
            m.setHomeSource("Winner of M" + parentA.getId());
            m.setAwaySource("Winner of M" + parentB.getId());
            m.setKickoffOrder(kickoffOrder++);
            m.setStatus(MatchStatus.PENDING);
            matchRepo.save(m);
            out.add(m);
        }
        return out;
    }

    private void buildThirdPlaceMatch(List<Match> semis) {
        if (semis.size() != 2) return;
        Match third = new Match();
        third.setStage(MatchStage.THIRD_PLACE);
        third.setHomeSource("Loser of M" + semis.get(0).getId());
        third.setAwaySource("Loser of M" + semis.get(1).getId());
        third.setKickoffOrder(9000);
        third.setStatus(MatchStatus.PENDING);
        matchRepo.save(third);
    }
}
