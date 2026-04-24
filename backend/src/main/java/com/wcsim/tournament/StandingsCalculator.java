package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class StandingsCalculator {

    public record Row(
            Long teamId,
            int played, int won, int drawn, int lost,
            int goalsFor, int goalsAgainst, int goalDiff,
            int yellows, int reds,
            int points
    ) {}

    private final TeamRepository teamRepo;
    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;

    public StandingsCalculator(TeamRepository teamRepo,
                                MatchRepository matchRepo,
                                MatchEventRepository eventRepo) {
        this.teamRepo = teamRepo;
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
    }

    public List<Row> forGroup(Long groupId) {
        List<Team> teams = teamRepo.findByGroupId(groupId);
        Map<Long, Accumulator> acc = new LinkedHashMap<>();
        for (Team t : teams) acc.put(t.getId(), new Accumulator(t.getCode()));

        List<Match> groupMatches = matchRepo.findByGroupId(groupId);
        for (Match m : groupMatches) {
            if (m.getStatus() != MatchStatus.COMPLETED) continue;
            Accumulator h = acc.get(m.getHomeTeamId());
            Accumulator a = acc.get(m.getAwayTeamId());
            if (h == null || a == null) continue;
            int hs = m.getHomeScore(), as = m.getAwayScore();
            h.apply(hs, as); a.apply(as, hs);

            for (MatchEvent e : eventRepo.findByMatchIdOrderByMinuteAsc(m.getId())) {
                Accumulator target = acc.get(e.getTeamId());
                if (target == null) continue;
                if (e.getType() == EventType.YELLOW) target.yellows++;
                else if (e.getType() == EventType.RED) target.reds++;
            }
        }

        List<Row> rows = acc.entrySet().stream()
                .map(e -> e.getValue().toRow(e.getKey()))
                .sorted(standardSort())
                .toList();
        return resolveHeadToHeadTies(rows, groupMatches);
    }

    private Comparator<Row> standardSort() {
        return Comparator
                .<Row>comparingInt(Row::points).reversed()
                .thenComparing(Comparator.<Row>comparingInt(Row::goalDiff).reversed())
                .thenComparing(Comparator.<Row>comparingInt(Row::goalsFor).reversed())
                .thenComparing(Comparator.comparingInt(Row::yellows));
    }

    private List<Row> resolveHeadToHeadTies(List<Row> sorted, List<Match> groupMatches) {
        List<Row> out = new ArrayList<>();
        int i = 0;
        while (i < sorted.size()) {
            int j = i;
            while (j + 1 < sorted.size() && tied(sorted.get(i), sorted.get(j + 1))) j++;
            if (j == i) {
                out.add(sorted.get(i));
            } else {
                List<Row> cluster = new ArrayList<>(sorted.subList(i, j + 1));
                cluster.sort(h2hComparator(cluster, groupMatches));
                out.addAll(cluster);
            }
            i = j + 1;
        }
        return out;
    }

    private static boolean tied(Row a, Row b) {
        return a.points() == b.points()
                && a.goalDiff() == b.goalDiff()
                && a.goalsFor() == b.goalsFor();
    }

    private Comparator<Row> h2hComparator(List<Row> cluster, List<Match> groupMatches) {
        Set<Long> ids = new HashSet<>();
        for (Row r : cluster) ids.add(r.teamId());
        Map<Long, int[]> h2h = new HashMap<>();
        for (Long id : ids) h2h.put(id, new int[]{0, 0, 0});
        for (Match m : groupMatches) {
            if (m.getStatus() != MatchStatus.COMPLETED) continue;
            if (!ids.contains(m.getHomeTeamId()) || !ids.contains(m.getAwayTeamId())) continue;
            int hs = m.getHomeScore(), as = m.getAwayScore();
            int[] hRow = h2h.get(m.getHomeTeamId());
            int[] aRow = h2h.get(m.getAwayTeamId());
            if (hs > as) { hRow[0] += 3; }
            else if (hs < as) { aRow[0] += 3; }
            else { hRow[0]++; aRow[0]++; }
            hRow[1] += (hs - as); hRow[2] += hs;
            aRow[1] += (as - hs); aRow[2] += as;
        }
        return (a, b) -> {
            int[] ra = h2h.get(a.teamId());
            int[] rb = h2h.get(b.teamId());
            int cmp = Integer.compare(rb[0], ra[0]);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(rb[1], ra[1]);
            if (cmp != 0) return cmp;
            return Integer.compare(rb[2], ra[2]);
        };
    }

    private static final class Accumulator {
        final String code;
        int played, won, drawn, lost, gf, ga, yellows, reds;

        Accumulator(String code) { this.code = code; }

        void apply(int scored, int conceded) {
            played++;
            gf += scored; ga += conceded;
            if (scored > conceded) won++;
            else if (scored < conceded) lost++;
            else drawn++;
        }

        Row toRow(Long teamId) {
            return new Row(teamId, played, won, drawn, lost,
                    gf, ga, gf - ga, yellows, reds, 3 * won + drawn);
        }
    }
}
