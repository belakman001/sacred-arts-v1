package com.sacredarts.core.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.sacredarts.core.model.Aura.BLOOD;
import static com.sacredarts.core.model.Aura.DESTRUCTION;
import static com.sacredarts.core.model.Aura.DREAM;
import static com.sacredarts.core.model.Aura.EARTH;
import static com.sacredarts.core.model.Aura.FIRE;
import static com.sacredarts.core.model.Aura.FORCE;
import static com.sacredarts.core.model.Aura.LIFE;
import static com.sacredarts.core.model.Aura.LIGHT;
import static com.sacredarts.core.model.Aura.SWORD;
import static com.sacredarts.core.model.Aura.WATER;
import static com.sacredarts.core.model.Aura.WIND;
import static com.sacredarts.core.model.StormAspect.LIGHTNING;
import static com.sacredarts.core.model.Technique.aspect;
import static com.sacredarts.core.model.Technique.of;
import static com.sacredarts.core.model.TechniqueType.ENFORCER;
import static com.sacredarts.core.model.TechniqueType.FORGER;
import static com.sacredarts.core.model.TechniqueType.RULER;
import static com.sacredarts.core.model.TechniqueType.STRIKER;
import static com.sacredarts.core.model.TechniqueType.ULTIMATE;

/**
 * The 11 launch Paths (DESIGN.md, Launch Paths).
 *
 * Affinities and technique text are from DESIGN.md. Two notes:
 * - Twin Stars and Hollow King are pure-madra Paths with NO aura
 *   affinities (corrected Dec 4, 2026 — Kaleb: they are not light,
 *   shadow, or force). The v0.12 changelog's Light+Force /
 *   Shadow+Force listing was wrong; pure artists gather no ambient
 *   aura. Their madra type is PURE (see MadraType).
 * - Goldsigns marked proposal in DESIGN.md are flagged with
 *   isGoldsignProposal() (Raging Sky, Mountain's Heart).
 */
public final class PathRegistry {
    private static final List<Path> PATHS;

    static {
        List<Path> paths = new ArrayList<>();

        paths.add(new Path("black-flame", "Path of Black Flame",
                affinities(FIRE, DESTRUCTION), MadraType.BLACK_FLAME,
                "Draconic traits", false,
                Arrays.asList(
                        of(STRIKER, "Dragon's Breath", "Piercing beam that withers as much as burns"),
                        of(ENFORCER, "Burning Cloak", "Speed + fire aura that ignites attackers"),
                        of(RULER, "Void Dragon's Dance", "Ring of hungry flame around the caster"),
                        of(FORGER, "Cinder Claws", "Forged claws, bonus melee damage"),
                        of(ULTIMATE, "The Dragon Descends", "Colossal forged dragon strike")),
                Collections.emptyList()));

        paths.add(new Path("twin-stars", "Path of Twin Stars",
                affinities(), MadraType.PURE,
                "Starfield eyes", false,
                Arrays.asList(
                        of(STRIKER, "Empty Palm", "Palm strike that weakens/slows (disrupts madra)"),
                        of(ENFORCER, "Soul Cloak", "Heightened reflexes, brief dodge chance"),
                        of(RULER, "Hollow Domain", "Field that suppresses enemy abilities"),
                        of(FORGER, "Twin Barrier", "Orbiting pure-madra shields"),
                        of(ULTIMATE, "Twin Stars Collision", "Dual-core detonation")),
                Collections.emptyList()));

        paths.add(new Path("endless-sword", "Path of the Endless Sword",
                affinities(SWORD, FORCE), MadraType.ENDLESS_SWORD,
                "Silver-streaked hair", false,
                Arrays.asList(
                        of(STRIKER, "Rippling Sword", "Crescent wave of sword madra"),
                        of(ENFORCER, "Flowing Sword", "Flowing footwork, attack speed up"),
                        of(RULER, "Sword Aura Field", "Zone of cutting intent (damage over time)"),
                        of(FORGER, "Hidden Sword", "Invisible blade, next hits crit"),
                        of(ULTIMATE, "Final Sword", "Single devastating slash")),
                Collections.emptyList()));

        paths.add(new Path("hollow-king", "Path of the Hollow King",
                affinities(), MadraType.PURE,
                "Faint crown shimmer", false,
                Arrays.asList(
                        of(STRIKER, "Hollow Bolt", "Pure madra projectile, bonus vs. \"magical\" mobs"),
                        of(ENFORCER, "Hollow King's Armor", "Nullifies incoming ability damage"),
                        of(RULER, "Still Air", "Calms a zone, slowing projectiles/mobs"),
                        of(FORGER, "Hollow King's Crown", "Forged spirit-stars, homing projectiles"),
                        of(ULTIMATE, "Hollow King Manifest", "Full nullification field + starfall")),
                Collections.emptyList()));

        paths.add(new Path("white-fox", "Path of the White Fox",
                affinities(LIGHT, DREAM), MadraType.WHITE_FOX,
                "Fox ears/tail shimmer", false,
                Arrays.asList(
                        of(STRIKER, "Fox Fire", "Illusory flames that terrify (fear effect, low damage)"),
                        of(ENFORCER, "Fox Tail", "Desync: brief untargetability"),
                        of(RULER, "Fox Dream", "Confuses mobs in an area (they fight each other)"),
                        of(FORGER, "Fox Mirror", "Illusory double that taunts enemies"),
                        of(ULTIMATE, "Grand Illusion", "Battlefield-wide phantasm")),
                Collections.emptyList()));

        paths.add(new Path("sandviper", "Path of the Sandviper",
                affinities(BLOOD, LIFE), MadraType.SANDVIPER,
                "Serpent-marked arm", false,
                Arrays.asList(
                        of(STRIKER, "Venom Spit", "Arcing poison glob"),
                        of(ENFORCER, "Serpent's Swiftness", "Speed + poison immunity"),
                        of(RULER, "Miasma Cloud", "Lingering toxic zone"),
                        of(FORGER, "Venom Needles", "Fan of forged poison darts"),
                        of(ULTIMATE, "Venom Tide", "Wave of corrosive venom")),
                Collections.emptyList()));

        // Path 7 — Steel Guardian (approved Dec 4, 2026). Earth + force.
        paths.add(new Path("steel-guardian", "Path of the Steel Guardian",
                affinities(EARTH, FORCE), MadraType.STEEL_GUARDIAN,
                "Silver Breastplate", false,
                Arrays.asList(
                        of(STRIKER, "Stonebreaker", "Condensed earth/force bolt, slow, short range, big knockback"),
                        of(ENFORCER, "Steel Skin", "Armor and resistance up, speed down while active"),
                        of(RULER, "Stone Rise", "Raise a stone wall or tower under you; terrain control / high ground"),
                        of(FORGER, "Forged Bulwark", "Forged stone shield; plant for cover or carry for a frontal block"),
                        of(ULTIMATE, "Mountain's Stand", "Become immovable for a short time, massive defense, then a ground slam that knocks everything back")),
                Collections.emptyList()));

        // Path 8 — Raging Sky (approved Dec 4, 2026). Water + wind affinities;
        // lightning is the expression, not a third aura to hunt. 12 aspect
        // variants (4 types x 3 aspects) + the Ultimate.
        paths.add(new Path("raging-sky", "Path of the Raging Sky",
                affinities(WATER, WIND), MadraType.RAGING_SKY,
                "Faint lightning veins that crackle when cycling", true,
                Arrays.asList(
                        aspect(STRIKER, StormAspect.WATER, "Tidal Shot", "Heavy water bolt, big knockback, slows on hit"),
                        aspect(STRIKER, StormAspect.WIND, "Gale Slash", "Fast wind blade, cheap, low damage"),
                        aspect(STRIKER, LIGHTNING, "Stormbolt", "Lightning strike on target, highest single-hit damage, chains to one nearby enemy"),
                        aspect(ENFORCER, StormAspect.WATER, "Flowing Form", "Slow regen + cleanse, fluid movement"),
                        aspect(ENFORCER, StormAspect.WIND, "Sky Lift", "Limited flight while active; glide first, powered flight at higher mastery"),
                        aspect(ENFORCER, LIGHTNING, "Storm Step", "Speed up + short lightning-fast dashes"),
                        aspect(RULER, StormAspect.WATER, "Rainfall", "Rain zone, slows enemies, small heal over time"),
                        aspect(RULER, StormAspect.WIND, "Gale Wall", "Wind zone pushing mobs back, deflects projectiles"),
                        aspect(RULER, LIGHTNING, "Stormfront", "Storm cloud overhead, periodic lightning strikes in the area"),
                        aspect(FORGER, StormAspect.WATER, "Tide Blade", "Forged water blade, heavy melee"),
                        aspect(FORGER, StormAspect.WIND, "Gale Spear", "Forged wind spear, thrown fast, pierces"),
                        aspect(FORGER, LIGHTNING, "Storm Spear", "Forged lightning spear, thrown, explodes on impact"),
                        of(ULTIMATE, "True Storm Hammer", "Three lightning balls braid together and descend as a single pillar; massive damage in a radius; scales with stage and mastery (the Waybound Monarch-Remnant version is the top end)")),
                Arrays.asList(
                        "Aspect Shift (core mechanic): free toggle Water -> Wind -> Lightning, HUD shows current aspect")));

        // Path 9 — Grasping Sky (approved Dec 4, 2026). Wind only.
        paths.add(new Path("grasping-sky", "Path of the Grasping Sky",
                affinities(WIND), MadraType.GRASPING_SKY,
                "Emerald Wings", false,
                Arrays.asList(
                        of(STRIKER, "Windpipe Crush", "Crush the target's windpipe: damage over time, target can't cast while active"),
                        of(ENFORCER, "Gale Cloak", "Speed up, jump boost, no fall damage while active"),
                        of(RULER, "Sky Grip", "Hold an enemy in place with wind, rooted mid-air; stronger with mastery, Lords can hold multiple targets"),
                        of(FORGER, "Sky Talons", "Forged wind talons, extended melee reach, slashing damage"),
                        of(ULTIMATE, "Emperor's Grasp", "Grip everything in a wide area at once, hold them in the air, then slam them down together")),
                Arrays.asList(
                        "Emerald Wings: glide at Goldsign, true powered flight at higher mastery",
                        "Copper Sight (wind-tuned): enemies show through walls at short range at Copper")));

        // Path 10 — Frozen Blade (approved Dec 4, 2026). Sword + water (ice).
        paths.add(new Path("frozen-blade", "Path of the Frozen Blade",
                affinities(SWORD, WATER), MadraType.FROZEN_BLADE,
                "Ice Blades (a frozen line of ice down the forearms)", false,
                Arrays.asList(
                        of(STRIKER, "Snowflake Volley", "Fan of razor-sharp white ice blades; they hang in the air a beat before striking"),
                        of(ENFORCER, "Winter's Edge", "Enforce your sword with ice; strikes slow and chill, sword gathers ice aura as the fight goes on"),
                        of(RULER, "Frozen Blade", "White blades hang like snowflakes; restrictive force envelops the area, slowing then rooting enemies"),
                        of(FORGER, "Icefield", "Forge jagged ice blades up out of the ground in a ring; block movement, cut anything that pushes through"),
                        of(ULTIMATE, "Eternal Winter", "The battlefield freezes; blizzard closes in, ice blades erupt, enemies frozen solid before the blades shatter")),
                Collections.emptyList()));

        // Path 11 — Mountain's Heart (approved Dec 4, 2026). Earth only.
        paths.add(new Path("mountains-heart", "Path of the Mountain's Heart",
                affinities(EARTH), MadraType.MOUNTAINS_HEART,
                "Goldsteel veins tracing across the skin, glowing faintly when cycling", true,
                Arrays.asList(
                        of(STRIKER, "Stonefall", "Hurl a heavy boulder; slow, short range, huge damage and knockback"),
                        of(ENFORCER, "Deep Roots", "Root yourself to the ground; can't be knocked back, slowly regenerate, madra recovers faster on stone"),
                        of(RULER, "Tremor", "Shake the ground under a wide area; enemies stumble, cracks open in the earth"),
                        of(FORGER, "Goldsteel Multitool", "Forged multi-tool: works as shovel, pickaxe, hoe, sword, and axe"),
                        of(ULTIMATE, "The Mountain Wakes", "Become the mountain: stone armor, ground quakes, stone spikes erupt in every direction")),
                Arrays.asList(
                        "Ore Sense: sense goldsteel and halfsilver veins through stone at short range at Copper")));

        PATHS = Collections.unmodifiableList(paths);
    }

    private PathRegistry() {}

    private static Set<Aura> affinities(Aura... auras) {
        if (auras.length == 0) return Collections.emptySet();
        return EnumSet.copyOf(Arrays.asList(auras));
    }

    public static List<Path> all() {
        return PATHS;
    }

    public static Path byId(String id) {
        for (Path p : PATHS) {
            if (p.getId().equals(id)) return p;
        }
        return null;
    }

    /** Every Path whose affinities include the given aura. */
    public static List<Path> pathsForAura(Aura aura) {
        List<Path> out = new ArrayList<>();
        for (Path p : PATHS) {
            if (p.hasAffinity(aura)) out.add(p);
        }
        return out;
    }
}
