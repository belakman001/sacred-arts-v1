package com.sacredarts.core.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The 8 Iron Bodies (DESIGN.md, Copper -&gt; Iron).
 *
 * The Purge ritual upgrades Basic to Perfect before Jade. Advancing to
 * Jade with Basic leaves you stuck with Basic — and Basic is the only
 * body that caps advancement at Truegold.
 */
public enum IronBody {
    BASIC("basic", true),
    PERFECT("perfect", false),
    BLOODFORGED("bloodforged", false),
    RAINDROP("raindrop", false),
    STEELBORN("steelborn", false),
    PUPPETEERS("puppeteers", false),
    SKYHUNTER("skyhunter", false),
    MOUNTAINROOT("mountainroot", false);

    private final String id;
    private final boolean capsAtTruegold;

    IronBody(String id, boolean capsAtTruegold) {
        this.id = id;
        this.capsAtTruegold = capsAtTruegold;
    }

    public String getId() {
        return id;
    }

    public boolean isBasic() {
        return this == BASIC;
    }

    /** True only for Basic: it can never become Underlord. */
    public boolean capsAtTruegold() {
        return capsAtTruegold;
    }
}
