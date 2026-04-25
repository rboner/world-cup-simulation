package com.wcsim.engine;

import com.wcsim.domain.enums.EventType;
import com.wcsim.domain.enums.Position;

import java.util.ArrayList;
import java.util.List;

public class MatchEngine {

    public MatchOutput simulate(MatchInput input) {
        WeightedRandom rng = new WeightedRandom(input.seed());
        List<EngineEvent> events = new ArrayList<>();

        int homeRating = teamRating(input.home());
        int awayRating = teamRating(input.away());
        int[] score = new int[]{0, 0}; // [homeScore, awayScore]

        SideState home = new SideState(input.home(), homeRating, 1L);
        SideState away = new SideState(input.away(), awayRating, 2L);

        events.add(new EngineEvent(1, EventType.KICKOFF, null, null, home.teamId,
                EventDescriptions.describe(EventType.KICKOFF, null, null)));

        // Regulation time
        for (int minute = 1; minute <= MatchConstants.MATCH_MINUTES; minute++) {
            if (minute == MatchConstants.HALFTIME_MINUTE) {
                events.add(new EngineEvent(minute, EventType.HALFTIME, null, null, home.teamId,
                        EventDescriptions.describe(EventType.HALFTIME, null, null)));
            }
            simulateMinute(events, home, away, score, minute, 1.0, rng);
        }

        events.add(new EngineEvent(MatchConstants.MATCH_MINUTES, EventType.FULLTIME, null, null,
                home.teamId, EventDescriptions.describe(EventType.FULLTIME, null, null)));

        // Extra time + penalties only for tied knockout matches
        if (input.knockout() && score[0] == score[1]) {
            events.add(new EngineEvent(MatchConstants.MATCH_MINUTES + 1, EventType.EXTRA_TIME,
                    null, null, home.teamId,
                    EventDescriptions.describe(EventType.EXTRA_TIME, null, null)));

            for (int minute = MatchConstants.MATCH_MINUTES + 1;
                 minute <= MatchConstants.EXTRA_TIME_END; minute++) {
                simulateMinute(events, home, away, score, minute,
                        MatchConstants.EXTRA_TIME_INTENSITY, rng);
            }

            if (score[0] == score[1]) {
                runPenaltyShootout(events, home, away, score, rng);
            }
        }

        return new MatchOutput(events, score[0], score[1]);
    }

    private void simulateMinute(List<EngineEvent> events, SideState home, SideState away,
                                int[] score, int minute, double intensity, WeightedRandom rng) {
        double pHome = MatchConstants.homePossessionProbability(home.rating, away.rating);
        SideState attacker = rng.rollTrue(pHome) ? home : away;
        SideState defender = attacker == home ? away : home;

        if (rng.rollTrue(MatchConstants.shotProbability(attacker.rating) * intensity)) {
            EnginePlayer shooter = pickShooter(attacker, rng);
            int shootingAttr = shooter.attributes().getOrDefault("shooting", 10);
            if (rng.rollTrue(MatchConstants.onTargetProbability(shootingAttr))) {
                EnginePlayer keeper = findGk(defender);
                int keeperHandling = keeper == null ? 10
                        : keeper.attributes().getOrDefault("handling", 10);
                int finishing = shooter.attributes().getOrDefault("finishing",
                        shooter.attributes().getOrDefault("shooting", 10));
                if (rng.rollTrue(MatchConstants.goalGivenOnTargetProbability(finishing, keeperHandling))) {
                    EnginePlayer assister = pickAssister(attacker, shooter, rng);
                    events.add(new EngineEvent(minute, EventType.GOAL,
                            shooter.id(),
                            assister == null ? null : assister.id(),
                            attacker.teamId,
                            EventDescriptions.describe(EventType.GOAL,
                                    shooter.name(),
                                    assister == null ? null : assister.name())));
                    if (attacker == home) score[0]++; else score[1]++;
                } else {
                    events.add(new EngineEvent(minute, EventType.SAVE,
                            keeper == null ? null : keeper.id(),
                            shooter.id(),
                            defender.teamId,
                            EventDescriptions.describe(EventType.SAVE,
                                    keeper == null ? "Keeper" : keeper.name(), null)));
                }
            } else {
                events.add(new EngineEvent(minute, EventType.SHOT_OFF_TARGET,
                        shooter.id(), null, attacker.teamId,
                        EventDescriptions.describe(EventType.SHOT_OFF_TARGET, shooter.name(), null)));
            }
        }

        if (rng.rollTrue(MatchConstants.P_FOUL * intensity)) {
            SideState fouler = rng.rollTrue(0.5) ? home : away;
            EnginePlayer fp = pickFouler(fouler, rng);
            if (rng.rollTrue(MatchConstants.P_YELLOW_GIVEN_FOUL)) {
                events.add(new EngineEvent(minute, EventType.YELLOW,
                        fp.id(), null, fouler.teamId,
                        EventDescriptions.describe(EventType.YELLOW, fp.name(), null)));
                if (rng.rollTrue(MatchConstants.P_RED_GIVEN_YELLOW)) {
                    events.add(new EngineEvent(minute, EventType.RED,
                            fp.id(), null, fouler.teamId,
                            EventDescriptions.describe(EventType.RED, fp.name(), null)));
                }
            }
        }

        if (minute == 46 || (minute >= 60 && minute <= 80)) {
            if (home.subsRemaining > 0 && rng.rollTrue(MatchConstants.P_SUB)) {
                emitSub(events, home, minute, rng);
            }
            if (away.subsRemaining > 0 && rng.rollTrue(MatchConstants.P_SUB)) {
                emitSub(events, away, minute, rng);
            }
        }
    }

    private void runPenaltyShootout(List<EngineEvent> events, SideState home, SideState away,
                                    int[] score, WeightedRandom rng) {
        int penMinute = MatchConstants.EXTRA_TIME_END + 1;
        events.add(new EngineEvent(penMinute, EventType.PENALTY_SHOOTOUT_START, null, null,
                home.teamId, EventDescriptions.describe(EventType.PENALTY_SHOOTOUT_START, null, null)));

        int homePens = 0, awayPens = 0;
        for (int round = 1; round <= MatchConstants.PENALTY_ROUNDS; round++) {
            if (takePenalty(events, home, away, penMinute, rng)) homePens++;
            if (takePenalty(events, away, home, penMinute, rng)) awayPens++;
            if (shootoutDecided(round, homePens, awayPens)) break;
        }
        // Sudden death — same shooter pool, alternate; cap at 30 rounds to avoid pathological loops.
        int round = MatchConstants.PENALTY_ROUNDS;
        while (homePens == awayPens && round < MatchConstants.PENALTY_ROUNDS + 30) {
            round++;
            if (takePenalty(events, home, away, penMinute, rng)) homePens++;
            if (takePenalty(events, away, home, penMinute, rng)) awayPens++;
        }

        SideState winner = homePens > awayPens ? home : away;
        if (winner == home) score[0]++; else score[1]++;
        events.add(new EngineEvent(penMinute, EventType.PENALTY_SHOOTOUT_END, null, null,
                winner.teamId,
                EventDescriptions.describe(EventType.PENALTY_SHOOTOUT_END, "The winners", null)));
    }

    private boolean takePenalty(List<EngineEvent> events, SideState shooting, SideState defending,
                                int minute, WeightedRandom rng) {
        EnginePlayer taker = pickPenaltyTaker(shooting, rng);
        EnginePlayer keeper = findGk(defending);
        int finishing = taker.attributes().getOrDefault("finishing",
                taker.attributes().getOrDefault("shooting", 10));
        int keeperHandling = keeper == null ? 10 : keeper.attributes().getOrDefault("handling", 10);
        double pGoal = Math.max(0.55,
                Math.min(0.95, 0.78 + (finishing - 13) * 0.012 - (keeperHandling - 13) * 0.010));
        if (rng.rollTrue(pGoal)) {
            events.add(new EngineEvent(minute, EventType.PENALTY_GOAL,
                    taker.id(), null, shooting.teamId,
                    EventDescriptions.describe(EventType.PENALTY_GOAL, taker.name(), null)));
            return true;
        } else {
            events.add(new EngineEvent(minute, EventType.PENALTY_MISS,
                    taker.id(), keeper == null ? null : keeper.id(), shooting.teamId,
                    EventDescriptions.describe(EventType.PENALTY_MISS, taker.name(),
                            keeper == null ? null : keeper.name())));
            return false;
        }
    }

    /** Standard FIFA early-stop: once one team's lead exceeds remaining rounds for the other. */
    private boolean shootoutDecided(int roundCompleted, int homePens, int awayPens) {
        int remaining = MatchConstants.PENALTY_ROUNDS - roundCompleted;
        return Math.abs(homePens - awayPens) > remaining;
    }

    private int teamRating(Lineup lineup) {
        int sum = 0;
        for (EnginePlayer p : lineup.starters()) {
            sum += PositionScorer.score(p, p.subPosition());
        }
        return sum / 11;
    }

    private EnginePlayer pickShooter(SideState side, WeightedRandom rng) {
        List<EnginePlayer> shooters = side.onPitch.stream()
                .filter(p -> p.position() != Position.GK).toList();
        return rng.pickWeighted(shooters,
                p -> p.attributes().getOrDefault("shooting", 1)
                        + p.attributes().getOrDefault("finishing", 1));
    }

    private EnginePlayer pickPenaltyTaker(SideState side, WeightedRandom rng) {
        List<EnginePlayer> takers = side.onPitch.stream()
                .filter(p -> p.position() != Position.GK).toList();
        if (takers.isEmpty()) return side.onPitch.get(0);
        return rng.pickWeighted(takers,
                p -> p.attributes().getOrDefault("finishing", 1)
                        + p.attributes().getOrDefault("composure", 1));
    }

    private EnginePlayer pickAssister(SideState side, EnginePlayer scorer, WeightedRandom rng) {
        List<EnginePlayer> candidates = side.onPitch.stream()
                .filter(p -> p.position() != Position.GK && !p.id().equals(scorer.id()))
                .toList();
        if (candidates.isEmpty()) return null;
        if (!rng.rollTrue(0.6)) return null;
        return rng.pickWeighted(candidates,
                p -> p.attributes().getOrDefault("passing", 1));
    }

    private EnginePlayer pickFouler(SideState side, WeightedRandom rng) {
        List<EnginePlayer> candidates = side.onPitch.stream()
                .filter(p -> p.position() != Position.GK).toList();
        if (candidates.isEmpty()) return side.onPitch.get(0);
        return rng.pickWeighted(candidates,
                p -> p.attributes().getOrDefault("aggression", 1));
    }

    private EnginePlayer findGk(SideState side) {
        return side.onPitch.stream()
                .filter(p -> p.position() == Position.GK)
                .findFirst().orElse(null);
    }

    private void emitSub(List<EngineEvent> events, SideState side, int minute, WeightedRandom rng) {
        if (side.benchRemaining.isEmpty()) return;
        List<EnginePlayer> offCandidates = side.onPitch.stream()
                .filter(p -> p.position() != Position.GK).toList();
        if (offCandidates.isEmpty()) return;
        EnginePlayer off = rng.pickWeighted(offCandidates,
                p -> Math.max(1, 21 - p.attributes().getOrDefault("stamina", 10)));
        EnginePlayer on = side.benchRemaining.remove(0);
        side.onPitch.remove(off);
        side.onPitch.add(on);
        side.subsRemaining--;
        events.add(new EngineEvent(minute, EventType.SUB, off.id(), on.id(), side.teamId,
                EventDescriptions.describe(EventType.SUB, off.name(), on.name())));
    }

    private static final class SideState {
        final List<EnginePlayer> onPitch;
        final List<EnginePlayer> benchRemaining;
        final int rating;
        int subsRemaining = MatchConstants.MAX_SUBS;
        final Long teamId;

        SideState(Lineup lineup, int rating, long fallbackTeamId) {
            this.onPitch = new ArrayList<>(lineup.starters());
            this.benchRemaining = new ArrayList<>(lineup.bench());
            this.rating = rating;
            this.teamId = lineup.teamId() != null ? lineup.teamId() : fallbackTeamId;
        }
    }
}
