package com.wcsim.seeder.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One row of the EA FC 25 player CSV (kaggle male_players.csv schema).
 * Unknown columns are dropped; missing numeric cells become null.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class FifaPlayerRow {

    @JsonProperty("Name") public String name;
    @JsonProperty("OVR") public Integer overall;
    @JsonProperty("Age") public Integer age;
    @JsonProperty("Nation") public String nation;
    @JsonProperty("Position") public String primaryPosition;
    @JsonProperty("Alternative positions") public String alternativePositions;
    @JsonProperty("Team") public String team;

    @JsonProperty("PAC") public Integer pace;
    @JsonProperty("SHO") public Integer shooting;
    @JsonProperty("PAS") public Integer passing;
    @JsonProperty("DRI") public Integer dribbling;
    @JsonProperty("DEF") public Integer defending;
    @JsonProperty("PHY") public Integer physical;

    @JsonProperty("Finishing") public Integer finishing;
    @JsonProperty("Positioning") public Integer positioning;
    @JsonProperty("Composure") public Integer composure;
    @JsonProperty("Short Passing") public Integer shortPassing;
    @JsonProperty("Long Passing") public Integer longPassing;
    @JsonProperty("Heading Accuracy") public Integer headingAccuracy;
    @JsonProperty("Standing Tackle") public Integer standingTackle;
    @JsonProperty("Def Awareness") public Integer defAwareness;
    @JsonProperty("Stamina") public Integer stamina;
    @JsonProperty("Aggression") public Integer aggression;

    @JsonProperty("GK Diving") public Integer gkDiving;
    @JsonProperty("GK Handling") public Integer gkHandling;
    @JsonProperty("GK Kicking") public Integer gkKicking;
    @JsonProperty("GK Positioning") public Integer gkPositioning;
    @JsonProperty("GK Reflexes") public Integer gkReflexes;
}
