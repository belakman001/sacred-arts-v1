package com.sacredarts.item;

import com.sacredarts.SacredArts;
import com.sacredarts.entity.ModEntities;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SacredArts.MODID);

    public static final RegistryObject<Item> FOUNDATION_MANUAL =
            ITEMS.register("foundation_manual", FoundationManualItem::new);
    public static final RegistryObject<Item> REMNANT_CORE =
            ITEMS.register("remnant_core", RemnantCoreItem::new);
    public static final RegistryObject<Item> MADRA_PILL =
            ITEMS.register("madra_pill", MadraPillItem::new);
    public static final RegistryObject<Item> JADE_PILL =
            ITEMS.register("jade_pill", JadePillItem::new);
    public static final RegistryObject<Item> MADRA_SCALE =
            ITEMS.register("madra_scale", MadraScaleItem::new);
    public static final RegistryObject<Item> AURA_VIAL =
            ITEMS.register("aura_vial", AuraVialItem::new);
    public static final RegistryObject<Item> FILLED_AURA_VIAL =
            ITEMS.register("filled_aura_vial", FilledAuraVialItem::new);
    public static final RegistryObject<Item> BLOOD_VIAL =
            ITEMS.register("blood_vial", BloodVialItem::new);
    public static final RegistryObject<Item> CHANNEL_ELIXIR =
            ITEMS.register("channel_elixir", ChannelElixirItem::new);

    // Colored Remnant Cores (Sav's art) — Soul Smithing bindings.
    public static final RegistryObject<Item> REMNANT_CORE_BLACK =
            ITEMS.register("remnant_core_black", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> REMNANT_CORE_GOLD =
            ITEMS.register("remnant_core_gold", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> REMNANT_CORE_RED =
            ITEMS.register("remnant_core_red", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> REMNANT_CORE_BLUE =
            ITEMS.register("remnant_core_blue", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> REMNANT_CORE_LIGHT_GREEN =
            ITEMS.register("remnant_core_light_green", () -> new Item(new Item.Properties()));

    /**
     * Sacred Fox spawn egg — white with purple spots, matching Kaleb's fox.
     */
    public static final RegistryObject<Item> SACRED_FOX_SPAWN_EGG =
            ITEMS.register("sacred_fox_spawn_egg", () -> new ForgeSpawnEggItem(
                    ModEntities.SACRED_FOX, 0xF5F5F5, 0x966EB0, new Item.Properties()));

    public static final RegistryObject<Item> SANDVIPER_SPAWN_EGG =
            ITEMS.register("sandviper_spawn_egg", () -> new ForgeSpawnEggItem(
                    ModEntities.SANDVIPER, 0xCEB27A, 0xB4232D, new Item.Properties()));
}
