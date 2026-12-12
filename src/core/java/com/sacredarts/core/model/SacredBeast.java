package com.sacredarts.core.model;

/**
 * A sacred beast: one species, one aura, one stage (DESIGN.md, Iron -&gt; Jade).
 *
 * There is one sacred beast per aura type. A null aura means a pure-madra
 * beast — the Sylvan River Seed, like Little Blue — for staying on a pure
 * Path. Sacred beasts can be any stage Copper–Monarch; only Jade or higher
 * can advance a player (see BeastStages).
 */
public final class SacredBeast {
    private final String species;
    private final Aura aura; // null = pure-madra beast (Sylvan River Seed)
    private final Stage stage;

    public SacredBeast(String species, Aura aura, Stage stage) {
        this.species = species;
        this.aura = aura;
        this.stage = stage;
    }

    public String getSpecies() {
        return species;
    }

    /** The beast's aura, or null for a pure-madra beast. */
    public Aura getAura() {
        return aura;
    }

    /** True for a pure-madra beast (Sylvan River Seed). */
    public boolean isPure() {
        return aura == null;
    }

    public Stage getStage() {
        return stage;
    }

    public boolean atLeast(Stage other) {
        return stage.atLeast(other);
    }
}
