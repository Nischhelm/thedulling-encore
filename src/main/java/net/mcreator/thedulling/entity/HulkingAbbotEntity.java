package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.GoliathBackRideGoal;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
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
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class HulkingAbbotEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(HulkingAbbotEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(HulkingAbbotEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(HulkingAbbotEntity.class, EntityDataSerializers.STRING);
   private static final UUID ENRAGED_ARMOR_UUID = UUID.fromString("6f11b37a-14f6-4d55-9297-95e10e91374d");
   private static final UUID ENRAGED_KNOCKBACK_UUID = UUID.fromString("775da82b-f6a0-4701-b60e-b2ed1b18293a");
   private static final double ENRAGED_ARMOR_BONUS = 10.0;
   private static final double ENRAGED_ATTACK_KNOCKBACK_BONUS = 3.0;
   private static final int ENRAGED_REGEN_INTERVAL_TICKS = 30;
   private static final float ENRAGED_REGEN_AMOUNT = 1.0F;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int PUSH_COOLDOWN_TICKS = 20;
   private long lastPushTick = -20L;
   public double bodyguardAllySearchRadius = 18.0;
   public double bodyguardTargetStandDistance = 2.4;
   public double bodyguardArrivalDistance = 1.25;
   public int bodyguardRepathTicks = 8;
   String prevAnim = "empty";

   public HulkingAbbotEntity(SpawnEntity packet, Level world) {
      this((EntityType<HulkingAbbotEntity>)ThedullingModEntities.HULKING_ABBOT.get(), world);
   }

   public HulkingAbbotEntity(EntityType<HulkingAbbotEntity> type, Level world) {
      super(type, world);
      this.xpReward = 60;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "hulkingabbot1");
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
      this.goalSelector.addGoal(1, new HulkingAbbotEntity.HulkingAbbotBodyguardGoal(this, 1.0));
      this.goalSelector.addGoal(2, new GoliathBackRideGoal(this));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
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

   public SoundEvent getHurtSound(DamageSource damageSource) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else if (!this.level().isClientSide && source.getDirectEntity() instanceof Projectile projectile) {
         Vec3 away = projectile.position().subtract(this.position());
         if (away.lengthSqr() < 1.0E-6) {
            away = new Vec3(this.getLookAngle().x, 0.0, this.getLookAngle().z);
         }

         away = away.normalize();
         double speed = projectile.getDeltaMovement().length();
         double newSpeed = Math.max(0.6, speed);
         projectile.setDeltaMovement(away.x * newSpeed, 0.15 + projectile.getDeltaMovement().y * 0.2, away.z * newSpeed);
         projectile.hasImpulse = true;
         projectile.setOwner(this);
         this.playAbbotBlockSound();
         return false;
      } else {
         return super.hurt(source, amount);
      }
   }

   public boolean doHurtTarget(Entity target) {
      if (this.level().isClientSide) {
         return true;
      } else {
         long now = this.level().getGameTime();
         if (now - this.lastPushTick < 20L) {
            return true;
         } else {
            this.lastPushTick = now;
            if (target instanceof LivingEntity living) {
               boolean enraged = EnragementManager.isEnraged(this);
               double knockback = Math.max(0.0, this.getAttributeValue(Attributes.ATTACK_KNOCKBACK));
               double strength = enraged ? 1.25 + knockback * 0.42 : 0.9 + knockback * 0.35;
               double upward = enraged ? 0.95 : 0.25;
               Vec3 pushDir = new Vec3(living.getX() - this.getX(), 0.0, living.getZ() - this.getZ());
               if (pushDir.lengthSqr() > 1.0E-6) {
                  pushDir = pushDir.normalize();
                  living.push(pushDir.x * strength, upward, pushDir.z * strength);
                  if (enraged) {
                     Vec3 velocity = living.getDeltaMovement();
                     if (velocity.y < upward) {
                        living.setDeltaMovement(velocity.x, upward, velocity.z);
                     }
                  }

                  living.hurtMarked = true;
               }

               this.playAbbotBlockSound();
            }

            return true;
         }
      }
   }

   private double getAbbotPushReachSqr(LivingEntity entity) {
      return (double)(this.getBbWidth() * this.getBbWidth() + entity.getBbWidth());
   }

   private boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (entity == this) {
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

   private LivingEntity findClosestDullAllyToTarget(LivingEntity target) {
      if (target != null && target.isAlive()) {
         AABB searchBox = target.getBoundingBox().inflate(this.bodyguardAllySearchRadius);
         List<LivingEntity> nearby = this.level()
            .getEntitiesOfClass(
               LivingEntity.class,
               searchBox,
               entity -> entity != this
                     && entity != target
                     && this.isDullAlly(entity)
                     && target.distanceToSqr(entity) <= this.bodyguardAllySearchRadius * this.bodyguardAllySearchRadius
            );
         LivingEntity best = null;
         double bestDist = Double.MAX_VALUE;

         for (LivingEntity candidate : nearby) {
            double dist = target.distanceToSqr(candidate);
            if (dist < bestDist) {
               bestDist = dist;
               best = candidate;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private Vec3 getBodyguardPosition(LivingEntity target, LivingEntity ally) {
      Vec3 targetPos = new Vec3(target.getX(), target.getY(), target.getZ());
      if (ally != null && ally.isAlive()) {
         Vec3 targetToAlly = new Vec3(ally.getX() - target.getX(), 0.0, ally.getZ() - target.getZ());
         if (targetToAlly.lengthSqr() < 1.0E-6) {
            return targetPos;
         } else {
            double distanceToAlly = Math.sqrt(targetToAlly.lengthSqr());
            double standDistance = Math.min(this.bodyguardTargetStandDistance, distanceToAlly * 0.5);
            standDistance = Math.max(1.0, standDistance);
            Vec3 dir = targetToAlly.normalize();
            return targetPos.add(dir.scale(standDistance));
         }
      } else {
         Vec3 fromTargetToSelf = new Vec3(this.getX() - target.getX(), 0.0, this.getZ() - target.getZ());
         if (fromTargetToSelf.lengthSqr() < 1.0E-6) {
            Vec3 look = target.getLookAngle();
            fromTargetToSelf = new Vec3(-look.x, 0.0, -look.z);
         }

         if (fromTargetToSelf.lengthSqr() < 1.0E-6) {
            fromTargetToSelf = new Vec3(1.0, 0.0, 0.0);
         }

         Vec3 dir = fromTargetToSelf.normalize();
         return targetPos.add(dir.scale(this.bodyguardTargetStandDistance));
      }
   }

   private void playAbbotBlockSound() {
      this.level().playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 0.65F);
   }

   private void tickEnragementEffects() {
      if (!this.level().isClientSide) {
         boolean enraged = EnragementManager.isEnraged(this);
         if (enraged) {
            this.ensureEnragedArmor();
            this.ensureEnragedKnockback();
            if (this.tickCount % 30 == 0 && this.getHealth() < this.getMaxHealth()) {
               this.heal(1.0F);
            }
         } else {
            this.removeEnragedArmor();
            this.removeEnragedKnockback();
         }
      }
   }

   private void ensureEnragedArmor() {
      AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
      if (armor != null && armor.getModifier(ENRAGED_ARMOR_UUID) == null) {
         armor.addPermanentModifier(new AttributeModifier(ENRAGED_ARMOR_UUID, "Hulking Abbot enraged armor", 10.0, Operation.ADDITION));
      }
   }

   private void removeEnragedArmor() {
      AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
      if (armor != null && armor.getModifier(ENRAGED_ARMOR_UUID) != null) {
         armor.removeModifier(ENRAGED_ARMOR_UUID);
      }
   }

   private void ensureEnragedKnockback() {
      AttributeInstance knockback = this.getAttribute(Attributes.ATTACK_KNOCKBACK);
      if (knockback != null && knockback.getModifier(ENRAGED_KNOCKBACK_UUID) == null) {
         knockback.addPermanentModifier(new AttributeModifier(ENRAGED_KNOCKBACK_UUID, "Hulking Abbot enraged attack knockback", 3.0, Operation.ADDITION));
      }
   }

   private void removeEnragedKnockback() {
      AttributeInstance knockback = this.getAttribute(Attributes.ATTACK_KNOCKBACK);
      if (knockback != null && knockback.getModifier(ENRAGED_KNOCKBACK_UUID) != null) {
         knockback.removeModifier(ENRAGED_KNOCKBACK_UUID);
      }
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
      this.tickEnragementEffects();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.HULKING_ABBOT.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.27);
      builder = builder.add(Attributes.MAX_HEALTH, 50.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 10.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 3.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.getPersistentData().getBoolean("GoliathCombatRider")) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      } else if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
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
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class HulkingAbbotBodyguardGoal extends Goal {
      private final HulkingAbbotEntity mob;
      private final double speedModifier;
      private int repathCooldown = 0;

      private HulkingAbbotBodyguardGoal(HulkingAbbotEntity mob, double speedModifier) {
         this.mob = mob;
         this.speedModifier = speedModifier;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         return this.canUse();
      }

      public void start() {
         this.repathCooldown = 0;
         this.mob.setAggressive(true);
      }

      public void stop() {
         this.mob.setAggressive(false);
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.mob.distanceToSqr(target) <= this.mob.getAbbotPushReachSqr(target)) {
               this.mob.getNavigation().stop();
               this.mob.doHurtTarget(target);
            } else {
               LivingEntity guardedAlly = this.mob.findClosestDullAllyToTarget(target);
               Vec3 desiredPos = this.mob.getBodyguardPosition(target, guardedAlly);
               double arrivalSqr = this.mob.bodyguardArrivalDistance * this.mob.bodyguardArrivalDistance;
               if (this.mob.distanceToSqr(desiredPos.x, desiredPos.y, desiredPos.z) <= arrivalSqr) {
                  this.mob.getNavigation().stop();
               } else {
                  if (this.repathCooldown > 0) {
                     this.repathCooldown--;
                  }

                  if (this.repathCooldown <= 0) {
                     this.repathCooldown = Math.max(1, this.mob.bodyguardRepathTicks);
                     this.mob.getNavigation().moveTo(desiredPos.x, desiredPos.y, desiredPos.z, this.speedModifier);
                  }
               }
            }
         } else {
            this.mob.getNavigation().stop();
         }
      }
   }
}
