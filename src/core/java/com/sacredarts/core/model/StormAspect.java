package com.sacredarts.core.model;

/**
 * The three aspects of the Path of the Raging Sky (DESIGN.md, Path 8).
 * Aspect Shift cycles Water -&gt; Wind -&gt; Lightning; each technique type
 * has one variant per aspect.
 *
 * Lightning has no aura: it is the expression of the techniques (they
 * call down real lightning), not a third aura to hunt. Water and Wind
 * are the auras a Raging Sky artist gathers.
 */
public enum StormAspect {
    WATER("water", Aura.WATER),
    WIND("wind", Aura.WIND),
    LIGHTNING("lightning", null);

    private final String id;
    private final Aura aura;

    StormAspect(String id, Aura aura) {
        this.id = id;
        this.aura = aura;
    }

    public String getId() {
        return id;
    }

    /** The aura this aspect gathers, or null for Lightning (no aura). */
    public Aura getAura() {
        return aura;
    }
}
