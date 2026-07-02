package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.GoliathBackRideGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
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

public class InquisitorEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(InquisitorEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(InquisitorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(InquisitorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> SOUL_CASTING = SynchedEntityData.defineId(InquisitorEntity.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean delayedMeleeActive = false;
   String prevAnim = "empty";

   public InquisitorEntity(SpawnEntity packet, Level world) {
      this((EntityType<InquisitorEntity>)ThedullingModEntities.INQUISITOR.get(), world);
   }

   public InquisitorEntity(EntityType<InquisitorEntity> type, Level world) {
      super(type, world);
      this.xpReward = 20;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "revampinquisitor3");
      this.entityData.define(SOUL_CASTING, false);
   }

   public boolean isSoulCasting() {
      return (Boolean)this.entityData.get(SOUL_CASTING);
   }

   public void setSoulCasting(boolean casting) {
      this.entityData.set(SOUL_CASTING, casting);
   }

   public boolean isDelayedMeleeActive() {
      return this.delayedMeleeActive;
   }

   public void setDelayedMeleeActive(boolean active) {
      this.delayedMeleeActive = active;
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
      int ANIM_TICKS = 35;
      int HIT_TICK = 28;
      int COOLDOWN_TICKS = 40;
      this.goalSelector.addGoal(1, new InquisitorEntity.InquisitorSoulBurstGoal(this));
      this.goalSelector.addGoal(2, new InquisitorEntity.InquisitorDelayedMeleeGoal(this, 0.6, false, 35, 28, 40));
      this.goalSelector.addGoal(3, new GoliathBackRideGoal(this));
      this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            5,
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrowl"));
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

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   private boolean isValidScytheSecondaryTarget(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (entity.getType() == this.getType()) {
         return false;
      } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
         return false;
      } else {
         if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return false;
         }

         return entity.getAttributes() != null
               && ThedullingModAttributes.DULL != null
               && ThedullingModAttributes.DULL.get() != null
               && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      }
   }

   private boolean isInsideScytheCone(LivingEntity target) {
      Vec3 look = this.getLookAngle();
      if (look.lengthSqr() < 1.0E-4) {
         return false;
      } else {
         Vec3 selfCenter = this.position().add(0.0, (double)this.getBbHeight() * 0.55, 0.0);
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.55, 0.0);
         Vec3 toTarget = targetCenter.subtract(selfCenter);
         return toTarget.lengthSqr() < 1.0E-4 ? true : look.normalize().dot(toTarget.normalize()) >= 0.0;
      }
   }

   private void strikeSecondaryScytheTargets(LivingEntity primaryTarget) {
      if (!this.level().isClientSide) {
         MobEffect bleeding = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "bleeding"));
         float halfDamage = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5F;

         for (LivingEntity secondary : this.level()
            .getEntitiesOfClass(
               LivingEntity.class,
               this.getBoundingBox().inflate(2.5),
               entity -> entity != primaryTarget
                     && this.isValidScytheSecondaryTarget(entity)
                     && this.distanceToSqr(entity) <= 6.25
                     && this.isInsideScytheCone(entity)
            )) {
            if (secondary.isAlive()) {
               secondary.hurt(this.damageSources().mobAttack(this), halfDamage);
               if (bleeding != null) {
                  secondary.addEffect(new MobEffectInstance(bleeding, 300, 0, false, false, true));
               }
            }
         }
      }
   }

   private void spawnMeleeHitEffectParticle(LivingEntity target) {
      if (this.level() instanceof ServerLevel serverLevel) {
         Vec3 var6 = this.position().add(0.0, (double)this.getBbHeight() * 0.55, 0.0);
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.55, 0.0);
         Vec3 midpoint = var6.add(targetCenter).scale(0.5);
         serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(), midpoint.x, midpoint.y, midpoint.z, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   public boolean doHurtTarget(Entity target) {
      boolean hit = super.doHurtTarget(target);
      if (hit && target instanceof LivingEntity livingTarget) {
         if (!this.level().isClientSide) {
            this.spawnMeleeHitEffectParticle(livingTarget);
            SoundEvent slice = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "scytheslice"));
            if (slice != null) {
               this.level().playSound(null, this.blockPosition(), slice, SoundSource.HOSTILE, 1.0F, 0.92F + this.getRandom().nextFloat() * 0.16F);
            }

            this.strikeSecondaryScytheTargets(livingTarget);
         }

         MobEffect bleeding = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "bleeding"));
         if (bleeding != null) {
            livingTarget.addEffect(new MobEffectInstance(bleeding, 600, 0, false, false, true));
         }
      }

      return hit;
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
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.INQUISITOR.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.24);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 22.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.getPersistentData().getBoolean("GoliathCombatRider")) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      } else if (this.animationprocedure.equals("empty")) {
         if (this.isSoulCasting()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("idlecasting"));
         } else {
            return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
               ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         }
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

      if (this.swinging && this.lastSwing + 35L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 5, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class InquisitorDelayedMeleeGoal extends Goal {
      private final InquisitorEntity mob;
      private final double speed;
      private final boolean longMemory;
      private final int animTicks;
      private final int hitTick;
      private final int cooldownTicks;
      private int animTick = 0;
      private int cooldown = 0;
      private boolean inAttack = false;
      private boolean didHit = false;
      private final double reachSqr = 8.0;

      private InquisitorDelayedMeleeGoal(InquisitorEntity mob, double speed, boolean longMemory, int animTicks, int hitTick, int cooldownTicks) {
         this.mob = mob;
         this.speed = speed;
         this.longMemory = longMemory;
         this.animTicks = Math.max(1, animTicks);
         this.hitTick = Math.max(0, Math.min(hitTick, this.animTicks));
         this.cooldownTicks = Math.max(0, cooldownTicks);
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive() && !this.mob.isSoulCasting();
      }

      public boolean canContinueToUse() {
         if (this.mob.isSoulCasting()) {
            return false;
         } else {
            LivingEntity target = this.mob.getTarget();
            if (target == null || !target.isAlive()) {
               return false;
            } else if (this.inAttack) {
               return true;
            } else {
               return !this.longMemory ? !this.mob.getNavigation().isDone() : true;
            }
         }
      }

      public void start() {
         this.animTick = 0;
         this.cooldown = 0;
         this.inAttack = false;
         this.didHit = false;
         this.mob.setDelayedMeleeActive(false);
         this.mob.setAggressive(true);
      }

      public void stop() {
         this.animTick = 0;
         this.inAttack = false;
         this.didHit = false;
         this.mob.setDelayedMeleeActive(false);
         this.mob.setAggressive(false);
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            if (this.mob.isSoulCasting()) {
               this.mob.getNavigation().stop();
            } else {
               this.mob.setAggressive(true);
               this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
               if (this.cooldown > 0) {
                  this.cooldown--;
               }

               if (this.inAttack) {
                  this.mob.getNavigation().stop();
                  this.mob.setDeltaMovement(this.mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
                  this.animTick++;
                  if (!this.didHit && this.animTick >= this.hitTick) {
                     if (target.isAlive() && this.mob.distanceToSqr(target) <= 8.0 + 9.0) {
                        this.mob.doHurtTarget(target);
                     }

                     this.didHit = true;
                  }

                  if (this.animTick >= this.animTicks) {
                     this.inAttack = false;
                     this.animTick = 0;
                     this.didHit = false;
                     this.cooldown = this.cooldownTicks;
                     this.mob.setDelayedMeleeActive(false);
                  }
               } else {
                  this.mob.getNavigation().moveTo(target, this.speed * 2.0);
                  if (this.cooldown <= 0 && this.isInRange(target)) {
                     this.inAttack = true;
                     this.animTick = 0;
                     this.didHit = false;
                     this.mob.setDelayedMeleeActive(true);
                     this.mob.swing(InteractionHand.MAIN_HAND);
                     this.mob.getNavigation().stop();
                  }
               }
            }
         }
      }

      private boolean isInRange(LivingEntity target) {
         return this.mob.distanceToSqr(target) <= 8.0;
      }
   }

   private static class InquisitorSoulBurstGoal extends Goal {
      private static final int CAST_TICKS = 20;
      private static final int PROJECTILE_COUNT = 6;
      private static final double ORB_Y_OFFSET = 5.0;
      private static final float PROJECTILE_SPEED = 0.85F;
      private static final float CONE_HALF_ANGLE_DEGREES = 15.0F;
      private final InquisitorEntity mob;
      private int cooldown = 45;
      private int castTick = 0;
      private boolean fired = false;

      private InquisitorSoulBurstGoal(InquisitorEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.cooldown > 0) {
            this.cooldown--;
            return false;
         } else {
            LivingEntity target = this.mob.getTarget();
            return target != null
               && target.isAlive()
               && !this.mob.isSoulCasting()
               && !this.mob.isDelayedMeleeActive()
               && !this.mob.swinging
               && this.mob.getAttackAnim(1.0F) <= 0.0F;
         }
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return this.castTick < 20 && target != null && target.isAlive() && !this.mob.isDelayedMeleeActive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.castTick = 0;
         this.fired = false;
         this.mob.setSoulCasting(true);
         this.mob.getNavigation().stop();
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            Vec3 orbPos = this.getOrbPosition();
            SoundEvent charge = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowcharge"));
            if (charge != null) {
               serverLevel.playSound(null, orbPos.x, orbPos.y, orbPos.z, charge, SoundSource.HOSTILE, 1.0F, 1.1F + this.mob.getRandom().nextFloat() * 0.1F);
            }

            NullifierCollapseVfxEntity fx = new NullifierCollapseVfxEntity(
               (EntityType<NullifierCollapseVfxEntity>)ThedullingModEntities.NULLIFIER_COLLAPSE_VFX.get(), serverLevel
            );
            fx.configureCoreOnly(0.5F, 15, 5);
            fx.moveTo(orbPos.x, orbPos.y, orbPos.z, this.mob.getYRot(), this.mob.getXRot());
            serverLevel.addFreshEntity(fx);
         }
      }

      public void stop() {
         this.mob.setSoulCasting(false);
         this.mob.getNavigation().stop();
         if (!this.fired && this.castTick >= 20) {
            this.fireBurst();
         }

         this.cooldown = 45 + this.mob.getRandom().nextInt(11);
         this.castTick = 0;
         this.fired = false;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         this.mob.getNavigation().stop();
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         }

         this.castTick++;
         if (!this.fired && this.castTick >= 20) {
            this.fired = true;
            this.fireBurst();
         }
      }

      private Vec3 getOrbPosition() {
         return new Vec3(this.mob.getX(), this.mob.getY() + 5.0, this.mob.getZ());
      }

      private void fireBurst() {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            LivingEntity target = this.mob.getTarget();
            if (target != null && target.isAlive()) {
               Vec3 orbPos = this.getOrbPosition();
               SoundEvent explosion = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowexplosion"));
               if (explosion != null) {
                  serverLevel.playSound(
                     null, orbPos.x, orbPos.y, orbPos.z, explosion, SoundSource.HOSTILE, 1.0F, 1.1F + this.mob.getRandom().nextFloat() * 0.1F
                  );
               }

               Vec3 baseDirection = target.getEyePosition().subtract(orbPos);
               if (!(baseDirection.lengthSqr() < 1.0E-4)) {
                  baseDirection = baseDirection.normalize();
                  EntityType<?> projectileType = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "tortured_soul"));
                  if (projectileType != null) {
                     for (int i = 0; i < 6; i++) {
                        if (projectileType.create(serverLevel) instanceof Projectile projectile) {
                           Vec3 shotDirection = this.randomDirectionInCone(baseDirection, 15.0F);
                           projectile.setOwner(this.mob);
                           projectile.setPos(orbPos.x, orbPos.y, orbPos.z);
                           projectile.shoot(shotDirection.x, shotDirection.y, shotDirection.z, 0.85F, 0.0F);
                           serverLevel.addFreshEntity(projectile);
                        }
                     }
                  }
               }
            }
         }
      }

      private Vec3 randomDirectionInCone(Vec3 baseDirection, float halfAngleDegrees) {
         Vec3 forward = baseDirection.normalize();
         Vec3 helper = Math.abs(forward.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 right = forward.cross(helper).normalize();
         Vec3 up = right.cross(forward).normalize();
         double maxAngle = Math.toRadians((double)halfAngleDegrees);
         double angle = this.mob.getRandom().nextDouble() * maxAngle;
         double spin = this.mob.getRandom().nextDouble() * Math.PI * 2.0;
         double radial = Math.sin(angle);
         double forwardScale = Math.cos(angle);
         Vec3 offset = right.scale(Math.cos(spin) * radial).add(up.scale(Math.sin(spin) * radial));
         return forward.scale(forwardScale).add(offset).normalize();
      }
   }
}
