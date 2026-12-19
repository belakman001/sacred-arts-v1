package com.sacredarts.gametest;

import com.mojang.authlib.GameProfile;
import com.sacredarts.SacredArts;
import com.sacredarts.adapter.IronToJadeAdapter;
import com.sacredarts.adapter.ScaleAdapter;
import com.sacredarts.advancement.AdvancementHandler;
import com.sacredarts.advancement.Stage;
import com.sacredarts.core.model.Aura;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.model.PathRegistry;
import com.sacredarts.core.model.SacredBeast;
import com.sacredarts.core.rules.ScaleDrops;
import com.sacredarts.data.ISacredArtist;
import com.sacredarts.data.IronBody;
import com.sacredarts.data.ModCapabilities;
import com.sacredarts.data.SacredArtistProvider;
import com.sacredarts.data.StatStackHandler;
import com.sacredarts.item.MadraScaleItem;
import com.sacredarts.item.ModItems;
import com.sacredarts.path.Path;
import com.sacredarts.technique.TechniqueHandler;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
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

        // Foundation internal cycling: 1s (20 ticks) drains ~2% net (5% drain - 3% regen), not 1% or 15%.
        cap.setStage(Stage.FOUNDATION);
        cap.setLevel(1);
        double fStartMax = cap.getMaxMadra();
        cap.setMadra(fStartMax);
        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < 20; i++) {
            AdvancementHandler.tick(player, cap);
        }
        double fRatio = cap.getMadra() / fStartMax;
        helper.assertTrue(fRatio > 0.96 && fRatio < 0.985,
                "Foundation internal cycling should drain ~2%/s net (5% - 3%), ratio=" + fRatio);

        // Copper level 10 internal cycling: survives 20s (400 ticks) Steelborn window while draining,
        // then empties and locks around ~50s (well under 60s) until 5% passive regen.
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
        helper.assertTrue(cap.getMadra() < cStartMax * 0.70 && cap.getMadra() > cStartMax * 0.35,
                "20s internal cycling at -2%/s net should drain ~40% without emptying: madra=" + cap.getMadra());
        helper.assertTrue(cap.isInternalCycling(), "Should still be internal cycling after 20s");

        int ticksToEmpty = AdvancementHandler.STEELBORN_TICKS;
        for (int i = 0; i < 1200 && cap.isInternalCycling(); i++) {
            AdvancementHandler.tick(player, cap);
            ticksToEmpty++;
        }
        helper.assertTrue(!cap.isCycling() && cap.isMadraEmptyLock() && cap.getMadra() == 0.0,
                "Internal cycling should empty core and lock: madra=" + cap.getMadra()
                        + ", locked=" + cap.isMadraEmptyLock() + ", ticks=" + ticksToEmpty);
        helper.assertTrue(ticksToEmpty <= 1200,
                "Internal cycling at -2%/s net should empty within ~50s (<=1200 ticks), took " + ticksToEmpty);

        // Passive regen restores >= 5% within 40 ticks (2s at 3%/s) and clears empty lock.
        for (int i = 0; i < 40; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(!cap.isMadraEmptyLock() && cap.getMadra() >= cap.getMaxMadra() * 0.05,
                "Passive regen should restore 5% and unlock core: madra=" + cap.getMadra()
                        + ", locked=" + cap.isMadraEmptyLock());

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testJadePillSuccessBelowLevel20(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "PillSuccessTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        cap.setStage(Stage.IRON);
        cap.setLevel(5);
        cap.setIronBody(IronBody.PERFECT);
        cap.setHasPath(true);
        cap.setPath(Path.BLACK_FLAME);
        cap.setMadra(cap.getMaxMadra());

        ItemStack pill = new ItemStack(ModItems.JADE_PILL.get(), 1);
        boolean started = IronToJadeAdapter.tryTakePill(player, cap, pill);
        helper.assertTrue(started && pill.isEmpty(), "Jade Pill should start session and consume pill");

        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        // Mid-cycle check: spiral effects active.
        for (int i = 0; i < 40; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(player.hasEffect(MobEffects.CONFUSION)
                        && player.hasEffect(MobEffects.DARKNESS)
                        && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "Spiral effects (nausea, darkness, slowness) must be active during pill cycling");
        helper.assertTrue(!player.hasEffect(MobEffects.BLINDNESS),
                "BLINDNESS must NOT be applied during the softened Iron -> Jade spiral");

        // Finish 20s cycle (400 ticks total; tick a bit extra for margin).
        for (int i = 0; i < 380 && cap.getStage() == Stage.IRON; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(cap.getStage() == Stage.JADE, "Pill should advance Iron -> Jade, got " + cap.getStage());
        helper.assertTrue(cap.getLevel() == 5, "Pill must not change level, got " + cap.getLevel());
        helper.assertTrue(cap.getStage().getMaxMadra() == 80.0,
                "Jade base pool cap must be 80, got " + cap.getStage().getMaxMadra());
        helper.assertTrue(cap.getStage().getMaxLevel() == 25,
                "Jade level cap must be 25, got " + cap.getStage().getMaxLevel());
        helper.assertTrue(cap.hasJadeSight() && cap.isSpiralingCore(), "Jade Sight and spiraling core expected");
        helper.assertTrue(!player.hasEffect(MobEffects.CONFUSION) && !player.hasEffect(MobEffects.BLINDNESS),
                "Spiral effects should clear on completion");
        MobEffectInstance nv = player.getEffect(MobEffects.NIGHT_VISION);
        helper.assertTrue(nv != null && nv.getDuration() >= 2300,
                "Night vision 120s expected on completion, got " + (nv == null ? "null" : nv.getDuration()));

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testJadePillExpiry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "PillExpiryTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        cap.setStage(Stage.IRON);
        cap.setLevel(10);
        cap.setIronBody(IronBody.PERFECT);
        cap.setMadra(cap.getMaxMadra());

        ItemStack pill = new ItemStack(ModItems.JADE_PILL.get(), 1);
        boolean started = IronToJadeAdapter.tryTakePill(player, cap, pill);
        helper.assertTrue(started && pill.isEmpty(), "Jade Pill should start and be consumed");

        // Do not cycle — let 1-minute window expire (61s = 1220 ticks).
        cap.setCycleMode(ISacredArtist.CycleMode.NONE);
        for (int i = 0; i < 1220; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(cap.getStage() == Stage.IRON, "Expired pill must leave artist at Iron");
        helper.assertTrue(cap.getLevel() == 10, "Expired pill must not change level");
        helper.assertTrue(!IronToJadeAdapter.hasSession(player), "Expired session must be cleared");
        helper.assertTrue(pill.isEmpty(), "Consumed pill must stay consumed after expiry");

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testBasicBodyPillAdvancesCappedAtTruegold(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "BasicPillTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        cap.setStage(Stage.IRON);
        cap.setLevel(8);
        cap.setIronBody(IronBody.BASIC);
        cap.setMadra(cap.getMaxMadra());

        ItemStack pill = new ItemStack(ModItems.JADE_PILL.get(), 1);
        boolean started = IronToJadeAdapter.tryTakePill(player, cap, pill);
        helper.assertTrue(started && pill.isEmpty(), "Basic-body artist must NOT be blocked from taking Jade Pill");

        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < 420 && cap.getStage() == Stage.IRON; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(cap.getStage() == Stage.JADE, "Basic-body pill should advance to Jade");
        helper.assertTrue(cap.getIronBody() == IronBody.BASIC, "Basic Iron Body must remain Basic");
        helper.assertTrue(cap.getLevel() == 8, "Level must not change");
        helper.assertTrue(com.sacredarts.core.model.IronBody.BASIC.capsAtTruegold(),
                "Basic Iron Body must still have capsAtTruegold() == true");

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testCondenseSuccessAndBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "CondenseTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        // Blocked below level 20.
        cap.setStage(Stage.IRON);
        cap.setLevel(15);
        cap.setIronBody(IronBody.PERFECT);
        cap.setMadra(cap.getMaxMadra());
        helper.assertTrue(!IronToJadeAdapter.tryBeginCondense(player, cap),
                "Condense must be blocked below level 20");

        // Blocked when madra is not full.
        cap.setLevel(20);
        cap.setMadra(cap.getMaxMadra() * 0.5);
        helper.assertTrue(!IronToJadeAdapter.tryBeginCondense(player, cap),
                "Condense must be blocked when madra is not full");

        // Blocked when Basic Iron Body (Purge gate).
        cap.setIronBody(IronBody.BASIC);
        cap.setMadra(cap.getMaxMadra());
        helper.assertTrue(!IronToJadeAdapter.tryBeginCondense(player, cap),
                "Condense must be blocked for Basic Iron Body (Purge gate)");

        // Mastery alone must NOT auto-advance Iron -> Jade.
        cap.setMastery(100);
        for (int i = 0; i < 40; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(cap.getStage() == Stage.IRON, "Iron mastery must not auto-advance to Jade");

        // Condense succeeds via Sneak + Internal Cycle in AdvancementHandler.tick.
        cap.setIronBody(IronBody.PERFECT);
        cap.setMadra(cap.getMaxMadra());
        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        player.setShiftKeyDown(true);
        for (int i = 0; i < 420 && cap.getStage() == Stage.IRON; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(cap.getStage() == Stage.JADE, "Condense should advance Iron lv 20 -> Jade");
        helper.assertTrue(cap.getLevel() == 20, "Condense must keep level at 20");
        helper.assertTrue(cap.hasJadeSight() && cap.isSpiralingCore(), "Condense should grant Jade Sight");

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testContractAuraMatchMismatchAndPathlessChoice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();

        SacredBeast dreamJade = new SacredBeast("White Fox", Aura.DREAM, com.sacredarts.core.model.Stage.JADE);
        SacredBeast waterJade = new SacredBeast("River Drake", Aura.WATER, com.sacredarts.core.model.Stage.JADE);
        SacredBeast pureJade = new SacredBeast("Sylvan River Seed", null, com.sacredarts.core.model.Stage.JADE);

        // 1. Mismatched aura blocked.
        ServerPlayer mismatch = createTestPlayer(server, level, "ContractMismatch");
        ISacredArtist mCap = mismatch.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));
        mCap.setStage(Stage.IRON);
        mCap.setLevel(12);
        mCap.setIronBody(IronBody.PERFECT);
        mCap.choosePath(Path.BLACK_FLAME);
        helper.assertTrue(!IronToJadeAdapter.tryBeginContract(mismatch, mCap, dreamJade, null, null),
                "Black Flame artist must be blocked from bonding a Dream beast");

        // 2. Matching aura advances + persists across death + beast death keeps Jade and drops Remnant Core.
        ServerPlayer matcher = createTestPlayer(server, level, "ContractMatch");
        matcher.setPos(helper.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2)).getCenter());
        ISacredArtist aCap = matcher.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));
        aCap.setStage(Stage.IRON);
        aCap.setLevel(14);
        aCap.setIronBody(IronBody.PERFECT);
        aCap.choosePath(Path.WHITE_FOX);
        aCap.setMadra(aCap.getMaxMadra());
        helper.assertTrue(IronToJadeAdapter.tryBeginContract(matcher, aCap, dreamJade, null, null),
                "White Fox artist should be able to bond a Jade Dream beast");
        aCap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < 420 && aCap.getStage() == Stage.IRON; i++) {
            AdvancementHandler.tick(matcher, aCap);
        }
        helper.assertTrue(aCap.getStage() == Stage.JADE && aCap.getLevel() == 14 && aCap.hasBeastContract(),
                "Contract should advance to Jade, preserve level, and record active contract");

        // Verify contract + Jade Sight persist across death clone.
        ServerPlayer respawned = createTestPlayer(server, level, "ContractRespawn");
        matcher.invalidateCaps();
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(respawned, matcher, true));
        ISacredArtist rCap = respawned.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));
        helper.assertTrue(rCap.getStage() == Stage.JADE && rCap.getLevel() == 14
                        && rCap.hasBeastContract() && "White Fox".equals(rCap.getContractBeastSpecies())
                        && rCap.hasJadeSight() && rCap.isSpiralingCore(),
                "Contract, stage, level, and Jade Sight must persist across death");

        // Bonded beast death keeps Jade, ends contract, drops Remnant Core.
        var dropPos = helper.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2)).getCenter();
        IronToJadeAdapter.handleBondedBeastDeath(respawned, rCap, level, dropPos,
                Stage.JADE, MadraType.WHITE_FOX, "White Fox");
        helper.assertTrue(rCap.getStage() == Stage.JADE && !rCap.hasBeastContract(),
                "Beast death must keep Jade and end contract");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(dropPos, dropPos).inflate(3.0));
        helper.assertTrue(!drops.isEmpty(), "Bonded beast death should drop a Remnant Core");

        // 3. Pathless artist + shared-aura Water beast requires explicit choice and lands on chosen Path.
        ServerPlayer pathless = createTestPlayer(server, level, "ContractPathless");
        ISacredArtist pCap = pathless.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));
        pCap.setStage(Stage.IRON);
        pCap.setLevel(11);
        pCap.setIronBody(IronBody.PERFECT);
        pCap.setHasPath(false);
        pCap.setMadra(pCap.getMaxMadra());
        helper.assertTrue(!IronToJadeAdapter.tryBeginContract(pathless, pCap, waterJade, null, null),
                "Pathless Water contract without explicit choice must not start session immediately");
        com.sacredarts.core.model.Path frozenBlade = PathRegistry.byId("frozen-blade");
        helper.assertTrue(IronToJadeAdapter.tryBeginContract(pathless, pCap, waterJade, frozenBlade, null),
                "Pathless Water contract with explicit Frozen Blade choice should start");
        pCap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < 420 && pCap.getStage() == Stage.IRON; i++) {
            AdvancementHandler.tick(pathless, pCap);
        }
        helper.assertTrue(pCap.getStage() == Stage.JADE && "frozen-blade".equals(pCap.getCorePathId()),
                "Pathless shared-aura choice must land on chosen Path, got " + pCap.getCorePathId());

        // 4. Pathless artist + Sylvan River Seed stays pure.
        ServerPlayer purePlayer = createTestPlayer(server, level, "ContractPure");
        ISacredArtist pureCap = purePlayer.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));
        pureCap.setStage(Stage.IRON);
        pureCap.setLevel(10);
        pureCap.setIronBody(IronBody.PERFECT);
        pureCap.setHasPath(false);
        pureCap.setMadra(pureCap.getMaxMadra());
        helper.assertTrue(IronToJadeAdapter.tryBeginContract(purePlayer, pureCap, pureJade, null, null),
                "Pathless artist should be able to bond a Sylvan River Seed");
        pureCap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < 420 && pureCap.getStage() == Stage.IRON; i++) {
            AdvancementHandler.tick(purePlayer, pureCap);
        }
        helper.assertTrue(pureCap.getStage() == Stage.JADE && !pureCap.hasPath(),
                "Sylvan River Seed contract should reach Jade while staying pathless pure");

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testSelfCompressionAndScaleExchange(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "CompressTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        // Blocked below Iron level 10.
        cap.setStage(Stage.IRON);
        cap.setLevel(9);
        cap.setMadra(cap.getMaxMadra());
        ScaleAdapter.setCompressing(player, cap, true);
        helper.assertTrue(!ScaleAdapter.isCompressing(player), "Self-compression must be blocked below level 10");

        // Succeeds at Iron level 10 with >= 50 madra: cycle to empty + 200 ticks past empty.
        cap.setLevel(10);
        cap.setMadra(60.0);
        ScaleAdapter.setCompressing(player, cap, true);
        helper.assertTrue(ScaleAdapter.isCompressing(player), "Self-compression should start at Iron lv 10 with 60 madra");
        for (int i = 0; i < 2600 && ScaleAdapter.isCompressing(player); i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(!ScaleAdapter.isCompressing(player) && cap.getMadra() == 0.0 && cap.isMadraEmptyLock(),
                "Self-compression should complete, empty core, and set empty lock");

        int lowCount = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.getItem() instanceof MadraScaleItem && MadraScaleItem.getGrade(s) == ScaleDrops.Grade.LOW) {
                lowCount += s.getCount();
            }
        }
        helper.assertTrue(lowCount == 1, "60 madra at Iron (cost 50) should yield 1 LOW-grade scale, got " + lowCount);

        // 100:1 exchange round-trip.
        ItemStack high = MadraScaleItem.create(MadraType.PURE, ScaleDrops.Grade.HIGH, 1);
        ScaleAdapter.exchangeHighToLow(player, high);
        int pureLow = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.getItem() instanceof MadraScaleItem && MadraScaleItem.getGrade(s) == ScaleDrops.Grade.LOW
                    && MadraScaleItem.getMadraType(s) == MadraType.PURE) {
                pureLow += s.getCount();
            }
        }
        helper.assertTrue(pureLow >= 100, "1 High -> 100 Low exchange failed, got " + pureLow);
        ScaleAdapter.exchangeLowToHigh(player, MadraType.PURE);
        int pureHigh = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.getItem() instanceof MadraScaleItem && MadraScaleItem.getGrade(s) == ScaleDrops.Grade.HIGH
                    && MadraScaleItem.getMadraType(s) == MadraType.PURE) {
                pureHigh += s.getCount();
            }
        }
        helper.assertTrue(pureHigh == 1, "100 Low -> 1 High exchange failed, got " + pureHigh);

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testInternalCyclingStopsWhenMoving(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "MoveCycleTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        var start = helper.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2)).getCenter();
        player.setPos(start.x, start.y, start.z);
        cap.setStage(Stage.COPPER);
        cap.setLevel(5);
        cap.setHasPath(true);
        cap.setPath(Path.BLACK_FLAME);
        cap.setMadra(cap.getMaxMadra());

        // Holding still keeps internal cycling running.
        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        AdvancementHandler.tick(player, cap);
        AdvancementHandler.tick(player, cap);
        helper.assertTrue(cap.isInternalCycling(), "Internal cycling should continue while holding still");

        // Moving stops internal cycling immediately.
        player.setPos(start.x + 0.5, start.y, start.z);
        AdvancementHandler.tick(player, cap);
        helper.assertTrue(!cap.isCycling(), "Moving must stop internal cycling");

        // External cycling continues even when moving.
        cap.setCycleMode(ISacredArtist.CycleMode.EXTERNAL);
        AdvancementHandler.tick(player, cap);
        player.setPos(start.x + 1.5, start.y, start.z);
        AdvancementHandler.tick(player, cap);
        helper.assertTrue(cap.isExternalCycling(), "Moving must NOT stop external cycling");

        helper.succeed();
    }

    @GameTest(templateNamespace = SacredArts.MODID, template = "abandoned_shrine")
    public static void testBasicBodyContractAdvancesCappedAtTruegold(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = createTestPlayer(server, level, "BasicContractTester");
        ISacredArtist cap = player.getCapability(ModCapabilities.SACRED_ARTIST)
                .orElseThrow(() -> new AssertionError("missing capability"));

        cap.setStage(Stage.IRON);
        cap.setLevel(12);
        cap.setIronBody(IronBody.BASIC);
        cap.choosePath(Path.WHITE_FOX);
        cap.setMadra(cap.getMaxMadra());

        SacredBeast dreamJade = new SacredBeast("White Fox", Aura.DREAM, com.sacredarts.core.model.Stage.JADE);
        helper.assertTrue(IronToJadeAdapter.contractBlockReason(cap, dreamJade, null).isEmpty(),
                "Basic-body Iron artist must NOT be blocked by contractBlockReason");
        helper.assertTrue(IronToJadeAdapter.tryBeginContract(player, cap, dreamJade, null, null),
                "Basic-body Iron artist must be able to begin a Jade+ beast contract");

        cap.setCycleMode(ISacredArtist.CycleMode.INTERNAL);
        for (int i = 0; i < 420 && cap.getStage() == Stage.IRON; i++) {
            AdvancementHandler.tick(player, cap);
        }
        helper.assertTrue(cap.getStage() == Stage.JADE, "Basic-body contract should advance to Jade");
        helper.assertTrue(cap.getLevel() == 12, "Basic-body contract must preserve level");
        helper.assertTrue(cap.getIronBody() == IronBody.BASIC, "Basic Iron Body must remain Basic");
        helper.assertTrue(cap.hasBeastContract(), "Active beast contract must be recorded");
        helper.assertTrue(com.sacredarts.core.model.IronBody.BASIC.capsAtTruegold(),
                "Basic Iron Body must still have capsAtTruegold() == true");

        helper.succeed();
    }
}
