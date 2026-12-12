package com.sacredarts.item;

import com.sacredarts.adapter.CoreBridge;
import com.sacredarts.adapter.ScaleAdapter;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.rules.ScaleDrops;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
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
 * Physical compressed madra scale (LOW or HIGH grade), typed by {@link MadraType}.
 * Shift+right-click provides a minimal placeholder 100:1 exchange pending the villager economy.
 */
public class MadraScaleItem extends Item {
    private static final String TAG_MADRA_TYPE = "MadraType";
    private static final String TAG_GRADE = "ScaleGrade";

    public MadraScaleItem() {
        super(new Item.Properties().stacksTo(64));
    }

    public static ItemStack create(MadraType type, ScaleDrops.Grade grade, int count) {
        ItemStack stack = new ItemStack(ModItems.MADRA_SCALE.get(), Math.max(1, count));
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_MADRA_TYPE, (type == null ? MadraType.PURE : type).getId());
        tag.putString(TAG_GRADE, (grade == null ? ScaleDrops.Grade.LOW : grade).name());
        return stack;
    }

    public static MadraType getMadraType(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_MADRA_TYPE)) return MadraType.PURE;
        return CoreBridge.madraTypeById(tag.getString(TAG_MADRA_TYPE));
    }

    public static ScaleDrops.Grade getGrade(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_GRADE)) return ScaleDrops.Grade.LOW;
        try {
            return ScaleDrops.Grade.valueOf(tag.getString(TAG_GRADE));
        } catch (IllegalArgumentException e) {
            return ScaleDrops.Grade.LOW;
        }
    }

    public static int getColor(MadraType type) {
        return switch (type) {
            case PURE -> 0xE0F2FE;
            case BLACK_FLAME -> 0xEA580C;
            case ENDLESS_SWORD -> 0xCBD5E1;
            case WHITE_FOX -> 0xF472B6;
            case SANDVIPER -> 0x22C55E;
            case STEEL_GUARDIAN -> 0x94A3B8;
            case RAGING_SKY -> 0x38BDF8;
            case GRASPING_SKY -> 0x34D399;
            case FROZEN_BLADE -> 0x7DD3FC;
            case MOUNTAINS_HEART -> 0xD97706;
        };
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getGrade(stack) == ScaleDrops.Grade.HIGH;
    }

    @Override
    public Component getName(ItemStack stack) {
        ScaleDrops.Grade grade = getGrade(stack);
        MadraType type = getMadraType(stack);
        String gradeLabel = grade == ScaleDrops.Grade.HIGH ? "High-Grade" : "Low-Grade";
        return Component.literal(gradeLabel + " " + CoreBridge.madraTypeDisplayName(type) + " Madra Scale");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ScaleDrops.Grade grade = getGrade(stack);
        MadraType type = getMadraType(stack);
        tooltip.add(Component.literal("Type: " + CoreBridge.madraTypeDisplayName(type)
                + (type == MadraType.PURE ? " (universal for Jade Pill)" : ""))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(grade == ScaleDrops.Grade.HIGH
                        ? "Sneak + Right-Click: exchange 1 -> 100 Low-Grade (TBD placeholder)"
                        : "Sneak + Right-Click: exchange 100 -> 1 High-Grade (TBD placeholder)")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        // TBD (Kaleb to decide): placeholder shift+right-click 100:1 scale exchange pending villager economy.
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            ScaleDrops.Grade grade = getGrade(stack);
            MadraType type = getMadraType(stack);
            if (grade == ScaleDrops.Grade.HIGH) {
                ScaleAdapter.exchangeHighToLow(sp, stack);
            } else {
                ScaleAdapter.exchangeLowToHigh(sp, type);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
