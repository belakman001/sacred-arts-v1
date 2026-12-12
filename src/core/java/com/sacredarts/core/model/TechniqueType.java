package com.sacredarts.core.model;

/** The four technique types, plus the ultimate unlocked at high mastery. */
public enum TechniqueType {
    STRIKER("striker"),
    ENFORCER("enforcer"),
    RULER("ruler"),
    FORGER("forger"),
    ULTIMATE("ultimate");

    private final String id;

    TechniqueType(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
