package com.wcsim.seeder;

import com.wcsim.seeder.generate.GenerateSqlCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;

public class SeederApplication {

    @Command(
            name = "wcsim-seeder",
            description = "WC 2026 simulator — data seeder CLI (dev only).",
            mixinStandardHelpOptions = true,
            version = "wcsim-seeder 0.2.0 (P2)",
            subcommands = {GenerateSqlCommand.class}
    )
    public static class Root {}

    public static CommandLine buildCommandLine() {
        return new CommandLine(new Root());
    }

    public static void main(String[] args) {
        System.exit(buildCommandLine().execute(args));
    }
}
