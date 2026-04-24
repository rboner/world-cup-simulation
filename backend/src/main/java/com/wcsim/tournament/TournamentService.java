package com.wcsim.tournament;

import com.wcsim.domain.Match;
import com.wcsim.domain.Team;
import com.wcsim.domain.Tournament;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import com.wcsim.domain.enums.TournamentStage;
import com.wcsim.match.MatchSimulationService;
import com.wcsim.persistence.MatchEventRepository;
import com.wcsim.persistence.MatchRepository;
import com.wcsim.persistence.TeamRepository;
import com.wcsim.persistence.TournamentRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TournamentService {

    private final TournamentRepository tournamentRepo;
    private final MatchRepository matchRepo;
    private final MatchEventRepository eventRepo;
    private final TeamRepository teamRepo;
    private final GroupDrawService drawService;
    private final GroupStageFixtures fixtures;
    private final BracketBuilder bracketBuilder;
    private final SourceResolver sourceResolver;
    private final MatchSimulationService simulationService;

    public TournamentService(TournamentRepository tournamentRepo,
                              MatchRepository matchRepo,
                              MatchEventRepository eventRepo,
                              TeamRepository teamRepo,
                              GroupDrawService drawService,
                              GroupStageFixtures fixtures,
                              BracketBuilder bracketBuilder,
                              SourceResolver sourceResolver,
                              @Lazy MatchSimulationService simulationService) {
        this.tournamentRepo = tournamentRepo;
        this.matchRepo = matchRepo;
        this.eventRepo = eventRepo;
        this.teamRepo = teamRepo;
        this.drawService = drawService;
        this.fixtures = fixtures;
        this.bracketBuilder = bracketBuilder;
        this.sourceResolver = sourceResolver;
        this.simulationService = simulationService;
    }

    @Transactional
    public void reset() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        for (Match m : matchRepo.findAll()) eventRepo.deleteByMatchId(m.getId());
        matchRepo.deleteAll();
        for (Team team : teamRepo.findAll()) { team.setGroupId(null); teamRepo.save(team); }

        t.setTournamentVersion(t.getTournamentVersion() + 1);
        t.setChampionTeamId(null);
        tournamentRepo.save(t);

        drawService.draw(hashSeed("draw", t.getTournamentVersion()));
        fixtures.generate();

        t.setStage(TournamentStage.GROUP);
        tournamentRepo.save(t);
    }

    @Transactional
    public void autoAdvanceIfStageComplete() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        MatchStage thisStage = mapStage(t.getStage());
        if (thisStage == null) return;

        List<Match> pending = matchRepo.findByStageAndStatus(thisStage, MatchStatus.PENDING);
        List<Match> live = matchRepo.findByStageAndStatus(thisStage, MatchStatus.LIVE);
        if (!pending.isEmpty() || !live.isEmpty()) return;

        switch (t.getStage()) {
            case GROUP -> { bracketBuilder.buildAll(); t.setStage(TournamentStage.R32); }
            case R32 -> t.setStage(TournamentStage.R16);
            case R16 -> t.setStage(TournamentStage.QF);
            case QF -> t.setStage(TournamentStage.SF);
            case SF -> t.setStage(TournamentStage.FINAL);
            case FINAL -> {
                if (isThirdPlaceAlsoComplete()) {
                    Match finalMatch = matchRepo.findByStage(MatchStage.FINAL).get(0);
                    Long champion = finalMatch.getHomeScore() >= finalMatch.getAwayScore()
                            ? finalMatch.getHomeTeamId() : finalMatch.getAwayTeamId();
                    t.setChampionTeamId(champion);
                    t.setStage(TournamentStage.COMPLETE);
                }
            }
            default -> {}
        }
        tournamentRepo.save(t);
    }

    @Transactional
    public int resolveBracketReferences() {
        int resolved = 0;
        for (Match m : matchRepo.findByStatus(MatchStatus.PENDING)) {
            boolean changed = false;
            if (m.getHomeTeamId() == null && m.getHomeSource() != null) {
                Long t = sourceResolver.resolve(m.getHomeSource());
                if (t != null) { m.setHomeTeamId(t); changed = true; }
            }
            if (m.getAwayTeamId() == null && m.getAwaySource() != null) {
                Long t = sourceResolver.resolve(m.getAwaySource());
                if (t != null) { m.setAwayTeamId(t); changed = true; }
            }
            if (changed) { matchRepo.save(m); resolved++; }
        }
        return resolved;
    }

    @Transactional
    public int simMatchday() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        if (t.getStage() != TournamentStage.GROUP) {
            throw new IllegalStateException("simMatchday only valid during GROUP stage (current=" + t.getStage() + ")");
        }
        Integer currentMd = nextPendingMatchday();
        if (currentMd == null) return 0;
        List<Match> toSim = matchRepo.findByStageAndMatchdayAndStatus(
                MatchStage.GROUP, currentMd, MatchStatus.PENDING);
        for (Match m : toSim) simulationService.simulateInstant(m.getId());
        autoAdvanceIfStageComplete();
        return toSim.size();
    }

    @Transactional
    public int simToNextRound() {
        Tournament t = tournamentRepo.findById(1L).orElseThrow();
        MatchStage stage = mapStage(t.getStage());
        if (stage == null) return 0;
        resolveBracketReferences();
        List<Match> pending = matchRepo.findByStageAndStatus(stage, MatchStatus.PENDING);
        for (Match m : pending) {
            if (m.getHomeTeamId() != null && m.getAwayTeamId() != null) {
                simulationService.simulateInstant(m.getId());
            }
        }
        if (stage == MatchStage.FINAL) {
            resolveBracketReferences();
            for (Match m : matchRepo.findByStageAndStatus(MatchStage.THIRD_PLACE, MatchStatus.PENDING)) {
                if (m.getHomeTeamId() != null && m.getAwayTeamId() != null) {
                    simulationService.simulateInstant(m.getId());
                }
            }
        }
        autoAdvanceIfStageComplete();
        return pending.size();
    }

    private Integer nextPendingMatchday() {
        for (int md = 1; md <= 3; md++) {
            if (!matchRepo.findByStageAndMatchdayAndStatus(
                    MatchStage.GROUP, md, MatchStatus.PENDING).isEmpty()) return md;
        }
        return null;
    }

    private boolean isThirdPlaceAlsoComplete() {
        return matchRepo.findByStageAndStatus(MatchStage.THIRD_PLACE, MatchStatus.PENDING).isEmpty()
                && matchRepo.findByStageAndStatus(MatchStage.THIRD_PLACE, MatchStatus.LIVE).isEmpty();
    }

    private MatchStage mapStage(TournamentStage s) {
        return switch (s) {
            case GROUP -> MatchStage.GROUP;
            case R32 -> MatchStage.R32;
            case R16 -> MatchStage.R16;
            case QF -> MatchStage.QF;
            case SF -> MatchStage.SF;
            case FINAL -> MatchStage.FINAL;
            case SETUP, COMPLETE -> null;
        };
    }

    private long hashSeed(String category, int version) {
        long h = 17L;
        for (char c : category.toCharArray()) h = h * 31 + c;
        h = h * 31 + version;
        return h;
    }
}
