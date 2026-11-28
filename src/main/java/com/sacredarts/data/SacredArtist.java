package com.sacredarts.data;

import com.sacredarts.advancement.Stage;
import com.sacredarts.path.Path;
import net.minecraft.nbt.CompoundTag;

public class SacredArtist implements ISacredArtist {
    private boolean enrolled = true;
    private boolean hasPath = false;
    private Stage stage = Stage.FOUNDATION;
    private Path path = Path.BLACK_FLAME;
    private int mastery = 0;
    private int level = 1;
    private int levelXp = 0;
    private double madra = Stage.FOUNDATION.getMaxMadra();
    private double bonusMaxMadra = 0;
    private double cycledTotal = 0;
    private boolean madraEmptyLock = false;
    private float ritualProgress = 0;
    private int copperSightSurgeTicks = 0;
    private int kills = 0;
    private IronBody ironBody = IronBody.NONE;
    private boolean goldsign = false;
    private boolean cycling = false;
    private boolean copperSightEnabled = false;
    private boolean jadeSenseEnabled = false;

    private boolean sandviperVenom = false;
    private boolean bloodforgedReady = false;
    private int bloodforgedTicks = 0;
    private int raindropDodges = 0;
    private boolean steelbornReady = false;
    private int steelbornTicks = 0;
    private int skyhunterCarrots = 0;
    private int mountainrootMined = 0;

    private int strikerChargeTicks = 0;
    private float strikerChargeDamage = 0;
    private int cloakTicks = 0;
    private int fistChargeTicks = 0;
    private float fistChargeDamage = 0;
    private int swordGlintTicks = 0;
    private int swordAuraTicks = 0;
    private int armorTicks = 0;
    private int silenceTicks = 0;
    private int ironBodyCooldownTicks = 0;
    private int oakheartRootTicks = 0;
    private int techniqueCastLockTicks = 0;
    private double channelStrain = 0;
    private boolean channelsBroken = false;
    private int channelHealCycleTicks = 0;
    private final java.util.ArrayDeque<Long> recentCastTicks = new java.util.ArrayDeque<>();
    private long lastCastGameTime = -1000;
    private double aura = 0;

    @Override public boolean isEnrolled() { return enrolled; }
    @Override public void setEnrolled(boolean enrolled) { this.enrolled = enrolled; }

    @Override public boolean hasPath() { return hasPath; }
    @Override public void setHasPath(boolean hasPath) { this.hasPath = hasPath; }

    @Override public void choosePath(Path path) {
        this.path = path;
        this.hasPath = true;
        this.mastery = 0;
    }

    @Override public Stage getStage() { return stage; }
    @Override public void setStage(Stage stage) {
        this.stage = stage;
        this.enrolled = true;
        if (madra > getMaxMadra()) madra = getMaxMadra();
    }

    @Override public Path getPath() { return path; }
    @Override public void setPath(Path path) { this.path = path; }

    @Override public int getMastery() { return mastery; }
    @Override public void addMastery(int amount) { this.mastery = Math.max(0, mastery + amount); }
    @Override public void setMastery(int mastery) { this.mastery = Math.max(0, mastery); }

    @Override public int getLevel() { return level; }
    @Override public void setLevel(int level) {
        this.level = Math.max(1, Math.min(100, level));
        this.levelXp = 0;
    }
    @Override public int getLevelXp() { return levelXp; }
    @Override public void addLevelXp(int amount) {
        if (amount <= 0 || !enrolled) return;
        int max = stage.getMaxLevel();
        if (level >= max) {
            levelXp = 0;
            return;
        }
        levelXp += amount;
        int threshold = com.sacredarts.config.SacredArtsConfig.LEVEL_XP_PER_LEVEL.get();
        while (levelXp >= threshold && level < max) {
            levelXp -= threshold;
            level++;
        }
        if (level >= max) levelXp = 0;
    }

    @Override public double getMadra() { return madra; }
    @Override public double getMaxMadra() { return stage.getMaxMadra() + bonusMaxMadra; }
    @Override public double getBonusMaxMadra() { return bonusMaxMadra; }
    @Override public void setBonusMaxMadra(double bonus) {
        this.bonusMaxMadra = Math.max(0, bonus);
        if (madra > getMaxMadra()) madra = getMaxMadra();
    }
    @Override public void addBonusMaxMadra(double amount, double cap) {
        if (amount <= 0 || bonusMaxMadra >= cap) return;
        bonusMaxMadra = Math.min(cap, bonusMaxMadra + amount);
    }
    @Override public void setMadra(double madra) {
        this.madra = Math.max(0, Math.min(madra, getMaxMadra()));
    }

    @Override public boolean spendMadra(double amount) {
        if (madra < amount) return false;
        madra -= amount;
        return true;
    }

    @Override public double getCycledTotal() { return cycledTotal; }
    @Override public void addCycled(double amount) {
        this.cycledTotal += amount;
        setMadra(madra + amount);
    }
    @Override public void addCycledOnly(double amount) {
        this.cycledTotal += amount;
    }

    @Override public boolean isMadraEmptyLock() { return madraEmptyLock; }
    @Override public void setMadraEmptyLock(boolean locked) { this.madraEmptyLock = locked; }

    @Override public float getRitualProgress() { return ritualProgress; }
    @Override public void setRitualProgress(float progress) {
        this.ritualProgress = Math.max(0f, Math.min(1f, progress));
    }

    @Override public int getCopperSightSurgeTicks() { return copperSightSurgeTicks; }
    @Override public void setCopperSightSurgeTicks(int ticks) {
        this.copperSightSurgeTicks = Math.max(0, ticks);
    }

    @Override public int getKills() { return kills; }
    @Override public void addKill() { this.kills++; }

    @Override public IronBody getIronBody() { return ironBody; }
    @Override public void setIronBody(IronBody body) { this.ironBody = body; }

    @Override public boolean hasGoldsign() { return goldsign; }
    @Override public void setGoldsign(boolean goldsign) { this.goldsign = goldsign; }

    @Override public boolean isCycling() { return cycling; }
    @Override public void setCycling(boolean cycling) { this.cycling = cycling; }

    @Override public boolean isCopperSightEnabled() { return copperSightEnabled; }
    @Override public void setCopperSightEnabled(boolean enabled) { this.copperSightEnabled = enabled; }

    @Override public boolean isJadeSenseEnabled() { return jadeSenseEnabled; }
    @Override public void setJadeSenseEnabled(boolean enabled) { this.jadeSenseEnabled = enabled; }

    @Override public boolean hasSandviperVenom() { return sandviperVenom; }
    @Override public void setSandviperVenom(boolean venom) { this.sandviperVenom = venom; }
    @Override public boolean isBloodforgedReady() { return bloodforgedReady; }
    @Override public void setBloodforgedReady(boolean ready) { this.bloodforgedReady = ready; }
    @Override public int getBloodforgedTicks() { return bloodforgedTicks; }
    @Override public void setBloodforgedTicks(int ticks) { this.bloodforgedTicks = Math.max(0, ticks); }
    @Override public int getRaindropDodges() { return raindropDodges; }
    @Override public void setRaindropDodges(int dodges) { this.raindropDodges = Math.max(0, dodges); }
    @Override public boolean isSteelbornReady() { return steelbornReady; }
    @Override public void setSteelbornReady(boolean ready) { this.steelbornReady = ready; }
    @Override public int getSteelbornTicks() { return steelbornTicks; }
    @Override public void setSteelbornTicks(int ticks) { this.steelbornTicks = Math.max(0, ticks); }
    @Override public int getSkyhunterCarrots() { return skyhunterCarrots; }
    @Override public void setSkyhunterCarrots(int carrots) { this.skyhunterCarrots = Math.max(0, carrots); }
    @Override public int getMountainrootMined() { return mountainrootMined; }
    @Override public void setMountainrootMined(int mined) { this.mountainrootMined = Math.max(0, mined); }

    @Override public int getStrikerChargeTicks() { return strikerChargeTicks; }
    @Override public void setStrikerChargeTicks(int ticks) { this.strikerChargeTicks = Math.max(0, ticks); }
    @Override public float getStrikerChargeDamage() { return strikerChargeDamage; }
    @Override public void setStrikerChargeDamage(float damage) { this.strikerChargeDamage = damage; }
    @Override public int getCloakTicks() { return cloakTicks; }
    @Override public void setCloakTicks(int ticks) { this.cloakTicks = Math.max(0, ticks); }
    @Override public int getFistChargeTicks() { return fistChargeTicks; }
    @Override public void setFistChargeTicks(int ticks) { this.fistChargeTicks = Math.max(0, ticks); }
    @Override public float getFistChargeDamage() { return fistChargeDamage; }
    @Override public void setFistChargeDamage(float damage) { this.fistChargeDamage = damage; }
    @Override public int getSwordGlintTicks() { return swordGlintTicks; }
    @Override public void setSwordGlintTicks(int ticks) { this.swordGlintTicks = Math.max(0, ticks); }
    @Override public int getSwordAuraTicks() { return swordAuraTicks; }
    @Override public void setSwordAuraTicks(int ticks) { this.swordAuraTicks = Math.max(0, ticks); }
    @Override public int getArmorTicks() { return armorTicks; }
    @Override public void setArmorTicks(int ticks) { this.armorTicks = Math.max(0, ticks); }
    @Override public int getSilenceTicks() { return silenceTicks; }
    @Override public void setSilenceTicks(int ticks) { this.silenceTicks = Math.max(0, ticks); }
    @Override public int getIronBodyCooldownTicks() { return ironBodyCooldownTicks; }
    @Override public void setIronBodyCooldownTicks(int ticks) { this.ironBodyCooldownTicks = Math.max(0, ticks); }
    @Override public int getOakheartRootTicks() { return oakheartRootTicks; }
    @Override public void setOakheartRootTicks(int ticks) { this.oakheartRootTicks = Math.max(0, ticks); }
    @Override public int getTechniqueCastLockTicks() { return techniqueCastLockTicks; }
    @Override public void setTechniqueCastLockTicks(int ticks) { this.techniqueCastLockTicks = Math.max(0, ticks); }

    @Override public double getChannelStrain() { return channelStrain; }
    @Override public void setChannelStrain(double strain) { this.channelStrain = Math.max(0, Math.min(100, strain)); }
    @Override public boolean isChannelsBroken() { return channelsBroken; }
    @Override public void setChannelsBroken(boolean broken) { this.channelsBroken = broken; }
    @Override public int getChannelHealCycleTicks() { return channelHealCycleTicks; }
    @Override public void setChannelHealCycleTicks(int ticks) { this.channelHealCycleTicks = Math.max(0, ticks); }

    @Override public int recordTechniqueCast(long gameTime) {
        while (!recentCastTicks.isEmpty() && gameTime - recentCastTicks.peekFirst() > 100) {
            recentCastTicks.removeFirst();
        }
        recentCastTicks.addLast(gameTime);
        lastCastGameTime = gameTime;
        return recentCastTicks.size();
    }
    @Override public void clearRecentCasts() {
        recentCastTicks.clear();
    }
    @Override public long getLastCastGameTime() { return lastCastGameTime; }

    @Override public double getAura() { return aura; }
    @Override public void setAura(double aura) { this.aura = Math.max(0, Math.min(100, aura)); }
    @Override public void addAura(double amount) { setAura(aura + amount); }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("enrolled", enrolled);
        tag.putBoolean("hasPath", hasPath);
        tag.putString("stage", stage.getId());
        tag.putString("path", path.getId());
        tag.putInt("mastery", mastery);
        tag.putInt("level", level);
        tag.putInt("levelXp", levelXp);
        tag.putDouble("madra", madra);
        tag.putDouble("bonusMaxMadra", bonusMaxMadra);
        tag.putDouble("cycledTotal", cycledTotal);
        tag.putBoolean("madraEmptyLock", madraEmptyLock);
        tag.putInt("copperSightSurgeTicks", copperSightSurgeTicks);
        tag.putInt("kills", kills);
        tag.putString("ironBody", ironBody.getId());
        tag.putBoolean("goldsign", goldsign);
        tag.putBoolean("copperSightEnabled", copperSightEnabled);
        tag.putBoolean("jadeSenseEnabled", jadeSenseEnabled);
        tag.putBoolean("sandviperVenom", sandviperVenom);
        tag.putBoolean("bloodforgedReady", bloodforgedReady);
        tag.putInt("bloodforgedTicks", bloodforgedTicks);
        tag.putInt("raindropDodges", raindropDodges);
        tag.putBoolean("steelbornReady", steelbornReady);
        tag.putInt("steelbornTicks", steelbornTicks);
        tag.putInt("skyhunterCarrots", skyhunterCarrots);
        tag.putInt("mountainrootMined", mountainrootMined);
        tag.putInt("strikerChargeTicks", strikerChargeTicks);
        tag.putFloat("strikerChargeDamage", strikerChargeDamage);
        tag.putInt("cloakTicks", cloakTicks);
        tag.putInt("fistChargeTicks", fistChargeTicks);
        tag.putFloat("fistChargeDamage", fistChargeDamage);
        tag.putInt("swordGlintTicks", swordGlintTicks);
        tag.putInt("swordAuraTicks", swordAuraTicks);
        tag.putInt("armorTicks", armorTicks);
        tag.putInt("silenceTicks", silenceTicks);
        tag.putInt("ironBodyCooldownTicks", ironBodyCooldownTicks);
        tag.putInt("oakheartRootTicks", oakheartRootTicks);
        tag.putDouble("channelStrain", channelStrain);
        tag.putBoolean("channelsBroken", channelsBroken);
        tag.putInt("channelHealCycleTicks", channelHealCycleTicks);
        tag.putDouble("aura", aura);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("enrolled")) {
            enrolled = tag.getBoolean("enrolled");
        } else {
            enrolled = true;
        }
        hasPath = tag.contains("hasPath") ? tag.getBoolean("hasPath") : false;
        stage = Stage.byId(tag.getString("stage"));
        path = Path.byId(tag.getString("path"));
        mastery = tag.getInt("mastery");
        level = Math.max(1, tag.getInt("level"));
        levelXp = tag.getInt("levelXp");
        bonusMaxMadra = tag.getDouble("bonusMaxMadra");
        madra = tag.contains("madra") ? tag.getDouble("madra") : getMaxMadra();
        cycledTotal = tag.getDouble("cycledTotal");
        madraEmptyLock = tag.getBoolean("madraEmptyLock");
        copperSightSurgeTicks = tag.getInt("copperSightSurgeTicks");
        kills = tag.getInt("kills");
        ironBody = IronBody.byId(tag.getString("ironBody"));
        goldsign = tag.getBoolean("goldsign");
        copperSightEnabled = tag.contains("copperSightEnabled") && tag.getBoolean("copperSightEnabled");
        jadeSenseEnabled = tag.getBoolean("jadeSenseEnabled");
        sandviperVenom = tag.getBoolean("sandviperVenom");
        bloodforgedReady = tag.getBoolean("bloodforgedReady");
        bloodforgedTicks = tag.getInt("bloodforgedTicks");
        raindropDodges = tag.getInt("raindropDodges");
        steelbornReady = tag.getBoolean("steelbornReady");
        steelbornTicks = tag.getInt("steelbornTicks");
        skyhunterCarrots = tag.getInt("skyhunterCarrots");
        mountainrootMined = tag.getInt("mountainrootMined");
        strikerChargeTicks = tag.getInt("strikerChargeTicks");
        strikerChargeDamage = tag.getFloat("strikerChargeDamage");
        cloakTicks = tag.getInt("cloakTicks");
        fistChargeTicks = tag.getInt("fistChargeTicks");
        fistChargeDamage = tag.getFloat("fistChargeDamage");
        swordGlintTicks = tag.getInt("swordGlintTicks");
        swordAuraTicks = tag.getInt("swordAuraTicks");
        armorTicks = tag.getInt("armorTicks");
        silenceTicks = tag.getInt("silenceTicks");
        ironBodyCooldownTicks = tag.getInt("ironBodyCooldownTicks");
        oakheartRootTicks = tag.getInt("oakheartRootTicks");
        channelStrain = tag.getDouble("channelStrain");
        channelsBroken = tag.getBoolean("channelsBroken");
        channelHealCycleTicks = tag.getInt("channelHealCycleTicks");
        aura = tag.getDouble("aura");
        cycling = false;
        ritualProgress = 0;
        techniqueCastLockTicks = 0;
        recentCastTicks.clear();
        enrolled = true;
    }

    public void enroll(Path path) {
        this.enrolled = true;
        this.hasPath = true;
        this.path = path;
        this.stage = Stage.FOUNDATION;
        this.mastery = 0;
        this.level = 1;
        this.levelXp = 0;
        this.bonusMaxMadra = 0;
        this.madra = getMaxMadra();
        this.cycledTotal = 0;
        this.madraEmptyLock = false;
        this.ritualProgress = 0;
        this.copperSightSurgeTicks = 0;
        this.kills = 0;
        this.ironBody = IronBody.NONE;
        this.goldsign = false;
        this.cycling = false;
        this.copperSightEnabled = false;
        this.jadeSenseEnabled = false;
        this.sandviperVenom = false;
        this.bloodforgedReady = false;
        this.bloodforgedTicks = 0;
        this.raindropDodges = 0;
        this.steelbornReady = false;
        this.steelbornTicks = 0;
        this.skyhunterCarrots = 0;
        this.mountainrootMined = 0;
        this.aura = 0;
    }
}
