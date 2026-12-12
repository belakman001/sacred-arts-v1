package com.sacredarts.item;

import com.sacredarts.adapter.IronToJadeAdapter;
import com.sacredarts.data.ModCapabilities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Jade Pill: advances an Iron artist to Jade (stage only, not level) if they
 * internal-cycle for 20 seconds within its 1-minute window.
 */
public class JadePillItem extends Item {
    public JadePillItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Iron -> Jade shortcut: internal-cycle 20s within 1 minute.")
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("Warning: Basic Iron Body advances stuck with Basic (Truegold cap).")
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data ->
                    IronToJadeAdapter.tryTakePill(sp, data, stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
