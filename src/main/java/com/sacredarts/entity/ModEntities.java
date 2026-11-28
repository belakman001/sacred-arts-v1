package com.sacredarts.entity;

import com.sacredarts.SacredArts;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SacredArts.MODID);

    public static final RegistryObject<EntityType<ForgedWispEntity>> FORGED_WISP =
            TYPES.register("forged_wisp", () -> EntityType.Builder
                    .<ForgedWispEntity>of(ForgedWispEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("forged_wisp"));

    public static final RegistryObject<EntityType<FireFistEntity>> FIRE_FIST =
            TYPES.register("fire_fist", () -> EntityType.Builder
                    .<FireFistEntity>of(FireFistEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("fire_fist"));

    public static final RegistryObject<EntityType<BladeProjectileEntity>> BLADE =
            TYPES.register("blade", () -> EntityType.Builder
                    .<BladeProjectileEntity>of(BladeProjectileEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("blade"));

    public static final RegistryObject<EntityType<NeedleProjectileEntity>> NEEDLE =
            TYPES.register("needle", () -> EntityType.Builder
                    .<NeedleProjectileEntity>of(NeedleProjectileEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("needle"));

    public static final RegistryObject<EntityType<RemnantEntity>> REMNANT =
            TYPES.register("remnant", () -> EntityType.Builder
                    .<RemnantEntity>of(RemnantEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("remnant"));

    /** The Sacred White Fox: Kaleb's Blockbench model, white with purple markings, three tails. */
    public static final RegistryObject<EntityType<SacredFoxEntity>> SACRED_FOX =
            TYPES.register("sacred_fox", () -> EntityType.Builder
                    .<SacredFoxEntity>of(SacredFoxEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.7F)
                    .clientTrackingRange(10)
                    .build("sacred_fox"));

    public static final RegistryObject<EntityType<SandviperEntity>> SANDVIPER =
            TYPES.register("sandviper", () -> EntityType.Builder
                    .<SandviperEntity>of(SandviperEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.35F)
                    .clientTrackingRange(8)
                    .build("sandviper"));
}
