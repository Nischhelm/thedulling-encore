package net.mcreator.thedulling.entity;

import java.util.EnumSet;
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
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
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

public class NovaculaEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(NovaculaEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(NovaculaEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(NovaculaEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";

   public NovaculaEntity(SpawnEntity packet, Level world) {
      this((EntityType<NovaculaEntity>)ThedullingModEntities.NOVACULA.get(), world);
   }

   public NovaculaEntity(EntityType<NovaculaEntity> type, Level world) {
      super(type, world);
      this.xpReward = 95;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new FlyingMoveControl(this, 10, true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "novacula1");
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

   protected PathNavigation createNavigation(Level world) {
      return new FlyingPathNavigation(this, world);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new NovaculaEntity.NovaculaOrbitAndAttackGoal(this));
      this.goalSelector.addGoal(5, new NovaculaEntity.NovaculaAirWanderGoal(this, 1.0));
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(7, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrowl"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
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
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.NOVACULA.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   private void playAttackAnim() {
      this.swing(InteractionHand.MAIN_HAND);
   }

   private void spawnSawbladeAt(LivingEntity target) {
      if (this.level() instanceof ServerLevel level) {
         if (target != null && target.isAlive()) {
            SawbladeEntity blade = new SawbladeEntity((EntityType<SawbladeEntity>)ThedullingModEntities.SAWBLADE.get(), level);
            blade.moveTo(this.getX(), this.getY() - 0.5, this.getZ(), this.getYRot(), 0.0F);
            blade.setOwnerEntity(this);
            Vec3 dir = target.position().subtract(blade.position());
            blade.setTravelDirection(dir);
            level.addFreshEntity(blade);
            this.playAttackAnim();
         }
      }
   }

   private void fireLightningOrbAt(LivingEntity target) {
      if (this.level() instanceof ServerLevel level) {
         if (target != null && target.isAlive()) {
            Vec3 spawnCenter = this.position().add(0.0, (double)this.getBbHeight() * 0.55, 0.0);
            Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            Vec3 dir = targetCenter.subtract(spawnCenter);
            if (dir.lengthSqr() < 1.0E-4) {
               dir = this.getLookAngle();
            }

            LightningOrbEntity orb = LightningOrbEntity.shoot(level, this, spawnCenter, dir);
            if (orb != null) {
               this.playAttackAnim();
            }
         }
      }
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.4);
      builder = builder.add(Attributes.MAX_HEALTH, 70.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 13.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
      builder = builder.add(Attributes.ATTACK_KNOCKBACK, 2.0);
      return builder.add(Attributes.FLYING_SPEED, 0.4);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState attackingPredicate(AnimationState event) {
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 6L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 1, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 1, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 1, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static final class NovaculaAirWanderGoal extends Goal {
      private final NovaculaEntity mob;
      private final double speed;
      private int cooldown = 0;

      NovaculaAirWanderGoal(NovaculaEntity mob, double speed) {
         this.mob = mob;
         this.speed = speed;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         return this.mob.getTarget() == null;
      }

      public boolean canContinueToUse() {
         return this.mob.getTarget() == null;
      }

      public boolean requiresUpdateEveryTick() {
         return false;
      }

      public void tick() {
         if (--this.cooldown <= 0) {
            this.cooldown = 20 + this.mob.getRandom().nextInt(40);
            double x = this.mob.getX() + (this.mob.getRandom().nextDouble() * 2.0 - 1.0) * 12.0;
            double z = this.mob.getZ() + (this.mob.getRandom().nextDouble() * 2.0 - 1.0) * 12.0;
            double y = this.mob.getY() + (double)(this.mob.getRandom().nextInt(12) - 9);
            int hx = Mth.floor(x);
            int hz = Mth.floor(z);
            int ground = this.mob.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, hx, hz);
            y = Math.max(y, (double)ground + 2.0);
            y = Mth.clamp(y, (double)(this.mob.level().getMinBuildHeight() + 2), (double)(this.mob.level().getMaxBuildHeight() - 2));
            this.mob.moveControl.setWantedPosition(x, y, z, this.speed);
         }
      }
   }

   private static final class NovaculaOrbitAndAttackGoal extends Goal {
      private final NovaculaEntity mob;
      private static final double ORBIT_RADIUS = 7.0;
      private static final double ORBIT_ANGULAR_SPEED = 0.14;
      private static final double PREFERRED_HEIGHT = 2.8;
      private static final double HEIGHT_STEP = 1.15;
      private static final double MELEE_RANGE = 2.6;
      private static final int MELEE_COOLDOWN_TICKS = 12;
      private static final int NORMAL_SAW_MIN = 40;
      private static final int NORMAL_SAW_MAX = 80;
      private static final int ENRAGED_SAW_MIN = 14;
      private static final int ENRAGED_SAW_MAX = 24;
      private static final int NORMAL_SHOT_MIN = 50;
      private static final int NORMAL_SHOT_MAX = 70;
      private static final int ENRAGED_SHOT_MIN = 25;
      private static final int ENRAGED_SHOT_MAX = 35;
      private static final int RUSH_MIN = 100;
      private static final int RUSH_MAX = 200;
      private static final int RUSH_MAX_TICKS = 70;
      private static final int RETREAT_TICKS = 35;
      private LivingEntity target;
      private double angle;
      private int orbitDir = 1;
      private int verticalDir = 1;
      private int sawCooldown = 0;
      private int dullshotCooldown = 0;
      private int rushCooldown = 0;
      private int meleeCooldown = 0;
      private boolean rushing = false;
      private int rushTicks = 0;
      private int retreatTicks = 0;

      NovaculaOrbitAndAttackGoal(NovaculaEntity mob) {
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
         this.target = this.mob.getTarget();
         this.angle = this.mob.getRandom().nextDouble() * (Math.PI * 2);
         this.orbitDir = this.mob.getRandom().nextBoolean() ? 1 : -1;
         this.verticalDir = 1;
         this.sawCooldown = this.randBetween(this.currentSawMin(), this.currentSawMax());
         this.dullshotCooldown = this.randBetween(this.currentShotMin(), this.currentShotMax());
         this.rushCooldown = this.randBetween(100, 200);
         this.rushing = false;
         this.rushTicks = 0;
         this.retreatTicks = 0;
         this.meleeCooldown = 0;
         this.mob.getNavigation().stop();
      }

      public void tick() {
         this.target = this.mob.getTarget();
         if (this.target != null) {
            if (this.meleeCooldown > 0) {
               this.meleeCooldown--;
            }

            this.mob.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            boolean los = this.mob.hasLineOfSight(this.target);
            double dist = (double)this.mob.distanceTo(this.target);
            double dy = this.mob.getY() - this.target.getY();
            if (this.rushing) {
               this.doRushTick();
            } else if (this.retreatTicks > 0) {
               this.doRetreatTick();
            } else {
               if (EnragementManager.isEnraged(this.mob)) {
                  if (this.sawCooldown > 24) {
                     this.sawCooldown = 24;
                  }

                  if (this.dullshotCooldown > 35) {
                     this.dullshotCooldown = 35;
                  }
               }

               Vec3 orbitPos = this.computeOrbitPos();
               Vec3 adjusted = this.adjustIfColliding(orbitPos);
               this.mob.moveControl.setWantedPosition(adjusted.x, adjusted.y, adjusted.z, 1.0);
               if (dist <= 2.6 && this.meleeCooldown == 0) {
                  this.mob.doHurtTarget(this.target);
                  this.mob.playAttackAnim();
                  this.meleeCooldown = 12;
                  Vec3 away = this.mob.position().subtract(this.target.position());
                  if (away.lengthSqr() < 1.0E-6) {
                     away = new Vec3(0.0, 0.0, 1.0);
                  }

                  away = away.normalize();
                  Vec3 backoff = this.mob.position().add(away.x * 3.2, 0.4, away.z * 3.2);
                  this.mob.moveControl.setWantedPosition(backoff.x, backoff.y, backoff.z, 1.25);
               } else if (los && --this.rushCooldown <= 0) {
                  this.rushing = true;
                  this.rushTicks = 0;
               } else {
                  if (--this.sawCooldown <= 0) {
                     boolean heightOk = dy >= 1.2 && dy <= 7.0;
                     boolean rangeOk = dist >= 4.8 && dist <= 10.5;
                     if (heightOk && rangeOk) {
                        this.mob.spawnSawbladeAt(this.target);
                     }

                     this.sawCooldown = this.randBetween(this.currentSawMin(), this.currentSawMax());
                  }

                  if (los && --this.dullshotCooldown <= 0) {
                     this.mob.fireLightningOrbAt(this.target);
                     this.dullshotCooldown = this.randBetween(this.currentShotMin(), this.currentShotMax());
                  }
               }
            }
         }
      }

      private int currentSawMin() {
         return EnragementManager.isEnraged(this.mob) ? 14 : 40;
      }

      private int currentSawMax() {
         return EnragementManager.isEnraged(this.mob) ? 24 : 80;
      }

      private int currentShotMin() {
         return EnragementManager.isEnraged(this.mob) ? 25 : 50;
      }

      private int currentShotMax() {
         return EnragementManager.isEnraged(this.mob) ? 35 : 70;
      }

      private void doRushTick() {
         if (this.target != null && this.target.isAlive()) {
            this.rushTicks++;
            Vec3 dest = this.target.position().add(0.0, (double)this.target.getBbHeight() * 0.5, 0.0);
            this.mob.moveControl.setWantedPosition(dest.x, dest.y, dest.z, 1.35);
            if ((double)this.mob.distanceTo(this.target) <= 2.4) {
               this.mob.doHurtTarget(this.target);
               this.mob.playAttackAnim();
               this.endRushToRetreat();
            } else {
               if (this.rushTicks >= 70) {
                  this.endRushToRetreat();
               }
            }
         } else {
            this.endRushToRetreat();
         }
      }

      private void endRushToRetreat() {
         this.rushing = false;
         this.retreatTicks = 35;
         this.rushCooldown = this.randBetween(100, 200);
      }

      private void doRetreatTick() {
         this.retreatTicks--;
         Vec3 orbitPos = this.computeOrbitPos();
         Vec3 adjusted = this.adjustIfColliding(orbitPos);
         this.mob.moveControl.setWantedPosition(adjusted.x, adjusted.y, adjusted.z, 1.15);
      }

      private Vec3 computeOrbitPos() {
         this.angle = this.angle + 0.14 * (double)this.orbitDir;
         double baseY = this.target.getY() + 2.8 + Math.min(3.0, (double)this.target.getBbHeight() * 0.35);
         double x = this.target.getX() + Math.cos(this.angle) * 7.0;
         double z = this.target.getZ() + Math.sin(this.angle) * 7.0;
         return new Vec3(x, baseY, z);
      }

      private Vec3 adjustIfColliding(Vec3 desired) {
         Vec3 current = this.mob.position();
         Vec3 delta = desired.subtract(current);
         if (this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(delta))) {
            return desired;
         } else {
            Vec3 upTry = desired.add(0.0, (double)this.verticalDir * 1.15, 0.0);
            Vec3 upDelta = upTry.subtract(current);
            if (this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(upDelta))) {
               return upTry;
            } else {
               this.verticalDir *= -1;
               Vec3 downTry = desired.add(0.0, (double)this.verticalDir * 1.15, 0.0);
               Vec3 downDelta = downTry.subtract(current);
               if (this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(downDelta))) {
                  return downTry;
               } else {
                  this.orbitDir *= -1;
                  return desired.add(0.0, -0.8, 0.0);
               }
            }
         }
      }

      private int randBetween(int min, int max) {
         return min + this.mob.getRandom().nextInt(Math.max(1, max - min + 1));
      }
   }
}
