package com.wcsim.seeder.transform;

public final class PositionMapper {

    public record Result(String position, String subPosition) {}

    private PositionMapper() {}

    /** Map a primary FC position string to our broad + sub-position pair. */
    public static Result map(String primary) {
        if (primary == null || primary.isBlank()) return new Result("MID", "CM");
        String p = primary.trim().toUpperCase();
        // Some CSVs include comma-separated positions even in the "primary" column.
        int comma = p.indexOf(',');
        if (comma >= 0) p = p.substring(0, comma).trim();

        return switch (p) {
            case "GK" -> new Result("GK", "GK");

            case "CB" -> new Result("DEF", "CB");
            case "LB", "RB", "LWB", "RWB" -> new Result("DEF", "FB");

            case "CDM" -> new Result("MID", "DM");
            case "CM", "LM", "RM" -> new Result("MID", "CM");
            case "CAM" -> new Result("MID", "AM");

            case "LW", "RW" -> new Result("ATT", "WG");
            case "ST", "CF" -> new Result("ATT", "ST");

            default -> new Result("MID", "CM");
        };
    }
}
