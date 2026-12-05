package com.sacredarts.client;

import com.sacredarts.SacredArts;
import com.sacredarts.advancement.Stage;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Client-side-only Copper Sight and Jade Sense glowing outlines.
 * Temporarily enables the client entity glowing flag (and client-only scoreboard
 * team colors for Jade Sense) between AFTER_SKY and AFTER_ENTITIES so only the
 * local player with the sense active sees the glow.
 */
@Mod.EventBusSubscriber(modid = SacredArts.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientSightHandler {
    private static final double COPPER_RANGE_SQR = 24.0 * 24.0;
    private static final double JADE_RANGE_SQR = 32.0 * 32.0;

    private static final Method SET_SHARED_FLAG = ObfuscationReflectionHelper.findMethod(
            Entity.class, "m_20115_", int.class, boolean.class);

    private static final List<Entity> TEMP_GLOWING = new ArrayList<>();
    private static final List<TeamEntry> TEMP_TEAMS = new ArrayList<>();

    private record TeamEntry(String name, PlayerTeam team) {}

    private ClientSightHandler() {}

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            applyClientOutlines();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            restoreClientOutlines();
        }
    }

    private static void applyClientOutlines() {
        TEMP_GLOWING.clear();
        TEMP_TEAMS.clear();

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientData.enrolled) return;

        Stage stage = Stage.byId(ClientData.stageId);
        boolean jade = stage.atLeast(Stage.JADE) && ClientData.jadeSenseEnabled;
        boolean copper = stage.atLeast(Stage.COPPER) && ClientData.copperSightEnabled;
        if (!jade && !copper) return;

        Scoreboard scoreboard = mc.level.getScoreboard();
        PlayerTeam hostileTeam = jade ? getOrCreateClientTeam(scoreboard, "sacredarts_hostile", ChatFormatting.RED) : null;
        PlayerTeam passiveTeam = jade ? getOrCreateClientTeam(scoreboard, "sacredarts_passive", ChatFormatting.GREEN) : null;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive()) continue;

            double distSqr = living.distanceToSqr(mc.player);
            boolean jadeHit = jade && distSqr <= JADE_RANGE_SQR;
            boolean copperHit = copper && living instanceof Enemy && distSqr <= COPPER_RANGE_SQR;
            if (!jadeHit && !copperHit) continue;

            if (!living.isCurrentlyGlowing() && setGlowingFlag(living, true)) {
                TEMP_GLOWING.add(living);
            }
            if (jadeHit && !(living instanceof Player)) {
                String scoreName = living.getScoreboardName();
                if (scoreboard.getPlayersTeam(scoreName) == null) {
                    PlayerTeam target = (living instanceof Enemy) ? hostileTeam : passiveTeam;
                    scoreboard.addPlayerToTeam(scoreName, target);
                    TEMP_TEAMS.add(new TeamEntry(scoreName, target));
                }
            }
        }
    }

    private static void restoreClientOutlines() {
        for (Entity entity : TEMP_GLOWING) {
            setGlowingFlag(entity, false);
        }
        TEMP_GLOWING.clear();

        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && !TEMP_TEAMS.isEmpty()) {
            Scoreboard scoreboard = mc.level.getScoreboard();
            for (TeamEntry entry : TEMP_TEAMS) {
                if (scoreboard.getPlayersTeam(entry.name()) == entry.team()) {
                    scoreboard.removePlayerFromTeam(entry.name(), entry.team());
                }
            }
        }
        TEMP_TEAMS.clear();
    }

    private static PlayerTeam getOrCreateClientTeam(Scoreboard scoreboard, String name, ChatFormatting color) {
        PlayerTeam team = scoreboard.getPlayerTeam(name);
        if (team == null) {
            team = scoreboard.addPlayerTeam(name);
            team.setColor(color);
        }
        return team;
    }

    private static boolean setGlowingFlag(Entity entity, boolean value) {
        try {
            SET_SHARED_FLAG.invoke(entity, 6, value);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
