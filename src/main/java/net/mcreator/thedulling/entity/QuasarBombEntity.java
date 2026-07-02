package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModSounds;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import org.jetbrains.annotations.Nullable;

public class QuasarBombEntity extends Projectile {
   public static final float BASE_RADIUS = 2.5F;
   public static final int CHARGE_TICKS = 40;
   public static final int MAX_LIFETIME_TICKS = 200;
   public static final int DETONATION_TICKS = 10;
   public static final double SPEED = 0.35;
   private static final EntityDataAccessor<Boolean> LAUNCHED = SynchedEntityData.defineId(QuasarBombEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DETONATING = SynchedEntityData.defineId(QuasarBombEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DETONATION_AGE = SynchedEntityData.defineId(QuasarBombEntity.class, EntityDataSerializers.INT);
   @Nullable
   private UUID targetUUID;
   private double fallbackDirX = 0.0;
   private double fallbackDirY = 0.0;
   private double fallbackDirZ = 1.0;

   public QuasarBombEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends QuasarBombEntity>)ThedullingModEntities.QUASAR_BOMB.get(), world);
   }

   public QuasarBombEntity(EntityType<? extends QuasarBombEntity> type, Level world) {
      super(type, world);
      this.noPhysics = false;
   }

   public QuasarBombEntity(Level world, LivingEntity owner) {
      this((EntityType<? extends QuasarBombEntity>)ThedullingModEntities.QUASAR_BOMB.get(), world);
      this.setOwner(owner);
      this.moveTo(owner.getX(), owner.getEyeY() - 0.15, owner.getZ(), owner.getYRot(), owner.getXRot());
   }

   protected void defineSynchedData() {
      this.entityData.define(LAUNCHED, false);
      this.entityData.define(DETONATING, false);
      this.entityData.define(DETONATION_AGE, 0);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(LAUNCHED, tag.getBoolean("Launched"));
      this.entityData.set(DETONATING, tag.getBoolean("Detonating"));
      this.entityData.set(DETONATION_AGE, tag.getInt("DetonationAge"));
      if (tag.hasUUID("Target")) {
         this.targetUUID = tag.getUUID("Target");
      } else {
         this.targetUUID = null;
      }

      this.fallbackDirX = tag.getDouble("FallbackDirX");
      this.fallbackDirY = tag.getDouble("FallbackDirY");
      this.fallbackDirZ = tag.getDouble("FallbackDirZ");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putBoolean("Launched", this.hasLaunched());
      tag.putBoolean("Detonating", this.isDetonating());
      tag.putInt("DetonationAge", this.getDetonationAge());
      if (this.targetUUID != null) {
         tag.putUUID("Target", this.targetUUID);
      }

      tag.putDouble("FallbackDirX", this.fallbackDirX);
      tag.putDouble("FallbackDirY", this.fallbackDirY);
      tag.putDouble("FallbackDirZ", this.fallbackDirZ);
   }

   public void initFromShooter(LivingEntity owner, @Nullable LivingEntity target) {
      this.setOwner(owner);
      this.moveTo(owner.getX(), owner.getEyeY() - 0.15, owner.getZ(), owner.getYRot(), owner.getXRot());
      Vec3 dir;
      if (target != null) {
         this.targetUUID = target.getUUID();
         dir = target.getEyePosition().subtract(this.position()).normalize();
      } else {
         this.targetUUID = null;
         dir = owner.getLookAngle().normalize();
      }

      if (dir.lengthSqr() < 1.0E-6) {
         dir = new Vec3(0.0, 0.0, 1.0);
      }

      this.fallbackDirX = dir.x;
      this.fallbackDirY = dir.y;
      this.fallbackDirZ = dir.z;
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide) {
         this.level()
            .playSound(null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ThedullingModSounds.QUASAR_CAST.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
      }
   }

   public void tick() {
      super.tick();
      if (!this.hasLaunched() && !this.isDetonating()) {
         this.setDeltaMovement(Vec3.ZERO);
      }

      if (this.isDetonating()) {
         this.setDeltaMovement(Vec3.ZERO);
         this.noPhysics = true;
         if (!this.level().isClientSide) {
            int newAge = this.getDetonationAge() + 1;
            this.entityData.set(DETONATION_AGE, newAge);
            if (newAge >= 10) {
               this.discard();
            }
         }
      } else if (!this.level().isClientSide && this.tickCount >= 200) {
         this.beginDetonation();
      } else if (!this.hasLaunched()) {
         if (!this.level().isClientSide && this.tickCount >= 40) {
            this.launchNow();
         }
      } else {
         Vec3 delta = this.getDeltaMovement();
         if (!this.level().isClientSide) {
            if (delta.lengthSqr() > 1.0E-8) {
               Vec3 nextCenter = this.position().add(delta);
               if (this.wouldOverlapSolidOrLiquid(nextCenter)) {
                  this.beginDetonation();
                  return;
               }

               this.move(MoverType.SELF, delta);
               this.checkInsideBlocks();
               this.updateRotationFromMotion(delta);
            }
         } else if (delta.lengthSqr() > 1.0E-8) {
            this.move(MoverType.SELF, delta);
            this.updateRotationFromMotion(delta);
         }
      }
   }

   private void launchNow() {
      Vec3 dir = this.resolveLaunchDirection();
      if (dir.lengthSqr() < 1.0E-8) {
         dir = new Vec3(this.fallbackDirX, this.fallbackDirY, this.fallbackDirZ);
      }

      if (dir.lengthSqr() < 1.0E-8) {
         dir = new Vec3(0.0, 0.0, 1.0);
      }

      dir = dir.normalize();
      this.setDeltaMovement(dir.scale(0.35));
      this.entityData.set(LAUNCHED, true);
      this.noPhysics = false;
      this.hasImpulse = true;
      this.updateRotationFromMotion(this.getDeltaMovement());
   }

   private Vec3 resolveLaunchDirection() {
      Entity owner = this.getOwner();
      if (this.level() instanceof ServerLevel serverLevel && this.targetUUID != null) {
         Entity target = serverLevel.getEntity(this.targetUUID);
         if (target != null && target.isAlive()) {
            Vec3 aimPoint;
            if (target instanceof LivingEntity living) {
               aimPoint = living.getEyePosition();
            } else {
               aimPoint = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            }

            Vec3 dir = aimPoint.subtract(this.position());
            if (dir.lengthSqr() > 1.0E-8) {
               return dir.normalize();
            }
         }
      }

      if (owner instanceof LivingEntity livingOwner) {
         Vec3 dir = livingOwner.getLookAngle();
         if (dir.lengthSqr() > 1.0E-8) {
            return dir.normalize();
         }
      }

      return new Vec3(this.fallbackDirX, this.fallbackDirY, this.fallbackDirZ).normalize();
   }

   private boolean wouldOverlapSolidOrLiquid(Vec3 nextCenter) {
      AABB probeBox = new AABB(nextCenter.x - 2.5, nextCenter.y - 2.5, nextCenter.z - 2.5, nextCenter.x + 2.5, nextCenter.y + 2.5, nextCenter.z + 2.5);
      VoxelShape probeShape = Shapes.create(probeBox);
      int minX = Mth.floor(probeBox.minX);
      int minY = Mth.floor(probeBox.minY);
      int minZ = Mth.floor(probeBox.minZ);
      int maxX = Mth.floor(probeBox.maxX);
      int maxY = Mth.floor(probeBox.maxY);
      int maxZ = Mth.floor(probeBox.maxZ);
      MutableBlockPos pos = new MutableBlockPos();

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               pos.set(x, y, z);
               FluidState fluid = this.level().getFluidState(pos);
               if (!fluid.isEmpty()) {
                  return true;
               }

               BlockState state = this.level().getBlockState(pos);
               if (!state.isAir()) {
                  VoxelShape shape = state.getCollisionShape(this.level(), pos);
                  if (!shape.isEmpty() && Shapes.joinIsNotEmpty(shape.move((double)x, (double)y, (double)z), probeShape, BooleanOp.AND)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private void beginDetonation() {
      if (!this.isDetonating()) {
         this.entityData.set(DETONATING, true);
         this.entityData.set(DETONATION_AGE, 0);
         this.entityData.set(LAUNCHED, false);
         this.setDeltaMovement(Vec3.ZERO);
         this.noPhysics = true;
         if (!this.level().isClientSide) {
            this.level().explode(this.getOwner(), this.getX(), this.getY(), this.getZ(), 10.0F, ExplosionInteraction.MOB);
            this.level()
               .playSound(
                  null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2.0F, 0.4F + this.random.nextFloat() * 0.2F
               );
         }
      }
   }

   private void updateRotationFromMotion(Vec3 motion) {
      double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
      if (horizontal > 1.0E-6 || Math.abs(motion.y) > 1.0E-6) {
         this.setYRot((float)(Math.atan2(motion.x, motion.z) * (180.0 / Math.PI)));
         this.setXRot((float)(-(Math.atan2(motion.y, horizontal) * (180.0 / Math.PI))));
         this.yRotO = this.getYRot();
         this.xRotO = this.getXRot();
      }
   }

   public boolean hasLaunched() {
      return (Boolean)this.entityData.get(LAUNCHED);
   }

   public boolean isDetonating() {
      return (Boolean)this.entityData.get(DETONATING);
   }

   public int getDetonationAge() {
      return (Integer)this.entityData.get(DETONATION_AGE);
   }

   public float getVisualOuterRadius(float partialTick) {
      float visualAge = (float)this.tickCount + partialTick;
      if (this.isDetonating()) {
         float t = Mth.clamp(((float)this.getDetonationAge() + partialTick) / 10.0F, 0.0F, 1.0F);
         float eased = easeOutCubic(t);
         return Mth.lerp(eased, 2.5F, 15.0F);
      } else if (visualAge < 40.0F) {
         float t = visualAge / 40.0F;
         float grow = smoothstep(t);
         float pulse = 1.0F + Mth.sin(visualAge * 0.95F) * 0.34F * (0.25F + 0.75F * grow);
         return Math.max(0.01F, 2.5F * grow * pulse);
      } else {
         float pulse = 1.0F + Mth.sin(visualAge * 0.35F) * 0.08F;
         return 2.5F * pulse;
      }
   }

   public float getVisualAlphaScale(float partialTick) {
      float visualAge = (float)this.tickCount + partialTick;
      if (this.isDetonating()) {
         float t = Mth.clamp(((float)this.getDetonationAge() + partialTick) / 10.0F, 0.0F, 1.0F);
         return (float)Math.pow((double)(1.0F - t), 3.0);
      } else if (visualAge < 40.0F) {
         float t = visualAge / 40.0F;
         return 0.25F + 0.75F * smoothstep(t);
      } else {
         return 1.0F;
      }
   }

   private static float smoothstep(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static float easeOutCubic(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   public boolean isNoGravity() {
      return true;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.scalable(0.5F, 0.5F);
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 1.6777216E7;
   }
}
