package com.wcsim.seeder.config;

import com.wcsim.seeder.model.TeamSpec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TeamsConfigTest {

    @Test
    void loadsAll48TeamsFromClasspathYaml() {
        List<TeamSpec> teams = TeamsConfig.loadDefault();
        assertThat(teams).hasSize(48);
    }

    @Test
    void everyTeamHasCodeNameConfedAndFifaStrings() {
        for (TeamSpec t : TeamsConfig.loadDefault()) {
            assertThat(t.code()).isNotBlank();
            assertThat(t.name()).isNotBlank();
            assertThat(t.confederation()).isNotBlank();
            assertThat(t.fifaNationStrings()).isNotEmpty();
        }
    }

    @Test
    void codesAreUnique() {
        assertThat(TeamsConfig.loadDefault().stream().map(TeamSpec::code).distinct().count())
                .isEqualTo(48);
    }

    @Test
    void koreaHasVariantStrings() {
        TeamSpec kor = TeamsConfig.loadDefault().stream()
                .filter(t -> t.code().equals("KOR")).findFirst().orElseThrow();
        assertThat(kor.fifaNationStrings()).contains("Korea Republic");
    }

    @Test
    void netherlandsAcceptsHollandAlias() {
        TeamSpec ned = TeamsConfig.loadDefault().stream()
                .filter(t -> t.code().equals("NED")).findFirst().orElseThrow();
        assertThat(ned.fifaNationStrings()).contains("Holland");
    }
}
