package com.sacredarts.adapter;

import com.sacredarts.core.model.AdvancementEffect;
import com.sacredarts.core.model.Artist;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.model.Path;
import com.sacredarts.core.model.SacredBeast;
import com.sacredarts.core.rules.IronToJade;
import com.sacredarts.data.ISacredArtist;
import com.sacredarts.entity.SacredFoxEntity;
import com.sacredarts.item.RemnantCoreHelper;
import com.sacredarts.network.ModNetwork;
import com.sacredarts.network.OpenContractPathPacket;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter driving {@link IronToJade} sessions (Condense, Jade Pill, Beast Contract),
 * spiral/completion effects, and bonded beast death outcomes.
 */
public final class IronToJadeAdapter {
    private static final DustParticleOptions PILL_GREEN =
            new DustParticleOptions(new Vector3f(0.22f, 0.9f, 0.38f), 1.0f);

    private static final Map<UUID, ActiveAdvancement> SESSIONS = new HashMap<>();
    private static final Map<UUID, Long> LAST_BLOCK_MSG_TICK = new HashMap<>();

    public static final class ActiveAdvancement {
        public final IronToJade.Session session;
        public final Artist snapshot;
        @Nullable public final UUID beastUuid;

        ActiveAdvancement(IronToJade.Session session, Artist snapshot, @Nullable UUID beastUuid) {
            this.session = session;
            this.snapshot = snapshot;
            this.beastUuid = beastUuid;
        }
    }

    private IronToJadeAdapter() {}

    @Nullable
    public static ActiveAdvancement getSession(ServerPlayer player) {
        return SESSIONS.get(player.getUUID());
    }

    public static boolean hasSession(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static void clearSession(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
    }

    /** Send a block reason without spamming every tick. */
    public static void sendBlockMessageDebounced(ServerPlayer player, String reason, long gameTime) {
        long last = LAST_BLOCK_MSG_TICK.getOrDefault(player.getUUID(), -100L);
        if (gameTime - last >= 40) {
            LAST_BLOCK_MSG_TICK.put(player.getUUID(), gameTime);
            player.displayClientMessage(Component.literal(reason), true);
        }
    }

    // ---- Entry points for the 3 methods ----

    /**
     * Attempts to begin a solo Condense session.
     * TBD (Kaleb to decide): condense hold timing uses Sneak + Internal Cycle to start,
     * then holding Internal Cycle continuously for 20s.
     */
    public static boolean tryBeginCondense(ServerPlayer player, ISacredArtist data) {
        ActiveAdvancement existing = SESSIONS.get(player.getUUID());
        if (existing != null) {
            return existing.session.getMethod() == IronToJade.Method.CONDENSE;
        }
        Artist snapshot = CoreBridge.toCoreArtist(data);
        Optional<String> blocked = IronToJade.condenseBlockReason(snapshot);
        if (blocked.isPresent()) {
            sendBlockMessageDebounced(player, blocked.get(), player.level().getGameTime());
            return false;
        }
        IronToJade.Session session = IronToJade.beginCondense(snapshot);
        SESSIONS.put(player.getUUID(), new ActiveAdvancement(session, snapshot, null));
        player.displayClientMessage(Component.literal("Your core begins to spiral — hold to condense for 20 seconds!"), true);
        ModNetwork.syncPlayer(player);
        return true;
    }

    /** Attempts to consume a Jade Pill and begin its 1-minute / 20s-cycle window. */
    public static boolean tryTakePill(ServerPlayer player, ISacredArtist data, ItemStack pillStack) {
        if (SESSIONS.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal("An Iron -> Jade advancement is already in progress."), true);
            return false;
        }
        Artist snapshot = CoreBridge.toCoreArtist(data);
        Optional<String> blocked = IronToJade.pillBlockReason(snapshot);
        if (blocked.isPresent()) {
            player.displayClientMessage(Component.literal(blocked.get()), false);
            return false;
        }
        IronToJade.Session session = IronToJade.beginPill(snapshot);
        pillStack.shrink(1);
        SESSIONS.put(player.getUUID(), new ActiveAdvancement(session, snapshot, null));
        player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0f, 1.1f);
        player.displayClientMessage(Component.literal(
                "You take the Jade Pill! Internal-cycle for 20 seconds within 1 minute while your core spirals."), false);
        ModNetwork.syncPlayer(player);
        return true;
    }

    /**
     * Contract block check that allows ALL Iron Bodies (including Basic) to bond a Jade+ beast.
     * Basic remains Basic and keeps its Truegold cap, matching the Jade Pill route.
     * Note: vendored core {@link IronToJade#contractBlockReason} still runs {@code purgeGateReason};
     * adapted here without patching src/core.
     */
    public static Optional<String> contractBlockReason(ISacredArtist data, SacredBeast beast, @Nullable Path chosenPath) {
        return IronToJade.contractBlockReason(contractSnapshot(CoreBridge.toCoreArtist(data)), beast, chosenPath);
    }

    private static Artist contractSnapshot(Artist raw) {
        if (raw.getIronBody() != com.sacredarts.core.model.IronBody.BASIC) {
            return raw;
        }
        Artist copy = new Artist(raw.getStage(), raw.getLevel(), com.sacredarts.core.model.IronBody.PERFECT);
        copy.setPath(raw.getPath());
        copy.setMadra(raw.getMadra());
        if (raw.hasActiveContract()) {
            copy.setActiveContract(raw.getActiveContract());
        }
        return copy;
    }

    /**
     * Attempts to begin a Beast Contract 20-second cycle session after the beast trial completes.
     * Any Iron Body (including Basic) may contract a Jade+ beast; Basic keeps its Truegold cap.
     */
    public static boolean tryBeginContract(ServerPlayer player, ISacredArtist data, SacredBeast beast,
                                           @Nullable Path chosenPath, @Nullable UUID beastUuid) {
        if (SESSIONS.containsKey(player.getUUID())) {
            ActiveAdvancement active = SESSIONS.get(player.getUUID());
            return active.session.getMethod() == IronToJade.Method.CONTRACT;
        }
        Artist snapshot = contractSnapshot(CoreBridge.toCoreArtist(data));
        Optional<String> blocked = IronToJade.contractBlockReason(snapshot, beast, chosenPath);
        if (blocked.isPresent()) {
            // When a pathless Iron artist (no active contract) meets a Jade+ beast
            // whose aura matches multiple Paths, open the Path selection screen instead of only blocking.
            if (chosenPath == null && !snapshot.hasPath() && !beast.isPure()
                    && snapshot.getStage() == com.sacredarts.core.model.Stage.IRON
                    && !snapshot.hasActiveContract()
                    && com.sacredarts.core.rules.BeastStages.canAdvancePlayer(beast.getStage())) {
                List<Path> candidates = IronToJade.candidatePathsForBeast(beast);
                if (candidates.size() > 1) {
                    long now = player.level().getGameTime();
                    long last = LAST_BLOCK_MSG_TICK.getOrDefault(player.getUUID(), -100L);
                    if (now - last >= 40) {
                        LAST_BLOCK_MSG_TICK.put(player.getUUID(), now);
                        List<String> ids = new ArrayList<>(candidates.size());
                        List<String> names = new ArrayList<>(candidates.size());
                        for (Path p : candidates) {
                            ids.add(p.getId());
                            names.add(p.getName());
                        }
                        String auraId = beast.getAura() == null ? "pure" : beast.getAura().getId();
                        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                                new OpenContractPathPacket(beast.getSpecies(), auraId,
                                        beast.getStage().getId(), beastUuid, ids, names));
                    }
                    return false;
                }
            }
            sendBlockMessageDebounced(player, blocked.get(), player.level().getGameTime());
            return false;
        }
        IronToJade.Session session = IronToJade.beginContract(snapshot, beast, chosenPath);
        SESSIONS.put(player.getUUID(), new ActiveAdvancement(session, snapshot, beastUuid));
        player.displayClientMessage(Component.literal(
                "Contract resonated (" + beast.getSpecies() + ", " + beast.getStage().getId()
                        + ") — internal-cycle for 20 seconds to advance to Jade!"), false);
        ModNetwork.syncPlayer(player);
        return true;
    }

    // ---- Per-tick session driver ----

    /**
     * Advances active Iron -> Jade session each server tick.
     * Returns true if a session is currently active (or just completed this tick).
     */
    public static boolean tick(ServerPlayer player, ISacredArtist data, long time) {
        ActiveAdvancement active = SESSIONS.get(player.getUUID());
        if (active == null) return false;

        if (!data.isEnrolled() || !player.isAlive()) {
            SESSIONS.remove(player.getUUID());
            clearSpiralEffects(player);
            data.setIronToJadeProgress(0f);
            return false;
        }

        // Wall-clock tick (drives the pill's 1-minute window).
        IronToJade.State state = active.session.tick(1.0 / 20.0);

        if (active.session.getMethod() == IronToJade.Method.PILL && time % 4 == 0) {
            Vec3 p = player.position().add(0, 1.0, 0);
            player.serverLevel().sendParticles(PILL_GREEN, p.x, p.y, p.z, 5, 0.4, 0.5, 0.4, 0.02);
        }

        if (state == IronToJade.State.CYCLING) {
            if (active.session.getMethod() == IronToJade.Method.CONDENSE && !data.isInternalCycling()) {
                // TBD (Kaleb to decide): condense requires holding internal cycle continuously.
                SESSIONS.remove(player.getUUID());
                clearSpiralEffects(player);
                data.setIronToJadeProgress(0f);
                player.displayClientMessage(Component.literal(
                        "Condense interrupted — hold Sneak + C continuously for 20 seconds."), true);
                ModNetwork.syncPlayer(player);
                return false;
            }

            if (data.isInternalCycling()) {
                state = active.session.cycle(1.0 / 20.0);
                float progress = (float) Math.min(1.0,
                        active.session.getSecondsCycled() / IronToJade.CYCLE_SECONDS_REQUIRED);
                data.setIronToJadeProgress(progress);
                applySpiralEffects(player);

                if (time % 4 == 0) {
                    Vec3 p = player.position().add(0, 1.0, 0);
                    player.serverLevel().sendParticles(ParticleTypes.END_ROD,
                            p.x, p.y, p.z, 4, 0.35, 0.45, 0.35, 0.03);
                }
                if (time % 20 == 0 && state == IronToJade.State.CYCLING) {
                    int sec = (int) Math.floor(active.session.getSecondsCycled());
                    String msg = "Core spiraling: " + sec + "s / 20s";
                    if (active.session.getMethod() == IronToJade.Method.PILL) {
                        msg += " (" + (int) Math.ceil(active.session.getPillSecondsRemaining()) + "s pill left)";
                    }
                    player.displayClientMessage(Component.literal(msg), true);
                }
            } else {
                clearSpiralEffects(player);
                if (active.session.getMethod() == IronToJade.Method.PILL && time % 20 == 0) {
                    int rem = (int) Math.ceil(active.session.getPillSecondsRemaining());
                    player.displayClientMessage(Component.literal(
                            "Jade Pill active — hold internal cycle (C) for 20s (" + rem + "s left)"), true);
                }
            }
        }

        if (state == IronToJade.State.PILL_WINDOW_EXPIRED) {
            SESSIONS.remove(player.getUUID());
            clearSpiralEffects(player);
            data.setIronToJadeProgress(0f);
            player.displayClientMessage(Component.literal(
                    "The Jade Pill wore off before 20 seconds of internal cycling finished. No advancement — another pill is needed."), false);
            ModNetwork.syncPlayer(player);
            return false;
        }

        if (state == IronToJade.State.COMPLETE) {
            SESSIONS.remove(player.getUUID());
            clearSpiralEffects(player);
            data.setIronToJadeProgress(0f);

            CoreBridge.applyCoreArtist(active.snapshot, data, active.beastUuid);

            if (active.beastUuid != null) {
                Entity e = player.serverLevel().getEntity(active.beastUuid);
                if (e instanceof SacredFoxEntity fox) {
                    fox.setBondedOwner(player.getUUID());
                }
            }

            for (AdvancementEffect eff : IronToJade.completionEffects()) {
                int ticks = eff.getDurationSeconds() * 20;
                player.addEffect(new MobEffectInstance(
                        CoreBridge.toMobEffect(eff), ticks, 0, false, false, true));
            }

            player.serverLevel().playSound(null, player.blockPosition(),
                    SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
            Vec3 p = player.position().add(0, 1.0, 0);
            player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    p.x, p.y, p.z, 35, 0.6, 0.8, 0.6, 0.12);
            player.displayClientMessage(Component.translatable(
                    "message.sacredarts.stage_up", com.sacredarts.advancement.Stage.JADE.getDisplayName()), false);
            player.displayClientMessage(Component.literal(
                    "Your core spirals into Jade! Spiritual sense (Jade Sight) awakens."), false);
            ModNetwork.syncPlayer(player);
        }

        return true;
    }

    private static void applySpiralEffects(ServerPlayer player) {
        for (AdvancementEffect eff : IronToJade.spiralEffects()) {
            // Playtest tweak: soften spiral vision by omitting BLINDNESS (keep NAUSEA, DARKNESS, SLOWNESS).
            if (eff == AdvancementEffect.BLINDNESS) continue;
            player.addEffect(new MobEffectInstance(
                    CoreBridge.toMobEffect(eff), 35, 0, false, false, true));
        }
    }

    private static void clearSpiralEffects(ServerPlayer player) {
        for (AdvancementEffect eff : IronToJade.spiralEffects()) {
            player.removeEffect(CoreBridge.toMobEffect(eff));
        }
    }

    // ---- Beast death outcome ----

    /**
     * Handles death of a bonded sacred beast (or adapter contract death test):
     * player keeps Jade, beast drops a Remnant Core with its stage, and contract ends.
     */
    public static void handleBondedBeastDeath(ServerPlayer owner, ISacredArtist data,
                                              @Nullable ServerLevel dropLevel, Vec3 dropPos,
                                              com.sacredarts.advancement.Stage beastStage,
                                              MadraType dropMadraType, String beastName) {
        Artist snapshot = CoreBridge.toCoreArtist(data);
        IronToJade.BeastDeathOutcome outcome = IronToJade.onContractBeastDeath(snapshot);
        if (!outcome.contractEnded()) return;

        data.clearBeastContract();
        if (outcome.dropsRemnantCore() && dropLevel != null) {
            ItemStack core = RemnantCoreHelper.withStage(
                    new ItemStack(RemnantCoreHelper.itemForMadraType(dropMadraType)),
                    beastStage, dropMadraType);
            dropLevel.addFreshEntity(new ItemEntity(dropLevel, dropPos.x, dropPos.y + 0.3, dropPos.z, core));
        }

        owner.displayClientMessage(Component.literal(
                "Your bonded " + beastName + " has fallen. Your contract has ended, and a Remnant Core drops — your Jade core endures."), false);
        ModNetwork.syncPlayer(owner);
    }

    public static void handleFoxDeath(MinecraftServer server, SacredFoxEntity fox) {
        UUID ownerId = fox.getBondedOwner();
        if (ownerId == null || !(fox.level() instanceof ServerLevel serverLevel)) return;
        ServerPlayer owner = server.getPlayerList().getPlayer(ownerId);
        if (owner == null) return;
        owner.getCapability(com.sacredarts.data.ModCapabilities.SACRED_ARTIST).ifPresent(data ->
                handleBondedBeastDeath(owner, data, serverLevel, fox.position(),
                        fox.getBeastStage(), MadraType.WHITE_FOX, "White Fox"));
    }
}
