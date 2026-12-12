package com.sacredarts.adapter;

import com.sacredarts.config.SacredArtsConfig;
import com.sacredarts.core.model.Artist;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.rules.ScaleDrops;
import com.sacredarts.data.ISacredArtist;
import com.sacredarts.item.MadraScaleItem;
import com.sacredarts.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter for self-compression ({@link ScaleDrops#compress}) and 100:1 scale exchange.
 */
public final class ScaleAdapter {
    private static final int PAST_EMPTY_TICKS_REQUIRED = (int) Math.round(ScaleDrops.COMPRESS_PAST_EMPTY_SECONDS * 20.0); // 200
    private static final Map<UUID, CompressionSession> SESSIONS = new HashMap<>();

    private static final class CompressionSession {
        final Artist startSnapshot;
        boolean pastEmpty = false;
        int pastEmptyTicks = 0;

        CompressionSession(Artist startSnapshot) {
            this.startSnapshot = startSnapshot;
        }
    }

    private ScaleAdapter() {}

    public static boolean isCompressing(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static void clearSession(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
    }

    public static void setCompressing(ServerPlayer player, ISacredArtist data, boolean held) {
        UUID id = player.getUUID();
        if (!held) {
            CompressionSession removed = SESSIONS.remove(id);
            if (removed != null) {
                data.setCompressProgress(0f);
                data.setCycling(false);
                if (data.getMadra() <= 0) {
                    data.setMadraEmptyLock(true);
                }
                player.displayClientMessage(Component.literal("Self-compression cancelled."), true);
                ModNetwork.syncPlayer(player);
            }
            return;
        }

        if (SESSIONS.containsKey(id)) return;

        Artist snapshot = CoreBridge.toCoreArtistForCompression(data);
        Optional<String> blocked = ScaleDrops.compressBlockReason(snapshot);
        if (blocked.isPresent()) {
            player.displayClientMessage(Component.literal(blocked.get()), true);
            return;
        }

        SESSIONS.put(id, new CompressionSession(snapshot));
        data.setMadraEmptyLock(false);
        data.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        player.displayClientMessage(Component.literal("Self-compression begun — hold to empty core, then 10s past empty."), true);
        ModNetwork.syncPlayer(player);
    }

    /**
     * Drives an active self-compression session per server tick.
     * Phase 1 uses the exact existing internal cycling drain/regen rates (do not alter drain/regen).
     * Phase 2 cycles 10s past empty, dealing 1 heart (2.0F) total damage across those 10s,
     * then calls {@link ScaleDrops#compress(Artist)} on the starting snapshot.
     */
    public static boolean tick(ServerPlayer player, ISacredArtist data, long time) {
        CompressionSession session = SESSIONS.get(player.getUUID());
        if (session == null) return false;

        if (!data.isEnrolled() || !player.isAlive()) {
            SESSIONS.remove(player.getUUID());
            data.setCompressProgress(0f);
            return false;
        }

        double max = data.getMaxMadra();
        if (!session.pastEmpty) {
            double regen = max * SacredArtsConfig.PASSIVE_REGEN_PCT.get() / 20.0;
            double drain = max * SacredArtsConfig.INTERNAL_CYCLING_DRAIN_PCT.get() / 20.0;
            double netDrain = drain - regen;
            if (netDrain <= 0) netDrain = drain;

            if (data.getMadra() <= netDrain) {
                data.setMadra(0);
                session.pastEmpty = true;
                session.pastEmptyTicks = 0;
                player.displayClientMessage(Component.literal("Core empty — keep holding 10s to condense scales!"), true);
            } else {
                data.setMadra(data.getMadra() - netDrain);
                data.addCycledOnly(drain);
                if (time % 10 == 0) {
                    Vec3 p = player.position().add(0, 1, 0);
                    player.serverLevel().sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 3, 0.4, 0.4, 0.4, 0.02);
                }
            }
            return true;
        }

        // Phase 2: 10 seconds past empty -> 1 heart (2.0 HP) total damage across 200 ticks.
        data.setMadra(0);
        session.pastEmptyTicks++;
        data.setCompressProgress((float) session.pastEmptyTicks / PAST_EMPTY_TICKS_REQUIRED);

        // 4 ticks * 0.5 HP = 2.0 HP = 1.0 heart total (spaced 50 ticks apart to clear hurt iframes).
        if (session.pastEmptyTicks == 50 || session.pastEmptyTicks == 100
                || session.pastEmptyTicks == 150 || session.pastEmptyTicks == 200) {
            player.hurt(player.damageSources().magic(), (float) (ScaleDrops.COMPRESS_HEARTS_LOST * 2.0 / 4.0));
        }

        if (session.pastEmptyTicks % 20 == 0) {
            int sec = session.pastEmptyTicks / 20;
            player.displayClientMessage(Component.literal(
                    "Self-compressing past empty: " + sec + "s / 10s"), true);
            Vec3 p = player.position().add(0, 1, 0);
            player.serverLevel().sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 6, 0.35, 0.45, 0.35, 0.03);
        }

        if (session.pastEmptyTicks >= PAST_EMPTY_TICKS_REQUIRED) {
            SESSIONS.remove(player.getUUID());
            data.setCompressProgress(0f);
            data.setMadra(0);
            data.setMadraEmptyLock(true);
            data.setCycling(false);

            ScaleDrops.CompressionResult res = ScaleDrops.compress(session.startSnapshot);
            if (res.scales() > 0) {
                ItemStack scales = MadraScaleItem.create(res.madraType(), res.grade(), res.scales());
                ItemHandlerHelper.giveItemToPlayer(player, scales);
            }
            player.serverLevel().playSound(null, player.blockPosition(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.15f);
            player.displayClientMessage(Component.literal(
                    "Compressed " + (int) res.madraSpent() + " madra into " + res.scales() + " "
                            + res.grade().name().toLowerCase() + "-grade "
                            + CoreBridge.madraTypeDisplayName(res.madraType()) + " Madra Scale(s)."), false);
            ModNetwork.syncPlayer(player);
        }
        return true;
    }

    public static void exchangeHighToLow(ServerPlayer player, ItemStack heldHighStack) {
        if (heldHighStack.isEmpty() || MadraScaleItem.getGrade(heldHighStack) != ScaleDrops.Grade.HIGH) return;
        MadraType type = MadraScaleItem.getMadraType(heldHighStack);
        heldHighStack.shrink(1);
        int lowCount = ScaleDrops.lowScalesForHigh(1); // 100
        while (lowCount > 0) {
            int chunk = Math.min(64, lowCount);
            ItemHandlerHelper.giveItemToPlayer(player, MadraScaleItem.create(type, ScaleDrops.Grade.LOW, chunk));
            lowCount -= chunk;
        }
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.3f);
        player.displayClientMessage(Component.literal(
                "Exchanged 1 High-Grade for 100 Low-Grade " + CoreBridge.madraTypeDisplayName(type) + " Madra Scales."), true);
    }

    public static void exchangeLowToHigh(ServerPlayer player, MadraType type) {
        Inventory inv = player.getInventory();
        int totalLow = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof MadraScaleItem
                    && MadraScaleItem.getGrade(s) == ScaleDrops.Grade.LOW
                    && MadraScaleItem.getMadraType(s) == type) {
                totalLow += s.getCount();
            }
        }
        int highCount = ScaleDrops.highScalesForLow(totalLow);
        if (highCount <= 0) {
            player.displayClientMessage(Component.literal(
                    "Need at least 100 Low-Grade " + CoreBridge.madraTypeDisplayName(type)
                            + " scales to condense 1 High-Grade (have " + totalLow + ")."), true);
            return;
        }
        int toConsume = highCount * ScaleDrops.HIGH_TO_LOW_EXCHANGE;
        for (int i = 0; i < inv.getContainerSize() && toConsume > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof MadraScaleItem
                    && MadraScaleItem.getGrade(s) == ScaleDrops.Grade.LOW
                    && MadraScaleItem.getMadraType(s) == type) {
                int take = Math.min(toConsume, s.getCount());
                s.shrink(take);
                toConsume -= take;
            }
        }
        int remainingHigh = highCount;
        while (remainingHigh > 0) {
            int chunk = Math.min(64, remainingHigh);
            ItemHandlerHelper.giveItemToPlayer(player, MadraScaleItem.create(type, ScaleDrops.Grade.HIGH, chunk));
            remainingHigh -= chunk;
        }
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.9f);
        player.displayClientMessage(Component.literal(
                "Exchanged " + (highCount * ScaleDrops.HIGH_TO_LOW_EXCHANGE) + " Low-Grade for "
                        + highCount + " High-Grade " + CoreBridge.madraTypeDisplayName(type) + " Madra Scale(s)."), true);
    }
}
