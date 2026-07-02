package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

public class AncientSquidEntity extends PathfinderMob {
   private static final EntityDataAccessor<Float> DATA_TX = SynchedEntityData.defineId(AncientSquidEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_TY = SynchedEntityData.defineId(AncientSquidEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DATA_TZ = SynchedEntityData.defineId(AncientSquidEntity.class, EntityDataSerializers.FLOAT);
   private static final float BASE_ROTATION_VELOCITY_MIN = 0.08F;
   private static final float BASE_ROTATION_VELOCITY_MAX = 0.14F;
   private static final double FLUID_ESCAPE_Y = 0.48;
   private static final double FLUID_DRAG_XZ = 0.4;
   public float xBodyRotO;
   public float xBodyRot;
   public float zBodyRotO;
   public float zBodyRot;
   public float oldTentacleAngle;
   public float tentacleAngle;
   private float oldTentacleMovement;
   private float tentacleMovement;
   private float rotationVelocity;
   private float movementSpeed;
   private float rotateSpeed;
   private float tx;
   private float ty;
   private float tz;

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(DATA_TX, 0.0F);
      this.entityData.define(DATA_TY, 0.0F);
      this.entityData.define(DATA_TZ, 0.0F);
   }

   public AncientSquidEntity(EntityType<? extends AncientSquidEntity> type, Level level) {
      super(type, level);
      this.xpReward = 10;
      this.setNoGravity(true);
      this.rotationVelocity = randomRotationVelocity(this.random);
      this.movementSpeed = 0.0F;
      this.rotateSpeed = 0.0F;
      this.tx = 0.0F;
      this.ty = 0.0F;
      this.tz = 0.0F;
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 16.0)
         .add(Attributes.MOVEMENT_SPEED, 0.18)
         .add(Attributes.FLYING_SPEED, 0.18)
         .add(Attributes.FOLLOW_RANGE, 16.0);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new AncientSquidEntity.AncientSquidFloatOutOfFluidGoal(this));
      this.goalSelector.addGoal(1, new AncientSquidEntity.AncientSquidRandomMovementGoal(this));
   }

   protected PathNavigation createNavigation(Level level) {
      FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
      navigation.setCanOpenDoors(false);
      navigation.setCanFloat(true);
      navigation.setCanPassDoors(true);
      return navigation;
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      this.resetFallDistance();
      this.setAirSupply(this.getMaxAirSupply());
      this.clearFire();
      this.xBodyRotO = this.xBodyRot;
      this.zBodyRotO = this.zBodyRot;
      this.oldTentacleAngle = this.tentacleAngle;
      this.oldTentacleMovement = this.tentacleMovement;
      this.tentacleMovement = this.tentacleMovement + this.rotationVelocity;
      if (this.tentacleMovement > (float) (Math.PI * 2)) {
         this.tentacleMovement -= (float) (Math.PI * 2);
         if (!this.level().isClientSide && this.random.nextInt(10) == 0) {
            this.rotationVelocity = randomRotationVelocity(this.random);
         }
      }

      boolean inForbiddenFluid = isForbiddenFluid(this.level(), this.blockPosition());
      if (inForbiddenFluid) {
         this.handleForbiddenFluid();
      } else {
         this.handleAirMovement();
      }

      this.move(MoverType.SELF, this.getDeltaMovement());
   }

   private void handleAirMovement() {
      this.tx = (Float)this.entityData.get(DATA_TX);
      this.ty = (Float)this.entityData.get(DATA_TY);
      this.tz = (Float)this.entityData.get(DATA_TZ);
      if (this.tentacleMovement < (float) Math.PI) {
         float phase = this.tentacleMovement / (float) Math.PI;
         this.tentacleAngle = Mth.sin(phase * phase * (float) Math.PI) * (float) Math.PI * 0.25F;
         if (phase > 0.72F) {
            this.movementSpeed = 1.35F;
            this.rotateSpeed = 1.0F;
         } else {
            this.rotateSpeed *= 0.92F;
         }
      } else {
         this.tentacleAngle = 0.0F;
         this.movementSpeed *= 0.97F;
         this.rotateSpeed *= 0.985F;
      }

      this.setDeltaMovement((double)(this.tx * this.movementSpeed), (double)(this.ty * this.movementSpeed), (double)(this.tz * this.movementSpeed));
      Vec3 motion = this.getDeltaMovement();
      double horizontal = motion.horizontalDistance();
      if (!(horizontal > 1.0E-6) && !(Math.abs(motion.y) > 1.0E-6)) {
         this.xBodyRot = this.xBodyRot + (0.0F - this.xBodyRot) * 0.05F;
      } else {
         float targetYaw = -((float)Mth.atan2(motion.x, motion.z)) * (180.0F / (float)Math.PI);
         this.setYRot(this.getYRot() + (targetYaw - this.getYRot()) * 0.1F);
         this.yBodyRot = this.getYRot();
         this.yHeadRot = this.getYRot();
         this.zBodyRot = this.zBodyRot + (float) Math.PI * this.rotateSpeed * 1.5F;
         float targetXBodyRot = -((float)Mth.atan2(horizontal, motion.y)) * (180.0F / (float)Math.PI);
         this.xBodyRot = this.xBodyRot + (targetXBodyRot - this.xBodyRot) * 0.1F;
      }
   }

   private void handleForbiddenFluid() {
      this.tentacleAngle = Mth.abs(Mth.sin(this.tentacleMovement)) * (float) Math.PI * 0.25F;
      Vec3 cur = this.getDeltaMovement();
      this.setDeltaMovement(cur.x * 0.4, Math.max(cur.y, 0.0) + 0.48, cur.z * 0.4);
      Vec3 motion = this.getDeltaMovement();
      double horizontal = motion.horizontalDistance();
      float targetYaw = -((float)Mth.atan2(motion.x, motion.z)) * (180.0F / (float)Math.PI);
      this.setYRot(this.getYRot() + (targetYaw - this.getYRot()) * 0.08F);
      this.yBodyRot = this.getYRot();
      this.yHeadRot = this.getYRot();
      float targetXBodyRot = -((float)Mth.atan2(horizontal, motion.y)) * (180.0F / (float)Math.PI);
      this.xBodyRot = this.xBodyRot + (targetXBodyRot - this.xBodyRot) * 0.18F;
      this.zBodyRot += 0.12566371F;
   }

   public void travel(Vec3 travelVector) {
   }

   public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean fireImmune() {
      return true;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public boolean isPushable() {
      return true;
   }

   protected SoundEvent getAmbientSound() {
      return SoundEvents.SQUID_AMBIENT;
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.SQUID_HURT;
   }

   protected SoundEvent getDeathSound() {
      return SoundEvents.SQUID_DEATH;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return true;
   }

   public void setMovementVector(float x, float y, float z) {
      this.tx = x;
      this.ty = y;
      this.tz = z;
      this.entityData.set(DATA_TX, x);
      this.entityData.set(DATA_TY, y);
      this.entityData.set(DATA_TZ, z);
   }

   public boolean hasMovementVector() {
      return this.tx != 0.0F || this.ty != 0.0F || this.tz != 0.0F;
   }

   private static float randomRotationVelocity(RandomSource random) {
      return 0.08F + random.nextFloat() * 0.060000002F;
   }

   private static boolean isForbiddenFluid(Level level, BlockPos pos) {
      FluidState here = level.getFluidState(pos);
      FluidState above = level.getFluidState(pos.above());
      return !here.isEmpty() || !above.isEmpty();
   }

   public static boolean canSpawn(EntityType<AncientSquidEntity> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
      if (!level.getFluidState(pos).isEmpty()) {
         return false;
      } else if (!level.getFluidState(pos.above()).isEmpty()) {
         return false;
      } else {
         return !level.getBlockState(pos).isAir() ? false : level.getBlockState(pos.above()).isAir();
      }
   }

   private static class AncientSquidFloatOutOfFluidGoal extends Goal {
      private final AncientSquidEntity squid;

      private AncientSquidFloatOutOfFluidGoal(AncientSquidEntity squid) {
         this.squid = squid;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         return AncientSquidEntity.isForbiddenFluid(this.squid.level(), this.squid.blockPosition());
      }

      public boolean canContinueToUse() {
         return AncientSquidEntity.isForbiddenFluid(this.squid.level(), this.squid.blockPosition());
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.squid.setMovementVector(0.0F, 1.0F, 0.0F);
      }

      public void tick() {
         this.squid.setMovementVector(0.0F, 1.0F, 0.0F);
      }
   }

   private static class AncientSquidRandomMovementGoal extends Goal {
      private final AncientSquidEntity squid;
      private int nextDirectionChange = 0;

      private AncientSquidRandomMovementGoal(AncientSquidEntity squid) {
         this.squid = squid;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         return true;
      }

      public boolean canContinueToUse() {
         return true;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         if (!AncientSquidEntity.isForbiddenFluid(this.squid.level(), this.squid.blockPosition())) {
            if (--this.nextDirectionChange <= 0 || !this.squid.hasMovementVector()) {
               this.nextDirectionChange = 80 + this.squid.getRandom().nextInt(61);
               float angle = this.squid.getRandom().nextFloat() * (float) (Math.PI * 2);
               float horizontal = 0.11F + this.squid.getRandom().nextFloat() * 0.1F;
               float y = -0.03F + this.squid.getRandom().nextFloat() * 0.06F;
               float x = Mth.cos(angle) * horizontal;
               float z = Mth.sin(angle) * horizontal;
               if (this.squid.onGround()) {
                  y = 0.24F + this.squid.getRandom().nextFloat() * 0.1F;
               }

               BlockPos lookAhead = BlockPos.containing(this.squid.position().add((double)x * 6.0, (double)y * 6.0, (double)z * 6.0));
               if (AncientSquidEntity.isForbiddenFluid(this.squid.level(), lookAhead)) {
                  x *= 0.2F;
                  z *= 0.2F;
                  y = 0.42F;
               }

               this.squid.setMovementVector(x, y, z);
            }
         }
      }
   }
}
