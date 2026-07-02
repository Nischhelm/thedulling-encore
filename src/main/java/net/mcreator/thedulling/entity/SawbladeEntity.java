package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.animation.AnimationController.State;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SawbladeEntity extends Monster implements GeoEntity {
   private static final int MAX_LIFE_TICKS = 300;
   private static final double DRIVE_SPEED = 0.55;
   private static final double CLIMB_SPEED = 0.55;
   private static final double WALL_PRESS = 0.03;
   private static final double BOUNCE_BACK = 0.22;
   private static final int DIG_SOUND_INTERVAL = 5;
   private static final double DAMAGE_BOX_INFLATE = 0.1;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final ResourceKey<DamageType> SAWBLADE_DAMAGE_KEY = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "sawblade_damage")
   );
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> HAS_DIR = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Float> DIR_X = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DIR_Y = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DIR_Z = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> HURT_DULL_ALLIES = SynchedEntityData.defineId(SawbladeEntity.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean climbing = false;
   private int climbCooldown = 0;
   private int digSoundCooldown = 0;
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";

   public SawbladeEntity(SpawnEntity packet, Level world) {
      this((EntityType<SawbladeEntity>)ThedullingModEntities.SAWBLADE.get(), world);
   }

   public SawbladeEntity(EntityType<SawbladeEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setNoGravity(false);
      this.setMaxUpStep(0.0F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "sawblade1");
      this.entityData.define(OWNER_ID, -1);
      this.entityData.define(HAS_DIR, false);
      this.entityData.define(DIR_X, 0.0F);
      this.entityData.define(DIR_Y, 0.0F);
      this.entityData.define(DIR_Z, 1.0F);
      this.entityData.define(HURT_DULL_ALLIES, false);
   }

   public void setOwnerEntity(LivingEntity owner) {
      this.entityData.set(OWNER_ID, owner == null ? -1 : owner.getId());
   }

   public void setHurtDullAllies(boolean hurtDullAllies) {
      this.entityData.set(HURT_DULL_ALLIES, hurtDullAllies);
   }

   public boolean getHurtDullAllies() {
      return (Boolean)this.entityData.get(HURT_DULL_ALLIES);
   }

   public LivingEntity getOwnerEntity() {
      int id = (Integer)this.entityData.get(OWNER_ID);
      if (id < 0) {
         return null;
      } else {
         return this.level().getEntity(id) instanceof LivingEntity le ? le : null;
      }
   }

   public void setTravelDirection(Vec3 dir) {
      if (dir != null && !(dir.lengthSqr() < 1.0E-6)) {
         Vec3 n = dir.normalize();
         this.entityData.set(DIR_X, (float)n.x);
         this.entityData.set(DIR_Y, (float)n.y);
         this.entityData.set(DIR_Z, (float)n.z);
         this.entityData.set(HAS_DIR, true);
         this.faceFromDirection(n);
      }
   }

   private Vec3 getTravelDirection() {
      return new Vec3(
         (double)((Float)this.entityData.get(DIR_X)).floatValue(),
         (double)((Float)this.entityData.get(DIR_Y)).floatValue(),
         (double)((Float)this.entityData.get(DIR_Z)).floatValue()
      );
   }

   private boolean hasTravelDirection() {
      return (Boolean)this.entityData.get(HAS_DIR);
   }

   private void ensureDirectionInitialized() {
      if (!this.hasTravelDirection()) {
         LivingEntity owner = this.getOwnerEntity();
         Vec3 dir = owner != null ? owner.getLookAngle() : this.getLookAngle();
         this.setTravelDirection(dir);
      }
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean isInvulnerableTo(DamageSource source) {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   protected void pushEntities() {
   }

   public void push(Entity other) {
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("SawOwnerId", (Integer)this.entityData.get(OWNER_ID));
      compound.putBoolean("SawHasDir", (Boolean)this.entityData.get(HAS_DIR));
      compound.putFloat("SawDirX", (Float)this.entityData.get(DIR_X));
      compound.putFloat("SawDirY", (Float)this.entityData.get(DIR_Y));
      compound.putFloat("SawDirZ", (Float)this.entityData.get(DIR_Z));
      compound.putBoolean("SawHurtDullAllies", (Boolean)this.entityData.get(HURT_DULL_ALLIES));
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("SawOwnerId")) {
         this.entityData.set(OWNER_ID, compound.getInt("SawOwnerId"));
      }

      if (compound.contains("SawHasDir")) {
         this.entityData.set(HAS_DIR, compound.getBoolean("SawHasDir"));
      }

      if (compound.contains("SawDirX")) {
         this.entityData.set(DIR_X, compound.getFloat("SawDirX"));
      }

      if (compound.contains("SawDirY")) {
         this.entityData.set(DIR_Y, compound.getFloat("SawDirY"));
      }

      if (compound.contains("SawDirZ")) {
         this.entityData.set(DIR_Z, compound.getFloat("SawDirZ"));
      }

      if (compound.contains("SawHurtDullAllies")) {
         this.entityData.set(HURT_DULL_ALLIES, compound.getBoolean("SawHurtDullAllies"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(false);
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(2.5F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 10.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 0.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   public void tick() {
      if (!this.level().isClientSide) {
         this.ensureDirectionInitialized();
         this.faceFromDirection(this.getTravelDirection());
         if (this.tickCount >= 300) {
            this.discard();
            return;
         }

         this.applyDriveMotion();
      }

      super.tick();
      if (!this.level().isClientSide) {
         if ((this.tickCount & 1) == 0) {
            this.doPassThroughDamage();
         }

         this.doSurfaceEffects();
      }
   }

   private void applyDriveMotion() {
      if (this.climbCooldown > 0) {
         this.climbCooldown--;
      }

      Vec3 dir = this.getTravelDirection();
      Vec3 horiz = new Vec3(dir.x, 0.0, dir.z);
      if (horiz.lengthSqr() < 1.0E-6) {
         float yawRad = (this.getYRot() + 90.0F) * (float) (Math.PI / 180.0);
         horiz = new Vec3(Math.cos((double)yawRad), 0.0, Math.sin((double)yawRad));
      }

      horiz = horiz.normalize();
      Direction latchFace = this.computeLatchFace(horiz);
      boolean latched = latchFace != null;
      if (!latched) {
         this.climbing = false;
      } else if (!this.climbing) {
         if (!this.isForwardBlocked(horiz)) {
            Vec3 dm = this.getDeltaMovement();
            double y = dm.y;
            if (this.onGround()) {
               y = Math.min(y, -0.05);
            }

            this.setDeltaMovement(horiz.x * 0.55, y, horiz.z * 0.55);
            this.faceFromDirection(new Vec3(horiz.x, 0.0, horiz.z));
         } else {
            if (this.climbCooldown == 0 && this.isWallInFront(horiz)) {
               this.climbing = true;
            } else {
               Vec3 dm = this.getDeltaMovement();
               this.setDeltaMovement(dm.x - horiz.x * 0.22, dm.y, dm.z - horiz.z * 0.22);
               this.climbCooldown = 8;
            }
         }
      } else if (!this.isWallInFront(horiz)) {
         this.climbing = false;
         this.climbCooldown = 6;
      } else if (this.wouldCollide(new Vec3(horiz.x * 0.03, 0.55, horiz.z * 0.03))) {
         this.setDeltaMovement(-horiz.x * 0.22, -0.18, -horiz.z * 0.22);
         this.climbing = false;
         this.climbCooldown = 12;
      } else {
         this.setDeltaMovement(horiz.x * 0.03, 0.55, horiz.z * 0.03);
         this.faceFromDirection(new Vec3(horiz.x, 0.0, horiz.z));
      }
   }

   private Direction computeLatchFace(Vec3 horizDirNorm) {
      if (this.onGround()) {
         return Direction.DOWN;
      } else {
         Direction front = dirFromHorizontal(horizDirNorm);
         if (front != null && this.isSolidRelative(front)) {
            return front;
         } else {
            for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
               if (this.isSolidRelative(d)) {
                  return d;
               }
            }

            return null;
         }
      }
   }

   private boolean isSolidRelative(Direction d) {
      BlockPos p = this.blockPosition().relative(d);
      BlockState s = this.level().getBlockState(p);
      return s.isAir() ? false : !s.getCollisionShape(this.level(), p).isEmpty();
   }

   private boolean isForwardBlocked(Vec3 horizDirNorm) {
      Vec3 step = horizDirNorm.scale(0.55);
      return this.wouldCollide(new Vec3(step.x, 0.0, step.z));
   }

   private boolean isWallInFront(Vec3 horizDirNorm) {
      Direction front = dirFromHorizontal(horizDirNorm);
      if (front == null) {
         return false;
      } else {
         BlockPos check = BlockPos.containing(this.getX() + (double)front.getStepX() * 0.55, this.getY() + 0.6, this.getZ() + (double)front.getStepZ() * 0.55);
         BlockState s = this.level().getBlockState(check);
         return !s.isAir() && !s.getCollisionShape(this.level(), check).isEmpty();
      }
   }

   private boolean wouldCollide(Vec3 motion) {
      AABB next = this.getBoundingBox().move(motion);
      return !this.level().noCollision(this, next);
   }

   private static Direction dirFromHorizontal(Vec3 horizDirNorm) {
      double ax = Math.abs(horizDirNorm.x);
      double az = Math.abs(horizDirNorm.z);
      if (ax < 1.0E-6 && az < 1.0E-6) {
         return null;
      } else if (ax > az) {
         return horizDirNorm.x > 0.0 ? Direction.EAST : Direction.WEST;
      } else {
         return horizDirNorm.z > 0.0 ? Direction.SOUTH : Direction.NORTH;
      }
   }

   private void faceFromDirection(Vec3 dir) {
      if (dir != null) {
         Vec3 n = dir.normalize();
         if (!(n.lengthSqr() < 1.0E-6)) {
            float yaw = (float)(Mth.atan2(n.z, n.x) * (180.0 / Math.PI)) - 90.0F;
            double horiz = Math.sqrt(n.x * n.x + n.z * n.z);
            float pitch = (float)(-(Mth.atan2(n.y, horiz) * (180.0 / Math.PI)));
            this.setYRot(yaw);
            this.yRotO = yaw;
            this.setXRot(pitch);
            this.xRotO = pitch;
            this.setYHeadRot(yaw);
            this.yHeadRotO = yaw;
            this.yBodyRot = yaw;
            this.yBodyRotO = yaw;
         }
      }
   }

   private void doPassThroughDamage() {
      AABB box = this.getBoundingBox().inflate(0.1);
      LivingEntity owner = this.getOwnerEntity();

      for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive())) {
         if (target != this && (owner == null || target != owner) && (this.getHurtDullAllies() || !target.getType().is(DULL_TAG))) {
            DamageSource src = this.sawbladeDamageSource(owner);
            boolean hurt = target.hurt(src, 4.0F);
            if (hurt) {
               this.level()
                  .playSound(null, target.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 0.55F, 0.75F + this.random.nextFloat() * 0.6F);
            }
         }
      }
   }

   private DamageSource sawbladeDamageSource(LivingEntity owner) {
      Reference<DamageType> holder = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SAWBLADE_DAMAGE_KEY);
      return new DamageSource(holder, this, owner);
   }

   private void doSurfaceEffects() {
      Direction latch = this.computeLatchFace(this.dirFromVecOrFacing());
      if (latch != null) {
         BlockPos latchPos = this.blockPosition().relative(latch);
         BlockState latchState = this.level().getBlockState(latchPos);
         if (!latchState.isAir()) {
            if (this.level() instanceof ServerLevel sl) {
               Direction away = latch.getOpposite();
               double vx = (double)away.getStepX() * 0.1 + (this.random.nextDouble() - 0.5) * 0.05;
               double vy = (double)away.getStepY() * 0.1 + this.random.nextDouble() * 0.05;
               double vz = (double)away.getStepZ() * 0.1 + (this.random.nextDouble() - 0.5) * 0.05;
               sl.sendParticles(
                  new BlockParticleOption(ParticleTypes.BLOCK, latchState), this.getX(), this.getY() + 0.15, this.getZ(), 2, 0.08, 0.04, 0.08, 0.0
               );
               sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, latchState), this.getX(), this.getY() + 0.15, this.getZ(), 1, vx, vy, vz, 0.0);
            }

            if (this.digSoundCooldown > 0) {
               this.digSoundCooldown--;
            } else {
               this.digSoundCooldown = 5;
               SoundType st = latchState.getSoundType(this.level(), latchPos, this);
               SoundEvent hit = st.getHitSound();
               this.level().playSound(null, this.blockPosition(), hit, SoundSource.BLOCKS, 0.45F, 0.7F + this.random.nextFloat() * 0.6F);
            }
         }
      }
   }

   private Vec3 dirFromVecOrFacing() {
      Vec3 dir = this.getTravelDirection();
      Vec3 horiz = new Vec3(dir.x, 0.0, dir.z);
      if (horiz.lengthSqr() > 1.0E-6) {
         return horiz.normalize();
      } else {
         float yawRad = (this.getYRot() + 90.0F) * (float) (Math.PI / 180.0);
         return new Vec3(Math.cos((double)yawRad), 0.0, Math.sin((double)yawRad)).normalize();
      }
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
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
      if (this.deathTime == 0) {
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 0, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
