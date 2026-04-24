package com.wcsim.seeder.generate;

import com.wcsim.seeder.model.ScrapedPlayer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SqlGeneratorTest {

    @Test
    void generatesInsertWithTeamSubselect() {
        String sql = new SqlGenerator().generate(List.of(new ScrapedPlayer(
                "BRA", "Test Player", "ATT", "ST", 25, 9,
                Map.of("shooting", 17, "pace", 16), null)));
        assertThat(sql).contains("INSERT INTO player");
        assertThat(sql).contains("(SELECT id FROM team WHERE code = 'BRA')");
        assertThat(sql).contains("'Test Player'");
        assertThat(sql).contains("\"shooting\":17");
    }

    @Test
    void escapesSingleQuotesInPlayerNames() {
        String sql = new SqlGenerator().generate(List.of(new ScrapedPlayer(
                "IRL", "O'Brien", "DEF", "CB", 28, null, Map.of(), null)));
        assertThat(sql).contains("'O''Brien'");
    }

    @Test
    void handlesEmptyAttributesAsEmptyJsonObject() {
        String sql = new SqlGenerator().generate(List.of(new ScrapedPlayer(
                "USA", "Empty Attrs", "MID", "CM", 22, null, Map.of(), null)));
        assertThat(sql).contains("'{}'");
    }

    @Test
    void headerIdentifiesV4Origin() {
        assertThat(new SqlGenerator().generate(List.of())).startsWith("-- V4__seed_players.sql");
    }
}
