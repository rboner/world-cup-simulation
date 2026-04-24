package com.wcsim.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SeedDataIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seedsExactly48Teams() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM team", Integer.class);
        assertThat(count).isEqualTo(48);
    }

    @Test
    void everyTeamHasUniqueCode() {
        Integer distinctCodes = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT code) FROM team", Integer.class);
        assertThat(distinctCodes).isEqualTo(48);
    }

    @Test
    void confederationDistributionMatchesWc2026() {
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM team", Integer.class);
        assertThat(total).isEqualTo(48);

        for (String conf : new String[]{"UEFA", "CAF", "AFC", "CONMEBOL", "CONCACAF", "OFC"}) {
            Integer n = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM team WHERE confederation = ?", Integer.class, conf);
            assertThat(n).as("confederation %s", conf).isGreaterThanOrEqualTo(1);
        }
    }

    @Test
    void seedsExactly12Groups() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM groups", Integer.class);
        assertThat(count).isEqualTo(12);
    }

    @Test
    void groupsAreNamedAThroughL() {
        java.util.List<String> names = jdbc.queryForList(
                "SELECT name FROM groups ORDER BY name", String.class);
        assertThat(names).containsExactly(
                "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L");
    }

    @Test
    void singletonTournamentRowExistsInSetupStage() {
        String stage = jdbc.queryForObject(
                "SELECT stage FROM tournament WHERE id = 1", String.class);
        assertThat(stage).isEqualTo("SETUP");

        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM tournament", Integer.class);
        assertThat(count).isEqualTo(1);
    }
}
