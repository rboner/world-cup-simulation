package com.wcsim.engine;

public final class MatchConstants {

    private MatchConstants() {}

    public static final int MATCH_MINUTES = 95;
    public static final int HALFTIME_MINUTE = 45;
    public static final int EXTRA_TIME_END = 120;
    public static final double EXTRA_TIME_INTENSITY = 0.65; // shots are ~35% rarer in ET
    public static final int PENALTY_ROUNDS = 5;
    public static final int NEUTRAL_RATING = 75;

    public static final double P_SHOT_BASE = 0.14;

    public static final double P_ON_TARGET_BASE = 0.45;
    public static final double P_ON_TARGET_PER_SHOOTING_POINT = 0.015;

    public static final double P_GOAL_BASE = 0.30;

    public static final double P_FOUL = 0.22;
    public static final double P_YELLOW_GIVEN_FOUL = 0.15;
    public static final double P_RED_GIVEN_YELLOW = 0.03;

    public static final double P_SUB = 0.10;
    public static final int MAX_SUBS = 3;

    public static double homePossessionProbability(int homeRating, int awayRating) {
        double ratio = (double) homeRating / (homeRating + awayRating);
        return Math.max(0.35, Math.min(0.65, ratio));
    }

    public static double shotProbability(int teamRating) {
        return P_SHOT_BASE * ((double) teamRating / NEUTRAL_RATING);
    }

    public static double onTargetProbability(int shootingAttr) {
        return Math.max(0.1, Math.min(0.9,
                P_ON_TARGET_BASE + (shootingAttr - 10) * P_ON_TARGET_PER_SHOOTING_POINT));
    }

    public static double goalGivenOnTargetProbability(int finishing, int keeperHandling) {
        return Math.max(0.05, Math.min(0.9,
                P_GOAL_BASE * (finishing / 13.0) * (13.0 / Math.max(1, keeperHandling))));
    }
}
