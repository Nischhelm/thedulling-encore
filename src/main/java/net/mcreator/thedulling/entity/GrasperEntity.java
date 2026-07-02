package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class GrasperEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(GrasperEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(GrasperEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(GrasperEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public double carriedEntityGroundYOffset = 1.0;
   public double carriedEntityForwardOffset = 1.5;
   public double carryPickupRadius = 3.0;
   public double carrySeekRadius = 16.0;
   public double carrySeekSpeed = 1.15;
   public int carrySeekRepathTicks = 8;
   public double rollerThrowForwardLaunchOffset = 2.25;
   public double rollerThrowLaunchYOffset = 1.25;
   public double rollerThrowSpeed = 1.65;
   public double rollerThrowUpBoost = 0.2;
   public int rollerThrowLungeLockTicks = 10;
   public double pylonCarryAllyFollowRadius = 24.0;
   public double pylonCarryFollowSpeed = 1.05;
   public double pylonCarryPreferredDistance = 3.0;
   private static final int CARRY_NONE = 0;
   private static final int CARRY_ROLLER = 1;
   private static final int CARRY_HEALING_PYLON = 2;
   private UUID carriedEntityUUID = null;
   private int carriedEntityKind = 0;
   private int postThrowLungeLockTicks = 0;
   private static final int NORMAL_LUNGE_COOLDOWN_TICKS = 100;
   private static final int ENRAGED_LUNGE_COOLDOWN_TICKS = 50;
   private static final double LUNGE_MIN_DISTANCE_SQR = 9.0;
   private static final double NORMAL_LUNGE_MAX_DISTANCE_SQR = 100.0;
   private static final double ENRAGED_LUNGE_MAX_DISTANCE_SQR = 196.0;
   private static final double NORMAL_LUNGE_HORIZONTAL_BOOST = 1.85;
   private static final double ENRAGED_LUNGE_HORIZONTAL_BOOST = 2.75;
   private static final double NORMAL_LUNGE_UP_BASE = 0.28;
   private static final double ENRAGED_LUNGE_UP_BASE = 0.36;
   private static final double NORMAL_LUNGE_UP_SCALE = 0.45;
   private static final double ENRAGED_LUNGE_UP_SCALE = 0.58;
   private static final double NORMAL_LUNGE_UP_MAX_FROM_HEIGHT = 0.85;
   private static final double ENRAGED_LUNGE_UP_MAX_FROM_HEIGHT = 1.15;
   private long lastLungeTick = -100L;
   String prevAnim = "empty";

   public GrasperEntity(SpawnEntity packet, Level world) {
      this((EntityType<GrasperEntity>)ThedullingModEntities.GRASPER.get(), world);
   }

   public GrasperEntity(EntityType<GrasperEntity> type, Level world) {
      super(type, world);
      this.xpReward = 60;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   public boolean isCarryingRoller() {
      return this.carriedEntityKind == 1 && this.getCarriedEntity() instanceof RollerEntity;
   }

   public boolean isCarryingHealingPylon() {
      return this.carriedEntityKind == 2 && this.getCarriedEntity() instanceof HealingPylonEntity;
   }

   private boolean hasCarriedEntity() {
      return this.carriedEntityKind != 0 && this.carriedEntityUUID != null;
   }

   private Entity getCarriedEntity() {
      return this.carriedEntityUUID != null && this.level() instanceof ServerLevel serverLevel ? serverLevel.getEntity(this.carriedEntityUUID) : null;
   }

   private void clearCarriedEntityReference() {
      this.carriedEntityUUID = null;
      this.carriedEntityKind = 0;
   }

   private boolean hasCombatTarget() {
      LivingEntity target = this.getTarget();
      return target != null && target.isAlive();
   }

   private void validateCarriedEntity() {
      if (this.hasCarriedEntity()) {
         Entity carried = this.getCarriedEntity();
         if (carried != null && !carried.isRemoved() && carried.isAlive()) {
            if (this.carriedEntityKind == 1) {
               if (!(carried instanceof RollerEntity roller) || roller.isThrownByGrasper()) {
                  this.clearCarriedEntityReference();
                  return;
               }

               UUID carrier = roller.getGrasperCarrierUUID();
               if (carrier != null && !carrier.equals(this.getUUID())) {
                  this.clearCarriedEntityReference();
                  return;
               }

               if (!roller.isCarriedByGrasper()) {
                  roller.startGrasperCarry(this);
               }
            } else if (this.carriedEntityKind == 2) {
               if (!(carried instanceof HealingPylonEntity pylon)) {
                  this.clearCarriedEntityReference();
                  return;
               }

               UUID carrierx = pylon.getGrasperCarrierUUID();
               if (carrierx != null && !carrierx.equals(this.getUUID())) {
                  this.clearCarriedEntityReference();
                  return;
               }

               if (!pylon.isCarriedByGrasper()) {
                  pylon.startGrasperCarry(this);
               }
            } else {
               this.clearCarriedEntityReference();
            }
         } else {
            this.clearCarriedEntityReference();
         }
      }
   }

   private void snapCarriedEntity() {
      Entity carried = this.getCarriedEntity();
      if (carried != null && !carried.isRemoved() && carried.isAlive()) {
         Vec3 forward = this.getFlatForward();
         double x = this.getX() + forward.x * this.carriedEntityForwardOffset;
         double y = this.getY() + this.carriedEntityGroundYOffset;
         double z = this.getZ() + forward.z * this.carriedEntityForwardOffset;
         if (carried instanceof Mob mob) {
            mob.setTarget(null);
            mob.setNoAi(true);
            mob.getNavigation().stop();
         }

         carried.noPhysics = true;
         carried.setNoGravity(true);
         carried.moveTo(x, y, z, this.getYRot(), 0.0F);
         carried.setDeltaMovement(Vec3.ZERO);
         carried.fallDistance = 0.0F;
         carried.hasImpulse = true;
         carried.hurtMarked = true;
         if (carried instanceof LivingEntity living) {
            living.setYRot(this.getYRot());
            living.setYHeadRot(this.getYRot());
            living.yBodyRot = this.getYRot();
            living.yRotO = this.getYRot();
            living.yHeadRotO = this.getYRot();
            living.yBodyRotO = this.getYRot();
         }
      } else {
         this.clearCarriedEntityReference();
      }
   }

   private Vec3 getFlatForward() {
      Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
      Vec3 flat = new Vec3(forward.x, 0.0, forward.z);
      return flat.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
   }

   private boolean isValidRollerCarryCandidate(RollerEntity roller, double radius) {
      if (roller == null) {
         return false;
      } else if (!roller.isAlive() || roller.isRemoved()) {
         return false;
      } else {
         return !roller.isCarriedByGrasper() && !roller.isThrownByGrasper() ? this.distanceToSqr(roller) <= radius * radius : false;
      }
   }

   private boolean isValidPylonCarryCandidate(HealingPylonEntity pylon, double radius, boolean allowPylon) {
      if (!allowPylon) {
         return false;
      } else if (pylon == null) {
         return false;
      } else if (!pylon.isAlive() || pylon.isRemoved()) {
         return false;
      } else if (pylon.isCarriedByGrasper()) {
         return false;
      } else if (pylon.isBeingCarriedByAnyEntity()) {
         return false;
      } else {
         return !pylon.getPylonType().baseType ? false : this.distanceToSqr(pylon) <= radius * radius;
      }
   }

   private GrasperEntity.CarryCandidate findBestCarryableCandidate(double radius, boolean allowPylon) {
      if (this.hasCarriedEntity()) {
         return null;
      } else {
         double safeRadius = Math.max(1.0, radius);
         Entity best = null;
         int bestKind = 0;
         double bestDist = safeRadius * safeRadius;

         for (RollerEntity roller : this.level()
            .getEntitiesOfClass(RollerEntity.class, this.getBoundingBox().inflate(safeRadius), rollerx -> this.isValidRollerCarryCandidate(rollerx, safeRadius))) {
            double dist = this.distanceToSqr(roller);
            if (dist < bestDist) {
               best = roller;
               bestKind = 1;
               bestDist = dist;
            }
         }

         if (allowPylon) {
            for (HealingPylonEntity pylon : this.level()
               .getEntitiesOfClass(
                  HealingPylonEntity.class, this.getBoundingBox().inflate(safeRadius), pylonx -> this.isValidPylonCarryCandidate(pylonx, safeRadius, true)
               )) {
               double dist = this.distanceToSqr(pylon);
               if (dist < bestDist) {
                  best = pylon;
                  bestKind = 2;
                  bestDist = dist;
               }
            }
         }

         return best == null ? null : new GrasperEntity.CarryCandidate(best, bestKind);
      }
   }

   private void tryPickupNearbyCarryable() {
      if (!this.hasCarriedEntity()) {
         GrasperEntity.CarryCandidate candidate = this.findBestCarryableCandidate(this.carryPickupRadius, !this.hasCombatTarget());
         if (candidate != null) {
            this.startCarrying(candidate.entity, candidate.kind);
         }
      }
   }

   private void startCarrying(Entity entity, int kind) {
      if (entity != null && kind != 0) {
         this.carriedEntityUUID = entity.getUUID();
         this.carriedEntityKind = kind;
         if (entity instanceof RollerEntity roller) {
            roller.startGrasperCarry(this);
         } else if (entity instanceof HealingPylonEntity pylon) {
            if (!pylon.getPylonType().baseType || pylon.isBeingCarriedByAnyEntity()) {
               this.clearCarriedEntityReference();
               return;
            }

            pylon.startGrasperCarry(this);
            this.setTarget(null);
            this.setLastHurtByMob(null);
            this.setAggressive(false);
         }

         this.snapCarriedEntity();
      }
   }

   private void releaseCarriedEntity() {
      Entity carried = this.getCarriedEntity();
      if (carried instanceof RollerEntity roller) {
         UUID carrier = roller.getGrasperCarrierUUID();
         if (carrier == null || carrier.equals(this.getUUID())) {
            roller.stopGrasperCarry();
         }
      } else if (carried instanceof HealingPylonEntity pylon) {
         UUID carrier = pylon.getGrasperCarrierUUID();
         if (carrier == null || carrier.equals(this.getUUID())) {
            pylon.stopGrasperCarry();
         }
      }

      if (carried != null) {
         carried.noPhysics = false;
         carried.setDeltaMovement(Vec3.ZERO);
         carried.fallDistance = 0.0F;
         carried.hasImpulse = true;
         carried.hurtMarked = true;
      }

      this.clearCarriedEntityReference();
   }

   private boolean throwCarriedRollerAt(LivingEntity target) {
      if (target != null && target.isAlive() && this.carriedEntityKind == 1) {
         if (this.getCarriedEntity() instanceof RollerEntity roller && roller.isAlive()) {
            Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            Vec3 fromGrasperToTarget = new Vec3(targetCenter.x - this.getX(), 0.0, targetCenter.z - this.getZ());
            Vec3 throwDir;
            if (fromGrasperToTarget.lengthSqr() > 1.0E-6) {
               throwDir = fromGrasperToTarget.normalize();
            } else {
               throwDir = this.getFlatForward();
            }

            double launchOffset = Math.max(this.carriedEntityForwardOffset + 0.75, this.rollerThrowForwardLaunchOffset);
            double launchX = this.getX() + throwDir.x * launchOffset;
            double launchY = this.getY() + Math.max(this.carriedEntityGroundYOffset + 0.25, this.rollerThrowLaunchYOffset);
            double launchZ = this.getZ() + throwDir.z * launchOffset;
            roller.noPhysics = false;
            roller.moveTo(launchX, launchY, launchZ, this.getYRot(), 0.0F);
            roller.setYRot(this.getYRot());
            roller.setYHeadRot(this.getYRot());
            roller.yBodyRot = this.getYRot();
            Vec3 rollerCenter = roller.position().add(0.0, (double)roller.getBbHeight() * 0.5, 0.0);
            double heightDiff = targetCenter.y - rollerCenter.y;
            double verticalBoost = this.rollerThrowUpBoost + Math.max(0.0, Math.min(0.45, heightDiff * 0.08));
            Vec3 velocity = new Vec3(throwDir.x * this.rollerThrowSpeed, verticalBoost, throwDir.z * this.rollerThrowSpeed);
            this.level()
               .playSound(null, this.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 1.0F, 0.85F + this.getRandom().nextFloat() * 0.3F);
            roller.startGrasperThrow(this, velocity);
            this.clearCarriedEntityReference();
            this.swing(InteractionHand.MAIN_HAND, true);
            this.postThrowLungeLockTicks = Math.max(this.postThrowLungeLockTicks, this.rollerThrowLungeLockTicks);
            return true;
         }

         this.clearCarriedEntityReference();
         return false;
      } else {
         return false;
      }
   }

   private void tickHealingPylonCarrier() {
      this.setTarget(null);
      this.setLastHurtByMob(null);
      this.setAggressive(false);
      LivingEntity ally = this.findPylonFollowAlly();
      if (ally != null) {
         double preferred = this.pylonCarryPreferredDistance * this.pylonCarryPreferredDistance;
         if (this.distanceToSqr(ally) > preferred) {
            this.getNavigation().moveTo(ally, this.pylonCarryFollowSpeed);
         } else {
            this.getNavigation().stop();
         }
      }
   }

   private LivingEntity findPylonFollowAlly() {
      double radius = this.pylonCarryAllyFollowRadius;
      List<LivingEntity> allies = this.level()
         .getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius), entity -> this.isValidPylonFollowAlly(entity, radius));
      if (allies.isEmpty()) {
         return null;
      } else {
         allies.sort((a, b) -> {
            boolean aDamaged = a.getHealth() < a.getMaxHealth();
            boolean bDamaged = b.getHealth() < b.getMaxHealth();
            if (aDamaged != bDamaged) {
               return aDamaged ? -1 : 1;
            } else {
               return Double.compare(this.distanceToSqr(a), this.distanceToSqr(b));
            }
         });
         return allies.get(0);
      }
   }

   private boolean isValidPylonFollowAlly(LivingEntity entity, double radius) {
      if (entity == null || !entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (entity instanceof HealingPylonEntity) {
         return false;
      } else if (this.carriedEntityUUID != null && this.carriedEntityUUID.equals(entity.getUUID())) {
         return false;
      } else {
         return this.distanceToSqr(entity) > radius * radius ? false : this.isDullAlly(entity);
      }
   }

   private boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
            return true;
         }

         if (entity.getTags().contains("dull")) {
            return true;
         } else {
            return entity.getAttributes() != null
                  && ThedullingModAttributes.DULL != null
                  && ThedullingModAttributes.DULL.get() != null
                  && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
               : false;
         }
      }
   }

   private void tickCarryInteractions() {
      this.validateCarriedEntity();
      if (!this.hasCarriedEntity()) {
         this.tryPickupNearbyCarryable();
      }

      if (this.hasCarriedEntity()) {
         this.snapCarriedEntity();
      }
   }

   private int currentLungeCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 50 : 100;
   }

   private double currentLungeMaxDistanceSqr() {
      return EnragementManager.isEnraged(this) ? 196.0 : 100.0;
   }

   private double currentLungeHorizontalBoost() {
      return EnragementManager.isEnraged(this) ? 2.75 : 1.85;
   }

   private double currentLungeUpBase() {
      return EnragementManager.isEnraged(this) ? 0.36 : 0.28;
   }

   private double currentLungeUpScale() {
      return EnragementManager.isEnraged(this) ? 0.58 : 0.45;
   }

   private double currentLungeUpMaxFromHeight() {
      return EnragementManager.isEnraged(this) ? 1.15 : 0.85;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "grasper1");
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
      this.goalSelector.addGoal(0, new GrasperEntity.GrasperSeekCarryableGoal(this));
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
         public boolean canUse() {
            return !GrasperEntity.this.isCarryingHealingPylon() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !GrasperEntity.this.isCarryingHealingPylon() && super.canContinueToUse();
         }

         protected double getAttackReachSqr(LivingEntity entity) {
            return 4.0;
         }
      });
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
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
                  if (this.isCarryingHealingPylon()) {
                     return false;
                  } else if (entity == null) {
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (GrasperEntity.this.isCarryingHealingPylon()) {
               GrasperEntity.this.setLastHurtByMob(null);
               GrasperEntity.this.setTarget(null);
               return false;
            } else {
               return super.canUse();
            }
         }

         public void start() {
            if (GrasperEntity.this.isCarryingHealingPylon()) {
               GrasperEntity.this.setLastHurtByMob(null);
               GrasperEntity.this.setTarget(null);
            } else {
               super.start();
            }
         }
      });
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "grasper"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean doHurtTarget(Entity target) {
      if (this.isCarryingHealingPylon()) {
         return false;
      } else {
         boolean did = super.doHurtTarget(target);
         if (did && !this.level().isClientSide && target instanceof LivingEntity victim) {
            for (MobEffectInstance inst : new ArrayList<>(victim.getActiveEffects())) {
               MobEffect effect = inst.getEffect();
               MobEffectCategory category = effect.getCategory();
               if (category == MobEffectCategory.BENEFICIAL) {
                  victim.removeEffect(effect);
               } else {
                  boolean isNegative = category == MobEffectCategory.HARMFUL;
                  boolean isPersecuted = effect == ThedullingModMobEffects.PERSECUTED.get();
                  if (isNegative || isPersecuted) {
                     int oldDur = inst.getDuration();
                     if (oldDur > 0) {
                        int extra = Math.max(1, (int)Math.floor((double)oldDur * 0.15));
                        int newDur = oldDur + extra;
                        victim.addEffect(new MobEffectInstance(effect, newDur, inst.getAmplifier(), inst.isAmbient(), inst.isVisible(), inst.showIcon()));
                     }
                  }
               }
            }
         }

         return did;
      }
   }

   public void die(DamageSource source) {
      this.releaseCarriedEntity();
      super.die(source);
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.FALL) && EnragementManager.isEnraged(this)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("CarriedEntityKind", this.carriedEntityKind);
      if (this.carriedEntityUUID != null) {
         compound.putUUID("CarriedEntityUUID", this.carriedEntityUUID);
      }

      compound.putInt("PostThrowLungeLockTicks", this.postThrowLungeLockTicks);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.carriedEntityKind = compound.getInt("CarriedEntityKind");
      this.carriedEntityUUID = compound.hasUUID("CarriedEntityUUID") ? compound.getUUID("CarriedEntityUUID") : null;
      this.postThrowLungeLockTicks = compound.getInt("PostThrowLungeLockTicks");
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         this.tickCarryInteractions();
         if (this.postThrowLungeLockTicks > 0) {
            this.postThrowLungeLockTicks--;
         }

         if (this.isCarryingHealingPylon()) {
            this.tickHealingPylonCarrier();
         } else {
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
               if (!this.isCarryingRoller() || !this.throwCarriedRollerAt(target)) {
                  if (this.postThrowLungeLockTicks <= 0) {
                     if (this.hasLineOfSight(target)) {
                        double distSqr = this.distanceToSqr(target);
                        if (!(distSqr > this.currentLungeMaxDistanceSqr()) && !(distSqr < 9.0)) {
                           long now = this.level().getGameTime();
                           if (now - this.lastLungeTick >= (long)this.currentLungeCooldownTicks()) {
                              if (this.onGround()) {
                                 Vec3 selfCenter = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
                                 Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
                                 double dx = targetCenter.x - selfCenter.x;
                                 double dz = targetCenter.z - selfCenter.z;
                                 double dy = Math.max(0.0, targetCenter.y - selfCenter.y);
                                 Vec3 dir = new Vec3(dx, dy, dz);
                                 if (!(dir.lengthSqr() < 1.0E-6)) {
                                    dir = dir.normalize();
                                    double horizontalBoost = this.currentLungeHorizontalBoost();
                                    double upBoost = this.currentLungeUpBase() + Math.min(this.currentLungeUpMaxFromHeight(), dy * 0.22);
                                    this.setDeltaMovement(
                                       this.getDeltaMovement()
                                          .add(dir.x * horizontalBoost, upBoost + dir.y * this.currentLungeUpScale(), dir.z * horizontalBoost)
                                    );
                                    this.hasImpulse = true;
                                    this.lastLungeTick = now;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.5F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.GRASPER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 14.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 5.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class CarryCandidate {
      private final Entity entity;
      private final int kind;

      private CarryCandidate(Entity entity, int kind) {
         this.entity = entity;
         this.kind = kind;
      }
   }

   private static class GrasperSeekCarryableGoal extends Goal {
      private final GrasperEntity mob;
      private GrasperEntity.CarryCandidate candidate;
      private int repathCooldown = 0;

      private GrasperSeekCarryableGoal(GrasperEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.hasCarriedEntity()) {
            return false;
         } else {
            this.candidate = this.mob.findBestCarryableCandidate(this.mob.carrySeekRadius, !this.mob.hasCombatTarget());
            return this.candidate != null;
         }
      }

      public boolean canContinueToUse() {
         if (this.mob.hasCarriedEntity()) {
            return false;
         } else {
            if (this.candidate == null || !this.isCandidateStillValid()) {
               this.candidate = this.mob.findBestCarryableCandidate(this.mob.carrySeekRadius, !this.mob.hasCombatTarget());
            }

            return this.candidate != null;
         }
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public boolean isInterruptable() {
         return true;
      }

      public void start() {
         this.repathCooldown = 0;
      }

      public void stop() {
         this.candidate = null;
         this.repathCooldown = 0;
      }

      public void tick() {
         if (this.candidate != null && this.candidate.entity != null) {
            Entity targetCarryable = this.candidate.entity;
            this.mob.getLookControl().setLookAt(targetCarryable, 20.0F, 20.0F);
            double pickupDistance = Math.max(
               this.mob.carryPickupRadius, (double)this.mob.getBbWidth() * 0.5 + (double)targetCarryable.getBbWidth() * 0.5 + 0.75
            );
            if (this.mob.distanceToSqr(targetCarryable) <= pickupDistance * pickupDistance) {
               this.mob.getNavigation().stop();
               this.mob.startCarrying(targetCarryable, this.candidate.kind);
            } else if (this.repathCooldown > 0) {
               this.repathCooldown--;
            } else {
               this.repathCooldown = Math.max(1, this.mob.carrySeekRepathTicks);
               this.mob.getNavigation().moveTo(targetCarryable, Math.max(0.1, this.mob.carrySeekSpeed));
            }
         }
      }

      private boolean isCandidateStillValid() {
         if (this.candidate == null || this.candidate.entity == null) {
            return false;
         } else if (this.candidate.kind == 1) {
            if (this.candidate.entity instanceof RollerEntity roller && this.mob.isValidRollerCarryCandidate(roller, this.mob.carrySeekRadius)) {
               return true;
            }

            return false;
         } else if (this.candidate.kind != 2) {
            return false;
         } else {
            if (this.candidate.entity instanceof HealingPylonEntity pylon
               && this.mob.isValidPylonCarryCandidate(pylon, this.mob.carrySeekRadius, !this.mob.hasCombatTarget())) {
               return true;
            }

            return false;
         }
      }
   }
}
