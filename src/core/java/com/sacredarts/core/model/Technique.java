package com.sacredarts.core.model;

/**
 * One technique on a Path: a type, a name, and a one-line effect.
 * The effect text is from DESIGN.md's Launch Paths section.
 *
 * Most techniques have no aspect. Raging Sky techniques carry one of the
 * three StormAspects — 12 aspect variants (4 types x 3 aspects) plus the
 * Ultimate, which has no aspect.
 */
public final class Technique {
    private final TechniqueType type;
    private final StormAspect aspect; // null except Raging Sky variants
    private final String name;
    private final String effect;

    public Technique(TechniqueType type, StormAspect aspect, String name, String effect) {
        this.type = type;
        this.aspect = aspect;
        this.name = name;
        this.effect = effect;
    }

    public static Technique of(TechniqueType type, String name, String effect) {
        return new Technique(type, null, name, effect);
    }

    public static Technique aspect(TechniqueType type, StormAspect aspect, String name, String effect) {
        return new Technique(type, aspect, name, effect);
    }

    public TechniqueType getType() {
        return type;
    }

    /** The Storm aspect, or null for non-Raging-Sky techniques. */
    public StormAspect getAspect() {
        return aspect;
    }

    public boolean hasAspect() {
        return aspect != null;
    }

    public String getName() {
        return name;
    }

    public String getEffect() {
        return effect;
    }
}
