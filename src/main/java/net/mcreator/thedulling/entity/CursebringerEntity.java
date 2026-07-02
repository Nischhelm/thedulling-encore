package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.CursebringerBeamVfxManager;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.VfxWaveManager;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.procedures.CursebringerEntityDiesProcedure;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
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

public class CursebringerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(CursebringerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(CursebringerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(CursebringerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private long nextAttackGameTime = 0L;
   private int telegraphTicks = 0;
   private LivingEntity telegraphTarget = null;
   private boolean telegraphSoundPlayed = false;
   private static final int DESIRED_MIN_DIST = 4;
   private static final int DESIRED_MAX_DIST = 12;
   private static final int NORMAL_ATTACK_COOLDOWN_TICKS = 100;
   private static final int ENRAGED_ATTACK_COOLDOWN_TICKS = 30;
   private static final int TELEGRAPH_TOTAL_TICKS = 60;
   private static final int NORMAL_HERETIC_DURATION = 100;
   private static final int ENRAGED_HERETIC_DURATION = 200;
   private static final float NORMAL_HERETIC_DAMAGE = 6.0F;
   private static final float ENRAGED_HERETIC_DAMAGE = 9.0F;
   public double shieldHideSearchRadius = 18.0;
   public double shieldHideTargetMaxDistance = 20.0;
   public double shieldHideDistanceBehindAlly = 2.4;
   public double shieldHideArrivalDistance = 1.25;
   public double shieldHideMoveSpeed = 1.05;

   public CursebringerEntity(SpawnEntity packet, Level world) {
      this((EntityType<CursebringerEntity>)ThedullingModEntities.CURSEBRINGER.get(), world);
   }

   public CursebringerEntity(EntityType<CursebringerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 100;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "empty");
      this.entityData.define(TEXTURE, "cursebringerfinal");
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

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new CursebringerEntity.CurseAttackGoal(this));
      this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector
         .addGoal(
            2,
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
   }

   private boolean isDull(Entity entity) {
      if (entity == null) {
         return false;
      } else if (entity.getTags().contains("dull")) {
         return true;
      } else if (!(entity instanceof LivingEntity living)) {
         return false;
      } else {
         AttributeInstance inst = living.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
         return inst != null && inst.getValue() > 0.0;
      }
   }

   private boolean isValidTarget(LivingEntity candidate) {
      if (candidate == null || candidate.isRemoved() || candidate.isDeadOrDying()) {
         return false;
      } else if (candidate == this) {
         return false;
      } else if (this.isDull(candidate)) {
         return false;
      } else {
         if (candidate instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         return true;
      }
   }

   public void setTarget(LivingEntity target) {
      super.setTarget(target != null && this.isDull(target) ? null : target);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.CURSEBRINGER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.MAX_HEALTH, 50.0)
         .add(Attributes.ARMOR, 5.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 32.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.WITHER) || source.is(DamageTypes.WITHER_SKULL)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void die(DamageSource source) {
      super.die(source);
      CursebringerEntityDiesProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ());
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         this.clampEnragedCooldown();
      }

      LivingEntity target = this.getTarget();
      if (target != null && this.isDull(target)) {
         this.setTarget(null);
         this.cancelTelegraph();
      }

      if (!this.level().isClientSide && this.telegraphTicks > 0) {
         LivingEntity currentTarget = this.telegraphTarget;
         boolean valid = currentTarget != null && currentTarget.isAlive() && this.isValidTarget(currentTarget) && this.hasLineOfSight(currentTarget);
         if (!valid) {
            this.cancelTelegraph();
         } else {
            if (!this.telegraphSoundPlayed) {
               this.level()
                  .playSound(
                     null,
                     this.blockPosition(),
                     (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "cursenew")),
                     SoundSource.HOSTILE,
                     2.0F,
                     0.5F
                  );
               this.telegraphSoundPlayed = true;
            }

            this.telegraphTicks--;
            if (this.telegraphTicks == 0) {
               this.animationprocedure = "curse";
               this.setAnimation("curse");
               this.doCurseShot(currentTarget);
               this.nextAttackGameTime = this.level().getGameTime() + (long)this.currentAttackCooldownTicks();
               this.telegraphTarget = null;
               this.telegraphSoundPlayed = false;
            }
         }
      }
   }

   private void clampEnragedCooldown() {
      if (EnragementManager.isEnraged(this)) {
         long now = this.level().getGameTime();
         long maxReadyTime = now + 30L;
         if (this.nextAttackGameTime > maxReadyTime) {
            this.nextAttackGameTime = maxReadyTime;
         }
      }
   }

   private int currentAttackCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 30 : 100;
   }

   private int currentHereticDurationTicks() {
      return EnragementManager.isEnraged(this) ? 200 : 100;
   }

   private float currentHereticDamage() {
      return EnragementManager.isEnraged(this) ? 9.0F : 6.0F;
   }

   private void cancelTelegraph() {
      if (!this.level().isClientSide && this.level() instanceof ServerLevel server) {
         CursebringerBeamVfxManager.stopCharge(server, this);
      }

      this.telegraphTicks = 0;
      this.telegraphTarget = null;
      this.telegraphSoundPlayed = false;
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      if ("empty".equals(this.animationprocedure)) {
         return !event.isMoving() && !(Math.abs(event.getLimbSwingAmount()) > 0.15F)
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState procedurePredicate(AnimationState<?> event) {
      if (!"empty".equals(this.animationprocedure) && event.getController().getAnimationState() == State.STOPPED
         || !this.animationprocedure.equals(this.prevAnim) && !"empty".equals(this.animationprocedure)) {
         if (!this.animationprocedure.equals(this.prevAnim)) {
            event.getController().forceAnimationReset();
         }

         event.getController().setAnimation(RawAnimation.begin().thenPlay(this.animationprocedure));
         if (event.getController().getAnimationState() == State.STOPPED) {
            this.animationprocedure = "empty";
            event.getController().forceAnimationReset();
         }
      } else if ("empty".equals(this.animationprocedure)) {
         this.prevAnim = "empty";
         return PlayState.STOP;
      }

      this.prevAnim = this.animationprocedure;
      return PlayState.CONTINUE;
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private void beginTelegraph(LivingEntity target) {
      if (this.isValidTarget(target)) {
         this.telegraphTarget = target;
         this.telegraphTicks = 60;
         this.telegraphSoundPlayed = false;
         this.getNavigation().stop();
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (!this.level().isClientSide && this.level() instanceof ServerLevel server) {
            CursebringerBeamVfxManager.startCharge(server, this, 60);
         }
      }
   }

   private void doCurseShot(LivingEntity target) {
      if (this.level() instanceof ServerLevel server) {
         if (this.isValidTarget(target)) {
            CursebringerBeamVfxManager.stopCharge(server, this);
            CursebringerBeamVfxManager.fireBeam(server, this, target, 6);
            server.playSound(
               null,
               this.getX(),
               this.getEyeY(),
               this.getZ(),
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew")),
               SoundSource.HOSTILE,
               1.0F,
               0.9F
            );
            VfxWaveManager.startAirWave(server, target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0), 12.0, 40);
            target.hurt(this.damageSources().magic(), this.currentHereticDamage());
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.HERETIC.get(), this.currentHereticDurationTicks(), 0, false, true, true));
         }
      }
   }

   private boolean isValidShieldAlly(LivingEntity entity) {
      return entity != null && entity.isAlive() && entity != this
         ? entity instanceof HulkingAbbotEntity || entity instanceof DullwarkEntity || entity instanceof PraetorianEntity
         : false;
   }

   private LivingEntity findBestShieldAlly(LivingEntity target) {
      if (target != null && target.isAlive()) {
         double searchRadius = Math.max(1.0, this.shieldHideSearchRadius);
         double searchRadiusSqr = searchRadius * searchRadius;
         double targetMax = Math.max(1.0, this.shieldHideTargetMaxDistance);
         double targetMaxSqr = targetMax * targetMax;
         List<LivingEntity> shields = this.level()
            .getEntitiesOfClass(
               LivingEntity.class,
               this.getBoundingBox().inflate(searchRadius),
               entity -> this.isValidShieldAlly(entity) && this.distanceToSqr(entity) <= searchRadiusSqr && target.distanceToSqr(entity) <= targetMaxSqr
            );
         LivingEntity best = null;
         double bestScore = Double.MAX_VALUE;

         for (LivingEntity shield : shields) {
            Vec3 hide = this.getShieldHidePosition(shield, target);
            double distanceToHide = this.position().distanceToSqr(hide);
            double shieldToTarget = shield.distanceToSqr(target);
            double score = distanceToHide + shieldToTarget * 0.35;
            if (score < bestScore) {
               bestScore = score;
               best = shield;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private Vec3 getShieldHidePosition(LivingEntity shield, LivingEntity target) {
      Vec3 awayFromTarget = shield.position().subtract(target.position());
      awayFromTarget = new Vec3(awayFromTarget.x, 0.0, awayFromTarget.z);
      if (awayFromTarget.lengthSqr() < 1.0E-6) {
         awayFromTarget = this.position().subtract(target.position());
         awayFromTarget = new Vec3(awayFromTarget.x, 0.0, awayFromTarget.z);
      }

      if (awayFromTarget.lengthSqr() < 1.0E-6) {
         Vec3 look = this.getLookAngle();
         awayFromTarget = new Vec3(-look.x, 0.0, -look.z);
      }

      if (awayFromTarget.lengthSqr() < 1.0E-6) {
         awayFromTarget = new Vec3(0.0, 0.0, 1.0);
      }

      awayFromTarget = awayFromTarget.normalize();
      return new Vec3(
         shield.getX() + awayFromTarget.x * this.shieldHideDistanceBehindAlly,
         shield.getY(),
         shield.getZ() + awayFromTarget.z * this.shieldHideDistanceBehindAlly
      );
   }

   private boolean tryMoveBehindShieldAlly(LivingEntity target) {
      LivingEntity shield = this.findBestShieldAlly(target);
      if (shield == null) {
         return false;
      } else {
         Vec3 hide = this.getShieldHidePosition(shield, target);
         double arrivalSqr = this.shieldHideArrivalDistance * this.shieldHideArrivalDistance;
         if (this.position().distanceToSqr(hide) > arrivalSqr) {
            this.getNavigation().moveTo(hide.x, hide.y, hide.z, this.shieldHideMoveSpeed);
         } else {
            this.getNavigation().stop();
         }

         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         return true;
      }
   }

   private boolean isAtShieldHidePosition(LivingEntity target) {
      LivingEntity shield = this.findBestShieldAlly(target);
      if (shield == null) {
         return false;
      } else {
         Vec3 hide = this.getShieldHidePosition(shield, target);
         double arrivalSqr = this.shieldHideArrivalDistance * this.shieldHideArrivalDistance;
         return this.position().distanceToSqr(hide) <= arrivalSqr;
      }
   }

   private static class CurseAttackGoal extends Goal {
      private final CursebringerEntity mob;

      public CurseAttackGoal(CursebringerEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && this.mob.isDull(target)) {
            this.mob.setTarget(null);
            return false;
         } else {
            return target != null && this.mob.isValidTarget(target);
         }
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive() && this.mob.isValidTarget(target);
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distanceSqr = this.mob.distanceToSqr(target);
            double min = 16.0;
            double max = 144.0;
            if (this.mob.telegraphTicks <= 0) {
               boolean usingShield = this.mob.tryMoveBehindShieldAlly(target);
               if (usingShield) {
                  long now = this.mob.level().getGameTime();
                  if ((this.mob.isAtShieldHidePosition(target) || distanceSqr <= max) && now >= this.mob.nextAttackGameTime && this.mob.hasLineOfSight(target)) {
                     this.mob.getNavigation().stop();
                     this.mob.beginTelegraph(target);
                  }

                  return;
               }

               if (distanceSqr > max) {
                  this.mob.getNavigation().moveTo(target, 1.1);
               } else if (distanceSqr < min) {
                  Vec3 away = this.mob.position().subtract(target.position());
                  away = new Vec3(away.x, 0.0, away.z);
                  if (away.lengthSqr() < 1.0E-6) {
                     away = new Vec3(0.0, 0.0, 1.0);
                  }

                  away = away.normalize().scale(1.5);
                  Vec3 dest = this.mob.position().add(away);
                  this.mob.getNavigation().moveTo(dest.x, dest.y, dest.z, 1.0);
               } else {
                  this.mob.getNavigation().stop();
                  long now = this.mob.level().getGameTime();
                  if (now >= this.mob.nextAttackGameTime && this.mob.hasLineOfSight(target)) {
                     this.mob.beginTelegraph(target);
                  }
               }
            }
         }
      }

      public void stop() {
         if (this.mob.telegraphTicks > 0) {
            this.mob.cancelTelegraph();
         }

         this.mob.getNavigation().stop();
      }
   }
}
