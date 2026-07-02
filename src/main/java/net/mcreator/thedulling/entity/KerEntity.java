package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.KerAttackCycleManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.VfxWaveManager;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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

public class KerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(KerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(KerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(KerEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Boolean> FLYING_COMBAT = SynchedEntityData.defineId(KerEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> PERFORMING_ATTACK = SynchedEntityData.defineId(KerEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<String> FLIGHT_ANIM = SynchedEntityData.defineId(KerEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> CURRENT_ATTACK = SynchedEntityData.defineId(KerEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ATTACK_TICK = SynchedEntityData.defineId(KerEntity.class, EntityDataSerializers.INT);
   public static final int KER_ATTACK_NONE = 0;
   public static final int KER_ATTACK_LANCE_VOLLEY = 1;
   public static final int KER_ATTACK_OVERHEAD_LANCES = 2;
   public static final int KER_ATTACK_BEAM_SWEEP = 3;
   public static final int KER_ATTACK_ABSORB_BEAM = 4;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";
   private int lastCombatTargetId = -1;

   public KerEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends KerEntity>)ThedullingModEntities.KER.get(), world);
   }

   public KerEntity(EntityType<? extends KerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 900;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "kernewfinal");
      this.entityData.define(FLYING_COMBAT, false);
      this.entityData.define(PERFORMING_ATTACK, false);
      this.entityData.define(FLIGHT_ANIM, "flight");
      this.entityData.define(CURRENT_ATTACK, 0);
      this.entityData.define(ATTACK_TICK, 0);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isFlyingCombat() {
      return (Boolean)this.entityData.get(FLYING_COMBAT);
   }

   private void setFlyingCombat(boolean value) {
      this.entityData.set(FLYING_COMBAT, value);
   }

   public boolean isPerformingAttack() {
      return (Boolean)this.entityData.get(PERFORMING_ATTACK);
   }

   public void setPerformingAttack(boolean value) {
      this.entityData.set(PERFORMING_ATTACK, value);
   }

   public String getFlightAnimName() {
      return (String)this.entityData.get(FLIGHT_ANIM);
   }

   public void setFlightAnimName(String name) {
      if (name != null && !name.isBlank()) {
         this.entityData.set(FLIGHT_ANIM, name);
      } else {
         this.entityData.set(FLIGHT_ANIM, "flight");
      }
   }

   public void useDefaultFlightAnim() {
      this.setFlightAnimName("flight");
   }

   public void useSmugFlightAnim() {
      this.setFlightAnimName("flightsmug");
   }

   public void useCastingFlightAnim() {
      this.setFlightAnimName("flightcasting");
   }

   public int getCurrentKerAttack() {
      return (Integer)this.entityData.get(CURRENT_ATTACK);
   }

   private void setCurrentKerAttack(int attack) {
      this.entityData.set(CURRENT_ATTACK, attack);
   }

   public int getKerAttackTick() {
      return (Integer)this.entityData.get(ATTACK_TICK);
   }

   private void setKerAttackTick(int tick) {
      this.entityData.set(ATTACK_TICK, Math.max(0, tick));
   }

   public void beginManagedKerAttack(int attackId, String flightAnim) {
      this.setPerformingAttack(true);
      this.setCurrentKerAttack(attackId);
      this.setKerAttackTick(0);
      this.setFlightAnimName(flightAnim);
   }

   public void tickManagedKerAttack(int tick) {
      this.setKerAttackTick(tick);
   }

   public void endManagedKerAttack() {
      this.setPerformingAttack(false);
      this.setCurrentKerAttack(0);
      this.setKerAttackTick(0);
      this.useDefaultFlightAnim();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new KerEntity.KerCombatFlightGoal(this));
      this.goalSelector.addGoal(1, new KerEntity.KerManagedAttackGoal(this));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0) {
         public boolean canUse() {
            return KerEntity.this.getTarget() == null && !KerEntity.this.isFlyingCombat() && super.canUse();
         }

         public boolean canContinueToUse() {
            return KerEntity.this.getTarget() == null && !KerEntity.this.isFlyingCombat() && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this) {
         public boolean canUse() {
            return KerEntity.this.getTarget() == null && !KerEntity.this.isFlyingCombat() && super.canUse();
         }
      });
      this.goalSelector.addGoal(5, new FloatGoal(this));
      this.targetSelector
         .addGoal(
            3,
            new NearestAttackableTargetGoal<>(
               this,
               LivingEntity.class,
               10,
               true,
               false,
               entity -> {
                  if (entity == null) {
                     return false;
                  } else if (isDullAlly(entity)) {
                     return false;
                  } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
                     return false;
                  } else {
                     if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
                        return false;
                     }

                     return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                        : true;
                  }
               }
            )
         );
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (!super.canUse()) {
               return false;
            } else {
               LivingEntity attacker = this.mob.getLastHurtByMob();
               if (attacker != null && KerEntity.isDullAlly(attacker)) {
                  this.mob.setLastHurtByMob(null);
                  this.mob.setTarget(null);
                  return false;
               } else {
                  return true;
               }
            }
         }

         public void start() {
            LivingEntity attacker = this.mob.getLastHurtByMob();
            if (attacker != null && KerEntity.isDullAlly(attacker)) {
               this.mob.setLastHurtByMob(null);
               this.mob.setTarget(null);
            } else {
               super.start();
               this.alertOthers();
            }
         }
      });
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "conformist"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putString("FlightAnim", this.getFlightAnimName());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("FlightAnim")) {
         this.setFlightAnimName(compound.getString("FlightAnim"));
      } else {
         this.useDefaultFlightAnim();
      }

      this.setFlyingCombat(false);
      this.setPerformingAttack(false);
      this.setCurrentKerAttack(0);
      this.setKerAttackTick(0);
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         LivingEntity target = this.getTarget();
         int targetId = target != null && target.isAlive() ? target.getId() : -1;
         if (targetId != -1 && this.lastCombatTargetId != targetId && this.onGround()) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * 0.35, Math.max(motion.y, 0.72), motion.z * 0.35);
            this.hasImpulse = true;
         }

         this.lastCombatTargetId = targetId;
         boolean flying = targetId != -1 || this.isFlyingCombat();
         this.setFlyingCombat(flying);
         this.setNoGravity(flying);
         if (!flying) {
            this.useDefaultFlightAnim();
            this.setPerformingAttack(false);
            this.setCurrentKerAttack(0);
            this.setKerAttackTick(0);
         }
      }
   }

   public void travel(Vec3 travelVector) {
      if (this.isEffectiveAi() && this.isFlyingCombat()) {
         this.move(MoverType.SELF, this.getDeltaMovement());
         Vec3 motion = this.getDeltaMovement().scale(0.91);
         double max = 0.54;
         if (motion.lengthSqr() > max * max) {
            motion = motion.normalize().scale(max);
         }

         this.setDeltaMovement(motion);
      } else {
         super.travel(travelVector);
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.MAX_HEALTH, 100.0)
         .add(Attributes.ARMOR, 30.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 48.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty")) {
         return PlayState.STOP;
      } else if (!this.isFlyingCombat() && this.onGround()) {
         return (event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) && this.onGround()
            ? event.setAndContinue(RawAnimation.begin().thenLoop("walk"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      } else {
         return event.setAndContinue(RawAnimation.begin().thenLoop(this.getFlightAnimName()));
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

   private static Vec3 rotateToward(Vec3 from, Vec3 to, double maxRadians) {
      Vec3 a = from.lengthSqr() > 1.0E-6 ? from.normalize() : to.normalize();
      Vec3 b = to.lengthSqr() > 1.0E-6 ? to.normalize() : a;
      double dot = Mth.clamp(a.dot(b), -1.0, 1.0);
      double angle = Math.acos(dot);
      if (!(angle <= maxRadians) && !(angle < 1.0E-5)) {
         Vec3 relative = b.subtract(a.scale(dot));
         if (relative.lengthSqr() < 1.0E-6) {
            return b;
         } else {
            Vec3 orth = relative.normalize();
            double c = Math.cos(maxRadians);
            double s = Math.sin(maxRadians);
            return a.scale(c).add(orth.scale(s)).normalize();
         }
      } else {
         return b;
      }
   }

   private static boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (entity instanceof KerEntity) {
         return true;
      } else {
         if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return true;
         }

         return entity.getAttributes() != null
               && ThedullingModAttributes.DULL != null
               && ThedullingModAttributes.DULL.get() != null
               && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            : false;
      }
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 10, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 10, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class KerCombatFlightGoal extends Goal {
      private final KerEntity mob;
      private Vec3 orbitHeading = Vec3.ZERO;
      private int orbitDirection = 1;
      private int teleportCooldown = 0;
      private int randomTeleportCheckCooldown = 0;
      private int blockBreakParticleCooldown = 0;
      private int takeoffBoostTicks = 0;
      private static final double ORBIT_RADIUS = 8.5;
      private static final double ORBIT_HEIGHT = 3.6;
      private static final double MIN_SPEED = 0.12;
      private static final double MAX_SPEED = 0.42;
      private static final double VELOCITY_BLEND = 0.135;
      private static final double TOO_FAR_TELEPORT_SQR = 1156.0;
      private static final double SOFT_CATCHUP_SQR = 324.0;

      private KerCombatFlightGoal(KerEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.mob.getNavigation().stop();
         this.mob.setFlyingCombat(true);
         this.mob.setNoGravity(true);
         this.mob.useDefaultFlightAnim();
         this.orbitDirection = this.mob.getRandom().nextBoolean() ? 1 : -1;
         this.teleportCooldown = 35 + this.mob.getRandom().nextInt(45);
         this.randomTeleportCheckCooldown = 30 + this.mob.getRandom().nextInt(40);
         this.blockBreakParticleCooldown = 0;
         Vec3 motion = this.mob.getDeltaMovement();
         if (motion.lengthSqr() > 1.0E-5) {
            this.orbitHeading = motion.normalize();
         } else {
            this.orbitHeading = Vec3.directionFromRotation(0.0F, this.mob.getYRot()).normalize();
         }

         if (this.isOnOrVeryNearGround()) {
            this.takeoffBoostTicks = 12;
            this.mob.setDeltaMovement(motion.x * 0.2, Math.max(motion.y, 0.78), motion.z * 0.2);
            this.mob.hasImpulse = true;
         }
      }

      public void stop() {
         this.mob.setFlyingCombat(false);
         this.mob.setNoGravity(false);
         this.mob.setPerformingAttack(false);
         this.mob.endManagedKerAttack();
         this.mob.useDefaultFlightAnim();
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.setFlyingCombat(true);
            this.mob.setNoGravity(true);
            this.mob.getNavigation().stop();
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.teleportCooldown > 0) {
               this.teleportCooldown--;
            }

            if (this.randomTeleportCheckCooldown > 0) {
               this.randomTeleportCheckCooldown--;
            }

            if (this.takeoffBoostTicks > 0) {
               this.tickTakeoffBoost(target);
            } else if (this.mob.isPerformingAttack() && this.mob.getCurrentKerAttack() == 4) {
               this.holdPositionForAbsorbBeam(target);
            } else {
               double distSqr = this.mob.distanceToSqr(target);
               if (!this.mob.isPerformingAttack()) {
                  if (distSqr >= 1156.0 && this.teleportCooldown <= 0) {
                     this.tryTeleportNearTarget(target, true);
                     return;
                  }

                  if (this.randomTeleportCheckCooldown <= 0) {
                     this.randomTeleportCheckCooldown = 55 + this.mob.getRandom().nextInt(90);
                     if (this.teleportCooldown <= 0 && this.mob.getRandom().nextFloat() < 0.16F) {
                        this.tryTeleportNearTarget(target, false);
                        return;
                     }
                  }
               }

               this.driveOrbit(target, distSqr);
               this.clearBlocksWhileFlying();
            }
         }
      }

      private void driveOrbit(LivingEntity target, double distSqr) {
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.55 + 3.6, 0.0);
         Vec3 fromTarget = this.mob.position().subtract(targetCenter);
         Vec3 flatFromTarget = new Vec3(fromTarget.x, 0.0, fromTarget.z);
         if (flatFromTarget.lengthSqr() < 1.0E-6) {
            flatFromTarget = new Vec3(1.0, 0.0, 0.0);
         } else {
            flatFromTarget = flatFromTarget.normalize();
         }

         Vec3 tangent = new Vec3(-flatFromTarget.z * (double)this.orbitDirection, 0.0, flatFromTarget.x * (double)this.orbitDirection);
         double currentRadius = Math.sqrt(fromTarget.x * fromTarget.x + fromTarget.z * fromTarget.z);
         double radiusError = currentRadius - 8.5;
         Vec3 radiusCorrection = flatFromTarget.scale(-Mth.clamp(radiusError / 8.5, -1.0, 1.0));
         Vec3 verticalCorrection = new Vec3(0.0, Mth.clamp(targetCenter.y - this.mob.getY(), -1.2, 1.2), 0.0);
         Vec3 desired = tangent.scale(1.0).add(radiusCorrection.scale(0.72)).add(verticalCorrection.scale(0.58));
         if (distSqr > 324.0) {
            Vec3 catchup = targetCenter.subtract(this.mob.position());
            if (catchup.lengthSqr() > 1.0E-6) {
               desired = desired.add(catchup.normalize().scale(0.65));
            }
         }

         if (desired.lengthSqr() < 1.0E-6) {
            desired = tangent;
         }

         desired = desired.normalize();
         if (this.orbitHeading.lengthSqr() < 1.0E-6) {
            this.orbitHeading = desired;
         }

         this.orbitHeading = KerEntity.rotateToward(this.orbitHeading, desired, Math.toRadians(5.5)).normalize();
         double desiredSpeed = distSqr > 324.0 ? 0.42 : 0.3;
         desiredSpeed = Mth.clamp(desiredSpeed, 0.12, 0.42);
         Vec3 desiredVelocity = this.orbitHeading.scale(desiredSpeed);
         Vec3 current = this.mob.getDeltaMovement();
         Vec3 blended = current.scale(0.865).add(desiredVelocity.scale(0.135));
         if (blended.lengthSqr() > 0.17639999999999997) {
            blended = blended.normalize().scale(0.42);
         }

         this.mob.setDeltaMovement(blended);
         this.mob.hasImpulse = true;
         this.faceMovement(blended);
      }

      private void faceMovement(Vec3 velocity) {
         if (!(velocity.lengthSqr() < 1.0E-5)) {
            double horizontal = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
            float yaw = (float)(Mth.atan2(velocity.z, velocity.x) * (180.0 / Math.PI)) - 90.0F;
            float pitch = -((float)(Mth.atan2(velocity.y, horizontal) * (180.0 / Math.PI)));
            pitch = Mth.clamp(pitch, -55.0F, 55.0F);
            this.mob.setYRot(yaw);
            this.mob.setYHeadRot(yaw);
            this.mob.yBodyRot = yaw;
            this.mob.setXRot(pitch);
         }
      }

      private void holdPositionForAbsorbBeam(LivingEntity target) {
         this.faceTarget(target);
         if (this.mob.getKerAttackTick() < 60) {
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.18));
         } else {
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.86));
         }

         this.mob.hasImpulse = true;
      }

      private void tickTakeoffBoost(LivingEntity target) {
         this.faceTarget(target);
         this.takeoffBoostTicks--;
         Vec3 motion = this.mob.getDeltaMovement();
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.55 + 3.6, 0.0);
         Vec3 flatToTarget = new Vec3(targetCenter.x - this.mob.getX(), 0.0, targetCenter.z - this.mob.getZ());
         Vec3 slightForward = Vec3.ZERO;
         if (flatToTarget.lengthSqr() > 1.0E-6) {
            slightForward = flatToTarget.normalize().scale(0.055);
         }

         double upward = this.takeoffBoostTicks > 5 ? 0.72 : 0.46;
         this.mob.setDeltaMovement(motion.x * 0.35 + slightForward.x, Math.max(motion.y, upward), motion.z * 0.35 + slightForward.z);
         this.mob.hasImpulse = true;
      }

      private boolean isOnOrVeryNearGround() {
         return !this.mob.onGround() && !this.mob.verticalCollision
            ? !this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(0.0, -0.18, 0.0))
            : true;
      }

      private void faceTarget(LivingEntity target) {
         Vec3 eye = this.mob.position().add(0.0, (double)this.mob.getBbHeight() * 0.62, 0.0);
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 dir = targetCenter.subtract(eye);
         if (!(dir.lengthSqr() < 1.0E-6)) {
            double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
            float yaw = (float)(Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
            float pitch = -((float)(Mth.atan2(dir.y, horizontal) * (180.0 / Math.PI)));
            pitch = Mth.clamp(pitch, -55.0F, 55.0F);
            this.mob.setYRot(yaw);
            this.mob.setYHeadRot(yaw);
            this.mob.yBodyRot = yaw;
            this.mob.setXRot(pitch);
         }
      }

      private void tryTeleportNearTarget(LivingEntity target, boolean forced) {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            if (!this.mob.isPerformingAttack()) {
               Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.55 + 3.6, 0.0);

               for (int i = 0; i < 24; i++) {
                  double angle = this.mob.getRandom().nextDouble() * Math.PI * 2.0;
                  double radius = 7.5 + this.mob.getRandom().nextDouble() * 3.0;
                  double yOff = -0.8 + this.mob.getRandom().nextDouble() * 1.8;
                  double x = targetCenter.x + Math.cos(angle) * radius;
                  double y = targetCenter.y + yOff;
                  double z = targetCenter.z + Math.sin(angle) * radius;
                  if (this.canTeleportTo(x, y, z)) {
                     this.performTeleport(serverLevel, x, y, z);
                     return;
                  }
               }

               if (forced) {
                  Vec3 away = this.mob.position().subtract(target.position());
                  if (away.lengthSqr() < 1.0E-6) {
                     away = new Vec3(1.0, 0.0, 0.0);
                  }

                  away = new Vec3(away.x, 0.0, away.z);
                  if (away.lengthSqr() < 1.0E-6) {
                     away = new Vec3(1.0, 0.0, 0.0);
                  }

                  away = away.normalize();
                  double x = targetCenter.x + away.x * 8.5;
                  double y = targetCenter.y;
                  double z = targetCenter.z + away.z * 8.5;
                  this.performTeleport(serverLevel, x, y, z);
               }
            }
         }
      }

      private boolean canTeleportTo(double x, double y, double z) {
         AABB movedBox = this.mob.getBoundingBox().move(x - this.mob.getX(), y - this.mob.getY(), z - this.mob.getZ());
         return this.mob.level().noCollision(this.mob, movedBox);
      }

      private void performTeleport(ServerLevel serverLevel, double x, double y, double z) {
         Vec3 oldCenter = this.mob.position().add(0.0, (double)this.mob.getBbHeight() * 0.5, 0.0);
         VfxWaveManager.startAirWave(serverLevel, oldCenter, 4.0, 12);
         this.mob.teleportTo(x, y, z);
         Vec3 newCenter = new Vec3(x, y + (double)this.mob.getBbHeight() * 0.5, z);
         VfxWaveManager.startAirWave(serverLevel, newCenter, 4.0, 12);
         serverLevel.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, this.mob.getSoundSource(), 1.0F, 0.5F + this.mob.getRandom().nextFloat() * 0.1F);
         this.teleportCooldown = 75 + this.mob.getRandom().nextInt(75);
         this.randomTeleportCheckCooldown = 45 + this.mob.getRandom().nextInt(70);
         this.orbitDirection = this.mob.getRandom().nextBoolean() ? 1 : -1;
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.25));
      }

      private void clearBlocksWhileFlying() {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            AABB box = this.mob.getBoundingBox().inflate(0.25);
            int minX = Mth.floor(box.minX);
            int minY = Mth.floor(box.minY);
            int minZ = Mth.floor(box.minZ);
            int maxX = Mth.floor(box.maxX);
            int maxY = Mth.floor(box.maxY);
            int maxZ = Mth.floor(box.maxZ);
            int broken = 0;

            for (int x = minX; x <= maxX; x++) {
               for (int y = minY; y <= maxY; y++) {
                  for (int z = minZ; z <= maxZ; z++) {
                     if (broken >= 18) {
                        if (this.blockBreakParticleCooldown > 0) {
                           this.blockBreakParticleCooldown--;
                        }

                        return;
                     }

                     BlockPos pos = new BlockPos(x, y, z);
                     BlockState state = serverLevel.getBlockState(pos);
                     if (!state.isAir()
                        && !state.getFluidState().isSource()
                        && state.getFluidState().isEmpty()
                        && serverLevel.getBlockEntity(pos) == null
                        && !(state.getDestroySpeed(serverLevel, pos) < 0.0F)) {
                        serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        broken++;
                        if (this.blockBreakParticleCooldown <= 0 && this.mob.getRandom().nextFloat() < 0.25F) {
                           serverLevel.sendParticles(
                              ParticleTypes.EXPLOSION, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 1, 0.05, 0.05, 0.05, 0.0
                           );
                           this.blockBreakParticleCooldown = 4;
                        }
                     }
                  }
               }
            }

            if (this.blockBreakParticleCooldown > 0) {
               this.blockBreakParticleCooldown--;
            }
         }
      }
   }

   private static class KerManagedAttackGoal extends Goal {
      private final KerEntity mob;

      private KerManagedAttackGoal(KerEntity mob) {
         this.mob = mob;
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         KerAttackCycleManager.tickKer(this.mob);
      }
   }
}
