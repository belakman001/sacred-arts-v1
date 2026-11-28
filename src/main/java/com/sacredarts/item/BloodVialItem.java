package com.sacredarts.item;

import com.sacredarts.advancement.Stage;
import com.sacredarts.data.IronBody;
import com.sacredarts.data.ModCapabilities;
import com.sacredarts.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Sandviper Blood Vial: dropped by Sandvipers. For a max-level Copper artist
 * afflicted with Sandviper venom, drinking it drops you to half a heart instead
 * of killing you; cycle for 10 seconds to forge the Bloodforged Iron Body.
 */
public class BloodVialItem extends Item {
    public BloodVialItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                if (data.getStage() == Stage.COPPER
                        && data.getLevel() >= Stage.COPPER.getMaxLevel()
                        && data.getIronBody() == IronBody.NONE
                        && data.hasSandviperVenom()) {
                    if (sp.getHealth() > 1.0f) {
                        sp.setHealth(1.0f);
                    }
                    data.setBloodforgedReady(true);
                    data.setBloodforgedTicks(0);
                    stack.shrink(1);
                    level.playSound(null, sp.blockPosition(),
                            SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0f, 0.85f);
                    sp.displayClientMessage(
                            Component.translatable("message.sacredarts.bloodforged_ready"), false);
                    ModNetwork.syncPlayer(sp);
                } else {
                    sp.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                    stack.shrink(1);
                    level.playSound(null, sp.blockPosition(),
                            SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0f, 0.9f);
                    sp.displayClientMessage(
                            Component.translatable("message.sacredarts.blood_vial_unused"), true);
                }
            });
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
