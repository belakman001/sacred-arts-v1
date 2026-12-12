package com.sacredarts.client;

/**
 * Client-side mirror of the server's sacred artist data, kept fresh by
 * SyncDataPacket (sent on login, on every change, and every 2 seconds).
 * Screens and the HUD read from here — never touch the capability directly.
 */
public class ClientData {
    public static boolean enrolled = true;
    public static boolean hasPath = false;
    public static String pathId = "black_flame";
    public static String stageId = "foundation";
    public static double madra = 20;
    public static double maxMadra = 20;
    public static int mastery = 0;
    public static int kills = 0;
    public static double cycledTotal = 0;
    public static String ironBodyId = "none";
    public static boolean goldsign = false;
    public static boolean cycling = false;
    public static int cycleMode = 0;
    public static int level = 1;
    public static int levelXp = 0;
    public static int xpForNext = 100;
    public static int stageMaxLevel = 5;
    public static boolean copperSightEnabled = false;
    public static boolean jadeSenseEnabled = false;
    public static double aura = 0;
    public static float ritualProgress = 0;
    public static boolean madraEmptyLock = false;
    public static int raindropDodges = 0;
    public static int skyhunterCarrots = 0;
    public static int mountainrootMined = 0;
    public static boolean sandviperVenom = false;
    public static boolean bloodforgedReady = false;
    public static double channelStrain = 0;
    public static boolean channelsBroken = false;
    public static int channelHealCycleTicks = 0;
    public static String corePathId = "";
    public static boolean jadeSight = false;
    public static boolean spiralingCore = false;
    public static boolean hasContract = false;
    public static String contractBeastSpecies = "";
    public static float ironToJadeProgress = 0;
    public static float compressProgress = 0;
    /** Spirit Scan readout (client-only, set by SpiritScanResultPacket). */
    public static String scanText = null;
    public static long scanExpiryTick = 0;

    public static void update(boolean enrolled, boolean hasPath, String pathId, String stageId,
                              double madra, double maxMadra, int mastery, int kills,
                              double cycledTotal, String ironBodyId, boolean goldsign,
                              boolean cycling, int cycleMode, int level, int levelXp, int xpForNext,
                              int stageMaxLevel, boolean copperSightEnabled,
                              boolean jadeSenseEnabled, double aura,
                              float ritualProgress, boolean madraEmptyLock,
                              int raindropDodges, int skyhunterCarrots, int mountainrootMined,
                              boolean sandviperVenom, boolean bloodforgedReady,
                              double channelStrain, boolean channelsBroken, int channelHealCycleTicks,
                              String corePathId, boolean jadeSight, boolean spiralingCore,
                              boolean hasContract, String contractBeastSpecies,
                              float ironToJadeProgress, float compressProgress) {
        ClientData.enrolled = enrolled;
        ClientData.hasPath = hasPath;
        ClientData.pathId = pathId;
        ClientData.stageId = stageId;
        ClientData.madra = madra;
        ClientData.maxMadra = maxMadra;
        ClientData.mastery = mastery;
        ClientData.kills = kills;
        ClientData.cycledTotal = cycledTotal;
        ClientData.ironBodyId = ironBodyId;
        ClientData.goldsign = goldsign;
        ClientData.cycling = cycling;
        ClientData.cycleMode = cycleMode;
        ClientData.level = level;
        ClientData.levelXp = levelXp;
        ClientData.xpForNext = xpForNext;
        ClientData.stageMaxLevel = stageMaxLevel;
        ClientData.copperSightEnabled = copperSightEnabled;
        ClientData.jadeSenseEnabled = jadeSenseEnabled;
        ClientData.aura = aura;
        ClientData.ritualProgress = ritualProgress;
        ClientData.madraEmptyLock = madraEmptyLock;
        ClientData.raindropDodges = raindropDodges;
        ClientData.skyhunterCarrots = skyhunterCarrots;
        ClientData.mountainrootMined = mountainrootMined;
        ClientData.sandviperVenom = sandviperVenom;
        ClientData.bloodforgedReady = bloodforgedReady;
        ClientData.channelStrain = channelStrain;
        ClientData.channelsBroken = channelsBroken;
        ClientData.channelHealCycleTicks = channelHealCycleTicks;
        ClientData.corePathId = corePathId;
        ClientData.jadeSight = jadeSight;
        ClientData.spiralingCore = spiralingCore;
        ClientData.hasContract = hasContract;
        ClientData.contractBeastSpecies = contractBeastSpecies;
        ClientData.ironToJadeProgress = ironToJadeProgress;
        ClientData.compressProgress = compressProgress;
    }
}
