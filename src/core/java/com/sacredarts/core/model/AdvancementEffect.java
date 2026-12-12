package com.sacredarts.core.model;

/**
 * Effects the adapter applies during / after an advancement
 * (DESIGN.md, Iron -&gt; Jade — universal effects, all three methods).
 *
 * During the spiral: nausea, darkness, blindness, slowness.
 * On completion: night vision for 2 minutes.
 *
 * The core only names the effects; the adapter owns the platform
 * mechanics (particles, potion effects, timers).
 */
public enum AdvancementEffect {
    NAUSEA("nausea", -1),
    DARKNESS("darkness", -1),
    BLINDNESS("blindness", -1),
    SLOWNESS("slowness", -1),
    NIGHT_VISION("night_vision", 120);

    /** Lasts for the duration of the spiral (the 20-second cycle). */
    public static final int SPIRAL_DURATION = -1;

    private final String id;
    private final int durationSeconds;

    AdvancementEffect(String id, int durationSeconds) {
        this.id = id;
        this.durationSeconds = durationSeconds;
    }

    public String getId() {
        return id;
    }

    /**
     * Duration in seconds, or SPIRAL_DURATION (-1) for effects that last
     * exactly as long as the spiral cycle.
     */
    public int getDurationSeconds() {
        return durationSeconds;
    }
}
