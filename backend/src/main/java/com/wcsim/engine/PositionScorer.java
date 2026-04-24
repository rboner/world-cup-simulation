package com.wcsim.engine;

import java.util.List;
import java.util.Map;

public final class PositionScorer {

    private static final Map<String, List<Map.Entry<String, Double>>> WEIGHTS = Map.of(
            "GK", List.of(
                    Map.entry("handling", 0.30),
                    Map.entry("reflexes", 0.30),
                    Map.entry("aerial_ability", 0.15),
                    Map.entry("positioning", 0.15),
                    Map.entry("composure", 0.10)),
            "CB", List.of(
                    Map.entry("tackling", 0.25),
                    Map.entry("heading", 0.20),
                    Map.entry("positioning", 0.15),
                    Map.entry("composure", 0.10),
                    Map.entry("stamina", 0.10),
                    Map.entry("aggression", 0.10),
                    Map.entry("passing", 0.10)),
            "FB", List.of(
                    Map.entry("pace", 0.20),
                    Map.entry("tackling", 0.20),
                    Map.entry("stamina", 0.20),
                    Map.entry("passing", 0.15),
                    Map.entry("positioning", 0.10),
                    Map.entry("heading", 0.10),
                    Map.entry("aggression", 0.05)),
            "DM", List.of(
                    Map.entry("tackling", 0.20),
                    Map.entry("passing", 0.20),
                    Map.entry("positioning", 0.15),
                    Map.entry("stamina", 0.15),
                    Map.entry("composure", 0.10),
                    Map.entry("heading", 0.10),
                    Map.entry("aggression", 0.10)),
            "CM", List.of(
                    Map.entry("passing", 0.25),
                    Map.entry("stamina", 0.15),
                    Map.entry("composure", 0.15),
                    Map.entry("shooting", 0.10),
                    Map.entry("finishing", 0.10),
                    Map.entry("tackling", 0.10),
                    Map.entry("positioning", 0.10),
                    Map.entry("pace", 0.05)),
            "AM", List.of(
                    Map.entry("passing", 0.20),
                    Map.entry("shooting", 0.15),
                    Map.entry("finishing", 0.15),
                    Map.entry("composure", 0.15),
                    Map.entry("positioning", 0.10),
                    Map.entry("pace", 0.10),
                    Map.entry("stamina", 0.10),
                    Map.entry("heading", 0.05)),
            "WG", List.of(
                    Map.entry("pace", 0.25),
                    Map.entry("shooting", 0.15),
                    Map.entry("finishing", 0.15),
                    Map.entry("passing", 0.10),
                    Map.entry("composure", 0.10),
                    Map.entry("positioning", 0.10),
                    Map.entry("stamina", 0.10),
                    Map.entry("heading", 0.05)),
            "ST", List.of(
                    Map.entry("finishing", 0.25),
                    Map.entry("shooting", 0.20),
                    Map.entry("positioning", 0.15),
                    Map.entry("composure", 0.10),
                    Map.entry("heading", 0.10),
                    Map.entry("pace", 0.10),
                    Map.entry("stamina", 0.05),
                    Map.entry("aggression", 0.05))
    );

    private PositionScorer() {}

    public static int score(EnginePlayer player, String subPosition) {
        List<Map.Entry<String, Double>> weights = WEIGHTS.getOrDefault(subPosition, WEIGHTS.get("CM"));
        double sum = 0.0;
        for (Map.Entry<String, Double> w : weights) {
            int raw = player.attributes().getOrDefault(w.getKey(), 10);
            sum += raw * w.getValue();
        }
        int scaled = (int) Math.round(sum * 5);
        return Math.max(1, Math.min(100, scaled));
    }
}
