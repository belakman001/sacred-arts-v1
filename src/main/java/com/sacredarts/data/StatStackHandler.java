package com.sacredarts.data;

import com.sacredarts.SacredArts;
import com.sacredarts.advancement.Stage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Additive stat-effect stacking across Iron Bodies, techniques, and external sources
 * (potions, beacons, etc.). Vanilla takes the highest amplifier; this sums tiers
 * (e.g. Raindrop Speed III + Enforcer Speed II = Speed V, dropping back to Speed III
 * as soon as the technique ends).
 */
@Mod.EventBusSubscriber(modid = SacredArts.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StatStackHandler {
    private static final String IRON_BODY_KEY = "iron_body";
    private static final String EXTERNAL_KEY = "external";

    private static final Set<MobEffect> STACKABLE_EFFECTS = Set.of(
            MobEffects.MOVEMENT_SPEED,
            MobEffects.DAMAGE_BOOST,
            MobEffects.JUMP,
            MobEffects.DAMAGE_RESISTANCE,
            MobEffects.REGENERATION,
            MobEffects.ABSORPTION,
            MobEffects.DIG_SPEED,
            MobEffects.LUCK
    );

    private record Layer(int tier, long expiryTick, boolean persistent) {}

    private static final Map<UUID, Map<MobEffect, Map<String, Layer>>> LAYERS = new HashMap<>();
    private static final Map<UUID, Set<MobEffect>> MANAGED = new HashMap<>();
    private static boolean applying = false;

    private StatStackHandler() {}

    public static boolean isStackable(MobEffect effect) {
        return STACKABLE_EFFECTS.contains(effect);
    }

    /** Apply or refresh a timed technique stat effect, stacking additively with other sources. */
    public static void addTechniqueEffect(ServerPlayer player, String sourceKey,
                                          MobEffect effect, int seconds, int amplifier) {
        int ticks = Math.max(1, seconds * 20);
        if (!isStackable(effect)) {
            player.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true));
            return;
        }
        long gameTime = player.level().getGameTime();
        Map<MobEffect, Map<String, Layer>> byEffect = LAYERS.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        Map<String, Layer> sources = byEffect.computeIfAbsent(effect, k -> new HashMap<>());
        sources.put("tech:" + sourceKey, new Layer(amplifier + 1, gameTime + ticks, false));
        recomputeEffect(player, effect, sources, gameTime);
    }

    /** Recompute Iron Body contributions and expire finished technique/external layers. */
    public static void tick(ServerPlayer player, ISacredArtist data, long gameTime) {
        UUID id = player.getUUID();
        Map<MobEffect, Map<String, Layer>> byEffect = LAYERS.computeIfAbsent(id, k -> new HashMap<>());

        // Sync Iron Body persistent layers with current Iron Body / Stage / Bloodforged state.
        syncIronBodyLayers(player, data, byEffect, gameTime);

        Iterator<Map.Entry<MobEffect, Map<String, Layer>>> it = byEffect.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<MobEffect, Map<String, Layer>> entry = it.next();
            recomputeEffect(player, entry.getKey(), entry.getValue(), gameTime);
            if (entry.getValue().isEmpty()) {
                it.remove();
            }
        }
    }

    private static void syncIronBodyLayers(ServerPlayer player, ISacredArtist data,
                                           Map<MobEffect, Map<String, Layer>> byEffect, long gameTime) {
        IronBody body = data.getIronBody();
        setPersistentLayer(byEffect, MobEffects.MOVEMENT_SPEED, gameTime, switch (body) {
            case RAINDROP -> 3;   // Speed III
            case PUPPETEERS -> 1; // Speed I
            default -> 0;
        });
        setPersistentLayer(byEffect, MobEffects.JUMP, gameTime,
                body == IronBody.PUPPETEERS ? 2 : 0); // Jump II
        int steelTier = 0;
        if (body == IronBody.STEELBORN) {
            steelTier = switch (data.getStage()) {
                case LOWGOLD, HIGHGOLD -> 2;
                case TRUEGOLD, UNDERLORD -> 3;
                case OVERLORD, ARCHLORD -> 4;
                case SAGE, HERALD, MONARCH -> 5;
                default -> 1;
            };
        }
        setPersistentLayer(byEffect, MobEffects.DAMAGE_BOOST, gameTime, steelTier);
        boolean bloodRegen = body == IronBody.BLOODFORGED
                && player.getHealth() < player.getMaxHealth()
                && data.getMadra() > 0;
        setPersistentLayer(byEffect, MobEffects.REGENERATION, gameTime, bloodRegen ? 2 : 0);
    }

    private static void setPersistentLayer(Map<MobEffect, Map<String, Layer>> byEffect,
                                           MobEffect effect, long gameTime, int tier) {
        if (tier > 0) {
            byEffect.computeIfAbsent(effect, k -> new HashMap<>())
                    .put(IRON_BODY_KEY, new Layer(tier, gameTime + 60, true));
        } else {
            Map<String, Layer> sources = byEffect.get(effect);
            if (sources != null) {
                sources.remove(IRON_BODY_KEY);
            }
        }
    }

    private static void recomputeEffect(ServerPlayer player, MobEffect effect,
                                        Map<String, Layer> sources, long gameTime) {
        sources.entrySet().removeIf(e -> !e.getValue().persistent() && e.getValue().expiryTick() <= gameTime);

        int totalTier = 0;
        int maxDuration = 0;
        for (Layer layer : sources.values()) {
            totalTier += layer.tier();
            int rem = layer.persistent() ? 60 : (int) Math.max(2, layer.expiryTick() - gameTime);
            if (rem > maxDuration) maxDuration = rem;
        }

        Set<MobEffect> managed = MANAGED.computeIfAbsent(player.getUUID(), k -> new HashSet<>());
        MobEffectInstance current = player.getEffect(effect);

        if (totalTier <= 0) {
            if (managed.remove(effect) && current != null) {
                applying = true;
                try {
                    player.removeEffect(effect);
                } finally {
                    applying = false;
                }
            }
            return;
        }

        int desiredAmp = Math.min(127, totalTier - 1);
        int desiredDur = Math.max(2, maxDuration);
        managed.add(effect);

        boolean needsUpdate = current == null
                || current.getAmplifier() != desiredAmp
                || (effect != MobEffects.ABSORPTION
                && (current.getDuration() <= 25 || desiredDur > current.getDuration() + 25));

        if (needsUpdate) {
            applying = true;
            try {
                if (current != null && current.getAmplifier() > desiredAmp) {
                    player.removeEffect(effect);
                }
                player.addEffect(new MobEffectInstance(effect, desiredDur, desiredAmp, false, false, true));
            } finally {
                applying = false;
            }
        }
    }

    /** Capture non-mod beneficial effects (potions, beacons, golden apples) so they stack too. */
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (applying) return;
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.level().isClientSide) return;
        MobEffectInstance inst = event.getEffectInstance();
        MobEffect effect = inst.getEffect();
        if (!isStackable(effect)) return;
        long gameTime = sp.level().getGameTime();
        LAYERS.computeIfAbsent(sp.getUUID(), k -> new HashMap<>())
                .computeIfAbsent(effect, k -> new HashMap<>())
                .put(EXTERNAL_KEY, new Layer(inst.getAmplifier() + 1, gameTime + inst.getDuration(), false));
    }

    /** Clear timed/external layers if cleared externally (e.g. Milk Bucket). */
    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (applying) return;
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.level().isClientSide) return;
        Map<MobEffect, Map<String, Layer>> byEffect = LAYERS.get(sp.getUUID());
        if (byEffect == null) return;
        if (event.getEffect() == null) {
            byEffect.values().forEach(m -> m.entrySet().removeIf(e -> !e.getValue().persistent()));
        } else {
            Map<String, Layer> sources = byEffect.get(event.getEffect());
            if (sources != null) {
                sources.entrySet().removeIf(e -> !e.getValue().persistent());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            UUID id = event.getEntity().getUUID();
            LAYERS.remove(id);
            MANAGED.remove(id);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        LAYERS.remove(id);
        MANAGED.remove(id);
    }
}
