package com.wcsim.engine;

import com.wcsim.domain.enums.EventType;

public final class EventDescriptions {

    private EventDescriptions() {}

    public static String describe(EventType type, String primaryName, String secondaryName) {
        return switch (type) {
            case KICKOFF -> "Kick-off.";
            case HALFTIME -> "Half-time whistle.";
            case FULLTIME -> "Full-time.";
            case GOAL -> secondaryName == null
                    ? primaryName + " finishes it beautifully."
                    : primaryName + " scores, assisted by " + secondaryName + ".";
            case SHOT_OFF_TARGET -> primaryName + " fires off target.";
            case SAVE -> primaryName + " makes a crucial save.";
            case YELLOW -> primaryName + " is booked with a yellow card.";
            case RED -> primaryName + " is sent off! Red card.";
            case SUB -> primaryName + " is replaced by " + secondaryName + ".";
            case EXTRA_TIME -> "Scores level — into extra time.";
            case PENALTY_SHOOTOUT_START -> "We go to penalties.";
            case PENALTY_GOAL -> primaryName + " buries the penalty.";
            case PENALTY_MISS -> secondaryName == null
                    ? primaryName + " misses the penalty."
                    : secondaryName + " saves from " + primaryName + ".";
            case PENALTY_SHOOTOUT_END -> primaryName == null
                    ? "Shootout decided."
                    : primaryName + " win the shootout.";
        };
    }
}
