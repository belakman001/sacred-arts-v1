package com.sacredarts.adapter;

import com.sacredarts.advancement.Stage;
import com.sacredarts.aura.AuraType;
import com.sacredarts.core.model.AdvancementEffect;
import com.sacredarts.core.model.Artist;
import com.sacredarts.core.model.Aura;
import com.sacredarts.core.model.BeastContract;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.model.PathRegistry;
import com.sacredarts.core.model.SacredBeast;
import com.sacredarts.data.ISacredArtist;
import com.sacredarts.data.IronBody;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

import javax.annotation.Nullable;

/**
 * Pure adapter translation layer between Forge capability state ({@link ISacredArtist})
 * and the unmodified pure-Java rules core ({@link Artist}, {@link com.sacredarts.core.rules.IronToJade},
 * {@link com.sacredarts.core.rules.ScaleDrops}, {@link com.sacredarts.core.rules.BeastStages}).
 */
public final class CoreBridge {

    private CoreBridge() {}

    public static com.sacredarts.core.model.Stage toCoreStage(Stage modStage) {
        if (modStage == null) return com.sacredarts.core.model.Stage.FOUNDATION;
        return com.sacredarts.core.model.Stage.byId(modStage.getId());
    }

    public static Stage fromCoreStage(com.sacredarts.core.model.Stage coreStage) {
        if (coreStage == null) return Stage.FOUNDATION;
        return Stage.byId(coreStage.getId());
    }

    @Nullable
    public static com.sacredarts.core.model.IronBody toCoreIronBody(IronBody modBody) {
        if (modBody == null || modBody == IronBody.NONE) return null;
        for (com.sacredarts.core.model.IronBody b : com.sacredarts.core.model.IronBody.values()) {
            if (b.getId().equals(modBody.getId())) return b;
        }
        return null;
    }

    public static IronBody fromCoreIronBody(@Nullable com.sacredarts.core.model.IronBody coreBody) {
        if (coreBody == null) return IronBody.NONE;
        return IronBody.byId(coreBody.getId());
    }

    @Nullable
    public static Aura toCoreAura(@Nullable AuraType auraType) {
        if (auraType == null) return null;
        for (Aura a : Aura.values()) {
            if (a.getId().equals(auraType.getId())) return a;
        }
        return null;
    }

    @Nullable
    public static AuraType fromCoreAura(@Nullable Aura aura) {
        if (aura == null) return null;
        return AuraType.byId(aura.getId());
    }

    @Nullable
    public static com.sacredarts.core.model.Path toCorePath(ISacredArtist data) {
        if (!data.hasPath()) return null;
        String id = data.getCorePathId();
        if (id == null || id.isEmpty()) return null;
        return PathRegistry.byId(id).orElse(null);
    }

    public static MadraType getArtistMadraType(ISacredArtist data) {
        com.sacredarts.core.model.Path corePath = toCorePath(data);
        return corePath != null ? corePath.getMadraType() : MadraType.PURE;
    }

    /**
     * Snapshot for Iron -> Jade rules (Condense / Pill / Contract).
     * Maps current madra proportion to the core Stage pool so {@link Artist#isMadraFull()}
     * matches the player's actual in-game fullness (note: mod maxMadra adds level/bonus
     * while core Stage.getMaxMadra() is base pool).
     */
    public static Artist toCoreArtist(ISacredArtist data) {
        Artist artist = new Artist(
                toCoreStage(data.getStage()),
                data.getLevel(),
                toCoreIronBody(data.getIronBody()));
        com.sacredarts.core.model.Path corePath = toCorePath(data);
        if (corePath != null) {
            artist.setPath(corePath);
        }

        double modMax = Math.max(1.0, data.getMaxMadra());
        double coreMax = artist.getMaxMadra();
        if (data.getMadra() >= modMax - 0.05) {
            artist.setMadra(coreMax);
        } else {
            double scaled = (data.getMadra() / modMax) * coreMax;
            artist.setMadra(Math.min(coreMax - 0.01, Math.max(0.0, scaled)));
        }

        if (data.hasBeastContract()) {
            Aura aura = "pure".equals(data.getContractBeastAura()) || data.getContractBeastAura().isEmpty()
                    ? null : toCoreAura(AuraType.byId(data.getContractBeastAura()));
            com.sacredarts.core.model.Stage bStage = com.sacredarts.core.model.Stage.byId(data.getContractBeastStage());
            artist.setActiveContract(new BeastContract(
                    new SacredBeast(data.getContractBeastSpecies(), aura, bStage)));
        }
        return artist;
    }

    /**
     * Snapshot for self-compression ({@link com.sacredarts.core.rules.ScaleDrops#compress}).
     * Passes raw current madra directly (note {@link Artist#setMadra(double)} clamps to
     * {@link com.sacredarts.core.model.Stage#getMaxMadra()}).
     */
    public static Artist toCoreArtistForCompression(ISacredArtist data) {
        Artist artist = new Artist(
                toCoreStage(data.getStage()),
                data.getLevel(),
                toCoreIronBody(data.getIronBody()));
        com.sacredarts.core.model.Path corePath = toCorePath(data);
        if (corePath != null) {
            artist.setPath(corePath);
        }
        artist.setMadra(data.getMadra());
        return artist;
    }

    /**
     * Writes back Iron -> Jade advancement snapshot results without touching level.
     * Note: {@code contractBeastUuid} is passed separately when an in-world beast entity exists.
     */
    public static void applyCoreArtist(Artist snapshot, ISacredArtist data, @Nullable java.util.UUID beastUuid) {
        data.setStage(fromCoreStage(snapshot.getStage()));
        data.setJadeSight(snapshot.isJadeSight());
        if (snapshot.isJadeSight()) {
            data.setJadeSenseEnabled(true);
        }
        data.setSpiralingCore(snapshot.isSpiralingCore());

        if (snapshot.hasPath() && !data.hasPath()) {
            data.setCorePathId(snapshot.getPath().getId());
        }
        if (snapshot.hasActiveContract()) {
            SacredBeast beast = snapshot.getActiveContract().getBeast();
            String auraId = beast.isPure() ? "pure" : beast.getAura().getId();
            data.setBeastContract(beastUuid, beast.getSpecies(), auraId, beast.getStage().getId());
        }
        // Keep current madra, clamped to the new stage's max madra (Stage.JADE = 80 base).
        data.setMadra(data.getMadra());
    }

    public static MobEffect toMobEffect(AdvancementEffect effect) {
        return switch (effect) {
            case NAUSEA -> MobEffects.CONFUSION;
            case DARKNESS -> MobEffects.DARKNESS;
            case BLINDNESS -> MobEffects.BLINDNESS;
            case SLOWNESS -> MobEffects.MOVEMENT_SLOWDOWN;
            case NIGHT_VISION -> MobEffects.NIGHT_VISION;
        };
    }

    public static MadraType madraTypeById(@Nullable String id) {
        if (id == null || id.isEmpty()) return MadraType.PURE;
        for (MadraType t : MadraType.values()) {
            if (t.getId().equals(id)) return t;
        }
        return MadraType.PURE;
    }

    public static String madraTypeDisplayName(MadraType type) {
        return switch (type) {
            case PURE -> "Pure";
            case BLACK_FLAME -> "Black Flame";
            case ENDLESS_SWORD -> "Endless Sword";
            case WHITE_FOX -> "White Fox";
            case SANDVIPER -> "Sandviper";
            case STEEL_GUARDIAN -> "Steel Guardian";
            case RAGING_SKY -> "Raging Sky";
            case GRASPING_SKY -> "Grasping Sky";
            case FROZEN_BLADE -> "Frozen Blade";
            case MOUNTAINS_HEART -> "Mountain's Heart";
        };
    }
}
