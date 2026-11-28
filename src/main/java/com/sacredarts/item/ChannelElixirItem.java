package com.sacredarts.item;

import com.sacredarts.data.ModCapabilities;
import com.sacredarts.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Channel Elixir: mends shattered madra channels and clears channel strain instantly.
 */
public class ChannelElixirItem extends Item {
    public ChannelElixirItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                if (!data.isChannelsBroken() && data.getChannelStrain() <= 0.0) {
                    sp.displayClientMessage(Component.translatable("message.sacredarts.channels_healthy"), true);
                    return;
                }
                data.setChannelsBroken(false);
                data.setChannelStrain(0.0);
                data.setChannelHealCycleTicks(0);
                data.clearRecentCasts();
                stack.shrink(1);
                sp.getCooldowns().addCooldown(this, 40);
                level.playSound(null, sp.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0f, 1.3f);
                Vec3 p = sp.position().add(0, 1.0, 0);
                sp.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        p.x, p.y, p.z, 18, 0.45, 0.6, 0.45, 0.05);
                sp.displayClientMessage(Component.translatable("message.sacredarts.channels_healed"), false);
                ModNetwork.syncPlayer(sp);
            });
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
