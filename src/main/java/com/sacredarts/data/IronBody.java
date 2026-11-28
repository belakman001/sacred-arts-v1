package com.sacredarts.data;

import net.minecraft.network.chat.Component;

/**
 * Iron Body earned at max-level Copper (or upgraded via the Purge ritual).
 * Oakheart was retired in v0.15.0.
 */
public enum IronBody {
    NONE("none", false),
    BASIC("basic", false),
    PERFECT("perfect", true),
    BLOODFORGED("bloodforged", true),
    RAINDROP("raindrop", true),
    STEELBORN("steelborn", true),
    PUPPETEERS("puppeteers", true),
    SKYHUNTER("skyhunter", true),
    MOUNTAINROOT("mountainroot", true);

    private final String id;
    private final boolean perfect;

    IronBody(String id, boolean perfect) {
        this.id = id;
        this.perfect = perfect;
    }

    public String getId() {
        return id;
    }

    /** True for any Iron Body that removes the Truegold advancement cap. */
    public boolean isPerfect() {
        return perfect;
    }

    public Component getDisplayName() {
        return Component.translatable("iron_body.sacredarts." + id);
    }

    public Component getDescription() {
        return Component.translatable("iron_body.sacredarts." + id + ".desc");
    }

    public static IronBody byId(String id) {
        if ("oakheart".equals(id)) return MOUNTAINROOT;
        for (IronBody b : values()) {
            if (b.id.equals(id)) return b;
        }
        return NONE;
    }
}
