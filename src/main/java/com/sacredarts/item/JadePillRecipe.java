package com.sacredarts.item;

import com.google.gson.JsonObject;
import com.sacredarts.adapter.CoreBridge;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.model.Stage;
import com.sacredarts.core.rules.IronToJade;
import com.sacredarts.data.ModCapabilities;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * TBD (Kaleb to decide): minimal placeholder crafting-table recipe for the Jade Pill
 * pending the Soul Smithing bench, tools, and drudge system.
 *
 * Recipe contents & validation are canon ({@link IronToJade#pillRecipeBlockReason}):
 * 1 Remnant Core (Jade+ stage) + 4 matching/pure Madra Scales + 2 Lime Dye.
 */
public class JadePillRecipe extends CustomRecipe {
    public static final RecipeSerializer<JadePillRecipe> SERIALIZER = new Serializer();

    private static final Field CONTAINER_MENU_FIELD = findField(TransientCraftingContainer.class, "f_39367_", "menu");
    private static final Field CRAFTING_PLAYER_FIELD = findField(CraftingMenu.class, "f_39348_", "player");

    public JadePillRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        Stage coreStage = null;
        int coreCount = 0;
        List<MadraType> scaleTypes = new ArrayList<>();
        int limeDye = 0;

        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) continue;

            if (RemnantCoreHelper.isRemnantCore(stack)) {
                coreCount++;
                coreStage = RemnantCoreHelper.getCoreStage(stack);
            } else if (stack.getItem() instanceof MadraScaleItem) {
                scaleTypes.add(MadraScaleItem.getMadraType(stack));
            } else if (stack.is(Items.LIME_DYE)) {
                limeDye++;
            } else {
                return false;
            }
        }

        if (coreCount != 1 || scaleTypes.size() != IronToJade.PILL_SCALES_REQUIRED
                || limeDye != IronToJade.PILL_LIME_GREEN_DYE_REQUIRED) {
            return false;
        }

        Player crafter = resolveCraftingPlayer(container);
        if (crafter != null) {
            MadraType artistMadra = crafter.getCapability(ModCapabilities.SACRED_ARTIST)
                    .map(CoreBridge::getArtistMadraType)
                    .orElse(MadraType.PURE);
            Optional<String> blocked = IronToJade.pillRecipeBlockReason(coreStage, scaleTypes, artistMadra, limeDye);
            if (blocked.isPresent()) {
                if (!level.isClientSide && crafter instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal(blocked.get()), true);
                }
                return false;
            }
            return true;
        }

        // Fallback if no player context: validate coreStage >= Jade and all non-pure scales agree.
        MadraType inferred = MadraType.PURE;
        for (MadraType t : scaleTypes) {
            if (t != MadraType.PURE) {
                inferred = t;
                break;
            }
        }
        return IronToJade.pillRecipeBlockReason(coreStage, scaleTypes, inferred, limeDye).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        return new ItemStack(ModItems.JADE_PILL.get());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 7;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Nullable
    private static Player resolveCraftingPlayer(CraftingContainer container) {
        Player p = ForgeHooks.getCraftingPlayer();
        if (p != null) return p;
        if (container instanceof TransientCraftingContainer tcc && CONTAINER_MENU_FIELD != null && CRAFTING_PLAYER_FIELD != null) {
            try {
                Object menu = CONTAINER_MENU_FIELD.get(tcc);
                if (menu instanceof CraftingMenu cm) {
                    return (Player) CRAFTING_PLAYER_FIELD.get(cm);
                }
            } catch (IllegalAccessException ignored) {}
        }
        return null;
    }

    @Nullable
    private static Field findField(Class<?> cls, String srg, String moj) {
        try {
            return ObfuscationReflectionHelper.findField(cls, srg);
        } catch (Exception ignored) {
            try {
                Field f = cls.getDeclaredField(moj);
                f.setAccessible(true);
                return f;
            } catch (Exception ignored2) {
                return null;
            }
        }
    }

    public static final class Serializer implements RecipeSerializer<JadePillRecipe> {
        @Override
        public JadePillRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new JadePillRecipe(id, CraftingBookCategory.MISC);
        }

        @Override
        public JadePillRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new JadePillRecipe(id, CraftingBookCategory.MISC);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, JadePillRecipe recipe) {}
    }
}
