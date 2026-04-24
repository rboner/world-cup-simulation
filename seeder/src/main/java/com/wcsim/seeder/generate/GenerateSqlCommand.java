package com.wcsim.seeder.generate;

import com.wcsim.seeder.config.AttributeDefaults;
import com.wcsim.seeder.config.TeamsConfig;
import com.wcsim.seeder.model.FifaPlayerRow;
import com.wcsim.seeder.model.ScrapedPlayer;
import com.wcsim.seeder.source.FifaCsvSource;
import com.wcsim.seeder.transform.SquadPicker;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

@Command(
        name = "generate-sql",
        description = "Read a Kaggle FC player CSV and emit V4__seed_players.sql for the backend."
)
public class GenerateSqlCommand implements Callable<Integer> {

    @Option(names = "--input", required = true, description = "Path to the downloaded Kaggle CSV.")
    String input;

    @Option(names = "--output", required = true, description = "Path where V4__seed_players.sql will be written.")
    String output;

    @Option(names = "--per-nation", defaultValue = "26",
            description = "Max players per nation (default 26, matching WC squad size).")
    int perNation;

    @Option(names = "--min-nation", defaultValue = "15",
            description = "If a nation has fewer real players than this, pad with generated filler.")
    int minNation;

    @Override
    public Integer call() {
        try {
            List<FifaPlayerRow> rows = new FifaCsvSource().read(Path.of(input));
            System.out.println("Loaded " + rows.size() + " CSV rows from " + input);

            SquadPicker picker = new SquadPicker(
                    TeamsConfig.loadDefault(),
                    AttributeDefaults.loadDefault(),
                    perNation, minNation);
            List<ScrapedPlayer> picked = picker.pick(rows);
            System.out.println("Selected " + picked.size() + " players across "
                    + picked.stream().map(ScrapedPlayer::teamCode).distinct().count() + " teams");

            String sql = new SqlGenerator().generate(picked);
            Files.writeString(Path.of(output), sql);
            System.out.println("Wrote " + picked.size() + " INSERT rows to " + output);
            return 0;
        } catch (Exception e) {
            System.err.println("generate-sql failed: " + e.getMessage());
            e.printStackTrace();
            return 1;
        }
    }
}
