package com.sacredarts.data;

import com.sacredarts.advancement.Stage;
import com.sacredarts.path.Path;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;

/** Per-player sacred arts data: stage, path, mastery, madra pool, body, goldsign, forging progress. */
public interface ISacredArtist extends INBTSerializable<CompoundTag> {

    boolean isEnrolled();
    void setEnrolled(boolean enrolled);

    /** True once the artist has chosen a Path (Pure madra while false). */
    boolean hasPath();
    void setHasPath(boolean hasPath);

    enum CycleMode {
        NONE,
        INTERNAL,
        EXTERNAL
    }

    /** Choose a Path from Copper+ without resetting stage/level. */
    void choosePath(Path path);

    /** Set the player's Path directly (command/debug) without resetting other progress. */
    void enroll(Path path);

    Stage getStage();
    void setStage(Stage stage);

    Path getPath();
    void setPath(Path path);

    int getMastery();
    void addMastery(int amount);
    void setMastery(int mastery);

    int getLevel();
    void setLevel(int level);
    int getLevelXp();
    void addLevelXp(int amount);

    /** Technique power multiplier from level: 1.0 at level 1, growing per level. */
    default double getPowerMultiplier() {
        return 1.0 + (getLevel() - 1)
                * com.sacredarts.config.SacredArtsConfig.TECHNIQUE_POWER_PER_LEVEL.get();
    }

    double getMadra();
    double getMaxMadra();
    double getBonusMaxMadra();
    void setBonusMaxMadra(double bonus);
    void addBonusMaxMadra(double amount, double cap);
    void setMadra(double madra);
    /** Returns false if there wasn't enough madra. */
    boolean spendMadra(double amount);

    double getCycledTotal();
    void addCycled(double amount);
    /** Records cycled amount without adding madra back (used by Foundation internal cycling). */
    void addCycledOnly(double amount);

    /** True after draining to 0 at Foundation until passive regen restores 5% of max. */
    boolean isMadraEmptyLock();
    void setMadraEmptyLock(boolean locked);

    /** 0..1 condensation progress during Copper, Basic Iron, or Purge rituals. */
    float getRitualProgress();
    void setRitualProgress(float progress);

    /** Remaining ticks of the 3-second aura burst when Copper Sight first awakens. */
    int getCopperSightSurgeTicks();
    void setCopperSightSurgeTicks(int ticks);

    int getKills();
    void addKill();

    IronBody getIronBody();
    void setIronBody(IronBody body);

    boolean hasGoldsign();
    void setGoldsign(boolean goldsign);

    CycleMode getCycleMode();
    void setCycleMode(CycleMode mode);

    default boolean isCycling() {
        return getCycleMode() != CycleMode.NONE;
    }

    default boolean isInternalCycling() {
        return getCycleMode() == CycleMode.INTERNAL;
    }

    default boolean isExternalCycling() {
        return getCycleMode() == CycleMode.EXTERNAL;
    }

    default void setCycling(boolean cycling) {
        setCycleMode(cycling ? CycleMode.INTERNAL : CycleMode.NONE);
    }

    boolean isCopperSightEnabled();
    void setCopperSightEnabled(boolean enabled);

    /** Jade spiritual sense: see living things through walls (Jade stage+). */
    boolean isJadeSenseEnabled();
    void setJadeSenseEnabled(boolean enabled);

    // Copper -> Iron Body forging progress.
    boolean hasSandviperVenom();
    void setSandviperVenom(boolean venom);
    boolean isBloodforgedReady();
    void setBloodforgedReady(boolean ready);
    int getBloodforgedTicks();
    void setBloodforgedTicks(int ticks);

    int getRaindropDodges();
    void setRaindropDodges(int dodges);

    boolean isSteelbornReady();
    void setSteelbornReady(boolean ready);
    int getSteelbornTicks();
    void setSteelbornTicks(int ticks);

    int getSkyhunterCarrots();
    void setSkyhunterCarrots(int carrots);

    int getMountainrootMined();
    void setMountainrootMined(int mined);

    /** Black Flame striker charge-up: ticks remaining, 0 = not charging. */
    int getStrikerChargeTicks();
    void setStrikerChargeTicks(int ticks);
    float getStrikerChargeDamage();
    void setStrikerChargeDamage(float damage);

    /** Black Flame enforcer: ticks of flame particles remaining. */
    int getCloakTicks();
    void setCloakTicks(int ticks);

    /** Black Flame forger fire fist: charge ticks remaining, 0 = not charging. */
    int getFistChargeTicks();
    void setFistChargeTicks(int ticks);
    float getFistChargeDamage();
    void setFistChargeDamage(float damage);

    /** Endless Sword enforcer: ticks of silver glint remaining. */
    int getSwordGlintTicks();
    void setSwordGlintTicks(int ticks);

    /** Endless Sword ruler: ticks of sword aura remaining. */
    int getSwordAuraTicks();
    void setSwordAuraTicks(int ticks);

    /** Hollow King enforcer: ticks of spectral armor remaining. */
    int getArmorTicks();
    void setArmorTicks(int ticks);

    /** Hollow Domain: ticks during which technique casting is blocked. */
    int getSilenceTicks();
    void setSilenceTicks(int ticks);

    /** Iron Body active cooldown, in ticks. 0 = ready. */
    int getIronBodyCooldownTicks();
    void setIronBodyCooldownTicks(int ticks);

    /** Oakheart legacy / knockback root ticks. */
    int getOakheartRootTicks();
    void setOakheartRootTicks(int ticks);

    /** Brief lock after casting any technique so cycling cannot run simultaneously. */
    int getTechniqueCastLockTicks();
    void setTechniqueCastLockTicks(int ticks);

    /** True while actively charging, sustaining, or casting a technique. */
    default boolean isUsingTechnique() {
        return getStrikerChargeTicks() > 0
                || getFistChargeTicks() > 0
                || getCloakTicks() > 0
                || getSwordGlintTicks() > 0
                || getSwordAuraTicks() > 0
                || getArmorTicks() > 0
                || getTechniqueCastLockTicks() > 0;
    }

    /** Channel strain (0-100) from exceeding the 5-second technique cast cap. */
    double getChannelStrain();
    void setChannelStrain(double strain);
    boolean isChannelsBroken();
    void setChannelsBroken(boolean broken);
    int getChannelHealCycleTicks();
    void setChannelHealCycleTicks(int ticks);

    /** Max techniques allowed within a 5-second window before strain rises. */
    default int getMaxCastsIn5Seconds() {
        return 3 + (getLevel() / 10);
    }

    /** Record a technique cast at gameTime and return count within the last 5s (100 ticks). */
    int recordTechniqueCast(long gameTime);
    void clearRecentCasts();
    long getLastCastGameTime();

    /** Stored vital aura, attuned to this Path (0-100). Gathered by cycling. */
    double getAura();
    void setAura(double aura);
    void addAura(double amount);

    // ---- Iron -> Jade adapter state (persisted across death via NBT) ----

    /** Core Path id (supports all 11 core Paths including those without mod techniques yet). */
    String getCorePathId();
    void setCorePathId(String corePathId);

    /** Jade Sight (spiritual sense) granted upon reaching Jade. */
    boolean hasJadeSight();
    void setJadeSight(boolean jadeSight);

    /** Spiraling core visual/state granted upon reaching Jade. */
    boolean isSpiralingCore();
    void setSpiralingCore(boolean spiraling);

    /** Bonded sacred beast contract state (persisted across death). */
    boolean hasBeastContract();
    java.util.UUID getContractBeastUuid();
    String getContractBeastSpecies();
    String getContractBeastAura();
    String getContractBeastStage();
    void setBeastContract(java.util.UUID beastUuid, String species, String auraId, String stageId);
    void clearBeastContract();

    /** Transient progress [0..1] for HUD feedback during Iron -> Jade / self-compression. */
    float getIronToJadeProgress();
    void setIronToJadeProgress(float progress);
    float getCompressProgress();
    void setCompressProgress(float progress);
}
