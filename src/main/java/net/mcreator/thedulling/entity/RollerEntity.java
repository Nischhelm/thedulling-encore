package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.UUID;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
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

public class RollerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(RollerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(RollerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(RollerEntity.class, EntityDataSerializers.STRING);
   private static final double ROLLER_MIN_ROLL_SPEED = 0.1;
   private static final double NORMAL_MAX_ROLL_SPEED = 0.42;
   private static final double ENRAGED_MAX_ROLL_SPEED = 0.62;
   private static final double ENRAGED_DAMAGE_MULTIPLIER_MAX = 2.0;
   private static final double ENRAGED_KNOCKBACK_MULTIPLIER_MAX = 3.0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean carriedByGrasper = false;
   private UUID grasperCarrierUUID = null;
   private boolean thrownByGrasper = false;
   private UUID grasperThrowerUUID = null;
   private int grasperThrownTicks = 0;
   private boolean yawInit = false;
   private static final double MOVE_EPS_SQR = 5.0E-4;
   private static final float MAX_TURN_DEG_PER_TICK = 6.0F;
   private int driveIntentTicks = 0;
   private float lockedYaw = 0.0F;
   String prevAnim = "empty";

   public boolean isCarriedByGrasper() {
      return this.carriedByGrasper;
   }

   public boolean isThrownByGrasper() {
      return this.thrownByGrasper;
   }

   public UUID getGrasperCarrierUUID() {
      return this.grasperCarrierUUID;
   }

   public void startGrasperCarry(Entity carrier) {
      if (carrier != null && !this.thrownByGrasper) {
         this.carriedByGrasper = true;
         this.grasperCarrierUUID = carrier.getUUID();
         this.thrownByGrasper = false;
         this.grasperThrowerUUID = null;
         this.grasperThrownTicks = 0;
         this.noPhysics = true;
         this.setNoGravity(true);
         this.setNoAi(true);
         this.setTarget(null);
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
         this.hasImpulse = true;
         this.hurtMarked = true;
      }
   }

   public void stopGrasperCarry() {
      this.carriedByGrasper = false;
      this.grasperCarrierUUID = null;
      this.noPhysics = false;
      this.setNoGravity(false);
      this.setNoAi(false);
      this.setDeltaMovement(Vec3.ZERO);
      this.fallDistance = 0.0F;
      this.hasImpulse = true;
      this.hurtMarked = true;
   }

   public void startGrasperThrow(Entity thrower, Vec3 velocity) {
      this.carriedByGrasper = false;
      this.grasperCarrierUUID = null;
      this.thrownByGrasper = true;
      this.grasperThrowerUUID = thrower == null ? null : thrower.getUUID();
      this.grasperThrownTicks = 0;
      this.noPhysics = false;
      this.setNoGravity(false);
      this.setNoAi(true);
      this.setTarget(null);
      this.getNavigation().stop();
      this.setOnGround(false);
      this.setDeltaMovement(velocity);
      this.hasImpulse = true;
      this.hurtMarked = true;
      this.fallDistance = 0.0F;
   }

   private void tickGrasperThrown() {
      if (!this.level().isClientSide && this.thrownByGrasper && this.isAlive()) {
         this.grasperThrownTicks++;
         this.noPhysics = false;
         this.setNoGravity(false);
         this.setNoAi(true);
         Vec3 motion = this.getDeltaMovement();
         if (this.grasperThrownTicks > 4 && motion.lengthSqr() < 0.0025) {
            this.explodeNowFromGrasperThrow();
         } else {
            if (motion.lengthSqr() > 1.0E-6) {
               this.move(MoverType.SELF, motion);
               this.hasImpulse = true;
               this.hurtMarked = true;
            }

            if (this.grasperThrownTicks > 4 && this.hasThrownImpact()) {
               this.explodeNowFromGrasperThrow();
            } else {
               Vec3 nextMotion = this.getDeltaMovement();
               if (nextMotion.lengthSqr() < 1.0E-6) {
                  nextMotion = motion;
               }

               double drag = this.isInWaterOrBubble() ? 0.8 : 0.98;
               nextMotion = new Vec3(nextMotion.x * drag, (nextMotion.y - 0.05) * drag, nextMotion.z * drag);
               this.setDeltaMovement(nextMotion);
               if (this.grasperThrownTicks > 20 && nextMotion.lengthSqr() < 0.01) {
                  this.explodeNowFromGrasperThrow();
               }
            }
         }
      }
   }

   private boolean hasThrownImpact() {
      return !this.onGround() && !this.horizontalCollision && !this.verticalCollision
         ? !this.level()
            .getEntitiesOfClass(
               LivingEntity.class,
               this.getBoundingBox().inflate(0.25),
               entity -> entity != this && entity.isAlive() && !this.isThrower(entity) && !this.isDullAlly(entity)
            )
            .isEmpty()
         : true;
   }

   private boolean isThrower(Entity entity) {
      return entity != null && this.grasperThrowerUUID != null && this.grasperThrowerUUID.equals(entity.getUUID());
   }

   private boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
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

   private void explodeNowFromGrasperThrow() {
      if (!this.level().isClientSide) {
         this.thrownByGrasper = false;
         this.carriedByGrasper = false;
         this.level().explode(this, this.getX(), this.getY(0.5), this.getZ(), 2.0F, ExplosionInteraction.MOB);
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   public void markDriveIntent() {
      this.driveIntentTicks = 2;
   }

   private boolean isRollerActuallyMoving() {
      return this.getDeltaMovement().horizontalDistanceSqr() > 5.0E-4;
   }

   private boolean isRollerMoving() {
      return this.driveIntentTicks > 0
         || this.getDeltaMovement().horizontalDistanceSqr() > 5.0E-4
         || this.getNavigation() != null && !this.getNavigation().isDone();
   }

   private static float limitYaw(float from, float to, float maxDelta) {
      float delta = Mth.wrapDegrees(to - from);
      delta = Mth.clamp(delta, -maxDelta, maxDelta);
      return from + delta;
   }

   public RollerEntity(SpawnEntity packet, Level world) {
      this((EntityType<RollerEntity>)ThedullingModEntities.ROLLER.get(), world);
   }

   public RollerEntity(EntityType<RollerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 40;
      this.setNoAi(false);
      this.setMaxUpStep(4.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "roller1");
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
      this.goalSelector.addGoal(1, new RollerEntity.RollerBoulderAttackGoal(this, 1.15, 6.0));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            5,
            new NearestAttackableTargetGoal(
               this,
               LivingEntity.class,
               10,
               true,
               false,
               entity -> {
                  if (entity == null) {
                     return false;
                  } else if (entity.getType() == this.getType()) {
                     return false;
                  } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
                     return false;
                  } else {
                     if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
                        return false;
                     }

                     return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                        : true;
                  }
               }
            )
         );
      this.targetSelector
         .addGoal(
            4,
            new HurtByTargetGoal(this) {
               private boolean isDullAlly(LivingEntity entity) {
                  if (entity == null) {
                     return false;
                  } else {
                     if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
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

               public boolean canUse() {
                  if (!super.canUse()) {
                     return false;
                  } else {
                     LivingEntity attacker = this.mob.getLastHurtByMob();
                     if (attacker != null && this.isDullAlly(attacker)) {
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
                  if (attacker != null && this.isDullAlly(attacker)) {
                     this.mob.setLastHurtByMob(null);
                     this.mob.setTarget(null);
                  } else {
                     super.start();
                     this.alertOthers();
                  }
               }
            }
         );
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullmoan"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:roll")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource damageSource) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullcrumble"));
   }

   public boolean isPushable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public boolean doHurtTarget(Entity target) {
      if (target instanceof LivingEntity living && this.isDullAlly(living)) {
         return false;
      }

      if (EnragementManager.isEnraged(this) && target instanceof LivingEntity livingTarget) {
         double rollPower = this.getEnragedRollPower();
         double damageMultiplier = 1.0 + 1.0 * rollPower;
         double knockbackMultiplier = 1.0 + 2.0 * rollPower;
         float damage = (float)(this.getAttributeValue(Attributes.ATTACK_DAMAGE) * damageMultiplier);
         boolean hit = target.hurt(this.damageSources().mobAttack(this), damage);
         if (hit) {
            double baseKnockback = Math.max(0.0, this.getAttributeValue(Attributes.ATTACK_KNOCKBACK));
            double horizontalStrength = (0.45 + baseKnockback * 0.35) * knockbackMultiplier;
            Vec3 pushDir = new Vec3(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
            if (pushDir.lengthSqr() < 1.0E-6) {
               Vec3 motion = this.getDeltaMovement();
               pushDir = new Vec3(motion.x, 0.0, motion.z);
            }

            if (pushDir.lengthSqr() < 1.0E-6) {
               pushDir = Vec3.directionFromRotation(0.0F, this.getYRot());
               pushDir = new Vec3(pushDir.x, 0.0, pushDir.z);
            }

            if (pushDir.lengthSqr() > 1.0E-6) {
               pushDir = pushDir.normalize();
               livingTarget.push(pushDir.x * horizontalStrength, 0.1 + 0.12 * rollPower, pushDir.z * horizontalStrength);
               livingTarget.hurtMarked = true;
            }
         }

         return hit;
      } else {
         return super.doHurtTarget(target);
      }
   }

   private double getEnragedRollPower() {
      if (!EnragementManager.isEnraged(this)) {
         return 0.0;
      } else {
         Vec3 motion = this.getDeltaMovement();
         double horizontalSpeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
         if (horizontalSpeed <= 0.1) {
            return 0.0;
         } else {
            double range = 0.52;
            return range <= 1.0E-4 ? 1.0 : Mth.clamp((horizontalSpeed - 0.1) / range, 0.0, 1.0);
         }
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("CarriedByGrasper", this.carriedByGrasper);
      if (this.grasperCarrierUUID != null) {
         compound.putUUID("GrasperCarrierUUID", this.grasperCarrierUUID);
      }

      compound.putBoolean("ThrownByGrasper", this.thrownByGrasper);
      if (this.grasperThrowerUUID != null) {
         compound.putUUID("GrasperThrowerUUID", this.grasperThrowerUUID);
      }

      compound.putInt("GrasperThrownTicks", this.grasperThrownTicks);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.carriedByGrasper = compound.getBoolean("CarriedByGrasper");
      this.grasperCarrierUUID = compound.hasUUID("GrasperCarrierUUID") ? compound.getUUID("GrasperCarrierUUID") : null;
      this.thrownByGrasper = compound.getBoolean("ThrownByGrasper");
      this.grasperThrowerUUID = compound.hasUUID("GrasperThrowerUUID") ? compound.getUUID("GrasperThrowerUUID") : null;
      this.grasperThrownTicks = compound.getInt("GrasperThrownTicks");
      if (this.carriedByGrasper) {
         this.noPhysics = true;
         this.setNoGravity(true);
         this.setNoAi(true);
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
      } else if (this.thrownByGrasper) {
         this.noPhysics = false;
         this.setNoGravity(false);
         this.setNoAi(true);
      } else {
         this.noPhysics = false;
      }
   }

   public void aiStep() {
      super.aiStep();
      if (this.carriedByGrasper) {
         this.noPhysics = true;
         this.setNoGravity(true);
         this.setNoAi(true);
         this.setTarget(null);
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
         this.hurtMarked = true;
      } else if (!this.thrownByGrasper) {
         if (!this.yawInit) {
            this.lockedYaw = this.getYRot();
            this.yawInit = true;
         }

         if (this.driveIntentTicks > 0) {
            this.driveIntentTicks--;
         }

         double dx = this.getX() - this.xo;
         double dz = this.getZ() - this.zo;
         double movedSqr = dx * dx + dz * dz;
         if (movedSqr > 5.0E-4) {
            float moveYaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            this.lockedYaw = moveYaw;
            this.setYRot(moveYaw);
            this.setYHeadRot(moveYaw);
            this.yBodyRot = moveYaw;
            this.yRotO = moveYaw;
            this.yHeadRotO = moveYaw;
            this.yBodyRotO = moveYaw;
         } else {
            this.setYRot(this.lockedYaw);
            this.setYHeadRot(this.lockedYaw);
            this.yBodyRot = this.lockedYaw;
            this.yRotO = this.lockedYaw;
            this.yHeadRotO = this.lockedYaw;
            this.yBodyRotO = this.lockedYaw;
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (this.carriedByGrasper && this.level() instanceof ServerLevel serverLevel) {
            Entity carrier = this.grasperCarrierUUID == null ? null : serverLevel.getEntity(this.grasperCarrierUUID);
            if (!(carrier instanceof GrasperEntity) || !carrier.isAlive() || carrier.isRemoved()) {
               this.stopGrasperCarry();
            }
         }

         this.tickGrasperThrown();
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.4);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 5.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (this.carriedByGrasper) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
         } else {
            return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
               ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("roll"));
         }
      } else {
         return PlayState.STOP;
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
      if (this.deathTime == 1 && !this.level().isClientSide) {
         this.level().playSound(null, this.getX(), this.getY(0.5), this.getZ(), SoundEvents.TNT_PRIMED, this.getSoundSource(), 1.0F, 1.2F);
      }

      if (this.deathTime == 20) {
         if (!this.level().isClientSide) {
            this.level().explode(this, this.getX(), this.getY(0.5), this.getZ(), 2.0F, ExplosionInteraction.MOB);
         }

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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public static class RollerBoulderAttackGoal extends Goal {
      private final RollerEntity mob;
      private final double speed;
      private final double lookAhead;
      private LivingEntity target;
      private int attackCooldown = 0;
      private double momentum01 = 0.0;
      private Vec3 heading = Vec3.ZERO;
      private Vec3 lastPos = Vec3.ZERO;
      private int stuckTicks = 0;
      private static final double ACCEL_PER_TICK = 0.03;
      private static final double BASE_DRAG = 0.005;
      private static final double TURN_SCRUB_PER_DEG = 0.0045;
      private static final double EXCESS_TURN_SCRUB_PER_DEG = 0.006;
      private static final float MAX_TURN_DEG_SLOW = 22.0F;
      private static final float MAX_TURN_DEG_FAST = 4.5F;
      private static final double VELOCITY_BLEND = 0.4;
      private static final double PREDICTION_MIN_TICKS = 2.0;
      private static final double PREDICTION_MAX_TICKS = 8.0;
      private static final int STUCK_CHECK_INTERVAL = 8;
      private static final double STUCK_MOVE_SQR_THRESHOLD = 9.0E-4;

      public RollerBoulderAttackGoal(RollerEntity mob, double speed, double lookAhead) {
         this.mob = mob;
         this.speed = speed;
         this.lookAhead = lookAhead;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.target = target;
            return true;
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         return this.target != null && this.target.isAlive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.attackCooldown = 0;
         this.stuckTicks = 0;
         this.lastPos = this.mob.position();
         Vec3 horizontalVelocity = horizontal(this.mob.getDeltaMovement());
         if (horizontalVelocity.lengthSqr() > 1.0E-6) {
            this.heading = horizontalVelocity.normalize();
            double currentSpeed = horizontalVelocity.length();
            this.momentum01 = this.speedToMomentum(currentSpeed);
         } else {
            this.heading = flatForwardFromYaw(this.mob.getYRot());
            this.momentum01 = 0.0;
         }

         this.mob.getNavigation().stop();
      }

      public void stop() {
         this.target = null;
         this.mob.getNavigation().stop();
         this.momentum01 *= 0.35;
      }

      public void tick() {
         if (this.target != null) {
            this.mob.markDriveIntent();
            this.mob.getNavigation().stop();
            if (this.attackCooldown > 0) {
               this.attackCooldown--;
            }

            LivingEntity liveTarget = this.mob.getTarget();
            if (liveTarget != null && liveTarget.isAlive()) {
               this.target = liveTarget;
            }

            Vec3 targetVelocity = horizontal(this.target.getDeltaMovement());
            double leadTicks = 2.0 + 6.0 * this.momentum01;
            leadTicks = Math.min(leadTicks, Math.max(2.0, this.lookAhead));
            Vec3 predictedTargetPos = new Vec3(
               this.target.getX() + targetVelocity.x * leadTicks, this.target.getY(), this.target.getZ() + targetVelocity.z * leadTicks
            );
            Vec3 toTarget = new Vec3(predictedTargetPos.x - this.mob.getX(), 0.0, predictedTargetPos.z - this.mob.getZ());
            double distSqr = this.mob.distanceToSqr(this.target);
            if (distSqr < 9.0) {
               toTarget = new Vec3(this.target.getX() - this.mob.getX(), 0.0, this.target.getZ() - this.mob.getZ());
            }

            Vec3 desiredDir;
            if (toTarget.lengthSqr() > 1.0E-6) {
               desiredDir = toTarget.normalize();
            } else {
               desiredDir = this.heading.lengthSqr() > 1.0E-6 ? this.heading : flatForwardFromYaw(this.mob.getYRot());
            }

            Vec3 currentVelocity = this.mob.getDeltaMovement();
            Vec3 currentHorizontalVelocity = horizontal(currentVelocity);
            if (currentHorizontalVelocity.lengthSqr() > 1.0E-6) {
               this.heading = currentHorizontalVelocity.normalize();
            } else if (this.heading.lengthSqr() < 1.0E-6) {
               this.heading = flatForwardFromYaw(this.mob.getYRot());
            }

            double signedAngleDeg = signedAngleDegrees(this.heading, desiredDir);
            float maxTurnThisTick = lerpF((float)this.momentum01, 22.0F, 4.5F);
            float appliedTurnDeg = (float)Mth.clamp(signedAngleDeg, (double)(-maxTurnThisTick), (double)maxTurnThisTick);
            this.heading = rotateFlat(this.heading, appliedTurnDeg);
            if (this.heading.lengthSqr() < 1.0E-6) {
               this.heading = desiredDir;
            } else {
               this.heading = this.heading.normalize();
            }

            this.momentum01 += 0.03;
            this.momentum01 -= 0.005;
            double absApplied = (double)Math.abs(appliedTurnDeg);
            double absRequested = Math.abs(signedAngleDeg);
            double excessTurn = Math.max(0.0, absRequested - (double)maxTurnThisTick);
            this.momentum01 -= absApplied * 0.0045;
            this.momentum01 -= excessTurn * 0.006;
            if (distSqr < 4.0 && absRequested > 45.0) {
               this.momentum01 -= 0.06;
            }

            this.momentum01 = Mth.clamp(this.momentum01, 0.0, 1.0);
            double maxRollSpeed = this.currentMaxRollSpeed();
            double desiredSpeed = 0.1 + (maxRollSpeed - 0.1) * this.momentum01;
            Vec3 desiredHorizontalVelocity = new Vec3(this.heading.x * desiredSpeed, 0.0, this.heading.z * desiredSpeed);
            Vec3 blendedHorizontalVelocity = currentHorizontalVelocity.scale(0.6).add(desiredHorizontalVelocity.scale(0.4));
            double blendedLength = blendedHorizontalVelocity.length();
            if (blendedLength > desiredSpeed && blendedLength > 1.0E-6) {
               blendedHorizontalVelocity = blendedHorizontalVelocity.scale(desiredSpeed / blendedLength);
            }

            this.mob.setDeltaMovement(blendedHorizontalVelocity.x, currentVelocity.y, blendedHorizontalVelocity.z);
            this.mob.hasImpulse = true;
            if (blendedHorizontalVelocity.lengthSqr() > 1.0E-6) {
               float moveYaw = (float)(Mth.atan2(blendedHorizontalVelocity.z, blendedHorizontalVelocity.x) * (180.0 / Math.PI)) - 90.0F;
               this.mob.setYRot(moveYaw);
               this.mob.setYHeadRot(moveYaw);
               this.mob.yBodyRot = moveYaw;
            }

            if (this.attackCooldown == 0 && this.mob.isRollerActuallyMoving() && this.mob.distanceToSqr(this.target) <= this.getAttackReachSqr(this.target)) {
               Vec3 preHitVelocity = this.mob.getDeltaMovement();
               Vec3 preHitHorizontal = new Vec3(preHitVelocity.x, 0.0, preHitVelocity.z);
               this.mob.doHurtTarget(this.target);
               this.attackCooldown = this.adjustedTickDelay(12);
               Vec3 postHitVelocity = this.mob.getDeltaMovement();
               double keepSpeed = Math.max(preHitHorizontal.length(), 0.12);
               Vec3 keepHorizontal = this.heading.normalize().scale(keepSpeed);
               this.mob.setDeltaMovement(keepHorizontal.x, postHitVelocity.y, keepHorizontal.z);
               this.mob.hasImpulse = true;
            }

            if (this.mob.tickCount % 8 == 0) {
               double movedSqr = horizontal(this.mob.position().subtract(this.lastPos)).lengthSqr();
               this.lastPos = this.mob.position();
               if (movedSqr < 9.0E-4) {
                  this.stuckTicks += 8;
               } else {
                  this.stuckTicks = 0;
               }

               if (this.stuckTicks >= 16) {
                  this.momentum01 *= 0.45;
                  float kick = this.mob.getRandom().nextBoolean()
                     ? 35.0F + this.mob.getRandom().nextFloat() * 35.0F
                     : -(35.0F + this.mob.getRandom().nextFloat() * 35.0F);
                  this.heading = rotateFlat(this.heading.lengthSqr() > 1.0E-6 ? this.heading : desiredDir, kick).normalize();
                  if (this.mob.onGround()) {
                     this.mob.getJumpControl().jump();
                  }

                  this.stuckTicks = 0;
               }
            }
         }
      }

      private double currentMaxRollSpeed() {
         return EnragementManager.isEnraged(this.mob) ? 0.62 : 0.42;
      }

      private double getAttackReachSqr(LivingEntity target) {
         double reach = (double)this.mob.getBbWidth() * 0.85 + (double)target.getBbWidth() * 0.85 + 0.5;
         return reach * reach;
      }

      private static Vec3 horizontal(Vec3 vector) {
         return new Vec3(vector.x, 0.0, vector.z);
      }

      private static Vec3 flatForwardFromYaw(float yawDeg) {
         Vec3 forward = Vec3.directionFromRotation(0.0F, yawDeg);
         Vec3 horizontal = new Vec3(forward.x, 0.0, forward.z);
         return horizontal.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : horizontal.normalize();
      }

      private static double signedAngleDegrees(Vec3 from, Vec3 to) {
         Vec3 a = from.normalize();
         Vec3 b = to.normalize();
         double dot = Mth.clamp(a.dot(b), -1.0, 1.0);
         double crossY = a.x * b.z - a.z * b.x;
         return Math.toDegrees(Math.atan2(crossY, dot));
      }

      private static Vec3 rotateFlat(Vec3 vector, float degrees) {
         double radians = Math.toRadians((double)degrees);
         double cos = Math.cos(radians);
         double sin = Math.sin(radians);
         double x = vector.x * cos - vector.z * sin;
         double z = vector.x * sin + vector.z * cos;
         return new Vec3(x, 0.0, z);
      }

      private static float lerpF(float t, float a, float b) {
         return a + (b - a) * t;
      }

      private double speedToMomentum(double speed) {
         double maxRollSpeed = this.currentMaxRollSpeed();
         if (speed <= 0.1) {
            return 0.0;
         } else {
            return speed >= maxRollSpeed ? 1.0 : (speed - 0.1) / (maxRollSpeed - 0.1);
         }
      }
   }
}
