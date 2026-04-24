package com.wcsim.seeder.transform;

import com.wcsim.seeder.config.AttributeDefaults;
import com.wcsim.seeder.config.TeamsConfig;
import com.wcsim.seeder.model.FifaPlayerRow;
import com.wcsim.seeder.model.ScrapedPlayer;
import com.wcsim.seeder.source.FifaCsvSource;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SquadPickerTest {

    @Test
    void picksBraziliansWithBraCode() throws IOException {
        List<ScrapedPlayer> picked = pickFromFixture();
        List<ScrapedPlayer> brazil = picked.stream()
                .filter(p -> p.teamCode().equals("BRA")).toList();
        assertThat(brazil).isNotEmpty();
        assertThat(brazil).anySatisfy(p -> assertThat(p.name()).contains("Vini"));
    }

    @Test
    void dropsPlayersWhoseNationalityHasNoMatchingTeam() throws IOException {
        List<ScrapedPlayer> picked = pickFromFixture();
        assertThat(picked).noneSatisfy(p -> assertThat(p.name()).contains("Fictional"));
    }

    @Test
    void padsSmallSquadsToMinimum() throws IOException {
        List<ScrapedPlayer> picked = pickFromFixture();
        long brazilCount = picked.stream().filter(p -> p.teamCode().equals("BRA")).count();
        assertThat(brazilCount).isGreaterThanOrEqualTo(15);
        long fillerBrazil = picked.stream()
                .filter(p -> p.teamCode().equals("BRA") && p.name().startsWith("Generic"))
                .count();
        assertThat(fillerBrazil).isGreaterThan(0);
    }

    @Test
    void everyScrapedPlayerIsWellFormed() throws IOException {
        for (ScrapedPlayer p : pickFromFixture()) {
            assertThat(p.teamCode()).isNotBlank();
            assertThat(p.name()).isNotBlank();
            assertThat(p.position()).isIn("GK", "DEF", "MID", "ATT");
            assertThat(p.subPosition()).isNotBlank();
            assertThat(p.attributes()).isNotEmpty();
            p.attributes().values().forEach(v -> assertThat(v).isBetween(1, 20));
        }
    }

    private List<ScrapedPlayer> pickFromFixture() throws IOException {
        List<FifaPlayerRow> rows = new FifaCsvSource().read(copyFixture());
        return new SquadPicker(
                TeamsConfig.loadDefault(),
                AttributeDefaults.loadDefault(),
                26, 15
        ).pick(rows);
    }

    private Path copyFixture() throws IOException {
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("fixtures/sample_players.csv")) {
            Path tmp = Files.createTempFile("sample", ".csv");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            tmp.toFile().deleteOnExit();
            return tmp;
        }
    }
}
