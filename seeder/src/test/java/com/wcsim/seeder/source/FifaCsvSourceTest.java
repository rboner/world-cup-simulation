package com.wcsim.seeder.source;

import com.wcsim.seeder.model.FifaPlayerRow;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FifaCsvSourceTest {

    @Test
    void readsAll20FixtureRows() throws IOException {
        List<FifaPlayerRow> rows = new FifaCsvSource().read(copyFixture());
        assertThat(rows).hasSize(20);
    }

    @Test
    void parsesMbappeAttributes() throws IOException {
        FifaPlayerRow mbappe = new FifaCsvSource().read(copyFixture()).stream()
                .filter(r -> r.name != null && r.name.contains("Mbappé"))
                .findFirst().orElseThrow();
        assertThat(mbappe.nation).isEqualTo("France");
        assertThat(mbappe.overall).isEqualTo(91);
        assertThat(mbappe.pace).isEqualTo(97);
        assertThat(mbappe.shooting).isEqualTo(90);
        assertThat(mbappe.primaryPosition).isEqualTo("ST");
    }

    @Test
    void parsesGoalkeeperAlissonWithGkStats() throws IOException {
        FifaPlayerRow alisson = new FifaCsvSource().read(copyFixture()).stream()
                .filter(r -> r.name != null && r.name.equals("Alisson"))
                .findFirst().orElseThrow();
        assertThat(alisson.primaryPosition).isEqualTo("GK");
        assertThat(alisson.gkHandling).isNotNull();
        assertThat(alisson.gkReflexes).isNotNull();
    }

    @Test
    void parsesFictionalAtlantisRow() throws IOException {
        FifaPlayerRow fake = new FifaCsvSource().read(copyFixture()).stream()
                .filter(r -> r.nation != null && r.nation.equals("Atlantis"))
                .findFirst().orElseThrow();
        assertThat(fake.name).contains("Fictional");
    }

    private Path copyFixture() throws IOException {
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("fixtures/sample_players.csv")) {
            if (in == null) throw new IllegalStateException("fixture missing");
            Path tmp = Files.createTempFile("sample", ".csv");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            tmp.toFile().deleteOnExit();
            return tmp;
        }
    }
}
