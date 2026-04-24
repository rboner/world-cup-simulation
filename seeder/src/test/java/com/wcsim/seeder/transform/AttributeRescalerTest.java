package com.wcsim.seeder.transform;

import com.wcsim.seeder.model.FifaPlayerRow;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AttributeRescalerTest {

    @Test
    void rescaleDivides5AndClips() {
        assertThat(AttributeRescaler.rescale(99)).isEqualTo(20);
        assertThat(AttributeRescaler.rescale(90)).isEqualTo(18);
        assertThat(AttributeRescaler.rescale(75)).isEqualTo(15);
        assertThat(AttributeRescaler.rescale(50)).isEqualTo(10);
        assertThat(AttributeRescaler.rescale(25)).isEqualTo(5);
        assertThat(AttributeRescaler.rescale(1)).isEqualTo(1);
        assertThat(AttributeRescaler.rescale(null)).isNull();
    }

    @Test
    void outfieldPlayerProducesOutfieldKeys() {
        FifaPlayerRow row = new FifaPlayerRow();
        row.pace = 90; row.shooting = 88; row.passing = 80; row.dribbling = 85;
        row.defending = 40; row.physical = 75;
        row.finishing = 90; row.headingAccuracy = 70; row.stamina = 85;
        row.aggression = 75; row.composure = 88; row.positioning = 90;
        row.standingTackle = 35;

        Map<String, Integer> attrs = AttributeRescaler.toAttributes(row, "ATT");
        assertThat(attrs.keySet())
                .contains("pace", "shooting", "passing", "tackling", "heading",
                        "finishing", "stamina", "aggression", "composure", "positioning");
        assertThat(attrs.get("pace")).isEqualTo(18);
        assertThat(attrs.get("finishing")).isEqualTo(18);
        assertThat(attrs.get("tackling")).isEqualTo(7);   // standingTackle=35 → 7
    }

    @Test
    void gkProducesGkKeysOnly() {
        FifaPlayerRow row = new FifaPlayerRow();
        row.gkHandling = 87; row.gkReflexes = 91; row.gkDiving = 88;
        Map<String, Integer> attrs = AttributeRescaler.toAttributes(row, "GK");
        assertThat(attrs.get("handling")).isEqualTo(17);
        assertThat(attrs.get("reflexes")).isEqualTo(18);
        assertThat(attrs.get("aerial_ability")).isEqualTo(18);
    }
}
