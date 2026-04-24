package com.wcsim.seeder.transform;

import com.wcsim.seeder.model.FifaPlayerRow;

import java.util.LinkedHashMap;
import java.util.Map;

public final class AttributeRescaler {

    private AttributeRescaler() {}

    /** 1–99 FC → 1–20 wcsim scale. Null in → null out. */
    public static Integer rescale(Integer raw) {
        if (raw == null) return null;
        int clipped = Math.max(1, Math.min(99, raw));
        return Math.max(1, Math.min(20, Math.round(clipped / 5f)));
    }

    public static Map<String, Integer> toAttributes(FifaPlayerRow row, String position) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if ("GK".equals(position)) {
            putIfSome(out, "handling", row.gkHandling);
            putIfSome(out, "reflexes", row.gkReflexes);
            putIfSome(out, "aerial_ability", row.gkDiving);
        } else {
            putIfSome(out, "pace", row.pace);
            putIfSome(out, "shooting", row.shooting);
            putIfSome(out, "passing", row.passing);
            putIfSome(out, "tackling", row.standingTackle != null ? row.standingTackle : row.defending);
            putIfSome(out, "heading", row.headingAccuracy);
            putIfSome(out, "finishing", row.finishing);
        }
        putIfSome(out, "stamina", row.stamina);
        putIfSome(out, "aggression", row.aggression);
        putIfSome(out, "composure", row.composure);
        putIfSome(out, "positioning", row.positioning);
        return out;
    }

    private static void putIfSome(Map<String, Integer> out, String key, Integer raw) {
        Integer r = rescale(raw);
        if (r != null) out.put(key, r);
    }
}
