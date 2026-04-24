package com.wcsim.seeder.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AttributeDefaultsTest {

    @Test
    void loadsAllPositionTemplates() {
        AttributeDefaults d = AttributeDefaults.loadDefault();
        for (String pos : new String[]{"GK", "CB", "FB", "DM", "CM", "AM", "WG", "ST"}) {
            assertThat(d.forPosition(pos)).as("template for %s", pos).isNotEmpty();
        }
    }

    @Test
    void gkHasHighHandlingLowShooting() {
        Map<String, Integer> gk = AttributeDefaults.loadDefault().forPosition("GK");
        assertThat(gk.get("handling")).isGreaterThan(13);
        assertThat(gk.get("shooting")).isLessThan(8);
    }

    @Test
    void stHasHighShootingLowTackling() {
        Map<String, Integer> st = AttributeDefaults.loadDefault().forPosition("ST");
        assertThat(st.get("shooting")).isGreaterThan(13);
        assertThat(st.get("tackling")).isLessThan(10);
    }

    @Test
    void allValuesInRange1to20() {
        AttributeDefaults d = AttributeDefaults.loadDefault();
        for (String pos : new String[]{"GK", "CB", "FB", "CM", "AM", "ST", "WG"}) {
            for (Map.Entry<String, Integer> e : d.forPosition(pos).entrySet()) {
                assertThat(e.getValue()).as("%s.%s", pos, e.getKey()).isBetween(1, 20);
            }
        }
    }
}
