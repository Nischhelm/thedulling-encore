package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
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

public class DullwyrmBodyEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DullwyrmBodyEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DullwyrmBodyEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DullwyrmBodyEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> HEAD_ID = SynchedEntityData.defineId(DullwyrmBodyEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PARENT_ID = SynchedEntityData.defineId(DullwyrmBodyEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> SEGMENT_INDEX = SynchedEntityData.defineId(DullwyrmBodyEntity.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   String prevAnim = "empty";
   private static final double SEGMENT_SPACING = 1.0;
   private static final double FOLLOW_STRENGTH = 0.4;

   public DullwyrmBodyEntity(SpawnEntity packet, Level world) {
      this((EntityType<DullwyrmBodyEntity>)ThedullingModEntities.DULLWYRM_BODY.get(), world);
   }

   public DullwyrmBodyEntity(EntityType<DullwyrmBodyEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.0F);
      this.setPersistenceRequired();
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "dullwyrm1");
      this.entityData.define(HEAD_ID, -1);
      this.entityData.define(PARENT_ID, -1);
      this.entityData.define(SEGMENT_INDEX, 0);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public void setHeadId(int id) {
      this.entityData.set(HEAD_ID, id);
   }

   public void setParentId(int id) {
      this.entityData.set(PARENT_ID, id);
   }

   public void setSegmentIndex(int index) {
      this.entityData.set(SEGMENT_INDEX, index);
   }

   public int getHeadId() {
      return (Integer)this.entityData.get(HEAD_ID);
   }

   public int getParentId() {
      return (Integer)this.entityData.get(PARENT_ID);
   }

   public int getSegmentIndex() {
      return (Integer)this.entityData.get(SEGMENT_INDEX);
   }

   public DullwyrmHeadEntity getHeadEntity() {
      int id = this.getHeadId();
      if (id < 0) {
         return null;
      } else {
         Entity e = this.level().getEntity(id);
         return e instanceof DullwyrmHeadEntity ? (DullwyrmHeadEntity)e : null;
      }
   }

   public Entity getParentEntity() {
      int id = this.getParentId();
      return id < 0 ? null : this.level().getEntity(id);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      DullwyrmHeadEntity head = this.getHeadEntity();
      return head != null && head.isAlive() ? head.hurt(source, amount) : super.hurt(source, amount);
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("HeadId", this.getHeadId());
      compound.putInt("ParentId", this.getParentId());
      compound.putInt("SegmentIndex", this.getSegmentIndex());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("HeadId")) {
         this.setHeadId(compound.getInt("HeadId"));
      }

      if (compound.contains("ParentId")) {
         this.setParentId(compound.getInt("ParentId"));
      }

      if (compound.contains("SegmentIndex")) {
         this.setSegmentIndex(compound.getInt("SegmentIndex"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      this.setNoGravity(true);
      this.noPhysics = true;
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide) {
         DullwyrmHeadEntity head = this.getHeadEntity();
         if (head != null && head.isAlive()) {
            Entity parent = this.getParentEntity();
            if (parent == null || !parent.isAlive()) {
               parent = head;
            }

            this.updateFollowMovement(parent);
         } else {
            this.discard();
         }
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   private void updateFollowMovement(Entity parent) {
      Vec3 current = this.position();
      Vec3 forward = parent.getForward();
      if (forward.lengthSqr() < 1.0E-4) {
         forward = parent.position().subtract(current).normalize();
      }

      if (forward.lengthSqr() < 1.0E-4) {
         forward = new Vec3(0.0, 0.0, 1.0);
      }

      forward = forward.normalize();
      Vec3 targetCenter = parent.position().subtract(forward.scale(1.0));
      Vec3 toTarget = targetCenter.subtract(current);
      Vec3 newPos = current.add(toTarget.scale(0.4));
      this.moveToPositionWithRotation(current, newPos);
   }

   private void moveToPositionWithRotation(Vec3 oldPos, Vec3 newPos) {
      this.setPos(newPos.x, newPos.y, newPos.z);
      this.updateRotationFromMovement(oldPos, newPos);
   }

   private void updateRotationFromMovement(Vec3 oldPos, Vec3 newPos) {
      Vec3 diff = newPos.subtract(oldPos);
      if (!(diff.lengthSqr() < 1.0E-4)) {
         double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
         float yaw = (float)(Math.atan2(diff.z, diff.x) * (180.0 / Math.PI)) - 90.0F;
         float pitch = (float)(-Math.atan2(diff.y, horiz) * (180.0 / Math.PI));
         this.setYRot(yaw);
         this.setYHeadRot(yaw);
         this.setXRot(pitch);
         this.yRotO = yaw;
         this.yHeadRotO = yaw;
         this.xRotO = pitch;
      }
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
      }
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState procedurePredicate(AnimationState<?> event) {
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

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 10.0);
      builder = builder.add(Attributes.ARMOR, 6.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 0.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
   }
}
