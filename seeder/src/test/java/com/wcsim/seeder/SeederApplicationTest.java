package com.wcsim.seeder;

import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import static org.assertj.core.api.Assertions.assertThat;

class SeederApplicationTest {

    @Test
    void rootHasGenerateSqlSubcommand() {
        CommandLine cmd = SeederApplication.buildCommandLine();
        assertThat(cmd.getSubcommands()).containsKey("generate-sql");
    }

    @Test
    void helpExitsZero() {
        int code = SeederApplication.buildCommandLine().execute("--help");
        assertThat(code).isZero();
    }
}
