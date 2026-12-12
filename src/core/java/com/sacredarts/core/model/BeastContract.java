package com.sacredarts.core.model;

/**
 * A beast contract: after the shared 20-second internal cycle, the beast
 * stays as a bonded companion — follows within ~12 blocks, fights beside
 * the player, tortoise stays rideable (DESIGN.md, Iron -&gt; Jade).
 * One active contract at a time.
 */
public final class BeastContract {
    private final SacredBeast beast;
    private boolean active = true;

    public BeastContract(SacredBeast beast) {
        this.beast = beast;
    }

    public SacredBeast getBeast() {
        return beast;
    }

    public boolean isActive() {
        return active;
    }

    public void end() {
        active = false;
    }
}
