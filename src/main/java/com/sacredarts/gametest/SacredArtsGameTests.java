package com.sacredarts.gametest;

import com.mojang.authlib.GameProfile;
import com.sacredarts.SacredArts;
import com.sacredarts.advancement.AdvancementHandler;
import com.sacredarts.advancement.Stage;
import com.sacredarts.data.ISacredArtist;
import com.sacredarts.data.IronBody;
import com.sacredarts.data.ModCapabilities;
import com.sacredarts.data.SacredArtistProvider;
import com.sacredarts.data.StatStackHandler;
import com.sacredarts.path.Path;
import com.sacredarts.technique.TechniqueHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import javax.annotation.Nullable;
import java.util.UUID;

@GameTestHolder(SacredArts.MODID)
@PrefixGameTestTemplate(false)
@Mod.EventBusSubscriber(modid = SacredArts.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class SacredArtsGameTests {

    @SubscribeEvent
    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(SacredArtsGameTests.class);
    }

    private static ServerPlayer createTestPlayer(MinecraftServer server, ServerLevel level, String name) {
        ServerPlayer player = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), name));
        player.connection = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player) {
            @Override
            public void send(Packet<?> packet) {}

            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener) {}
        };
        return player;
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testDeathPersistsCopperWithPath(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer oldPlayer = createTestPlayer(server, level, "DeathOld");
        ServerPlayer newPlayer = createTestPlayer(server, level, "DeathNew");

        ISacredArtist oldCap = oldPlayer.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("oldPlayer missing capability"));
        oldCap.setStage(Stage.COPPER);
        oldCap.setLevel(7);
        oldCap.setHasPath(true);
        oldCap.setPath(Path.BLACK_FLAME);
        oldCap.setMastery(42);
        oldCap.setIronBody(IronBody.RAINDROP);
        oldCap.setBonusMaxMadra(12.0);
        oldCap.setMadra(35.0);
        oldCap.addCycledOnly(1234.0);
        oldCap.setAura(50.0);
        oldCap.setCopperSightEnabled(true);
        oldCap.setGoldsign(true);
        oldCap.addKill();

        // Simulate death invalidating capabilities on the old player entity.
        oldPlayer.invalidateCaps();
        helper.assertTrue(!oldPlayer.getCapability(ModCapabilities.SACRED_ARTIST).isPresent(),
                "Capability should be invalid after invalidateCaps()");

        // Fire PlayerEvent.Clone(wasDeath = true) just as Forge does on respawn.
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(newPlayer, oldPlayer, true));

        ISacredArtist newCap = newPlayer.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("newPlayer missing capability"));
        helper.assertTrue(newCap.getStage() == Stage.COPPER, "Stage did not persist: " + newCap.getStage());
        helper.assertTrue(newCap.getLevel() == 7, "Level did not persist: " + newCap.getLevel());
        helper.assertTrue(newCap.hasPath(), "hasPath did not persist");
        helper.assertTrue(newCap.getPath() == Path.BLACK_FLAME, "Path did not persist: " + newCap.getPath());
        helper.assertTrue(newCap.getMastery() == 42, "Mastery did not persist: " + newCap.getMastery());
        helper.assertTrue(newCap.getIronBody() == IronBody.RAINDROP, "IronBody did not persist");
        helper.assertTrue(Math.abs(newCap.getBonusMaxMadra() - 12.0) < 0.01, "BonusMaxMadra did not persist");
        helper.assertTrue(Math.abs(newCap.getMadra() - 35.0) < 0.01, "Madra did not persist: " + newCap.getMadra());
        helper.assertTrue(Math.abs(newCap.getAura() - 50.0) < 0.01, "Aura did not persist");
        helper.assertTrue(newCap.isCopperSightEnabled(), "CopperSight did not persist");
        helper.assertTrue(newCap.hasGoldsign(), "Goldsign did not persist");
        helper.assertTrue(newCap.getKills() == 1, "Kills did not persist");

        // Verify disk serialization round-trip via SacredArtistProvider (ICapabilitySerializable).
        SacredArtistProvider provider = new SacredArtistProvider();
        provider.deserializeNBT(newCap.serializeNBT());
        CompoundTag saved = provider.serializeNBT();
        SacredArtistProvider reloaded = new SacredArtistProvider();
        reloaded.deserializeNBT(saved);
        ISacredArtist reloadedCap = reloaded.getCapability(ModCapabilities.SACRED_ARTIST, null)
                .orElseThrow(() -> new AssertionError("reloaded provider missing capability"));
        helper.assertTrue(reloadedCap.getStage() == Stage.COPPER && reloadedCap.getLevel() == 7
                && reloadedCap.hasPath() && reloadedCap.getPath() == Path.BLACK_FLAME,
                "Provider NBT round-trip failed");

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testCommandIsolationAndOpPermission(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "CmdTester");

        // Non-OP source (permission 0) must fail.
        CommandSourceStack nonOp = player.createCommandSourceStack().withPermission(0);
        int nonOpResult = server.getCommands().performPrefixedCommand(nonOp, "sacredarts status");
        helper.assertTrue(nonOpResult == 0, "Non-OP should not be permitted to run /sacredarts");

        CommandSourceStack op = player.createCommandSourceStack().withPermission(2);
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));
        cap.setStage(Stage.COPPER);
        cap.setLevel(8);
        cap.setHasPath(true);
        cap.setPath(Path.ENDLESS_SWORD);
        cap.setMastery(33);
        cap.setIronBody(IronBody.STEELBORN);
        cap.setMadra(25.0);

        // setstage must change ONLY stage.
        server.getCommands().performPrefixedCommand(op, "sacredarts setstage jade");
        helper.assertTrue(cap.getStage() == Stage.JADE, "setstage failed");
        helper.assertTrue(cap.getLevel() == 8, "setstage changed level");
        helper.assertTrue(cap.getPath() == Path.ENDLESS_SWORD, "setstage changed path");
        helper.assertTrue(cap.getIronBody() == IronBody.STEELBORN, "setstage changed ironBody");
        helper.assertTrue(Math.abs(cap.getMadra() - 25.0) < 0.01, "setstage changed madra");

        // setlevel must change ONLY level.
        server.getCommands().performPrefixedCommand(op, "sacredarts setlevel 15");
        helper.assertTrue(cap.getLevel() == 15, "setlevel failed");
        helper.assertTrue(cap.getStage() == Stage.JADE, "setlevel changed stage");
        helper.assertTrue(cap.getPath() == Path.ENDLESS_SWORD, "setlevel changed path");
        helper.assertTrue(cap.getIronBody() == IronBody.STEELBORN, "setlevel changed ironBody");
        helper.assertTrue(Math.abs(cap.getMadra() - 25.0) < 0.01, "setlevel changed madra");

        // enroll must change ONLY path.
        server.getCommands().performPrefixedCommand(op, "sacredarts enroll white_fox");
        helper.assertTrue(cap.hasPath() && cap.getPath() == Path.WHITE_FOX, "enroll failed");
        helper.assertTrue(cap.getStage() == Stage.JADE, "enroll changed stage");
        helper.assertTrue(cap.getLevel() == 15, "enroll changed level");
        helper.assertTrue(cap.getMastery() == 33, "enroll changed mastery");
        helper.assertTrue(cap.getIronBody() == IronBody.STEELBORN, "enroll changed ironBody");
        helper.assertTrue(Math.abs(cap.getMadra() - 25.0) < 0.01, "enroll changed madra");

        // setbody must change ONLY ironBody.
        server.getCommands().performPrefixedCommand(op, "sacredarts setbody raindrop");
        helper.assertTrue(cap.getIronBody() == IronBody.RAINDROP, "setbody failed");
        helper.assertTrue(cap.getStage() == Stage.JADE, "setbody changed stage");
        helper.assertTrue(cap.getLevel() == 15, "setbody changed level");
        helper.assertTrue(cap.getPath() == Path.WHITE_FOX, "setbody changed path");
        helper.assertTrue(Math.abs(cap.getMadra() - 25.0) < 0.01, "setbody changed madra");

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testStatStackingAndTechniqueNoLevel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "StackTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        // Check max madra grows with level.
        cap.setStage(Stage.COPPER);
        cap.setLevel(1);
        double lv1Max = cap.getMaxMadra();
        cap.setLevel(5);
        double lv5Max = cap.getMaxMadra();
        helper.assertTrue(lv5Max > lv1Max, "Max madra should grow with level");

        // Casting techniques must NOT increase level or levelXp.
        cap.setHasPath(true);
        cap.setPath(Path.BLACK_FLAME);
        cap.setMadra(cap.getMaxMadra());
        int beforeLv = cap.getLevel();
        int beforeXp = cap.getLevelXp();
        int beforeMastery = cap.getMastery();
        TechniqueHandler.castSlot(player, 1, false); // Burning Cloak (Speed II)
        helper.assertTrue(cap.getLevel() == beforeLv && cap.getLevelXp() == beforeXp,
                "Technique cast should not add level XP");
        helper.assertTrue(cap.getMastery() > beforeMastery,
                "Technique cast should add mastery");

        // Raindrop Speed III (amp 2) + Burning Cloak Speed II (amp 1) = Speed V (amp 4).
        cap.setIronBody(IronBody.RAINDROP);
        long t = level.getGameTime();
        StatStackHandler.tick(player, cap, t);
        MobEffectInstance speed = player.getEffect(MobEffects.MOVEMENT_SPEED);
        helper.assertTrue(speed != null && speed.getAmplifier() == 4,
                "Expected Speed V (amp 4), got " + (speed == null ? "null" : speed.getAmplifier()));

        // Advance time past Burning Cloak expiry; Speed must drop back to Speed III (amp 2).
        StatStackHandler.tick(player, cap, t + 10000L);
        MobEffectInstance after = player.getEffect(MobEffects.MOVEMENT_SPEED);
        helper.assertTrue(after != null && after.getAmplifier() == 2,
                "Expected Speed III (amp 2) after buff end, got " + (after == null ? "null" : after.getAmplifier()));

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testCopperRitualAndCyclingModes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "CycleTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        // Pathless external cycling must do nothing (no ritual progress, no cycling XP).
        cap.setStage(Stage.FOUNDATION);
        cap.setLevel(Stage.FOUNDATION.getMaxLevel());
        cap.setHasPath(false);
        cap.setMadra(cap.getMaxMadra());
        cap.setCycleMode(ISacredArtist.CycleMode.EXTERNAL);
        player.setShiftKeyDown(true);
        AdvancementHandler.tick(player, cap);
        helper.assertTrue(cap.getRitualProgress() == 0f, "External cycling must not advance rituals");

        // Internal cycling + sneak advances the Copper ritual to completion with 10s (200 ticks) Regen II.
        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < 125; i++) {
            if (cap.getStage() == Stage.COPPER) break;
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(cap.getStage() == Stage.COPPER, "Copper ritual did not complete via internal cycling");
        MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(regen != null && regen.getAmplifier() == 1 && regen.getDuration() >= 195,
                "Copper ritual should grant 10s (200 ticks) Regeneration II");

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testInternalCyclingSlowDrain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "DrainTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        // Foundation internal cycling: 1s (20 ticks) drains ~1% net (4% drain - 3% regen), not 15%.
        cap.setStage(Stage.FOUNDATION);
        cap.setLevel(1);
        double fStartMax = cap.getMaxMadra();
        cap.setMadra(fStartMax);
        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < 20; i++) {
            AdvancementHandler.tick(player, cap);
        }
        double fRatio = cap.getMadra() / fStartMax;
        helper.assertTrue(fRatio > 0.97 && fRatio < 0.999,
                "Foundation internal cycling should drain slowly (~1%/s net), ratio=" + fRatio);

        // Copper level 10 internal cycling: survives 20s (400 ticks) Steelborn window while draining,
        // then eventually empties and locks until 5% passive regen.
        cap.setStage(Stage.COPPER);
        cap.setLevel(Stage.COPPER.getMaxLevel());
        cap.setBonusMaxMadra(0);
        cap.setMadraEmptyLock(false);
        double cStartMax = cap.getMaxMadra();
        cap.setMadra(cStartMax);
        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < AdvancementHandler.STEELBORN_TICKS; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(cap.getMadra() < cStartMax && cap.getMadra() > cStartMax * 0.5,
                "20s internal cycling should slowly drain without emptying: madra=" + cap.getMadra());
        helper.assertTrue(cap.isInternalCycling(), "Should still be internal cycling after 20s");

        for (int i = 0; i < 2500 && cap.isInternalCycling(); i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(!cap.isCycling() && cap.isMadraEmptyLock() && cap.getMadra() == 0.0,
                "Internal cycling should eventually empty core and lock: madra=" + cap.getMadra()
                        + ", locked=" + cap.isMadraEmptyLock());

        // Passive regen restores >= 5% within 40 ticks (2s at 3%/s) and clears empty lock.
        for (int i = 0; i < 40; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(!cap.isMadraEmptyLock() && cap.getMadra() >= cap.getMaxMadra() * 0.05,
                "Passive regen should restore 5% and unlock core: madra=" + cap.getMadra()
                        + ", locked=" + cap.isMadraEmptyLock());

        helper.succeed();
    }
}
