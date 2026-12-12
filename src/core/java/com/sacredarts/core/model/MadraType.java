package com.sacredarts.core.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A madra type — what a sacred artist's core is made of.
 *
 * Pure madra is a madra type, NOT an aura: there is no pure ambient aura
 * in the world (DESIGN.md, Foundation -&gt; Copper). That is why PURE has
 * no aura set, while every other type is built from the auras it draws on.
 *
 * Most Paths have their own madra type, named after the Path. Two
 * exceptions, per DESIGN.md's Path headings (confirmed by Kaleb
 * Dec 4, 2026): Twin Stars and Hollow King are pure-madra Paths with
 * no aura affinities at all — not light, shadow, or force — so their
 * madra type is PURE and their affinity set is empty. Madra scales
 * are typed by MadraType.
 */
public enum MadraType {
    PURE("pure"),
    BLACK_FLAME("black-flame", Aura.FIRE, Aura.DESTRUCTION),
    ENDLESS_SWORD("endless-sword", Aura.SWORD, Aura.FORCE),
    WHITE_FOX("white-fox", Aura.LIGHT, Aura.DREAM),
    SANDVIPER("sandviper", Aura.BLOOD, Aura.LIFE),
    STEEL_GUARDIAN("steel-guardian", Aura.EARTH, Aura.FORCE),
    RAGING_SKY("raging-sky", Aura.WATER, Aura.WIND),
    GRASPING_SKY("grasping-sky", Aura.WIND),
    FROZEN_BLADE("frozen-blade", Aura.SWORD, Aura.WATER),
    MOUNTAINS_HEART("mountains-heart", Aura.EARTH);

    private final String id;
    private final Set<Aura> auras;

    MadraType(String id, Aura... auras) {
        this.id = id;
        this.auras = auras.length == 0
                ? Collections.emptySet()
                : Collections.unmodifiableSet(EnumSet.copyOf(Arrays.asList(auras)));
    }

    public String getId() {
        return id;
    }

    /** The auras this madra is made from. Empty for PURE. */
    public Set<Aura> getAuras() {
        return auras;
    }

    public boolean isPure() {
        return this == PURE;
    }
}
