package com.sacredarts.network;

import com.sacredarts.client.ClientPacketHandler;
import com.sacredarts.data.ISacredArtist;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: full sacred artist state for the HUD and menus. */
public class SyncDataPacket {
    private final boolean enrolled;
    private final boolean hasPath;
    private final String pathId;
    private final String stageId;
    private final double madra;
    private final double maxMadra;
    private final int mastery;
    private final int kills;
    private final double cycledTotal;
    private final String ironBodyId;
    private final boolean goldsign;
    private final boolean cycling;
    private final int cycleMode;
    private final int level;
    private final int levelXp;
    private final int xpForNext;
    private final int stageMaxLevel;
    private final boolean copperSightEnabled;
    private final boolean jadeSenseEnabled;
    private final double aura;
    private final float ritualProgress;
    private final boolean madraEmptyLock;
    private final int raindropDodges;
    private final int skyhunterCarrots;
    private final int mountainrootMined;
    private final boolean sandviperVenom;
    private final boolean bloodforgedReady;
    private final double channelStrain;
    private final boolean channelsBroken;
    private final int channelHealCycleTicks;
    private final String corePathId;
    private final boolean jadeSight;
    private final boolean spiralingCore;
    private final boolean hasContract;
    private final String contractBeastSpecies;
    private final float ironToJadeProgress;
    private final float compressProgress;

    public SyncDataPacket(ISacredArtist data) {
        this.enrolled = data.isEnrolled();
        this.hasPath = data.hasPath();
        this.pathId = data.getPath().getId();
        this.stageId = data.getStage().getId();
        this.madra = data.getMadra();
        this.maxMadra = data.getMaxMadra();
        this.mastery = data.getMastery();
        this.kills = data.getKills();
        this.cycledTotal = data.getCycledTotal();
        this.ironBodyId = data.getIronBody().getId();
        this.goldsign = data.hasGoldsign();
        this.cycling = data.isCycling();
        this.cycleMode = data.getCycleMode().ordinal();
        this.level = data.getLevel();
        this.levelXp = data.getLevelXp();
        this.xpForNext = com.sacredarts.config.SacredArtsConfig.LEVEL_XP_PER_LEVEL.get();
        this.stageMaxLevel = data.getStage().getMaxLevel();
        this.copperSightEnabled = data.isCopperSightEnabled();
        this.jadeSenseEnabled = data.isJadeSenseEnabled();
        this.aura = data.getAura();
        this.ritualProgress = data.getRitualProgress();
        this.madraEmptyLock = data.isMadraEmptyLock();
        this.raindropDodges = data.getRaindropDodges();
        this.skyhunterCarrots = data.getSkyhunterCarrots();
        this.mountainrootMined = data.getMountainrootMined();
        this.sandviperVenom = data.hasSandviperVenom();
        this.bloodforgedReady = data.isBloodforgedReady();
        this.channelStrain = data.getChannelStrain();
        this.channelsBroken = data.isChannelsBroken();
        this.channelHealCycleTicks = data.getChannelHealCycleTicks();
        this.corePathId = data.getCorePathId();
        this.jadeSight = data.hasJadeSight();
        this.spiralingCore = data.isSpiralingCore();
        this.hasContract = data.hasBeastContract();
        this.contractBeastSpecies = data.getContractBeastSpecies();
        this.ironToJadeProgress = data.getIronToJadeProgress();
        this.compressProgress = data.getCompressProgress();
    }

    public SyncDataPacket(FriendlyByteBuf buf) {
        this.enrolled = buf.readBoolean();
        this.hasPath = buf.readBoolean();
        this.pathId = buf.readUtf();
        this.stageId = buf.readUtf();
        this.madra = buf.readDouble();
        this.maxMadra = buf.readDouble();
        this.mastery = buf.readInt();
        this.kills = buf.readInt();
        this.cycledTotal = buf.readDouble();
        this.ironBodyId = buf.readUtf();
        this.goldsign = buf.readBoolean();
        this.cycling = buf.readBoolean();
        this.cycleMode = buf.readVarInt();
        this.level = buf.readInt();
        this.levelXp = buf.readInt();
        this.xpForNext = buf.readInt();
        this.stageMaxLevel = buf.readInt();
        this.copperSightEnabled = buf.readBoolean();
        this.jadeSenseEnabled = buf.readBoolean();
        this.aura = buf.readDouble();
        this.ritualProgress = buf.readFloat();
        this.madraEmptyLock = buf.readBoolean();
        this.raindropDodges = buf.readInt();
        this.skyhunterCarrots = buf.readInt();
        this.mountainrootMined = buf.readInt();
        this.sandviperVenom = buf.readBoolean();
        this.bloodforgedReady = buf.readBoolean();
        this.channelStrain = buf.readDouble();
        this.channelsBroken = buf.readBoolean();
        this.channelHealCycleTicks = buf.readInt();
        this.corePathId = buf.readUtf();
        this.jadeSight = buf.readBoolean();
        this.spiralingCore = buf.readBoolean();
        this.hasContract = buf.readBoolean();
        this.contractBeastSpecies = buf.readUtf();
        this.ironToJadeProgress = buf.readFloat();
        this.compressProgress = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(enrolled);
        buf.writeBoolean(hasPath);
        buf.writeUtf(pathId);
        buf.writeUtf(stageId);
        buf.writeDouble(madra);
        buf.writeDouble(maxMadra);
        buf.writeInt(mastery);
        buf.writeInt(kills);
        buf.writeDouble(cycledTotal);
        buf.writeUtf(ironBodyId);
        buf.writeBoolean(goldsign);
        buf.writeBoolean(cycling);
        buf.writeVarInt(cycleMode);
        buf.writeInt(level);
        buf.writeInt(levelXp);
        buf.writeInt(xpForNext);
        buf.writeInt(stageMaxLevel);
        buf.writeBoolean(copperSightEnabled);
        buf.writeBoolean(jadeSenseEnabled);
        buf.writeDouble(aura);
        buf.writeFloat(ritualProgress);
        buf.writeBoolean(madraEmptyLock);
        buf.writeInt(raindropDodges);
        buf.writeInt(skyhunterCarrots);
        buf.writeInt(mountainrootMined);
        buf.writeBoolean(sandviperVenom);
        buf.writeBoolean(bloodforgedReady);
        buf.writeDouble(channelStrain);
        buf.writeBoolean(channelsBroken);
        buf.writeInt(channelHealCycleTicks);
        buf.writeUtf(corePathId);
        buf.writeBoolean(jadeSight);
        buf.writeBoolean(spiralingCore);
        buf.writeBoolean(hasContract);
        buf.writeUtf(contractBeastSpecies);
        buf.writeFloat(ironToJadeProgress);
        buf.writeFloat(compressProgress);
    }

    public static void handle(SyncDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientPacketHandler.syncData(msg));
        ctx.get().setPacketHandled(true);
    }

    public boolean isEnrolled() { return enrolled; }
    public boolean hasPath() { return hasPath; }
    public String getPathId() { return pathId; }
    public String getStageId() { return stageId; }
    public double getMadra() { return madra; }
    public double getMaxMadra() { return maxMadra; }
    public int getMastery() { return mastery; }
    public int getKills() { return kills; }
    public double getCycledTotal() { return cycledTotal; }
    public String getIronBodyId() { return ironBodyId; }
    public boolean hasGoldsign() { return goldsign; }
    public boolean isCycling() { return cycling; }
    public int getCycleMode() { return cycleMode; }
    public int getLevel() { return level; }
    public int getLevelXp() { return levelXp; }
    public int getXpForNext() { return xpForNext; }
    public int getStageMaxLevel() { return stageMaxLevel; }
    public boolean isCopperSightEnabled() { return copperSightEnabled; }
    public boolean isJadeSenseEnabled() { return jadeSenseEnabled; }
    public double getAura() { return aura; }
    public float getRitualProgress() { return ritualProgress; }
    public boolean isMadraEmptyLock() { return madraEmptyLock; }
    public int getRaindropDodges() { return raindropDodges; }
    public int getSkyhunterCarrots() { return skyhunterCarrots; }
    public int getMountainrootMined() { return mountainrootMined; }
    public boolean hasSandviperVenom() { return sandviperVenom; }
    public boolean isBloodforgedReady() { return bloodforgedReady; }
    public double getChannelStrain() { return channelStrain; }
    public boolean isChannelsBroken() { return channelsBroken; }
    public int getChannelHealCycleTicks() { return channelHealCycleTicks; }
    public String getCorePathId() { return corePathId; }
    public boolean hasJadeSight() { return jadeSight; }
    public boolean isSpiralingCore() { return spiralingCore; }
    public boolean hasContract() { return hasContract; }
    public String getContractBeastSpecies() { return contractBeastSpecies; }
    public float getIronToJadeProgress() { return ironToJadeProgress; }
    public float getCompressProgress() { return compressProgress; }
}
