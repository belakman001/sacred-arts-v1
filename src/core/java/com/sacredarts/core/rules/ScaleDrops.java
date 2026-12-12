package com.sacredarts.core.rules;

import com.sacredarts.core.model.Artist;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.model.Stage;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Madra scale drops from defeated Remnants, the Jade pill scale rule,
 * and self-compression (DESIGN.md, Soul Smithing — approved Dec 4, 2026;
 * self-compression decided Dec 5, 2026).
 *
 * Drop roll: 25% nothing, 50% "some", 25% max. The max rises by 1 per
 * Remnant stage (Copper 1 ... Monarch 12). "Some" is 2/3 of the max,
 * rounded DOWN (decided Dec 5, 2026, Kaleb): Iron 2 -&gt; 1, Jade 3 -&gt; 2,
 * Lowgold 4 -&gt; 2, Highgold 5 -&gt; 3, Truegold 6 -&gt; 4, Monarch 12 -&gt; 8.
 */
public final class ScaleDrops {
    public enum Roll { NONE, SOME, MAX }

    private static final Map<Stage, Integer> MAX_SCALES = new EnumMap<>(Stage.class);

    static {
        MAX_SCALES.put(Stage.COPPER, 1);
        MAX_SCALES.put(Stage.IRON, 2);
        MAX_SCALES.put(Stage.JADE, 3);
        MAX_SCALES.put(Stage.LOWGOLD, 4);
        MAX_SCALES.put(Stage.HIGHGOLD, 5);
        MAX_SCALES.put(Stage.TRUEGOLD, 6);
        MAX_SCALES.put(Stage.UNDERLORD, 7);
        MAX_SCALES.put(Stage.OVERLORD, 8);
        MAX_SCALES.put(Stage.ARCHLORD, 9);
        MAX_SCALES.put(Stage.SAGE, 10);
        MAX_SCALES.put(Stage.HERALD, 11);
        MAX_SCALES.put(Stage.MONARCH, 12);
    }

    private ScaleDrops() {}

    /** Max scales a Remnant of this stage can drop. Foundation has no entry. */
    public static int maxScalesFor(Stage remnantStage) {
        Integer max = MAX_SCALES.get(remnantStage);
        if (max == null) {
            throw new IllegalArgumentException("No scale drop table for stage " + remnantStage.getId());
        }
        return max;
    }

    /**
     * "Some" scales: 2/3 of the max, rounded DOWN (decided Dec 5, 2026,
     * Kaleb): Iron 2 -&gt; 1, Jade 3 -&gt; 2, Lowgold 4 -&gt; 2, Highgold 5 -&gt; 3,
     * Truegold 6 -&gt; 4, Monarch 12 -&gt; 8. Copper (max 1) is the approved
     * edge case: "some" = max = 1, so Copper is simply 25% nothing,
     * 75% one scale.
     */
    public static int someScalesFor(Stage remnantStage) {
        int max = maxScalesFor(remnantStage);
        if (max <= 1) {
            return max; // Copper edge case (approved Dec 4, 2026)
        }
        return (2 * max) / 3; // integer division floors (decided Dec 5, 2026)
    }

    /** The 25 / 50 / 25 roll. */
    public static Roll roll(Random rng) {
        double r = rng.nextDouble();
        if (r < 0.25) return Roll.NONE;
        if (r < 0.75) return Roll.SOME;
        return Roll.MAX;
    }

    /** Full drop: roll, then convert to a scale count for this Remnant stage. */
    public static int rollCount(Random rng, Stage remnantStage) {
        switch (roll(rng)) {
            case NONE: return 0;
            case SOME: return someScalesFor(remnantStage);
            case MAX: return maxScalesFor(remnantStage);
            default: throw new IllegalStateException("unknown roll");
        }
    }

    /**
     * The Jade pill scale rule (approved Dec 4, 2026): the pill needs
     * {@link IronToJade#PILL_SCALES_REQUIRED} scales matching the artist's
     * madra type — except pure madra scales, which anyone with any madra
     * type can use.
     */
    public static boolean scalesSatisfyPill(List<MadraType> scaleTypes, MadraType artistMadra) {
        if (scaleTypes == null || scaleTypes.size() != IronToJade.PILL_SCALES_REQUIRED) {
            return false;
        }
        for (MadraType scale : scaleTypes) {
            if (scale != artistMadra && scale != MadraType.PURE) {
                return false;
            }
        }
        return true;
    }

    // -- self-compression (decided Dec 5, 2026, Kaleb) --------------------

    public enum Grade { LOW, HIGH }

    /** Minimum stage for self-compression: Iron. */
    public static final Stage MIN_COMPRESS_STAGE = Stage.IRON;

    /**
     * Minimum level for self-compression: 10 — half of Iron's max level
     * (20). The threshold is flat: any stage Iron or higher still needs
     * level 10 or higher.
     */
    public static final int MIN_COMPRESS_LEVEL = 10;

    /**
     * Seconds of internal cycling past empty to compress: cycle until the
     * core is empty, then keep cycling 10 more seconds.
     */
    public static final double COMPRESS_PAST_EMPTY_SECONDS = 10.0;

    /** Damage for the 10 seconds past empty: 1 heart total. */
    public static final double COMPRESS_HEARTS_LOST = 1.0;

    /**
     * Madra cost of one LOW-grade scale: the pool of an Iron at level 10
     * (half max Iron level) — 40 + 20 * 10/20 = 50.
     */
    public static final double LOW_GRADE_COST_MADRA = Stage.IRON.poolAtLevel(10);

    /**
     * Madra cost of one HIGH-grade scale: the pool of an Underlord at
     * level 50 (half max Underlord level) — 180 + 60 * 50/100 = 210.
     */
    public static final double HIGH_GRADE_COST_MADRA = Stage.UNDERLORD.poolAtLevel(50);

    /** Exchange rate: 1 high-grade scale trades for 100 low-grade scales. */
    public static final int HIGH_TO_LOW_EXCHANGE = 100;

    /**
     * Which grade this stage produces: Iron–Truegold produce LOW-grade
     * scales; Underlord–Monarch produce HIGH-grade scales.
     */
    public static Grade gradeFor(Stage stage) {
        if (stage.ordinal() < Stage.IRON.ordinal()) {
            throw new IllegalArgumentException("No self-compression grade below Iron: " + stage.getId());
        }
        return stage.atLeast(Stage.UNDERLORD) ? Grade.HIGH : Grade.LOW;
    }

    /** Madra cost of one scale for an artist of this stage. */
    public static double costPerScale(Stage stage) {
        return gradeFor(stage) == Grade.HIGH ? HIGH_GRADE_COST_MADRA : LOW_GRADE_COST_MADRA;
    }

    /**
     * Why this artist cannot self-compress, or empty if eligible: stage
     * Iron or higher, level 10 or higher, and at least one scale's cost
     * of madra in the core to attempt it.
     */
    public static Optional<String> compressBlockReason(Artist artist) {
        if (artist.getStage().ordinal() < Stage.IRON.ordinal()) {
            return Optional.of("Self-compression needs Iron or higher, was " + artist.getStage().getId());
        }
        if (artist.getLevel() < MIN_COMPRESS_LEVEL) {
            return Optional.of("Self-compression needs level 10 or higher, was " + artist.getLevel());
        }
        if (artist.getMadra() < costPerScale(artist.getStage())) {
            return Optional.of("Self-compression needs at least one scale's cost of madra in the core");
        }
        return Optional.empty();
    }

    /**
     * Self-compress: internal-cycle until the core is empty, then keep
     * cycling 10 more seconds past empty (1 heart total damage). The
     * whole core is spent; yield is floor(madra spent / cost per scale)
     * and leftover madra is spent and lost. Scales are the artist's own
     * madra type. The adapter drives the cycling and the damage; this
     * method computes the outcome once the 10 seconds are done.
     */
    public static CompressionResult compress(Artist artist) {
        Optional<String> blocked = compressBlockReason(artist);
        if (blocked.isPresent()) {
            throw new IllegalStateException("Cannot self-compress: " + blocked.get());
        }
        Grade grade = gradeFor(artist.getStage());
        double cost = costPerScale(artist.getStage());
        double spent = artist.getMadra();
        int scales = (int) (spent / cost); // floor; leftover is spent and lost
        artist.setMadra(0);
        return new CompressionResult(grade, scales, spent, artist.getMadraType());
    }

    /** 1 high-grade scale trades for 100 low-grade scales. */
    public static int lowScalesForHigh(int highGradeScales) {
        return highGradeScales * HIGH_TO_LOW_EXCHANGE;
    }

    /**
     * Low-grade scales trade back into high-grade at the same rate:
     * 100 low for 1 high. Integer division floors, so a remainder under
     * 100 low stays low-grade.
     */
    public static int highScalesForLow(int lowGradeScales) {
        return lowGradeScales / HIGH_TO_LOW_EXCHANGE;
    }

    public static final class CompressionResult {
        private final Grade grade;
        private final int scales;
        private final double madraSpent;
        private final MadraType madraType;

        public CompressionResult(Grade grade, int scales, double madraSpent, MadraType madraType) {
            this.grade = grade;
            this.scales = scales;
            this.madraSpent = madraSpent;
            this.madraType = madraType;
        }

        /** LOW for Iron–Truegold, HIGH for Underlord–Monarch. */
        public Grade grade() {
            return grade;
        }

        /** Scales produced: floor(madra spent / cost per scale). */
        public int scales() {
            return scales;
        }

        /** Madra spent: the whole core, including any leftover under one scale's cost. */
        public double madraSpent() {
            return madraSpent;
        }

        /** Hearts lost to the 10 seconds past empty: 1 heart total. */
        public double heartsLost() {
            return COMPRESS_HEARTS_LOST;
        }

        /** Scales are typed by madra: the artist's own madra type. */
        public MadraType madraType() {
            return madraType;
        }
    }
}
