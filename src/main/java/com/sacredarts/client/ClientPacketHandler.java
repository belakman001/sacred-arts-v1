package com.sacredarts.client;

import com.sacredarts.advancement.Stage;
import com.sacredarts.network.OpenContractPathPacket;
import com.sacredarts.network.SyncDataPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

/** Client-only packet targets, kept out of common classes to avoid classloading issues. */
public class ClientPacketHandler {
    public static void openIronBodyScreen() {
        Minecraft.getInstance().setScreen(new IronBodyScreen());
    }

    public static void syncData(SyncDataPacket msg) {
        ClientData.update(msg.isEnrolled(), msg.hasPath(), msg.getPathId(), msg.getStageId(),
                msg.getMadra(), msg.getMaxMadra(), msg.getMastery(), msg.getKills(),
                msg.getCycledTotal(), msg.getIronBodyId(), msg.hasGoldsign(),
                msg.isCycling(), msg.getCycleMode(), msg.getLevel(), msg.getLevelXp(), msg.getXpForNext(),
                msg.getStageMaxLevel(), msg.isCopperSightEnabled(), msg.isJadeSenseEnabled(),
                msg.getAura(), msg.getRitualProgress(), msg.isMadraEmptyLock(),
                msg.getRaindropDodges(), msg.getSkyhunterCarrots(), msg.getMountainrootMined(),
                msg.hasSandviperVenom(), msg.isBloodforgedReady(),
                msg.getChannelStrain(), msg.isChannelsBroken(), msg.getChannelHealCycleTicks(),
                msg.getCorePathId(), msg.hasJadeSight(), msg.isSpiralingCore(),
                msg.hasContract(), msg.getContractBeastSpecies(),
                msg.getIronToJadeProgress(), msg.getCompressProgress());
    }

    /** Server answered a Spirit Scan: show the readout briefly. */
    public static void spiritScanResult(String text) {
        Minecraft mc = Minecraft.getInstance();
        ClientData.scanText = text;
        ClientData.scanExpiryTick = mc.level == null
                ? 0 : mc.level.getGameTime() + 40;
    }

    /** Right-click with the Path Manual: choose a Path (Copper until Jade only) or review stats. */
    public static void openManualScreen(InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Stage stage = Stage.byId(ClientData.stageId);
        if (ClientData.hasPath) {
            mc.setScreen(new StatsScreen());
        } else if (!stage.atLeast(Stage.COPPER)) {
            mc.player.displayClientMessage(
                    Component.translatable("message.sacredarts.manual_need_copper"), true);
        } else if (stage.atLeast(Stage.JADE)) {
            mc.player.displayClientMessage(
                    Component.translatable("message.sacredarts.manual_past_jade"), true);
        } else {
            mc.setScreen(new PathSelectScreen(hand));
        }
    }

    public static void openStatsScreen() {
        if (ClientData.enrolled) {
            Minecraft.getInstance().setScreen(new StatsScreen());
        }
    }

    public static void openGuideBookScreen() {
        Minecraft.getInstance().setScreen(new GuideBookScreen());
    }

    public static void openContractPathScreen(OpenContractPathPacket msg) {
        Minecraft.getInstance().setScreen(new ContractPathSelectScreen(msg));
    }
}
