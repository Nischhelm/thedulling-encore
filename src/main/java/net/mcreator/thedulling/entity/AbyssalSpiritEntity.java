package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.LostInterfoldColdHandler;
import net.mcreator.thedulling.world.MobLightTargetIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.animation.AnimationController.State;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AbyssalSpiritEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(AbyssalSpiritEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(AbyssalSpiritEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(AbyssalSpiritEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> PHASING = SynchedEntityData.defineId(AbyssalSpiritEntity.class, EntityDataSerializers.BOOLEAN);
   private static final double SLOW_FALL_ACCELERATION = 0.025;
   private static final double SLOW_FALL_MAX_SPEED = -0.18;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private BlockPos lightTargetPos = null;
   private BlockPos phaseExitTarget = null;
   private int phaseExitSearchCooldown = 0;
   String prevAnim = "empty";

   public AbyssalSpiritEntity(SpawnEntity packet, Level world) {
      this((EntityType<AbyssalSpiritEntity>)ThedullingModEntities.ABYSSAL_SPIRIT.get(), world);
   }

   public AbyssalSpiritEntity(EntityType<AbyssalSpiritEntity> type, Level world) {
      super(type, world);
      this.xpReward = 10;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new FlyingMoveControl(this, 10, true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "abyssalspirit");
      this.entityData.define(PHASING, false);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isSpiritPhasing() {
      return (Boolean)this.entityData.get(PHASING);
   }

   private void setSpiritPhasing(boolean phasing) {
      if ((Boolean)this.entityData.get(PHASING) != phasing) {
         this.entityData.set(PHASING, phasing);
      }

      this.noPhysics = phasing;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected PathNavigation createNavigation(Level world) {
      return new FlyingPathNavigation(this, world);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new AbyssalSpiritEntity.SpiritDirectAttackGoal(this, 1.25));
      this.goalSelector.addGoal(2, new AbyssalSpiritEntity.BreakMobLightTargetGoal(this, 1.25, 16));
      this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
   }

   public MobType getMobType() {
      return MobType.UNDEAD;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.ambient"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.death"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.FREEZE)) {
         return false;
      } else if (source.is(DamageTypes.MAGIC)) {
         return false;
      } else {
         return source.is(DamageTypes.INDIRECT_MAGIC) ? false : super.hurt(source, amount);
      }
   }

   public boolean doHurtTarget(Entity target) {
      boolean hit = super.doHurtTarget(target);
      if (hit && !this.level().isClientSide && target instanceof ServerPlayer player) {
         LostInterfoldColdHandler.drainCold(player, 2);
      }

      return hit;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public boolean isPushable() {
      return !this.isSpiritPhasing() && super.isPushable();
   }

   public boolean isInWall() {
      return this.isSpiritPhasing() ? false : super.isInWall();
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      this.noPhysics = this.isSpiritPhasing();
      if (!this.level().isClientSide) {
         this.tickSpiritPhasingState();
      }

      this.applySlowGroundPull();
   }

   private void applySlowGroundPull() {
      if (!this.onGround() && !this.isInWaterOrBubble() && !this.isInLava()) {
         if (!this.isSpiritPhasing()) {
            Vec3 motion = this.getDeltaMovement();
            double newY = Math.max(motion.y - 0.025, -0.18);
            this.setDeltaMovement(motion.x, newY, motion.z);
         }
      }
   }

   private void tickSpiritPhasingState() {
      boolean hasAttackTarget = this.getTarget() != null && this.getTarget().isAlive();
      boolean hasLightTarget = this.lightTargetPos != null;
      boolean wantsPhase = hasAttackTarget || hasLightTarget;
      if (!wantsPhase && this.isSpiritPhasing()) {
         if (this.isInsideSolidBlock()) {
            wantsPhase = true;
            this.moveTowardPhaseExit();
         } else {
            this.phaseExitTarget = null;
         }
      }

      if (this.getY() <= (double)this.level().getMinBuildHeight() + 2.0) {
         this.phaseExitTarget = this.findNearestStandablePosition(8, 8);
         if (this.phaseExitTarget != null) {
            wantsPhase = true;
            this.getMoveControl()
               .setWantedPosition(
                  (double)this.phaseExitTarget.getX() + 0.5, (double)this.phaseExitTarget.getY(), (double)this.phaseExitTarget.getZ() + 0.5, 1.2
               );
         } else {
            wantsPhase = false;
         }
      }

      this.setSpiritPhasing(wantsPhase);
   }

   private boolean isPursuingAttackOrLightTarget() {
      LivingEntity target = this.getTarget();
      return target != null && target.isAlive() ? true : this.lightTargetPos != null;
   }

   private void moveTowardPhaseExit() {
      if (this.phaseExitSearchCooldown > 0) {
         this.phaseExitSearchCooldown--;
      }

      if (this.phaseExitTarget == null || this.phaseExitSearchCooldown <= 0 || !this.isStandablePosition(this.phaseExitTarget)) {
         this.phaseExitTarget = this.findNearestStandablePosition(10, 8);
         this.phaseExitSearchCooldown = 20;
      }

      if (this.phaseExitTarget != null) {
         this.getMoveControl()
            .setWantedPosition((double)this.phaseExitTarget.getX() + 0.5, (double)this.phaseExitTarget.getY(), (double)this.phaseExitTarget.getZ() + 0.5, 1.0);
      }
   }

   private boolean isInsideSolidBlock() {
      AABB box = this.getBoundingBox().deflate(0.05);
      return !this.level().noCollision(this, box);
   }

   private BlockPos findNearestStandablePosition(int horizontalRadius, int verticalRadius) {
      BlockPos origin = this.blockPosition();
      BlockPos best = null;
      double bestSqr = Double.MAX_VALUE;

      for (int dy = -verticalRadius; dy <= verticalRadius; dy++) {
         for (int dx = -horizontalRadius; dx <= horizontalRadius; dx++) {
            for (int dz = -horizontalRadius; dz <= horizontalRadius; dz++) {
               BlockPos candidate = origin.offset(dx, dy, dz);
               if (this.isStandablePosition(candidate)) {
                  double distSqr = candidate.distSqr(origin);
                  if (distSqr < bestSqr) {
                     bestSqr = distSqr;
                     best = candidate.immutable();
                  }
               }
            }
         }
      }

      return best;
   }

   private boolean isStandablePosition(BlockPos feetPos) {
      if (feetPos.getY() <= this.level().getMinBuildHeight() + 1) {
         return false;
      } else if (feetPos.getY() >= this.level().getMaxBuildHeight() - 2) {
         return false;
      } else {
         BlockPos below = feetPos.below();
         BlockState belowState = this.level().getBlockState(below);
         if (!belowState.isFaceSturdy(this.level(), below, Direction.UP)) {
            return false;
         } else {
            EntityDimensions dimensions = this.getDimensions(Pose.STANDING);
            double halfWidth = (double)dimensions.width * 0.5;
            double x = (double)feetPos.getX() + 0.5;
            double y = (double)feetPos.getY();
            double z = (double)feetPos.getZ() + 0.5;
            AABB box = new AABB(x - halfWidth, y, z - halfWidth, x + halfWidth, y + (double)dimensions.height, z + halfWidth);
            return this.level().noCollision(this, box);
         }
      }
   }

   private double getSpiritAttackReachSqr(LivingEntity target) {
      return (double)(this.getBbWidth() * this.getBbWidth() + target.getBbWidth());
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.ABYSSAL_SPIRIT.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.35);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 10.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.1);
      builder = builder.add(Attributes.ATTACK_KNOCKBACK, 0.5);
      return builder.add(Attributes.FLYING_SPEED, 0.25);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         String loop = this.isPursuingAttackOrLightTarget() ? "idleangry" : "idle";
         return event.setAndContinue(RawAnimation.begin().thenLoop(loop));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 5L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
      } else {
         return PlayState.CONTINUE;
      }
   }

   private PlayState procedurePredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty") && event.getController().getAnimationState() == State.STOPPED
         || !this.animationprocedure.equals(this.prevAnim) && !this.animationprocedure.equals("empty")) {
         if (!this.animationprocedure.equals(this.prevAnim)) {
            event.getController().forceAnimationReset();
         }

         event.getController().setAnimation(RawAnimation.begin().thenPlay(this.animationprocedure));
         if (event.getController().getAnimationState() == State.STOPPED) {
            this.animationprocedure = "empty";
            event.getController().forceAnimationReset();
         }
      } else if (this.animationprocedure.equals("empty")) {
         this.prevAnim = "empty";
         return PlayState.STOP;
      }

      this.prevAnim = this.animationprocedure;
      return PlayState.CONTINUE;
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 5, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 5, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static final class BreakMobLightTargetGoal extends Goal {
      private final AbyssalSpiritEntity spirit;
      private final double speed;
      private final int searchRadius;
      private BlockPos targetPos = null;
      private int searchCooldown = 0;

      private BreakMobLightTargetGoal(AbyssalSpiritEntity spirit, double speed, int searchRadius) {
         this.spirit = spirit;
         this.speed = speed;
         this.searchRadius = searchRadius;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.spirit.getTarget() != null) {
            return false;
         } else if (this.spirit.level() instanceof ServerLevel serverLevel) {
            if (!ForgeEventFactory.getMobGriefingEvent(serverLevel, this.spirit)) {
               return false;
            } else if (this.searchCooldown > 0) {
               this.searchCooldown--;
               return false;
            } else {
               this.searchCooldown = 20 + this.spirit.getRandom().nextInt(30);
               this.targetPos = MobLightTargetIndex.findNearest(serverLevel, this.spirit.blockPosition(), this.searchRadius);
               return this.targetPos != null;
            }
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         if (this.spirit.getTarget() != null) {
            return false;
         } else if (this.targetPos == null) {
            return false;
         } else if (this.spirit.level() instanceof ServerLevel serverLevel) {
            if (!ForgeEventFactory.getMobGriefingEvent(serverLevel, this.spirit)) {
               return false;
            } else if (!this.spirit.level().isLoaded(this.targetPos)) {
               return false;
            } else {
               return !MobLightTargetIndex.isTarget(this.spirit.level().getBlockState(this.targetPos))
                  ? false
                  : this.spirit.blockPosition().distSqr(this.targetPos) <= (double)((this.searchRadius + 4) * (this.searchRadius + 4));
            }
         } else {
            return false;
         }
      }

      public void start() {
         this.spirit.lightTargetPos = this.targetPos;
         this.spirit.setSpiritPhasing(true);
      }

      public void stop() {
         this.spirit.lightTargetPos = null;
         this.targetPos = null;
      }

      public void tick() {
         if (this.targetPos != null) {
            if (this.spirit.level() instanceof ServerLevel serverLevel) {
               this.spirit.lightTargetPos = this.targetPos;
               this.spirit.setSpiritPhasing(true);
               Vec3 var3 = Vec3.atCenterOf(this.targetPos);
               this.spirit.getLookControl().setLookAt(var3.x, var3.y, var3.z, 30.0F, 30.0F);
               this.spirit.getMoveControl().setWantedPosition(var3.x, var3.y, var3.z, this.speed);
               if (this.spirit.distanceToSqr(var3) <= 4.0) {
                  serverLevel.destroyBlock(this.targetPos, false, this.spirit);
                  MobLightTargetIndex.refresh(serverLevel, this.targetPos);
                  this.spirit.lightTargetPos = null;
                  this.targetPos = null;
               }
            }
         }
      }
   }

   private static final class SpiritDirectAttackGoal extends Goal {
      private final AbyssalSpiritEntity spirit;
      private final double speed;
      private int attackCooldown = 0;

      private SpiritDirectAttackGoal(AbyssalSpiritEntity spirit, double speed) {
         this.spirit = spirit;
         this.speed = speed;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.spirit.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.spirit.getTarget();
         return target != null && target.isAlive();
      }

      public void start() {
         this.spirit.setSpiritPhasing(true);
      }

      public void stop() {
         this.attackCooldown = 0;
      }

      public void tick() {
         LivingEntity target = this.spirit.getTarget();
         if (target != null && target.isAlive()) {
            this.spirit.setSpiritPhasing(true);
            this.spirit.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.spirit.getMoveControl().setWantedPosition(target.getX(), target.getY() + (double)target.getBbHeight() * 0.5, target.getZ(), this.speed);
            if (this.attackCooldown > 0) {
               this.attackCooldown--;
            }

            double reachSqr = this.spirit.getSpiritAttackReachSqr(target);
            if (this.spirit.distanceToSqr(target) <= reachSqr && this.attackCooldown <= 0) {
               this.attackCooldown = 20;
               this.spirit.swing(InteractionHand.MAIN_HAND);
               this.spirit.doHurtTarget(target);
            }
         }
      }
   }
}
