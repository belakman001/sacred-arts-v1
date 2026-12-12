package com.sacredarts.core.model;

/**
 * The 12 aura types that exist in the world (DESIGN.md).
 *
 * There is no pure ambient aura: pure madra is a madra type, not an aura.
 * Lightning is likewise not an aura: it is the expression of Raging Sky
 * techniques, gathered as Water + Wind aura.
 */
public enum Aura {
    FIRE("fire"),
    WATER("water"),
    EARTH("earth"),
    WIND("wind"),
    LIFE("life"),
    SHADOW("shadow"),
    SWORD("sword"),
    BLOOD("blood"),
    FORCE("force"),
    DREAM("dream"),
    LIGHT("light"),
    DESTRUCTION("destruction");

    private final String id;

    Aura(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
