package com.sacredarts.item;

import com.sacredarts.adapter.CoreBridge;
import com.sacredarts.advancement.Stage;
import com.sacredarts.core.model.MadraType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Adapter plumbing for Remnant Core items (both {@code remnant_core} and the 5 colored
 * Soul Smithing binding cores): stores the Remnant's {@link Stage} and {@link MadraType}
 * in NBT so {@code IronToJade.pillRecipeBlockReason} can validate Jade-or-higher bindings.
 *
 * Note: existing Remnant Core items in pre-v0.15.2 worlds do not carry this tag, so
 * {@link #getStage(ItemStack)} returns {@code null} for them.
 */
public final class RemnantCoreHelper {
    public static final String TAG_STAGE = "RemnantStage";
    public static final String TAG_MADRA_TYPE = "MadraType";

    private RemnantCoreHelper() {}

    public static boolean isRemnantCore(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item == ModItems.REMNANT_CORE.get()
                || item == ModItems.REMNANT_CORE_BLACK.get()
                || item == ModItems.REMNANT_CORE_GOLD.get()
                || item == ModItems.REMNANT_CORE_RED.get()
                || item == ModItems.REMNANT_CORE_BLUE.get()
                || item == ModItems.REMNANT_CORE_LIGHT_GREEN.get();
    }

    public static ItemStack withStage(ItemStack stack, Stage stage, @Nullable MadraType madraType) {
        CompoundTag tag = stack.getOrCreateTag();
        if (stage != null) {
            tag.putString(TAG_STAGE, stage.getId());
        }
        if (madraType != null) {
            tag.putString(TAG_MADRA_TYPE, madraType.getId());
        }
        return stack;
    }

    @Nullable
    public static com.sacredarts.core.model.Stage getCoreStage(ItemStack stack) {
        if (!isRemnantCore(stack)) return null;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_STAGE)) {
            return null;
        }
        return com.sacredarts.core.model.Stage.byId(tag.getString(TAG_STAGE));
    }

    @Nullable
    public static MadraType getMadraType(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_MADRA_TYPE)) return null;
        return CoreBridge.madraTypeById(tag.getString(TAG_MADRA_TYPE));
    }

    public static Item itemForMadraType(@Nullable MadraType type) {
        if (type == null) return ModItems.REMNANT_CORE.get();
        return switch (type) {
            case BLACK_FLAME -> ModItems.REMNANT_CORE_BLACK.get();
            case WHITE_FOX -> ModItems.REMNANT_CORE_GOLD.get();
            case SANDVIPER -> ModItems.REMNANT_CORE_LIGHT_GREEN.get();
            case ENDLESS_SWORD, FROZEN_BLADE, RAGING_SKY -> ModItems.REMNANT_CORE_BLUE.get();
            default -> ModItems.REMNANT_CORE.get();
        };
    }
}
