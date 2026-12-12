package com.sacredarts.core.rules;

import com.sacredarts.core.model.Stage;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Sacred beast stage distribution (DESIGN.md, Iron -&gt; Jade — approved
 * Dec 4, 2026). Beasts can be any stage Copper–Monarch; the Golds are the
 * most common.
 *
 * Truegold was trimmed from 25% to 24% on Dec 4, 2026 because the original
 * numbers summed to 101%. The total is now exactly 100%.
 */
public final class BeastStages {
    private static final Map<Stage, Double> WEIGHTS = new EnumMap<>(Stage.class);

    static {
        WEIGHTS.put(Stage.LOWGOLD, 25.0);
        WEIGHTS.put(Stage.HIGHGOLD, 25.0);
        WEIGHTS.put(Stage.TRUEGOLD, 24.0); // trimmed from 25% Dec 4, 2026 (total was 101%)
        WEIGHTS.put(Stage.JADE, 10.0);
        WEIGHTS.put(Stage.UNDERLORD, 3.0);
        WEIGHTS.put(Stage.OVERLORD, 3.0);
        WEIGHTS.put(Stage.ARCHLORD, 3.0);
        WEIGHTS.put(Stage.COPPER, 2.0);
        WEIGHTS.put(Stage.IRON, 2.0);
        WEIGHTS.put(Stage.SAGE, 1.25);
        WEIGHTS.put(Stage.HERALD, 1.25);
        WEIGHTS.put(Stage.MONARCH, 0.5);
    }

    private BeastStages() {}

    /** Weight in percent (0 if the stage never occurs, e.g. Foundation). */
    public static double weightPercent(Stage stage) {
        Double w = WEIGHTS.get(stage);
        return w == null ? 0.0 : w;
    }

    /** Must be exactly 100.0 — Verify checks this. */
    public static double totalWeightPercent() {
        double total = 0;
        for (double w : WEIGHTS.values()) {
            total += w;
        }
        return total;
    }

    /** Roll a beast's stage from the weights. */
    public static Stage roll(Random rng) {
        double r = rng.nextDouble() * totalWeightPercent();
        double acc = 0;
        for (Stage s : Stage.values()) {
            acc += weightPercent(s);
            if (r < acc) {
                return s;
            }
        }
        return Stage.MONARCH; // floating-point safety net
    }

    /** Only a Jade-or-higher beast can advance a player to Jade. */
    public static boolean canAdvancePlayer(Stage beastStage) {
        return beastStage.atLeast(Stage.JADE);
    }
}
