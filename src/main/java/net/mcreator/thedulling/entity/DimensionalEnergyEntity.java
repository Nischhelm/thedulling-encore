package net.mcreator.thedulling.entity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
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

public class DimensionalEnergyEntity extends Monster implements GeoEntity {
   private static final double SPEED = 0.4;
   private static final double ENRAGED_SPEED = 0.5;
   private static final double MAX_STEER_DELTA = 0.012;
   private static final double DRAG = 0.995;
   private static final int MAX_LIFETIME_TICKS = 200;
   private static final float HIT_DAMAGE = 8.0F;
   private static final float ENRAGED_HIT_DAMAGE = 12.0F;
   private static final TagKey<EntityType<?>> DULL_TYPES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final ResourceKey<DamageType> HERETIC_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "heretic_damage")
   );
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DimensionalEnergyEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DimensionalEnergyEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DimensionalEnergyEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Optional<UUID>> TARGET_UUID = SynchedEntityData.defineId(
      DimensionalEnergyEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Optional<UUID>> OWNER_UUID = SynchedEntityData.defineId(
      DimensionalEnergyEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   String prevAnim = "empty";
   private int lifeTicks = 0;

   public DimensionalEnergyEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends DimensionalEnergyEntity>)ThedullingModEntities.DIMENSIONAL_ENERGY.get(), world);
   }

   public DimensionalEnergyEntity(EntityType<? extends DimensionalEnergyEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(true);
      this.setMaxUpStep(0.0F);
      this.setNoGravity(true);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "arcaneenergy");
      this.entityData.define(TARGET_UUID, Optional.empty());
      this.entityData.define(OWNER_UUID, Optional.empty());
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.FOLLOW_RANGE, 0.0);
   }

   public DimensionalEnergyEntity initFromShooter(@Nullable LivingEntity owner, @Nullable LivingEntity target, Vec3 initialVelocity) {
      this.setOwnerEntity(owner);
      this.setHomingTarget(target);
      this.setDeltaMovement(initialVelocity);
      return this;
   }

   public void setOwnerEntity(@Nullable LivingEntity owner) {
      this.entityData.set(OWNER_UUID, owner == null ? Optional.empty() : Optional.of(owner.getUUID()));
   }

   @Nullable
   private LivingEntity getOwnerServer() {
      if (this.level().isClientSide) {
         return null;
      } else {
         Optional<UUID> opt = (Optional<UUID>)this.entityData.get(OWNER_UUID);
         if (opt.isEmpty()) {
            return null;
         } else {
            if (((ServerLevel)this.level()).getEntity(opt.get()) instanceof LivingEntity le && le.isAlive()) {
               return le;
            }

            return null;
         }
      }
   }

   public void setHomingTarget(@Nullable LivingEntity target) {
      this.entityData.set(TARGET_UUID, target == null ? Optional.empty() : Optional.of(target.getUUID()));
   }

   @Nullable
   private LivingEntity getHomingTargetServer() {
      if (this.level().isClientSide) {
         return null;
      } else {
         Optional<UUID> opt = (Optional<UUID>)this.entityData.get(TARGET_UUID);
         if (opt.isEmpty()) {
            return null;
         } else {
            if (((ServerLevel)this.level()).getEntity(opt.get()) instanceof LivingEntity le && le.isAlive()) {
               return le;
            }

            return null;
         }
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void tick() {
      super.tick();
      this.setNoGravity(true);
      if (!this.level().isClientSide && ++this.lifeTicks > 200) {
         this.discard();
      } else {
         if (!this.level().isClientSide) {
            LivingEntity target = this.getHomingTargetServer();
            Vec3 vel = this.getDeltaMovement();
            if (target != null) {
               Vec3 aimAt = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
               Vec3 desiredDir = aimAt.subtract(this.position()).normalize();
               double currentSpeed = this.getCurrentSpeed();
               Vec3 desiredVel = desiredDir.scale(currentSpeed);
               Vec3 delta = desiredVel.subtract(vel);
               double dLen = delta.length();
               if (dLen > 0.012) {
                  delta = delta.scale(0.012 / dLen);
               }

               Vec3 newVel = vel.add(delta);
               double nLen = newVel.length();
               if (nLen > currentSpeed) {
                  newVel = newVel.scale(currentSpeed / nLen);
               }

               this.setDeltaMovement(newVel);
            } else {
               Vec3 damp = vel.scale(0.8);
               if (damp.lengthSqr() < 1.0E-6) {
                  damp = Vec3.ZERO;
               }

               this.setDeltaMovement(damp);
            }
         }

         Vec3 motion = this.getDeltaMovement();
         if (!this.level().isClientSide) {
            Vec3 start = this.position();
            Vec3 end = start.add(motion);
            BlockHitResult bhr = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
            boolean hitBlock = bhr.getType() != Type.MISS;
            Vec3 endForEntities = hitBlock ? bhr.getLocation() : end;
            LivingEntity hit = this.findHitLiving(start, endForEntities);
            if (hit != null) {
               this.applyHitDamage(hit);
               this.impactFx();
               this.discard();
               return;
            }

            if (hitBlock) {
               this.impactFx();
               this.discard();
               return;
            }
         }

         this.move(MoverType.SELF, motion);
         this.setDeltaMovement(this.getDeltaMovement().scale(0.995));
         this.updateRotationFromMotion();
      }
   }

   @Nullable
   private LivingEntity findHitLiving(Vec3 start, Vec3 end) {
      Vec3 delta = end.subtract(start);
      AABB sweep = this.getBoundingBox().expandTowards(delta).inflate(0.5);
      List<Entity> candidates = this.level().getEntities(this, sweep, this::canHitEntity);
      double bestDist = Double.MAX_VALUE;
      LivingEntity best = null;

      for (Entity e : candidates) {
         if (e instanceof LivingEntity) {
            LivingEntity le = (LivingEntity)e;
            AABB bb = e.getBoundingBox().inflate(0.2);
            Optional<Vec3> hit = bb.clip(start, end);
            if (hit.isPresent()) {
               double d = start.distanceToSqr(hit.get());
               if (d < bestDist) {
                  bestDist = d;
                  best = le;
               }
            }
         }
      }

      return best;
   }

   private boolean canHitEntity(Entity e) {
      if (!(e instanceof LivingEntity)) {
         return false;
      } else if (!e.isAlive()) {
         return false;
      } else if (e.getType().is(DULL_TYPES)) {
         return false;
      } else {
         LivingEntity owner = this.getOwnerServer();
         return owner == null || e != owner;
      }
   }

   private void applyHitDamage(LivingEntity target) {
      LivingEntity owner = this.getOwnerServer();
      DamageSource src = new DamageSource(this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HERETIC_DAMAGE), this, owner);
      target.hurt(src, this.getCurrentHitDamage());
   }

   private double getCurrentSpeed() {
      return EnragementManager.isEnraged(this) ? 0.5 : 0.4;
   }

   private float getCurrentHitDamage() {
      return EnragementManager.isEnraged(this) ? 12.0F : 8.0F;
   }

   private void updateRotationFromMotion() {
      Vec3 v = this.getDeltaMovement();
      if (!(v.lengthSqr() < 1.0E-8)) {
         double horiz = Math.sqrt(v.x * v.x + v.z * v.z);
         float yaw = (float)(Mth.atan2(v.x, v.z) * 180.0F / (float)Math.PI);
         float pitch = (float)(Mth.atan2(v.y, horiz) * 180.0F / (float)Math.PI);
         this.setYRot(yaw);
         this.setXRot(pitch);
         this.yRotO = yaw;
         this.xRotO = pitch;
      }
   }

   private void impactFx() {
      if (this.level() instanceof ServerLevel sl) {
         sl.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.NEUTRAL, 1.0F, 0.9F);
         ParticleType<?> eyeParticle = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "eye"));
         if (eyeParticle instanceof SimpleParticleType simple) {
            sl.sendParticles(simple, this.getX(), this.getY(), this.getZ(), 12, 0.35, 0.35, 0.35, 0.02);
         }
      }
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public void push(Entity other) {
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void travel(Vec3 travelVector) {
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(0.5F);
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      Optional<UUID> t = (Optional<UUID>)this.entityData.get(TARGET_UUID);
      if (t.isPresent()) {
         compound.putUUID("HomingTarget", t.get());
      }

      Optional<UUID> o = (Optional<UUID>)this.entityData.get(OWNER_UUID);
      if (o.isPresent()) {
         compound.putUUID("Owner", o.get());
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.hasUUID("HomingTarget")) {
         this.entityData.set(TARGET_UUID, Optional.of(compound.getUUID("HomingTarget")));
      } else {
         this.entityData.set(TARGET_UUID, Optional.empty());
      }

      if (compound.hasUUID("Owner")) {
         this.entityData.set(OWNER_UUID, Optional.of(compound.getUUID("Owner")));
      } else {
         this.entityData.set(OWNER_UUID, Optional.empty());
      }
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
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

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 1, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 1, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
