package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

public class SpikeTrapEntity extends Entity {
   private static final EntityDataAccessor<Float> ORIGIN_X = SynchedEntityData.defineId(SpikeTrapEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> GROUND_Y = SynchedEntityData.defineId(SpikeTrapEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> ORIGIN_Z = SynchedEntityData.defineId(SpikeTrapEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SpikeTrapEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> STATE_TIME = SynchedEntityData.defineId(SpikeTrapEntity.class, EntityDataSerializers.INT);
   private static final TagKey<EntityType<?>> STONY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "spikeable"));
   private static final int STATE_RISING = 0;
   private static final int STATE_WAITING = 1;
   private static final int STATE_TRAPPED = 2;
   private static final int STATE_RETRACTING = 3;
   private static final int RISE_TICKS = 10;
   private static final int STAY_AFTER_RISE_TICKS = 5;
   private static final int DESCEND_TICKS = 5;
   private UUID trappedTargetUUID;
   private UUID preferredTargetUUID;

   public SpikeTrapEntity(EntityType<? extends SpikeTrapEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
      this.refreshDimensions();
   }

   public void setOrigin(double x, int groundY, double z) {
      this.entityData.set(ORIGIN_X, (float)x);
      this.entityData.set(GROUND_Y, groundY);
      this.entityData.set(ORIGIN_Z, (float)z);
      this.updatePositionForCurrentState();
   }

   public void setPreferredTarget(Entity entity) {
      this.preferredTargetUUID = entity != null ? entity.getUUID() : null;
   }

   private double getOriginX() {
      return (double)((Float)this.entityData.get(ORIGIN_X)).floatValue();
   }

   private int getGroundY() {
      return (Integer)this.entityData.get(GROUND_Y);
   }

   private double getOriginZ() {
      return (double)((Float)this.entityData.get(ORIGIN_Z)).floatValue();
   }

   private int getState() {
      return (Integer)this.entityData.get(STATE);
   }

   private void setState(int state) {
      this.entityData.set(STATE, state);
   }

   private int getStateTime() {
      return (Integer)this.entityData.get(STATE_TIME);
   }

   private void setStateTime(int time) {
      this.entityData.set(STATE_TIME, time);
   }

   private double getTopBaseY() {
      return (double)this.getGroundY() + 1.0;
   }

   private double getHiddenBaseY() {
      return this.getTopBaseY() - 4.0;
   }

   private boolean hasValidTrapBlock() {
      BlockPos pos = BlockPos.containing(this.getOriginX(), (double)this.getGroundY(), this.getOriginZ());
      BlockState state = this.level().getBlockState(pos);
      return state.is((Block)ThedullingModBlocks.SPIKE_TRAP.get());
   }

   private void startRetracting() {
      if (this.getState() != 3) {
         this.setState(3);
         this.setStateTime(0);
      }
   }

   private void playRiseSound() {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shing"));
      if (sound != null) {
         this.level().playSound(null, this.getOriginX(), this.getTopBaseY(), this.getOriginZ(), sound, SoundSource.BLOCKS, 1.0F, 1.0F);
      }
   }

   private void updatePositionForCurrentState() {
      double currentBaseY;
      if (this.getState() == 0) {
         double progress = Mth.clamp((double)this.getStateTime() / 10.0, 0.0, 1.0);
         currentBaseY = Mth.lerp(progress, this.getHiddenBaseY(), this.getTopBaseY());
      } else if (this.getState() != 1 && this.getState() != 2) {
         double progress = Mth.clamp((double)this.getStateTime() / 5.0, 0.0, 1.0);
         currentBaseY = Mth.lerp(progress, this.getTopBaseY(), this.getHiddenBaseY());
      } else {
         currentBaseY = this.getTopBaseY();
      }

      this.setPos(this.getOriginX(), currentBaseY, this.getOriginZ());
   }

   private boolean isValidStonyTarget(LivingEntity living) {
      return living != null && living.isAlive() && living.getType().is(STONY_TAG);
   }

   private LivingEntity getTrackedTarget(UUID uuid) {
      if (uuid != null && this.level() instanceof ServerLevel serverLevel) {
         return serverLevel.getEntity(uuid) instanceof LivingEntity living ? living : null;
      } else {
         return null;
      }
   }

   private LivingEntity findTrapCandidate() {
      AABB box = this.getBoundingBox().inflate(0.05);
      LivingEntity preferred = this.getTrackedTarget(this.preferredTargetUUID);
      if (this.isValidStonyTarget(preferred) && preferred.getBoundingBox().intersects(box)) {
         return preferred;
      } else {
         for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (this.isValidStonyTarget(living)) {
               return living;
            }
         }

         return null;
      }
   }

   private void trapTarget(LivingEntity living) {
      this.trappedTargetUUID = living.getUUID();
      this.setState(2);
      this.setStateTime(0);
      this.updatePositionForCurrentState();
      this.holdTargetStill(living);
   }

   private LivingEntity getTrappedTarget() {
      return this.getTrackedTarget(this.trappedTargetUUID);
   }

   private void holdTargetStill(LivingEntity living) {
      if (living instanceof Mob mob) {
         mob.getNavigation().stop();
      }

      living.setDeltaMovement(Vec3.ZERO);
      living.hurtMarked = true;
      living.fallDistance = 0.0F;
      living.setOnGround(true);
      living.setPos(this.getOriginX(), this.getTopBaseY(), this.getOriginZ());
   }

   private DamageSource spikeDamageSource() {
      return this.damageSources().generic();
   }

   protected void defineSynchedData() {
      this.entityData.define(ORIGIN_X, 0.0F);
      this.entityData.define(GROUND_Y, 0);
      this.entityData.define(ORIGIN_Z, 0.0F);
      this.entityData.define(STATE, 0);
      this.entityData.define(STATE_TIME, 0);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("OriginX")) {
         this.entityData.set(ORIGIN_X, tag.getFloat("OriginX"));
      }

      if (tag.contains("GroundY")) {
         this.entityData.set(GROUND_Y, tag.getInt("GroundY"));
      }

      if (tag.contains("OriginZ")) {
         this.entityData.set(ORIGIN_Z, tag.getFloat("OriginZ"));
      }

      if (tag.contains("State")) {
         this.entityData.set(STATE, tag.getInt("State"));
      }

      if (tag.contains("StateTime")) {
         this.entityData.set(STATE_TIME, tag.getInt("StateTime"));
      }

      if (tag.hasUUID("TrappedTarget")) {
         this.trappedTargetUUID = tag.getUUID("TrappedTarget");
      }

      if (tag.hasUUID("PreferredTarget")) {
         this.preferredTargetUUID = tag.getUUID("PreferredTarget");
      }

      this.updatePositionForCurrentState();
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("OriginX", (Float)this.entityData.get(ORIGIN_X));
      tag.putInt("GroundY", (Integer)this.entityData.get(GROUND_Y));
      tag.putFloat("OriginZ", (Float)this.entityData.get(ORIGIN_Z));
      tag.putInt("State", (Integer)this.entityData.get(STATE));
      tag.putInt("StateTime", (Integer)this.entityData.get(STATE_TIME));
      if (this.trappedTargetUUID != null) {
         tag.putUUID("TrappedTarget", this.trappedTargetUUID);
      }

      if (this.preferredTargetUUID != null) {
         tag.putUUID("PreferredTarget", this.preferredTargetUUID);
      }
   }

   public void tick() {
      super.tick();
      this.noPhysics = true;
      this.setNoGravity(true);
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide) {
         if (this.tickCount == 1 && !this.hasValidTrapBlock()) {
            this.discard();
            return;
         }

         if (!this.hasValidTrapBlock() && this.getState() != 3) {
            this.startRetracting();
         }

         switch (this.getState()) {
            case 0:
               int txx = this.getStateTime() + 1;
               this.setStateTime(txx);
               if (txx == 1) {
                  this.playRiseSound();
               }

               LivingEntity candidatex = this.findTrapCandidate();
               if (candidatex != null) {
                  this.trapTarget(candidatex);
               } else if (txx >= 10) {
                  this.setState(1);
                  this.setStateTime(0);
               }
               break;
            case 1:
               int tx = this.getStateTime() + 1;
               this.setStateTime(tx);
               LivingEntity candidate = this.findTrapCandidate();
               if (candidate != null) {
                  this.trapTarget(candidate);
               } else if (tx >= 5) {
                  this.startRetracting();
               }
               break;
            case 2:
               LivingEntity trapped = this.getTrappedTarget();
               if (this.hasValidTrapBlock() && this.isValidStonyTarget(trapped)) {
                  this.holdTargetStill(trapped);
                  int txxx = this.getStateTime() + 1;
                  this.setStateTime(txxx);
                  if (txxx % 10 == 0) {
                     trapped.hurt(this.spikeDamageSource(), 4.0F);
                  }
               } else {
                  this.startRetracting();
               }
               break;
            case 3:
               int t = this.getStateTime() + 1;
               this.setStateTime(t);
               if (t >= 5) {
                  this.discard();
                  return;
               }
         }
      }

      this.updatePositionForCurrentState();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.fixed(1.0F, 1.0F);
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public void push(Entity entity) {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
