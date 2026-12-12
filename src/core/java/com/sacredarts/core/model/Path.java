package com.sacredarts.core.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * One Path: its aura affinities, its madra type, its Goldsign, its
 * techniques, and any Path perks (wings, Copper Sight, Ore Sense).
 * Data comes from DESIGN.md's Launch Paths section; see PathRegistry.
 */
public final class Path {
    private final String id;
    private final String name;
    private final Set<Aura> affinities;
    private final MadraType madraType;
    private final String goldsign;
    private final boolean goldsignProposal;
    private final List<Technique> techniques;
    private final List<String> perks;

    public Path(String id, String name, Set<Aura> affinities, MadraType madraType,
                String goldsign, boolean goldsignProposal,
                List<Technique> techniques, List<String> perks) {
        this.id = id;
        this.name = name;
        this.affinities = affinities.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(EnumSet.copyOf(affinities));
        this.madraType = madraType;
        this.goldsign = goldsign;
        this.goldsignProposal = goldsignProposal;
        this.techniques = Collections.unmodifiableList(new ArrayList<>(techniques));
        this.perks = Collections.unmodifiableList(new ArrayList<>(perks));
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<Aura> getAffinities() {
        return affinities;
    }

    public boolean hasAffinity(Aura aura) {
        return affinities.contains(aura);
    }

    public MadraType getMadraType() {
        return madraType;
    }

    public String getGoldsign() {
        return goldsign;
    }

    /**
     * True when DESIGN.md labels this Goldsign a proposal rather than a
     * book fact (Raging Sky's lightning veins, Mountain's Heart's
     * goldsteel veins).
     */
    public boolean isGoldsignProposal() {
        return goldsignProposal;
    }

    public List<Technique> getTechniques() {
        return techniques;
    }

    public List<Technique> techniquesOf(TechniqueType type) {
        List<Technique> out = new ArrayList<>();
        for (Technique t : techniques) {
            if (t.getType() == type) out.add(t);
        }
        return out;
    }

    /** Number of aspect variants (Raging Sky: 12). 0 for every other Path. */
    public int aspectVariantCount() {
        int n = 0;
        for (Technique t : techniques) {
            if (t.hasAspect()) n++;
        }
        return n;
    }

    /** Path perks, e.g. wings, Copper Sight, Ore Sense. Empty if none. */
    public List<String> getPerks() {
        return perks;
    }
}
