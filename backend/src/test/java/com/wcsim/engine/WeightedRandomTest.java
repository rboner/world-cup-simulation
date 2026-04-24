package com.wcsim.engine;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import static org.assertj.core.api.Assertions.assertThat;

class WeightedRandomTest {

    @Test
    void rollTrueAtProbabilityZeroNeverFires() {
        WeightedRandom r = new WeightedRandom(1L);
        for (int i = 0; i < 1000; i++) {
            assertThat(r.rollTrue(0.0)).isFalse();
        }
    }

    @Test
    void rollTrueAtProbabilityOneAlwaysFires() {
        WeightedRandom r = new WeightedRandom(2L);
        for (int i = 0; i < 1000; i++) {
            assertThat(r.rollTrue(1.0)).isTrue();
        }
    }

    @Test
    void rollTrueConvergesToProbability() {
        WeightedRandom r = new WeightedRandom(3L);
        int hits = 0;
        for (int i = 0; i < 10_000; i++) if (r.rollTrue(0.25)) hits++;
        assertThat(hits).isBetween(2_000, 3_000);
    }

    @Test
    void pickWeightedRespectsWeight() {
        WeightedRandom r = new WeightedRandom(4L);
        List<String> items = List.of("A", "B", "C");
        Map<String, Integer> weights = Map.of("A", 1, "B", 8, "C", 1);
        ToIntFunction<String> w = weights::get;
        int bCount = 0;
        for (int i = 0; i < 10_000; i++) {
            if (r.pickWeighted(items, w).equals("B")) bCount++;
        }
        assertThat(bCount).isGreaterThan(7_000);
    }

    @Test
    void pickWeightedHandlesAllZeroWeights() {
        WeightedRandom r = new WeightedRandom(5L);
        List<String> items = List.of("X", "Y", "Z");
        String pick = r.pickWeighted(items, s -> 0);
        assertThat(items).contains(pick);
    }

    @Test
    void sameSeedProducesSameSequence() {
        WeightedRandom a = new WeightedRandom(7L);
        WeightedRandom b = new WeightedRandom(7L);
        for (int i = 0; i < 100; i++) {
            assertThat(a.rollTrue(0.5)).as("iter %d", i).isEqualTo(b.rollTrue(0.5));
        }
    }
}
