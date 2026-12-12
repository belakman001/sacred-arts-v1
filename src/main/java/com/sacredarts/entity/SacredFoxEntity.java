package com.sacredarts.entity;

import com.sacredarts.adapter.CoreBridge;
import com.sacredarts.adapter.IronToJadeAdapter;
import com.sacredarts.advancement.Stage;
import com.sacredarts.aura.AuraType;
import com.sacredarts.client.ClientData;
import com.sacredarts.core.model.Aura;
import com.sacredarts.core.model.SacredBeast;
import com.sacredarts.core.rules.BeastStages;
import com.sacredarts.core.rules.IronToJade;
import com.sacredarts.data.ISacredArtist;
import com.sacredarts.data.ModCapabilities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A Sacred White Fox (Dream aura): rolls its stage via {@link BeastStages#roll},
 * shows Jade+ tells (~1.5x size, Copper Sight bright aura flare, tier-named prompt),
 * bonds via cycle-near trial + 20s {@link IronToJade#beginContract} spiral,
 * then follows and fights beside its bonded artist.
 */
public class SacredFoxEntity extends PathfinderMob {
    /** TBD (Kaleb to decide): cycle-near trial duration before the 20s contract spiral. */
    public static final int FOX_TRIAL_TICKS = 100; // 5 seconds
    /** TBD (Kaleb to decide): bonded companion melee attack damage. */
    private static final double COMPANION_ATTACK_DAMAGE = 4.0D;

    private static final EntityDataAccessor<String> DATA_STAGE =
            SynchedEntityData.defineId(SacredFoxEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER =
            SynchedEntityData.defineId(SacredFoxEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private boolean stageRolled = false;
    private final Map<UUID, Integer> trialTicks = new HashMap<>();

    public SacredFoxEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, COMPANION_ATTACK_DAMAGE);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STAGE, Stage.COPPER.getId());
        this.entityData.define(DATA_OWNER, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5D) {
            @Override
            public boolean canUse() {
                return !isBonded() && super.canUse();
            }
        });
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3D, true));
        this.goalSelector.addGoal(3, new FollowBondedOwnerGoal(this, 1.2D, 12.0F, 3.0F));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new BondedOwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new BondedOwnerHurtTargetGoal(this));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag tag) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
        if (!stageRolled) {
            rollStage();
        }
        return out;
    }

    public void rollStage() {
        com.sacredarts.core.model.Stage rolled = BeastStages.roll(new java.util.Random(random.nextLong()));
        setBeastStage(CoreBridge.fromCoreStage(rolled));
    }

    public Stage getBeastStage() {
        return Stage.byId(this.entityData.get(DATA_STAGE));
    }

    public void setBeastStage(Stage stage) {
        this.stageRolled = true;
        this.entityData.set(DATA_STAGE, (stage == null ? Stage.COPPER : stage).getId());
        refreshDimensions();
    }

    public boolean isJadeOrHigher() {
        return BeastStages.canAdvancePlayer(CoreBridge.toCoreStage(getBeastStage()));
    }

    @Nullable
    public UUID getBondedOwner() {
        return this.entityData.get(DATA_OWNER).orElse(null);
    }

    public boolean isBonded() {
        return getBondedOwner() != null;
    }

    public void setBondedOwner(@Nullable UUID ownerId) {
        this.entityData.set(DATA_OWNER, Optional.ofNullable(ownerId));
        if (ownerId != null) {
            setPersistenceRequired();
        }
    }

    public SacredBeast toSacredBeast() {
        return new SacredBeast("White Fox", Aura.DREAM, CoreBridge.toCoreStage(getBeastStage()));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STAGE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions base = super.getDimensions(pose);
        return isJadeOrHigher() ? base.scale(1.5F) : base;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            tickClientAuraTell();
            return;
        }
        if (!stageRolled) {
            rollStage();
        }
        if (!isBonded() && isAlive()) {
            tickWildContractTrial();
        }
    }

    private void tickClientAuraTell() {
        if (!ClientData.enrolled || !ClientData.copperSightEnabled) return;
        Stage playerStage = Stage.byId(ClientData.stageId);
        if (!playerStage.atLeast(Stage.COPPER)) return;

        // Jade+ beasts flare brightly under Copper Sight; pre-Jade emits a faint wisp.
        // TBD (Kaleb to decide): per-stage beast tells beyond Jade+.
        if (isJadeOrHigher()) {
            if (tickCount % 4 == 0) {
                for (int i = 0; i < 3; i++) {
                    double ox = (random.nextDouble() - 0.5) * 0.9;
                    double oy = 0.2 + random.nextDouble() * 0.9;
                    double oz = (random.nextDouble() - 0.5) * 0.9;
                    level().addParticle(AuraType.DREAM.dust(1.15f),
                            getX() + ox, getY() + oy, getZ() + oz, 0, 0.02, 0);
                }
            }
        } else if (tickCount % 16 == 0) {
            level().addParticle(AuraType.DREAM.dust(0.55f),
                    getX(), getY() + 0.5, getZ(), 0, 0.01, 0);
        }
    }

    private void tickWildContractTrial() {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        long time = serverLevel.getGameTime();
        for (ServerPlayer player : serverLevel.getPlayers(p -> p.isAlive() && p.distanceToSqr(this) <= 36.0)) {
            ISacredArtist data = player.getCapability(ModCapabilities.SACRED_ARTIST).orElse(null);
            if (data == null || !data.isInternalCycling()) {
                trialTicks.remove(player.getUUID());
                continue;
            }
            if (IronToJadeAdapter.hasSession(player)) {
                continue;
            }
            Optional<String> blocked = IronToJade.contractBlockReason(
                    CoreBridge.toCoreArtist(data), toSacredBeast(), null);
            if (blocked.isPresent()) {
                trialTicks.remove(player.getUUID());
                IronToJadeAdapter.sendBlockMessageDebounced(player, blocked.get(), time);
                continue;
            }

            int ticks = trialTicks.getOrDefault(player.getUUID(), 0) + 1;
            trialTicks.put(player.getUUID(), ticks);
            if (ticks % 20 == 0 && ticks < FOX_TRIAL_TICKS) {
                player.displayClientMessage(Component.literal(
                        "White Fox (" + getBeastStage().getDisplayName().getString() + ") trial: "
                                + (ticks / 20) + "s / " + (FOX_TRIAL_TICKS / 20) + "s"), true);
            }
            if (ticks >= FOX_TRIAL_TICKS) {
                trialTicks.remove(player.getUUID());
                IronToJadeAdapter.tryBeginContract(player, data, toSacredBeast(), null, getUUID());
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("StageRolled", stageRolled);
        tag.putString("BeastStage", getBeastStage().getId());
        UUID owner = getBondedOwner();
        if (owner != null) {
            tag.putUUID("BondedOwner", owner);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        stageRolled = tag.getBoolean("StageRolled");
        if (tag.contains("BeastStage")) {
            setBeastStage(Stage.byId(tag.getString("BeastStage")));
        }
        if (tag.hasUUID("BondedOwner")) {
            setBondedOwner(tag.getUUID("BondedOwner"));
        }
    }

    // ---- Bonded companion AI goals ----

    private static final class FollowBondedOwnerGoal extends Goal {
        private final SacredFoxEntity fox;
        private final double speed;
        private final float maxDistSqr;
        private final float stopDistSqr;
        private Player owner;
        private int recalcTicks;

        FollowBondedOwnerGoal(SacredFoxEntity fox, double speed, float maxDist, float stopDist) {
            this.fox = fox;
            this.speed = speed;
            this.maxDistSqr = maxDist * maxDist;
            this.stopDistSqr = stopDist * stopDist;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            UUID id = fox.getBondedOwner();
            if (id == null) return false;
            Player p = fox.level().getPlayerByUUID(id);
            if (p == null || p.isSpectator()) return false;
            if (fox.distanceToSqr(p) <= stopDistSqr) return false;
            this.owner = p;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && fox.isBonded()
                    && fox.distanceToSqr(owner) > stopDistSqr;
        }

        @Override
        public void start() {
            recalcTicks = 0;
        }

        @Override
        public void stop() {
            owner = null;
            fox.getNavigation().stop();
        }

        @Override
        public void tick() {
            fox.getLookControl().setLookAt(owner, 10.0F, fox.getMaxHeadXRot());
            if (--recalcTicks <= 0) {
                recalcTicks = 10;
                double distSqr = fox.distanceToSqr(owner);
                if (distSqr > maxDistSqr * 1.8) {
                    fox.teleportTo(owner.getX() + 1.5, owner.getY(), owner.getZ() + 1.5);
                } else {
                    fox.getNavigation().moveTo(owner, speed);
                }
            }
        }
    }

    private static final class BondedOwnerHurtByTargetGoal extends TargetGoal {
        private final SacredFoxEntity fox;
        private LivingEntity attacker;
        private int timestamp;

        BondedOwnerHurtByTargetGoal(SacredFoxEntity fox) {
            super(fox, false);
            this.fox = fox;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            UUID id = fox.getBondedOwner();
            if (id == null) return false;
            Player owner = fox.level().getPlayerByUUID(id);
            if (owner == null) return false;
            this.attacker = owner.getLastHurtByMob();
            int ts = owner.getLastHurtByMobTimestamp();
            return ts != timestamp && attacker != null && attacker != fox
                    && canAttack(attacker, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            mob.setTarget(attacker);
            Player owner = fox.level().getPlayerByUUID(fox.getBondedOwner());
            if (owner != null) timestamp = owner.getLastHurtByMobTimestamp();
            super.start();
        }
    }

    private static final class BondedOwnerHurtTargetGoal extends TargetGoal {
        private final SacredFoxEntity fox;
        private LivingEntity target;
        private int timestamp;

        BondedOwnerHurtTargetGoal(SacredFoxEntity fox) {
            super(fox, false);
            this.fox = fox;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            UUID id = fox.getBondedOwner();
            if (id == null) return false;
            Player owner = fox.level().getPlayerByUUID(id);
            if (owner == null) return false;
            this.target = owner.getLastHurtMob();
            int ts = owner.getLastHurtMobTimestamp();
            return ts != timestamp && target != null && target != fox
                    && canAttack(target, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            mob.setTarget(target);
            Player owner = fox.level().getPlayerByUUID(fox.getBondedOwner());
            if (owner != null) timestamp = owner.getLastHurtMobTimestamp();
            super.start();
        }
    }
}
