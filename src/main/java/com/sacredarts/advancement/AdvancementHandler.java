package com.sacredarts.advancement;

import com.sacredarts.aura.AuraHelper;
import com.sacredarts.aura.AuraType;
import com.sacredarts.config.SacredArtsConfig;
import com.sacredarts.data.IronBody;
import com.sacredarts.data.ISacredArtist;
import com.sacredarts.entity.RemnantEntity;
import com.sacredarts.network.ModNetwork;
import com.sacredarts.path.Path;
import com.sacredarts.technique.BlackFlameTechniques;
import com.sacredarts.technique.TechniqueHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.common.ForgeMod;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Per-tick sacred arts logic: cycling, aura matching, rituals, Iron Bodies, senses, stage-ups. */
public class AdvancementHandler {
    private static final int IRON_MASTERY = 25;
    private static final int JADE_MASTERY = 50;
    private static final double JADE_CYCLED = 5000;
    private static final int LOWGOLD_MASTERY = 100;
    private static final int HIGHGOLD_MASTERY = 150;

    /** Foundation internal cycling grows max madra up to +20 (20 -> 40). */
    public static final double FOUNDATION_BONUS_CAP = 20.0;
    private static final int COPPER_RITUAL_TICKS = 120;
    private static final int IRON_RITUAL_TICKS = 120;
    private static final int PURGE_RITUAL_TICKS = 140;
    public static final int BLOODFORGED_TICKS = 200;
    public static final int RAINDROP_TARGET = 15;
    public static final int STEELBORN_TICKS = 400;
    public static final int SKYHUNTER_TARGET = 5;
    public static final int MOUNTAINROOT_TARGET = 15;

    private static final UUID BODY_HEALTH_UUID = UUID.fromString("3f8e1a2b-7c4d-4a9e-8b1f-5d6a7c8e9f01");
    private static final UUID RAINDROP_STEP_UUID = UUID.fromString("4a91b2c3-8d5e-4f0a-9c2b-6e7d8a9b0c12");
    private static final UUID MOUNTAIN_KBRES_UUID = UUID.fromString("5b02c3d4-9e6f-4a1b-8d3c-7f8e9a0b1c23");
    private static final UUID MOUNTAIN_KBATK_UUID = UUID.fromString("6c13d4e5-0f7a-4b2c-9e4d-8a9f0b1c2d34");

    private static final Map<UUID, Map<Integer, Long>> NEAR_ARROWS = new HashMap<>();
    private static final Map<UUID, Set<Integer>> COUNTED_ARROWS = new HashMap<>();

    public static void tick(ServerPlayer player, ISacredArtist data) {
        long time = player.level().getGameTime();
        double max = data.getMaxMadra();
        Stage stage = data.getStage();

        // 1. Condense / Purge rituals (Sneak + Cycle at 100% madra).
        boolean inRitual = handleRituals(player, data, time, max, stage);

        // 2. Normal cycling / passive regen (when not inside a condense ritual).
        if (!inRitual) {
            if (data.isCycling()) {
                if (stage == Stage.FOUNDATION) {
                    tickFoundationInternalCycling(player, data, time, max);
                } else {
                    tickAmbientCycling(player, data, time, max);
                }
            } else {
                data.setMadra(data.getMadra() + max * SacredArtsConfig.PASSIVE_REGEN_PCT.get() / 20.0);
                if (data.isMadraEmptyLock() && data.getMadra() >= max * 0.05) {
                    data.setMadraEmptyLock(false);
                    ModNetwork.syncPlayer(player);
                }
            }
        }

        // 3. Copper -> Iron Body forging progress (only at max-level Copper = 10).
        if (stage == Stage.COPPER && data.getLevel() >= Stage.COPPER.getMaxLevel()
                && data.getIronBody() == IronBody.NONE) {
            tickIronBodyForging(player, data, time);
        }

        // 4. Copper Sight awakening 3-second aura burst.
        if (data.getCopperSightSurgeTicks() > 0) {
            data.setCopperSightSurgeTicks(data.getCopperSightSurgeTicks() - 1);
            if (time % 2 == 0) {
                spawnCopperSightSurge(player);
            }
        }

        if (time % 20 == 0) {
            checkAdvancement(player, data);
        }

        // Copper Sight: hostile entities glow through walls (toggle with G).
        if (stage.atLeast(Stage.COPPER) && data.isCopperSightEnabled() && time % 100 == 0) {
            var pos = player.position();
            AABB box = new AABB(pos.x - 24, pos.y - 24, pos.z - 24, pos.x + 24, pos.y + 24, pos.z + 24);
            for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> e instanceof Enemy && e.isAlive())) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false, true));
            }
        }

        // Jade Sense: every living thing glows through walls, color-coded (toggle with J).
        if (stage.atLeast(Stage.JADE) && data.isJadeSenseEnabled() && time % 20 == 0) {
            var pos = player.position();
            AABB box = new AABB(pos.x - 32, pos.y - 32, pos.z - 32, pos.x + 32, pos.y + 32, pos.z + 32);
            Scoreboard scoreboard = player.serverLevel().getServer().getScoreboard();
            PlayerTeam hostile = getOrCreateTeam(scoreboard, "sacredarts_hostile", ChatFormatting.RED);
            PlayerTeam passive = getOrCreateTeam(scoreboard, "sacredarts_passive", ChatFormatting.GREEN);
            for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != player && e.isAlive())) {
                if (e instanceof Player) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false, true));
                } else if (e instanceof Enemy) {
                    scoreboard.addPlayerToTeam(e.getScoreboardName(), hostile);
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false, true));
                } else {
                    scoreboard.addPlayerToTeam(e.getScoreboardName(), passive);
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false, true));
                }
            }
        }

        // Iron Body ongoing effects & attributes.
        tickIronBodyEffects(player, data, time);

        // Black Flame striker charge-up.
        if (data.getStrikerChargeTicks() > 0) {
            int left = data.getStrikerChargeTicks() - 1;
            data.setStrikerChargeTicks(left);
            spawnChargeBall(player,
                    BlackFlameTechniques.STRIKER_CHARGE_TICKS - left,
                    BlackFlameTechniques.STRIKER_CHARGE_TICKS);
            if (left <= 0) {
                TechniqueHelper.blackBeam(player, 16, data.getStrikerChargeDamage(), true);
            }
        }

        // Black Flame enforcer: black + orange flames.
        if (data.getCloakTicks() > 0) {
            data.setCloakTicks(data.getCloakTicks() - 1);
            if (time % 2 == 0) {
                spawnCloakFlames(player);
            }
        }

        // Black Flame forger fire fist charge-up.
        if (data.getFistChargeTicks() > 0) {
            int left = data.getFistChargeTicks() - 1;
            data.setFistChargeTicks(left);
            spawnFistCharge(player,
                    BlackFlameTechniques.FIST_CHARGE_TICKS - left,
                    BlackFlameTechniques.FIST_CHARGE_TICKS);
            if (left <= 0) {
                BlackFlameTechniques.fireFist(player, data);
            }
        }

        // Endless Sword enforcer: silver glint.
        if (data.getSwordGlintTicks() > 0) {
            data.setSwordGlintTicks(data.getSwordGlintTicks() - 1);
            if (time % 2 == 0) {
                spawnSwordGlint(player);
            }
        }

        // Endless Sword ruler: sword aura field.
        if (data.getSwordAuraTicks() > 0) {
            data.setSwordAuraTicks(data.getSwordAuraTicks() - 1);
            tickSwordAura(player, data, time);
        }

        // Hollow King enforcer: spectral armor.
        if (data.getArmorTicks() > 0) {
            data.setArmorTicks(data.getArmorTicks() - 1);
            if (time % 2 == 0) {
                spawnSpectralArmor(player);
            }
        }

        if (data.getSilenceTicks() > 0) data.setSilenceTicks(data.getSilenceTicks() - 1);
        if (data.getIronBodyCooldownTicks() > 0) data.setIronBodyCooldownTicks(data.getIronBodyCooldownTicks() - 1);
        if (data.getOakheartRootTicks() > 0) data.setOakheartRootTicks(data.getOakheartRootTicks() - 1);

        // Sandviper Path: immune to poison.
        if (data.hasPath() && data.getPath() == Path.SANDVIPER) {
            player.removeEffect(MobEffects.POISON);
        }

        // Keep the client's HUD and menus fresh.
        if (time % 40 == 0 || data.getRitualProgress() > 0) {
            ModNetwork.syncPlayer(player);
        }
    }

    /**
     * Handles the three condense rituals (Sneak + Cycle at 100% madra):
     * 1) Foundation lv 5 -> Copper
     * 2) Copper lv 10 -> Basic Iron Body (unless on magma at half-heart for Steelborn)
     * 3) Iron (Basic) -> Purge to Perfect Iron Body
     */
    private static boolean handleRituals(ServerPlayer player, ISacredArtist data, long time,
                                         double max, Stage stage) {
        boolean copperReady = stage == Stage.FOUNDATION
                && data.getLevel() >= Stage.FOUNDATION.getMaxLevel();
        boolean standingOnMagma = player.level().getBlockState(
                BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ())).is(Blocks.MAGMA_BLOCK);
        boolean basicIronReady = stage == Stage.COPPER
                && data.getLevel() >= Stage.COPPER.getMaxLevel()
                && data.getIronBody() == IronBody.NONE
                && !data.isSteelbornReady()
                && !standingOnMagma
                && !data.isBloodforgedReady();
        boolean purgeReady = stage == Stage.IRON && data.getIronBody() == IronBody.BASIC;

        boolean eligible = copperReady || basicIronReady || purgeReady;
        boolean holdingRitualKeys = data.isCycling() && player.isShiftKeyDown();

        if (!eligible || !holdingRitualKeys) {
            if (data.getRitualProgress() > 0) {
                data.setRitualProgress(0f);
                ModNetwork.syncPlayer(player);
            }
            return false;
        }

        // Must start from 100% madra (once started, progress > 0 continues past empty).
        if (data.getRitualProgress() <= 0f && data.getMadra() < max - 0.05) {
            return false;
        }

        int totalTicks = purgeReady ? PURGE_RITUAL_TICKS
                : (copperReady ? COPPER_RITUAL_TICKS : IRON_RITUAL_TICKS);
        float nextProgress = Math.min(1.0f, data.getRitualProgress() + (1.0f / totalTicks));
        data.setRitualProgress(nextProgress);

        // First third drains madra to 0; final two thirds cycle past empty and damage the body.
        if (nextProgress < 0.33f) {
            data.setMadra(Math.max(0, max * (1.0f - nextProgress / 0.33f)));
        } else {
            data.setMadra(0);
            float pastEmpty = (nextProgress - 0.33f) / 0.67f;
            float targetFloor = purgeReady ? 1.0f : (player.getMaxHealth() * 0.5f);
            float desiredHealth = Math.max(targetFloor,
                    player.getMaxHealth() - (player.getMaxHealth() - targetFloor) * pastEmpty);
            if (time % 10 == 0 && player.getHealth() > targetFloor) {
                float step = Math.max(0.5f, player.getHealth() - desiredHealth);
                if (player.getHealth() - step < targetFloor) {
                    step = player.getHealth() - targetFloor;
                }
                if (step > 0) {
                    player.hurt(player.damageSources().magic(), step);
                    if (player.getHealth() < targetFloor && player.isAlive()) {
                        player.setHealth(targetFloor);
                    }
                }
            }
        }

        if (time % 4 == 0) {
            Vec3 p = player.position().add(0, 1.0, 0);
            player.serverLevel().sendParticles(
                    purgeReady ? ParticleTypes.SQUID_INK : ParticleTypes.END_ROD,
                    p.x, p.y, p.z, 5, 0.35, 0.45, 0.35, 0.03);
        }

        if (nextProgress >= 1.0f) {
            data.setRitualProgress(0f);
            data.setMadraEmptyLock(false);
            if (copperReady) {
                completeCopperAdvancement(player, data);
            } else if (basicIronReady) {
                completeIronAdvancement(player, data, IronBody.BASIC);
            } else {
                completePurgeRitual(player, data);
            }
        }
        return true;
    }

    private static void completeCopperAdvancement(ServerPlayer player, ISacredArtist data) {
        float halfHealth = player.getMaxHealth() * 0.5f;
        if (player.getHealth() > halfHealth) {
            player.setHealth(halfHealth);
        }
        data.setStage(Stage.COPPER);
        data.setMadra(data.getMaxMadra() * 0.25);
        data.setCopperSightEnabled(true);
        data.setCopperSightSurgeTicks(60); // 3 seconds of rich aura visibility
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, true, true));

        player.displayClientMessage(
                Component.translatable("message.sacredarts.stage_up", Stage.COPPER.getDisplayName()), false);
        player.displayClientMessage(
                Component.translatable("message.sacredarts.copper_awakened"), false);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
        Vec3 p = player.position().add(0, 1, 0);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                p.x, p.y, p.z, 35, 0.6, 0.8, 0.6, 0.12);
        ModNetwork.syncPlayer(player);
    }

    private static void completePurgeRitual(ServerPlayer player, ISacredArtist data) {
        if (player.getHealth() > 1.0f) {
            player.setHealth(1.0f);
        }
        data.setIronBody(IronBody.PERFECT);
        data.setMadra(data.getMaxMadra() * 0.25);
        applyIronBodyAttributes(player, data);
        spawnImpurityParticles(player);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 0.9f);
        player.displayClientMessage(Component.translatable("message.sacredarts.purge_complete"), false);
        ModNetwork.syncPlayer(player);
    }

    /** Universal Iron advancement: +5/+10 hearts, black slime impurity shedding, big sound, condensed core. */
    public static void completeIronAdvancement(ServerPlayer player, ISacredArtist data, IronBody body) {
        data.setIronBody(body);
        data.setStage(Stage.IRON);
        data.setRitualProgress(0f);
        data.setMadraEmptyLock(false);
        data.setSandviperVenom(false);
        data.setBloodforgedReady(false);
        data.setBloodforgedTicks(0);
        data.setSteelbornReady(false);
        data.setSteelbornTicks(0);
        player.removeEffect(MobEffects.POISON);

        applyIronBodyAttributes(player, data);
        data.setMadra(data.getMaxMadra());
        spawnImpurityParticles(player);

        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(
                Component.translatable("message.sacredarts.stage_up", Stage.IRON.getDisplayName()), false);
        player.displayClientMessage(
                Component.translatable("message.sacredarts.iron_body_chosen", body.getDisplayName()), false);
        ModNetwork.syncPlayer(player);
    }

    private static void spawnImpurityParticles(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 p = player.position().add(0, 1.0, 0);
        level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 35, 0.5, 0.7, 0.5, 0.08);
        level.sendParticles(new DustParticleOptions(new Vector3f(0.08f, 0.08f, 0.08f), 1.4f),
                p.x, p.y, p.z, 30, 0.5, 0.7, 0.5, 0.05);
    }

    /**
     * Foundation internal cycling: drains madra while cycling and slowly grows
     * the madra pool. Stops at 0 until passive regen restores at least 5%.
     */
    private static void tickFoundationInternalCycling(ServerPlayer player, ISacredArtist data,
                                                      long time, double max) {
        if (data.isMadraEmptyLock()) {
            data.setCycling(false);
            player.displayClientMessage(Component.translatable("message.sacredarts.core_empty_wait"), true);
            ModNetwork.syncPlayer(player);
            return;
        }
        double drain = max * 0.15 / 20.0;
        if (data.getMadra() <= drain) {
            data.setMadra(0);
            data.setMadraEmptyLock(true);
            data.setCycling(false);
            player.displayClientMessage(Component.translatable("message.sacredarts.core_empty_wait"), true);
            ModNetwork.syncPlayer(player);
            return;
        }
        data.setMadra(data.getMadra() - drain);
        data.addCycledOnly(drain);
        data.addBonusMaxMadra(drain * 0.15, FOUNDATION_BONUS_CAP);

        if (time % 10 == 0) {
            data.addLevelXp(SacredArtsConfig.LEVEL_XP_CYCLING.get());
            Vec3 p = player.position().add(0, 1, 0);
            player.serverLevel().sendParticles(ParticleTypes.END_ROD,
                    p.x, p.y, p.z, 3, 0.45, 0.45, 0.45, 0.02);
        }
    }

    /**
     * Copper+ ambient cycling with aura matching:
     * - Pure (no Path): normal cycling speed, no aura clash.
     * - Matching ambient aura: refills core faster (1.75x) + absorbs vital aura.
     * - Mismatched ambient aura: hurts health/channels every second + halved speed.
     */
    private static void tickAmbientCycling(ServerPlayer player, ISacredArtist data, long time, double max) {
        double baseTick = max * SacredArtsConfig.CYCLING_REGEN_PCT.get() / 20.0;
        AuraType match = data.hasPath() ? findMatchingAura(player, data) : null;
        double rateMultiplier = !data.hasPath() ? 1.0 : (match != null ? 1.75 : 0.5);
        data.addCycled(baseTick * rateMultiplier);

        if (time % 10 == 0) {
            data.addLevelXp(SacredArtsConfig.LEVEL_XP_CYCLING.get());
            Vec3 p = player.position().add(0, 1, 0);
            player.serverLevel().sendParticles(ParticleTypes.END_ROD,
                    p.x, p.y, p.z, 4, 0.5, 0.5, 0.5, 0.02);
        }
        if (time % 20 == 0) {
            if (data.hasPath()) {
                if (match != null) {
                    absorbMatchedAura(player, data, max, match);
                } else {
                    applyMismatchedAuraDamage(player);
                }
            }
            absorbRemnant(player, data);
        }
    }

    @Nullable
    private static AuraType findMatchingAura(ServerPlayer player, ISacredArtist data) {
        AuraType[] ambient = AuraHelper.getAmbientAuras(player.serverLevel(), player);
        for (AuraType a : ambient) {
            for (AuraType b : data.getPath().getAuraTypes()) {
                if (a == b) return a;
            }
        }
        return null;
    }

    private static void applyMismatchedAuraDamage(ServerPlayer player) {
        player.hurt(player.damageSources().magic(), 1.5f);
        player.displayClientMessage(Component.translatable("message.sacredarts.mismatched_aura"), true);
        Vec3 p = player.position().add(0, 1.0, 0);
        player.serverLevel().sendParticles(AuraType.DESTRUCTION.dust(0.9f),
                p.x, p.y, p.z, 8, 0.4, 0.5, 0.4, 0.03);
    }

    private static void absorbMatchedAura(ServerPlayer player, ISacredArtist data, double max, AuraType match) {
        int swordBonus = match == AuraType.SWORD ? AuraHelper.getSwordTier(player) : 0;
        data.addAura(2 + swordBonus);
        data.setMadra(data.getMadra() + max * 0.05);
        for (int i = 0; i < 6; i++) {
            double ang = player.getRandom().nextDouble() * Math.PI * 2;
            double x = player.getX() + Math.cos(ang) * 2.5;
            double z = player.getZ() + Math.sin(ang) * 2.5;
            double y = player.getY() + 0.5 + player.getRandom().nextDouble() * 1.5;
            Vec3 dir = player.position().add(0, 1, 0).subtract(x, y, z).normalize().scale(0.15);
            player.serverLevel().sendParticles(match.dust(0.9f), x, y, z, 0, dir.x, dir.y, dir.z, 1);
        }
    }

    /** Copper lv 10 -> Iron Body forging progress (Bloodforged, Raindrop, Steelborn). */
    private static void tickIronBodyForging(ServerPlayer player, ISacredArtist data, long time) {
        // Bloodforged: persistent Poison III until death or completion; Blood Vial -> cycle 10s.
        if (data.hasSandviperVenom()) {
            if (time % 20 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 2, false, true, true));
            }
            if (data.isBloodforgedReady() && data.isCycling()) {
                int ticks = data.getBloodforgedTicks() + 1;
                data.setBloodforgedTicks(ticks);
                if (ticks % 20 == 0) {
                    player.displayClientMessage(Component.translatable(
                            "message.sacredarts.forging_seconds",
                            IronBody.BLOODFORGED.getDisplayName(), ticks / 20, BLOODFORGED_TICKS / 20), true);
                }
                if (ticks >= BLOODFORGED_TICKS) {
                    completeIronAdvancement(player, data, IronBody.BLOODFORGED);
                    return;
                }
            }
        }

        // Steelborn: stand on magma until <= half a heart, then crouch + cycle 20s.
        boolean onMagma = player.level().getBlockState(
                BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ())).is(Blocks.MAGMA_BLOCK);
        if (onMagma && player.getHealth() <= 1.5f && !data.isSteelbornReady()) {
            data.setSteelbornReady(true);
            player.displayClientMessage(Component.translatable("message.sacredarts.steelborn_ready"), false);
        }
        if (data.isSteelbornReady()) {
            if (onMagma && player.isShiftKeyDown() && data.isCycling()) {
                int ticks = data.getSteelbornTicks() + 1;
                data.setSteelbornTicks(ticks);
                if (ticks % 4 == 0) {
                    Vec3 p = player.position().add(0, 0.5, 0);
                    player.serverLevel().sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 3, 0.3, 0.3, 0.3, 0.02);
                }
                if (ticks % 20 == 0) {
                    player.displayClientMessage(Component.translatable(
                            "message.sacredarts.forging_seconds",
                            IronBody.STEELBORN.getDisplayName(), ticks / 20, STEELBORN_TICKS / 20), true);
                }
                if (ticks >= STEELBORN_TICKS) {
                    completeIronAdvancement(player, data, IronBody.STEELBORN);
                    return;
                }
            } else if (!onMagma) {
                data.setSteelbornTicks(0);
                if (player.getHealth() > 2.0f) {
                    data.setSteelbornReady(false);
                }
            }
        }

        // Raindrop: dodge 15 arrows while cycling (near-miss detection, movement allowed).
        if (data.isCycling()) {
            tickRaindropArrowDodge(player, data, time);
        }
    }

    private static void tickRaindropArrowDodge(ServerPlayer player, ISacredArtist data, long time) {
        UUID id = player.getUUID();
        Map<Integer, Long> near = NEAR_ARROWS.computeIfAbsent(id, k -> new HashMap<>());
        Set<Integer> counted = COUNTED_ARROWS.computeIfAbsent(id, k -> new HashSet<>());

        AABB box = player.getBoundingBox().inflate(2.5);
        for (AbstractArrow arrow : player.level().getEntitiesOfClass(AbstractArrow.class, box)) {
            if (arrow.getOwner() == player || counted.contains(arrow.getId())) continue;
            if (arrow.getDeltaMovement().lengthSqr() > 0.01) {
                near.put(arrow.getId(), time + 20);
            }
        }

        Vec3 center = player.getBoundingBox().getCenter();
        Iterator<Map.Entry<Integer, Long>> it = near.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Long> entry = it.next();
            int arrowId = entry.getKey();
            var entity = player.level().getEntity(arrowId);
            boolean expired = time > entry.getValue();
            boolean hitPlayer = player.hurtTime >= 8
                    && player.getLastDamageSource() != null
                    && player.getLastDamageSource().getDirectEntity() == entity;
            if (hitPlayer) {
                counted.add(arrowId);
                it.remove();
                continue;
            }
            boolean dodged = false;
            if (entity instanceof AbstractArrow arrow) {
                if (arrow.getDeltaMovement().lengthSqr() <= 0.01
                        || arrow.position().distanceToSqr(center) > 2.8 * 2.8) {
                    dodged = true;
                }
            } else if (entity == null || expired) {
                dodged = true;
            }

            if (dodged) {
                counted.add(arrowId);
                it.remove();
                data.setRaindropDodges(data.getRaindropDodges() + 1);
                player.displayClientMessage(Component.translatable(
                        "message.sacredarts.forging_count",
                        IronBody.RAINDROP.getDisplayName(), data.getRaindropDodges(), RAINDROP_TARGET), true);
                ModNetwork.syncPlayer(player);
                if (data.getRaindropDodges() >= RAINDROP_TARGET) {
                    NEAR_ARROWS.remove(id);
                    COUNTED_ARROWS.remove(id);
                    completeIronAdvancement(player, data, IronBody.RAINDROP);
                    return;
                }
            }
        }
    }

    /** 3-second aura surge when Copper Sight awakens for the first time. */
    private static void spawnCopperSightSurge(ServerPlayer player) {
        Vec3 c = player.position().add(0, 1.2, 0);
        for (int i = 0; i < 8; i++) {
            double x = c.x + (player.getRandom().nextDouble() - 0.5) * 10;
            double y = c.y + (player.getRandom().nextDouble() - 0.5) * 4;
            double z = c.z + (player.getRandom().nextDouble() - 0.5) * 10;
            AuraType aura = AuraHelper.randomAmbientAura(player.serverLevel(), player, player.getRandom());
            player.serverLevel().sendParticles(aura.dust(1.1f), x, y, z, 1, 0, 0.02, 0, 0.01);
        }
    }

    /** Apply or clear permanent Iron Body attribute modifiers (health, step height, knockback). */
    public static void applyIronBodyAttributes(ServerPlayer player, ISacredArtist data) {
        IronBody body = data.getIronBody();
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(BODY_HEALTH_UUID);
            if (body != IronBody.NONE) {
                double bonus = (body == IronBody.PERFECT) ? 20.0 : 10.0; // +10 hearts vs +5 hearts
                health.addPermanentModifier(new AttributeModifier(
                        BODY_HEALTH_UUID, "sacredarts:iron_body_health", bonus,
                        AttributeModifier.Operation.ADDITION));
            }
        }
        var step = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step != null) {
            step.removeModifier(RAINDROP_STEP_UUID);
            if (body == IronBody.RAINDROP) {
                step.addPermanentModifier(new AttributeModifier(
                        RAINDROP_STEP_UUID, "sacredarts:raindrop_step", 0.4,
                        AttributeModifier.Operation.ADDITION));
            }
        }
        var kbRes = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbRes != null) {
            kbRes.removeModifier(MOUNTAIN_KBRES_UUID);
            if (body == IronBody.MOUNTAINROOT) {
                kbRes.addPermanentModifier(new AttributeModifier(
                        MOUNTAIN_KBRES_UUID, "sacredarts:mountainroot_kb_res", 1.0,
                        AttributeModifier.Operation.ADDITION));
            }
        }
        var kbAtk = player.getAttribute(Attributes.ATTACK_KNOCKBACK);
        if (kbAtk != null) {
            kbAtk.removeModifier(MOUNTAIN_KBATK_UUID);
            if (body == IronBody.MOUNTAINROOT) {
                kbAtk.addPermanentModifier(new AttributeModifier(
                        MOUNTAIN_KBATK_UUID, "sacredarts:mountainroot_kb_atk", 2.0,
                        AttributeModifier.Operation.ADDITION));
            }
        }
    }

    private static void tickIronBodyEffects(ServerPlayer player, ISacredArtist data, long time) {
        IronBody body = data.getIronBody();
        if (time % 20 == 0) {
            applyIronBodyAttributes(player, data);
        }
        switch (body) {
            case BLOODFORGED -> {
                player.removeEffect(MobEffects.POISON);
                if (player.getHealth() < player.getMaxHealth() && data.getMadra() > 0) {
                    double cost = 3.0 / 20.0; // steep madra cost while regenerating missing hearts
                    if (data.spendMadra(cost) || data.getMadra() > 0) {
                        if (data.getMadra() < cost) data.setMadra(0);
                        if (time % 10 == 0) {
                            player.addEffect(new MobEffectInstance(
                                    MobEffects.REGENERATION, 25, 1, false, false, true));
                        }
                    }
                }
            }
            case RAINDROP -> {
                if (time % 20 == 0) {
                    player.addEffect(new MobEffectInstance(
                            MobEffects.MOVEMENT_SPEED, 60, 1, false, false, true));
                }
            }
            case STEELBORN -> {
                if (time % 20 == 0) {
                    int amp = switch (data.getStage()) {
                        case LOWGOLD, HIGHGOLD -> 1;
                        case TRUEGOLD, UNDERLORD -> 2;
                        case OVERLORD, ARCHLORD -> 3;
                        case SAGE, HERALD, MONARCH -> 4;
                        default -> 0;
                    };
                    player.addEffect(new MobEffectInstance(
                            MobEffects.DAMAGE_BOOST, 60, amp, false, false, true));
                }
            }
            case PUPPETEERS -> {
                if (time % 20 == 0) {
                    player.addEffect(new MobEffectInstance(
                            MobEffects.JUMP, 60, 1, false, false, true));
                    player.addEffect(new MobEffectInstance(
                            MobEffects.MOVEMENT_SPEED, 60, 0, false, false, true));
                }
            }
            case SKYHUNTER -> {
                if (time % 20 == 0) {
                    player.addEffect(new MobEffectInstance(
                            MobEffects.NIGHT_VISION, 300, 0, false, false, true));
                }
            }
            default -> {
            }
        }
    }

    /** Spectral white armor: ghostly white particles in a humanoid shell. */
    private static void spawnSpectralArmor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 base = player.position();
        double[][] points = {
            {0, 1.75, 0.25}, {0, 1.75, -0.25}, {0.25, 1.75, 0}, {-0.25, 1.75, 0}, {0, 2.0, 0},
            {-0.4, 1.5, 0}, {0.4, 1.5, 0},
            {-0.32, 1.25, 0.18}, {0.32, 1.25, 0.18}, {-0.32, 1.25, -0.18}, {0.32, 1.25, -0.18},
            {0, 1.25, 0.25}, {0, 1.25, -0.25},
            {-0.3, 0.95, 0.15}, {0.3, 0.95, 0.15}, {-0.3, 0.95, -0.15}, {0.3, 0.95, -0.15},
            {-0.5, 1.15, 0}, {-0.5, 0.85, 0}, {0.5, 1.15, 0}, {0.5, 0.85, 0},
            {-0.15, 0.65, 0.1}, {0.15, 0.65, 0.1}, {-0.15, 0.3, 0.1}, {0.15, 0.3, 0.1},
        };
        for (int i = 0; i < 12; i++) {
            double[] pt = points[player.getRandom().nextInt(points.length)];
            level.sendParticles(ParticleTypes.WHITE_ASH,
                    base.x + pt[0], base.y + pt[1], base.z + pt[2],
                    1, 0.02, 0.02, 0.02, 0.01);
        }
    }

    private static void spawnFistCharge(ServerPlayer player, int elapsed, int total) {
        float progress = Math.min(1f, (float) elapsed / total);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 hand = eye.add(look.scale(0.6)).add(0, -0.35, 0);
        double radius = 0.15 + progress * 0.25;
        int count = 3 + (int) (progress * 5);
        for (int i = 0; i < count; i++) {
            double a = player.getRandom().nextDouble() * Math.PI * 2;
            double b = player.getRandom().nextDouble() * Math.PI - Math.PI / 2;
            double x = hand.x + Math.cos(a) * Math.cos(b) * radius;
            double y = hand.y + Math.sin(b) * radius;
            double z = hand.z + Math.sin(a) * Math.cos(b) * radius;
            player.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 1, 0.03, 0.03, 0.03, 0.01);
            player.serverLevel().sendParticles(ParticleTypes.FLAME, x, y, z, 1, 0.03, 0.03, 0.03, 0.01);
        }
    }

    private static void spawnSwordGlint(ServerPlayer player) {
        Vec3 pos = player.position();
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        double r = 0.8;
        double x = pos.x + Math.cos(angle) * r;
        double z = pos.z + Math.sin(angle) * r;
        double y = pos.y + player.getRandom().nextDouble() * 1.8;
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.05, 0.05, 0.05, 0.02);
    }

    private static void tickSwordAura(ServerPlayer player, ISacredArtist data, long time) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        if (time % 10 == 0) {
            for (int i = 0; i < 4; i++) {
                double x = center.x + (player.getRandom().nextDouble() - 0.5) * 8;
                double y = center.y + 1 + player.getRandom().nextDouble() * 2;
                double z = center.z + (player.getRandom().nextDouble() - 0.5) * 8;
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 1, 0, 0, 0, 0);
            }
            applySwordAuraDamage(player, data);
        }
        if (time % 20 == 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE,
                    SoundSource.PLAYERS, 1.0f, 1.2f);
        }
    }

    private static void applySwordAuraDamage(ServerPlayer player, ISacredArtist data) {
        float damage = (float) (5 * data.getPowerMultiplier());
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        AABB scan = new AABB(center.x - 20, center.y - 10, center.z - 20,
                center.x + 20, center.y + 10, center.z + 20);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, scan)) {
            if (isWeapon(item.getItem())) {
                swordAuraStrike(level, player, item.position(), null, damage);
            }
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, scan)) {
            if (isWeapon(e.getMainHandItem())) swordAuraStrike(level, player, e.position(), e, damage);
            if (isWeapon(e.getOffhandItem())) swordAuraStrike(level, player, e.position(), e, damage);
        }
    }

    private static void swordAuraStrike(ServerLevel level, ServerPlayer caster, Vec3 weaponPos,
                                        @Nullable LivingEntity holder, float damage) {
        AABB hit = new AABB(weaponPos.x - 3, weaponPos.y - 3, weaponPos.z - 3,
                weaponPos.x + 3, weaponPos.y + 3, weaponPos.z + 3);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, hit,
                v -> v != caster && v != holder && v.isAlive() && v.distanceToSqr(weaponPos) <= 9)) {
            TechniqueHelper.hurt(victim, caster, damage);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    victim.getX(), victim.getY() + 1, victim.getZ(), 1, 0, 0, 0, 0);
        }
    }

    private static boolean isWeapon(ItemStack stack) {
        var item = stack.getItem();
        return item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem;
    }

    private static void spawnChargeBall(ServerPlayer player, int elapsed, int total) {
        float progress = Math.min(1f, (float) elapsed / total);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 hand = eye.add(look.scale(0.6)).add(0, -0.35, 0);
        double radius = 0.15 + progress * 0.3;
        int count = 4 + (int) (progress * 8);
        for (int i = 0; i < count; i++) {
            double a = player.getRandom().nextDouble() * Math.PI * 2;
            double b = player.getRandom().nextDouble() * Math.PI - Math.PI / 2;
            double x = hand.x + Math.cos(a) * Math.cos(b) * radius;
            double y = hand.y + Math.sin(b) * radius;
            double z = hand.z + Math.sin(a) * Math.cos(b) * radius;
            player.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 1, 0.02, 0.02, 0.02, 0.01);
            player.serverLevel().sendParticles(ParticleTypes.FLAME, x, y, z, 1, 0.02, 0.02, 0.02, 0.01);
        }
    }

    private static void spawnCloakFlames(ServerPlayer player) {
        Vec3 pos = player.position();
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        double r = 0.7;
        double x = pos.x + Math.cos(angle) * r;
        double z = pos.z + Math.sin(angle) * r;
        double y = pos.y + player.getRandom().nextDouble() * 1.8;
        player.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 1, 0.08, 0.08, 0.08, 0.01);
        player.serverLevel().sendParticles(ParticleTypes.FLAME, x, y, z, 1, 0.08, 0.08, 0.08, 0.01);
    }

    private static PlayerTeam getOrCreateTeam(Scoreboard scoreboard, String name, ChatFormatting color) {
        PlayerTeam team = scoreboard.getPlayerTeam(name);
        if (team == null) {
            team = scoreboard.addPlayerTeam(name);
            team.setColor(color);
        }
        return team;
    }

    /** Cycling near a Remnant absorbs its spirit: madra and Path Mastery. */
    private static void absorbRemnant(ServerPlayer player, ISacredArtist data) {
        var pos = player.position();
        AABB box = new AABB(pos.x - 6, pos.y - 3, pos.z - 6, pos.x + 6, pos.y + 3, pos.z + 6);
        var remnants = player.level().getEntitiesOfClass(RemnantEntity.class, box, e -> true);
        if (remnants.isEmpty()) return;
        RemnantEntity remnant = remnants.get(0);
        data.setMadra(data.getMadra() + 10);
        data.addMastery(2);
        data.addLevelXp(5);
        var p = remnant.position().add(0, 1, 0);
        player.serverLevel().sendParticles(remnant.dust(1.4f), p.x, p.y, p.z, 20, 0.5, 0.6, 0.5, 0.08);
        remnant.discard();
        player.displayClientMessage(Component.translatable("message.sacredarts.remnant_absorbed"), true);
        ModNetwork.syncPlayer(player);
    }

    private static void checkAdvancement(ServerPlayer player, ISacredArtist data) {
        Stage stage = data.getStage();
        if (stage == Stage.TRUEGOLD && data.getIronBody() == IronBody.BASIC) {
            return; // Basic Iron Body caps at Truegold
        }
        boolean up = switch (stage) {
            case IRON -> data.getMastery() >= IRON_MASTERY;
            case JADE -> data.getMastery() >= JADE_MASTERY
                    && data.getCycledTotal() >= JADE_CYCLED
                    && data.hasPath();
            case LOWGOLD -> data.getMastery() >= LOWGOLD_MASTERY;
            case HIGHGOLD -> data.getMastery() >= HIGHGOLD_MASTERY;
            default -> false;
        };
        if (!up) return;

        Stage next = stage.next();
        if (next == null) return;
        data.setStage(next);
        data.setMadra(data.getMaxMadra());
        player.displayClientMessage(
                Component.translatable("message.sacredarts.stage_up", next.getDisplayName()), false);
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.0f);
        var p = player.position().add(0, 1, 0);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                p.x, p.y, p.z, 30, 0.5, 0.8, 0.5, 0.1);

        if (next == Stage.LOWGOLD) {
            data.setGoldsign(true);
            player.displayClientMessage(Component.translatable("message.sacredarts.goldsign",
                    Component.translatable("path.sacredarts." + data.getPath().getId() + ".goldsign")), false);
        }
        ModNetwork.syncPlayer(player);
    }
}
