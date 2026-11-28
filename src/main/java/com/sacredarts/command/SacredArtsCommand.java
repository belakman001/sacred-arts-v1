package com.sacredarts.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sacredarts.SacredArts;
import com.sacredarts.advancement.AdvancementHandler;
import com.sacredarts.advancement.Stage;
import com.sacredarts.data.IronBody;
import com.sacredarts.data.ModCapabilities;
import com.sacredarts.network.ModNetwork;
import com.sacredarts.path.Path;
import com.sacredarts.worldgen.ShrineBookshelfProcessor;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.util.Arrays;

/**
 * Debug/utility commands.
 * /sacredarts status — print capability state (diagnoses "nothing happens" reports).
 * /sacredarts enroll <path> — force-enroll (playtest fallback).
 */
public class SacredArtsCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sacredarts")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    player.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                        player.sendSystemMessage(Component.literal(
                                "[SacredArts] hasPath=" + data.hasPath()
                                        + " path=" + data.getPath().getId()
                                        + " stage=" + data.getStage().getId()
                                        + " level=" + data.getLevel() + "/" + data.getStage().getMaxLevel()
                                        + " madra=" + (int) data.getMadra() + "/" + (int) data.getMaxMadra()
                                        + " mastery=" + data.getMastery()
                                        + " ironBody=" + data.getIronBody().getId()));
                    });
                    return 1;
                }))
                .then(Commands.literal("enroll")
                        .then(Commands.argument("path", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(Path.values()).map(Path::getId), b))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String id = StringArgumentType.getString(ctx, "path");
                                    player.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                                        data.enroll(Path.byId(id));
                                        ModNetwork.syncPlayer(player);
                                        player.sendSystemMessage(Component.translatable(
                                                "message.sacredarts.enrolled", data.getPath().getDisplayName()));
                                    });
                                    return 1;
                                })))
                .then(Commands.literal("setlevel")
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 100))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int lvl = IntegerArgumentType.getInteger(ctx, "level");
                                    player.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                                        data.setLevel(lvl);
                                        ModNetwork.syncPlayer(player);
                                        player.sendSystemMessage(Component.literal(
                                                "[SacredArts] Level set to " + data.getLevel()));
                                    });
                                    return 1;
                                })))
                .then(Commands.literal("setstage")
                        .then(Commands.argument("stage", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(Stage.values()).map(Stage::getId), b))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String id = StringArgumentType.getString(ctx, "stage");
                                    player.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                                        Stage s = Stage.byId(id);
                                        data.setStage(s);
                                        if (data.getLevel() > s.getMaxLevel()) {
                                            data.setLevel(s.getMaxLevel());
                                        }
                                        data.setMadra(data.getMaxMadra());
                                        ModNetwork.syncPlayer(player);
                                        player.sendSystemMessage(Component.translatable(
                                                "message.sacredarts.stage_up", s.getDisplayName()));
                                    });
                                    return 1;
                                })))
                .then(Commands.literal("setbody")
                        .then(Commands.argument("body", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(IronBody.values()).map(IronBody::getId), b))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String id = StringArgumentType.getString(ctx, "body");
                                    player.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data -> {
                                        IronBody body = IronBody.byId(id);
                                        data.setIronBody(body);
                                        AdvancementHandler.applyIronBodyAttributes(player, data);
                                        ModNetwork.syncPlayer(player);
                                        player.sendSystemMessage(Component.literal(
                                                "[SacredArts] Iron Body set to " + body.getId()));
                                    });
                                    return 1;
                                })))
                .then(Commands.literal("shrine").executes(ctx -> {
                    // Debug: drop the Abandoned Shrine right where you stand, so
                    // you can see it without hunting for a worldgen spawn.
                    // It lands on the ground (OCEAN_FLOOR heightmap, the same
                    // ground the worldgen shrine sits on), not at your altitude
                    // — placing it at y=99 while flying left a shrine floating
                    // in the sky that was easy to miss.
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ServerLevel level = player.serverLevel();
                    var template = level.getStructureManager()
                            .get(new ResourceLocation(SacredArts.MODID, "abandoned_shrine"));
                    if (template.isEmpty()) {
                        player.sendSystemMessage(Component.literal(
                                "[SacredArts] Shrine template not found."));
                        return 0;
                    }
                    BlockPos feet = player.blockPosition();
                    BlockPos pos = level.getHeightmapPos(
                            net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, feet);
                    boolean ok = template.get().placeInWorld(level, pos, pos,
                            new StructurePlaceSettings().addProcessor(new ShrineBookshelfProcessor()),
                            player.getRandom(), 2);
                    if (!ok) {
                        player.sendSystemMessage(Component.literal(
                                "[SacredArts] Shrine placement failed."));
                        return 0;
                    }
                    // Prove the blocks are really there: count the solid blocks
                    // in the 7x8x8 region we just placed (the template holds 98).
                    // Then drop the player on the ground just outside the shrine
                    // so there's no hunting — if the count is ~98 and he still
                    // can't see it, the placement itself is broken, not his eyes.
                    var size = template.get().getSize();
                    int solid = 0;
                    for (int dx = 0; dx < size.getX(); dx++) {
                        for (int dy = 0; dy < size.getY(); dy++) {
                            for (int dz = 0; dz < size.getZ(); dz++) {
                                if (!level.getBlockState(pos.offset(dx, dy, dz)).isAir()) {
                                    solid++;
                                }
                            }
                        }
                    }
                    BlockPos view = level.getHeightmapPos(
                            net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG,
                            pos.offset(-3, 0, -3));
                    player.teleportTo(view.getX() + 0.5, view.getY() + 1, view.getZ() + 0.5);
                    player.sendSystemMessage(Component.literal(
                            "[SacredArts] Shrine placed at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()
                                    + " — " + solid + " solid blocks in place. You're standing just outside it."));
                    return 1;
                })));
    }
}
