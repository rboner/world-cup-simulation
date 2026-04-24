package com.wcsim.engine;

import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

public class WeightedRandom {

    private final Random rng;

    public WeightedRandom(long seed) {
        this.rng = new Random(seed);
    }

    public boolean rollTrue(double p) {
        if (p <= 0) return false;
        if (p >= 1) return true;
        return rng.nextDouble() < p;
    }

    public <T> T pickWeighted(List<T> items, ToIntFunction<T> weightFn) {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("Cannot pick from empty list");
        }
        long total = 0;
        for (T item : items) {
            int w = weightFn.applyAsInt(item);
            if (w > 0) total += w;
        }
        if (total == 0) {
            return items.get(rng.nextInt(items.size()));
        }
        long roll = (long) (rng.nextDouble() * total);
        long running = 0;
        for (T item : items) {
            int w = weightFn.applyAsInt(item);
            if (w <= 0) continue;
            running += w;
            if (roll < running) return item;
        }
        return items.get(items.size() - 1);
    }
}
