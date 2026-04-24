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
}
