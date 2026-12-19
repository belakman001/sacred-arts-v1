package com.sacredarts;

import com.mojang.logging.LogUtils;
import com.sacredarts.adapter.IronToJadeAdapter;
import com.sacredarts.advancement.AdvancementHandler;
import com.sacredarts.advancement.Stage;
import com.sacredarts.aura.AuraHelper;
import com.sacredarts.command.SacredArtsCommand;
import com.sacredarts.config.SacredArtsConfig;
import com.sacredarts.data.IronBody;
import com.sacredarts.data.ModCapabilities;
import com.sacredarts.data.SacredArtistProvider;
import com.sacredarts.entity.ModEntities;
import com.sacredarts.entity.RemnantEntity;
import com.sacredarts.entity.SacredFoxEntity;
import com.sacredarts.entity.SandviperEntity;
import com.sacredarts.item.GuideBook;
import com.sacredarts.item.JadePillRecipe;
import com.sacredarts.item.ModItems;
import com.sacredarts.network.ModNetwork;
import com.sacredarts.worldgen.ShrineBookshelfProcessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

/**
 * Sacred Arts — a Cradle-inspired cultivation mod.
 */
@Mod(SacredArts.MODID)
public class SacredArts {
    public static final String MODID = "sacredarts";
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = ModItems.ITEMS;
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MODID);
    public static final RegistryObject<RecipeSerializer<JadePillRecipe>> JADE_PILL_RECIPE =
            RECIPE_SERIALIZERS.register("jade_pill", () -> JadePillRecipe.SERIALIZER);

    public static final RegistryObject<CreativeModeTab> SACRED_ARTS_TAB =
            CREATIVE_MODE_TABS.register("sacred_arts", () -> CreativeModeTab.builder()
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> new ItemStack(ModItems.FOUNDATION_MANUAL.get()))
                    .title(Component.translatable("itemGroup.sacredarts"))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.FOUNDATION_MANUAL.get());
                        output.accept(ModItems.REMNANT_CORE.get());
                        output.accept(ModItems.REMNANT_CORE_BLACK.get());
                        output.accept(ModItems.REMNANT_CORE_GOLD.get());
                        output.accept(ModItems.REMNANT_CORE_RED.get());
                        output.accept(ModItems.REMNANT_CORE_BLUE.get());
                        output.accept(ModItems.REMNANT_CORE_LIGHT_GREEN.get());
                        output.accept(ModItems.MADRA_PILL.get());
                        output.accept(ModItems.JADE_PILL.get());
                        output.accept(ModItems.MADRA_SCALE.get());
                        output.accept(ModItems.AURA_VIAL.get());
                        output.accept(ModItems.FILLED_AURA_VIAL.get());
                        output.accept(ModItems.BLOOD_VIAL.get());
                        output.accept(ModItems.CHANNEL_ELIXIR.get());
                        output.accept(ModItems.SACRED_FOX_SPAWN_EGG.get());
                        output.accept(ModItems.SANDVIPER_SPAWN_EGG.get());
                    })
                    .build());

    public SacredArts(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ModEntities.TYPES.register(modEventBus);
        ShrineBookshelfProcessor.TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);

        ModNetwork.register();
        context.registerConfig(ModConfig.Type.COMMON, SacredArtsConfig.SPEC);
        modEventBus.addListener(this::onRegisterAttributes);
        modEventBus.addListener(this::onCommonSetup);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.addGenericListener(Entity.class, this::onAttachCapabilities);

        LOGGER.info("Sacred Arts stirs. The Way opens.");
    }

    private void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SACRED_FOX.get(), SacredFoxEntity.createAttributes().build());
        event.put(ModEntities.SANDVIPER.get(), SandviperEntity.createAttributes().build());
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> SpawnPlacements.register(
                ModEntities.SANDVIPER.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SandviperEntity::checkSandviperSpawnRules));
    }

    private void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) return;
        SacredArtistProvider provider = new SacredArtistProvider();
        event.addCapability(new ResourceLocation(MODID, "sacred_artist"), provider);
        event.addListener(provider::invalidate);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (event.player instanceof ServerPlayer sp) {
            sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                if (data.isEnrolled()) {
                    AdvancementHandler.tick(sp, data);
                }
            });
        }
    }

    /** Mountainroot Iron Body: full knockback immunity. */
    @SubscribeEvent
    public void onLivingKnockBack(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
            if (data.getIronBody() == IronBody.MOUNTAINROOT || data.getOakheartRootTicks() > 0) {
                event.setCanceled(true);
            }
        });
    }

    /** Skyhunter Iron Body forging: eat 5 golden carrots while cycling at Copper level 10. */
    @SubscribeEvent
    public void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!event.getItem().is(Items.GOLDEN_CARROT)) return;
        sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
            if (data.getStage() == Stage.COPPER
                    && data.getLevel() >= Stage.COPPER.getMaxLevel()
                    && data.getIronBody() == IronBody.NONE
                    && data.isCycling()) {
                int count = data.getSkyhunterCarrots() + 1;
                data.setSkyhunterCarrots(count);
                sp.displayClientMessage(Component.translatable(
                        "message.sacredarts.forging_count",
                        IronBody.SKYHUNTER.getDisplayName(), count, AdvancementHandler.SKYHUNTER_TARGET), true);
                ModNetwork.syncPlayer(sp);
                if (count >= AdvancementHandler.SKYHUNTER_TARGET) {
                    AdvancementHandler.completeIronAdvancement(sp, data, IronBody.SKYHUNTER);
                }
            }
        });
    }

    /** Mountainroot Iron Body forging: mine 15 iron ore while cycling at Copper level 10. */
    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer sp)) return;
        var state = event.getState();
        if (!state.is(Blocks.IRON_ORE) && !state.is(Blocks.DEEPSLATE_IRON_ORE)
                && !state.is(Tags.Blocks.ORES_IRON)) return;
        sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
            if (data.getStage() == Stage.COPPER
                    && data.getLevel() >= Stage.COPPER.getMaxLevel()
                    && data.getIronBody() == IronBody.NONE
                    && data.isCycling()) {
                int count = data.getMountainrootMined() + 1;
                data.setMountainrootMined(count);
                sp.displayClientMessage(Component.translatable(
                        "message.sacredarts.forging_count",
                        IronBody.MOUNTAINROOT.getDisplayName(), count, AdvancementHandler.MOUNTAINROOT_TARGET), true);
                ModNetwork.syncPlayer(sp);
                if (count >= AdvancementHandler.MOUNTAINROOT_TARGET) {
                    AdvancementHandler.completeIronAdvancement(sp, data, IronBody.MOUNTAINROOT);
                }
            }
        });
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead instanceof SacredFoxEntity fox && dead.level() instanceof ServerLevel serverLevel) {
            IronToJadeAdapter.handleFoxDeath(serverLevel.getServer(), fox);
        }
        if (dead instanceof Enemy
                && dead.level() instanceof ServerLevel serverLevel
                && dead.getRandom().nextFloat() < 0.4f) {
            RemnantEntity.spawnFor(serverLevel, dead);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer sp && dead instanceof Enemy) {
            sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                if (!data.isEnrolled()) return;
                data.addKill();
                if (data.hasPath()) {
                    data.addMastery(SacredArtsConfig.MASTERY_PER_KILL.get());
                }
            });
        }
    }

    /** Right-clicking the Guide Book cancels vanilla book opening; client opens GuideBookScreen. */
    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!GuideBook.isGuideBook(event.getItemStack())) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
    }

    /**
     * Stage, level, Path, Iron Body, madra, mastery, etc. are preserved across death and End-portal clone.
     * reviveCaps + SacredArtistProvider lazy re-wrap ensures oldData is always readable.
     */
    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        try {
            event.getOriginal().getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(oldData ->
                    event.getEntity().getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(newData -> {
                        newData.deserializeNBT(oldData.serializeNBT());
                        if (event.isWasDeath()) {
                            newData.setSandviperVenom(false);
                            newData.setBloodforgedReady(false);
                            newData.setBloodforgedTicks(0);
                            newData.setSteelbornReady(false);
                            newData.setSteelbornTicks(0);
                            newData.setRitualProgress(0f);
                            newData.setStrikerChargeTicks(0);
                            newData.setFistChargeTicks(0);
                            newData.setCloakTicks(0);
                            newData.setSwordGlintTicks(0);
                            newData.setSwordAuraTicks(0);
                            newData.setArmorTicks(0);
                            newData.setSilenceTicks(0);
                            newData.setTechniqueCastLockTicks(0);
                        }
                        if (event.getEntity() instanceof ServerPlayer sp) {
                            AdvancementHandler.applyIronBodyAttributes(sp, newData);
                        }
                    }));
        } finally {
            event.getOriginal().invalidateCaps();
        }
    }

    /** Sync client HUD/data immediately on respawn and dimension travel. */
    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data ->
                    AdvancementHandler.applyIronBodyAttributes(sp, data));
            ModNetwork.syncPlayer(sp);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ModNetwork.syncPlayer(sp);
        }
    }

    /** Push fresh state to the client on login and ensure attributes match. */
    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data ->
                    AdvancementHandler.applyIronBodyAttributes(sp, data));
            ModNetwork.syncPlayer(sp);
            GuideBook.giveIfFirstLogin(sp);
        }
    }

    /** An explosion flares Destruction aura at the site, lingering 10 seconds. */
    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().isClientSide()) return;
        AuraHelper.recordExplosion(event.getLevel(), event.getExplosion().getPosition());
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        SacredArtsCommand.register(event.getDispatcher());
    }
}
