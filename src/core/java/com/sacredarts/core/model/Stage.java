package com.sacredarts.core.model;

/**
 * The sacred artist's advancement ladder, Foundation to Monarch.
 * Adapted from the mod's Stage enum with the Minecraft-only display-name
 * lookup removed — display names live in the adapter, which owns all
 * platform text. v1 plays Foundation -> Truegold; the Lord realm and
 * beyond are data-ready for v2.
 */
public enum Stage {
    FOUNDATION("foundation", 20, 5),
    COPPER("copper", 40, 10),
    IRON("iron", 60, 20),
    JADE("jade", 80, 25),
    LOWGOLD("lowgold", 110, 35),
    HIGHGOLD("highgold", 140, 60),
    TRUEGOLD("truegold", 180, 100),
    UNDERLORD("underlord", 240, 100),
    OVERLORD("overlord", 300, 100),
    ARCHLORD("archlord", 380, 100),
    SAGE("sage", 500, 100),
    HERALD("herald", 500, 100),
    MONARCH("monarch", 800, 100);

    private final String id;
    private final double maxMadra;
    private final int maxLevel;

    Stage(String id, double maxMadra, int maxLevel) {
        this.id = id;
        this.maxMadra = maxMadra;
        this.maxLevel = maxLevel;
    }

    public String getId() {
        return id;
    }

    public double getMaxMadra() {
        return maxMadra;
    }

    /** Highest level attainable while at this stage. */
    public int getMaxLevel() {
        return maxLevel;
    }

    /**
     * Core capacity (madra pool) at a level within this stage, from linear
     * per-level growth (decided Dec 5, 2026, Kaleb): the pool grows from
     * the previous stage's max to this stage's max across the stage's
     * levels; Foundation grows from 0. At max level this reproduces the
     * stage max exactly (Iron 20 -&gt; 60, Copper 10 -&gt; 40, Monarch 100
     * -&gt; 800). Used by the self-compression scale costs in
     * {@link com.sacredarts.core.rules.ScaleDrops}.
     */
    public double poolAtLevel(int level) {
        int clamped = Math.max(0, Math.min(level, maxLevel));
        double prevMax = ordinal() == 0 ? 0 : values()[ordinal() - 1].maxMadra;
        return prevMax + (maxMadra - prevMax) * clamped / maxLevel;
    }

    /** Next stage, or null at Monarch. */
    public Stage next() {
        Stage[] all = values();
        int i = ordinal() + 1;
        return i < all.length ? all[i] : null;
    }

    public static Stage byId(String id) {
        for (Stage s : values()) {
            if (s.id.equals(id)) return s;
        }
        return FOUNDATION;
    }

    public boolean atLeast(Stage other) {
        return ordinal() >= other.ordinal();
    }
}
