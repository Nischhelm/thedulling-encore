package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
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

public class ReverendEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ReverendEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ReverendEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ReverendEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int dodgeCooldown = 0;
   private int projectileScanCooldown = 0;
   private static final int NORMAL_DODGE_COOLDOWN_TICKS = 22;
   private static final int ENRAGED_DODGE_COOLDOWN_TICKS = 11;
   private static final int PROJECTILE_SCAN_INTERVAL = 2;
   private static final double PROJECTILE_SCAN_RADIUS = 6.0;
   private static final double PROJECTILE_DODGE_LINE_RADIUS = 1.25;
   private static final double DODGE_STRENGTH = 0.85;
   private static final int NORMAL_FIRE_MIN_INTERVAL_TICKS = 30;
   private static final int NORMAL_FIRE_MAX_INTERVAL_TICKS = 50;
   private static final int ENRAGED_FIRE_MIN_INTERVAL_TICKS = 22;
   private static final int ENRAGED_FIRE_MAX_INTERVAL_TICKS = 36;
   private static final float NORMAL_SLAGSHOT_SPEED = 1.35F;
   private static final float ENRAGED_SLAGSHOT_SPEED = 1.25F;
   private static final double SLAGSHOT_DAMAGE = 5.0;
   private static final int SLAGSHOT_KNOCKBACK = 2;
   private static final double ENRAGED_FAN_HALF_ANGLE_DEGREES = 30.0;
   private BlockPos lastFirePos = BlockPos.ZERO;
   private int fireTrailCooldown = 0;
   String prevAnim = "empty";

   public ReverendEntity(SpawnEntity packet, Level world) {
      this((EntityType<ReverendEntity>)ThedullingModEntities.REVEREND.get(), world);
   }

   public ReverendEntity(EntityType<ReverendEntity> type, Level world) {
      super(type, world);
      this.xpReward = 25;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "reverend1");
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
      this.goalSelector.addGoal(1, new ReverendEntity.ReverendRangedSlagshotGoal(this, 1.05, 12.0));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector
         .addGoal(
            4,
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
                  } else {
                     if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
                        return false;
                     }

                     if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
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
               }
            )
         );
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "prosecutormoan"));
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
      if (source.is(DamageTypes.IN_FIRE)) {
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
      if (!this.level().isClientSide) {
         if (this.dodgeCooldown > 0) {
            this.dodgeCooldown--;
         }

         if (this.projectileScanCooldown > 0) {
            this.projectileScanCooldown--;
         } else {
            this.projectileScanCooldown = 2;
            this.tryDodgeIncomingProjectiles();
         }

         this.tickDullfireTrail();
      }
   }

   private int currentDodgeCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 11 : 22;
   }

   private int currentFireMinIntervalTicks() {
      return EnragementManager.isEnraged(this) ? 22 : 30;
   }

   private int currentFireMaxIntervalTicks() {
      return EnragementManager.isEnraged(this) ? 36 : 50;
   }

   private float currentSlagshotSpeed() {
      return EnragementManager.isEnraged(this) ? 1.25F : 1.35F;
   }

   private void tickDullfireTrail() {
      if (this.fireTrailCooldown > 0) {
         this.fireTrailCooldown--;
      } else if (this.onGround()) {
         if (!this.isInWaterRainOrBubble() && !this.isInLava()) {
            BlockPos pos = this.blockPosition();
            if (!pos.equals(this.lastFirePos)) {
               boolean enraged = EnragementManager.isEnraged(this);
               if (!enraged && this.getRandom().nextInt(3) != 0) {
                  this.lastFirePos = pos;
                  this.fireTrailCooldown = 2;
               } else {
                  BlockPos belowPos = pos.below();
                  BlockState below = this.level().getBlockState(belowPos);
                  if (!below.isFaceSturdy(this.level(), belowPos, Direction.UP)) {
                     this.lastFirePos = pos;
                     this.fireTrailCooldown = enraged ? 1 : 2;
                  } else {
                     BlockState at = this.level().getBlockState(pos);
                     FluidState fluidAt = this.level().getFluidState(pos);
                     if (!fluidAt.isEmpty()) {
                        this.lastFirePos = pos;
                        this.fireTrailCooldown = enraged ? 1 : 2;
                     } else if (!at.isAir() && !at.canBeReplaced()) {
                        this.lastFirePos = pos;
                        this.fireTrailCooldown = enraged ? 1 : 2;
                     } else {
                        this.level().setBlock(pos, ((Block)ThedullingModBlocks.DULLFIRE.get()).defaultBlockState(), 3);
                        this.lastFirePos = pos;
                        this.fireTrailCooldown = enraged ? 1 : 2;
                     }
                  }
               }
            }
         }
      }
   }

   private void tryDodgeIncomingProjectiles() {
      if (this.dodgeCooldown <= 0) {
         if (this.onGround()) {
            if (!this.isInWaterRainOrBubble() && !this.isInLava()) {
               AABB box = this.getBoundingBox().inflate(6.0);

               for (Projectile projectile : this.level().getEntitiesOfClass(Projectile.class, box)) {
                  if (projectile != null
                     && projectile.isAlive()
                     && projectile.getType() != ThedullingModEntities.DULLSHOT.get()
                     && projectile.getType() != ThedullingModEntities.SLAGSHOT.get()
                     && projectile.getOwner() != this) {
                     Vec3 velocity = projectile.getDeltaMovement();
                     double velocitySqr = velocity.lengthSqr();
                     if (!(velocitySqr < 1.0E-6)) {
                        Vec3 toMe = this.position()
                           .add(0.0, (double)this.getBbHeight() * 0.5, 0.0)
                           .subtract(projectile.position().add(0.0, (double)projectile.getBbHeight() * 0.5, 0.0));
                        double closing = velocity.dot(toMe);
                        if (!(closing <= 0.0)) {
                           Vec3 cross = toMe.cross(velocity);
                           double distToLine = cross.length() / Math.sqrt(velocitySqr);
                           if (distToLine <= 1.25) {
                              this.performSideDash(velocity);
                              this.dodgeCooldown = this.currentDodgeCooldownTicks();
                              break;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void performSideDash(Vec3 projectileVelocity) {
      Vec3 lateral = new Vec3(-projectileVelocity.z, 0.0, projectileVelocity.x);
      if (!(lateral.lengthSqr() < 1.0E-6)) {
         lateral = lateral.normalize().scale(0.85);
         if (this.getRandom().nextBoolean()) {
            lateral = lateral.scale(-1.0);
         }

         this.setDeltaMovement(this.getDeltaMovement().add(lateral.x, 0.12, lateral.z));
         this.hasImpulse = true;
      }
   }

   private void fireSlagshotAttack(LivingEntity target) {
      if (target != null && target.isAlive()) {
         Vec3 from = this.getEyePosition();
         Vec3 to = target.getEyePosition().subtract(from);
         if (!(to.lengthSqr() < 1.0E-4)) {
            Vec3 baseDir = to.normalize();
            boolean enraged = EnragementManager.isEnraged(this);
            if (enraged) {
               this.shootSingleSlagshot(baseDir, -30.0);
               this.shootSingleSlagshot(baseDir, 0.0);
               this.shootSingleSlagshot(baseDir, 30.0);
               this.playSlagshotSound();
            } else {
               this.shootSingleSlagshot(baseDir, 0.0);
               this.playSlagshotSound();
            }

            this.entityData.set(SHOOT, true);
         }
      }
   }

   private void shootSingleSlagshot(Vec3 baseDir, double yawOffsetDegrees) {
      if (!this.level().isClientSide) {
         if (((EntityType)ThedullingModEntities.SLAGSHOT.get()).create(this.level()) instanceof Projectile projectile) {
            Vec3 dir = this.rotateHorizontal(baseDir, Math.toRadians(yawOffsetDegrees));
            Vec3 from = this.getEyePosition().add(dir.scale(0.35));
            projectile.setOwner(this);
            projectile.moveTo(from.x, from.y - 0.1, from.z, this.getYRot(), this.getXRot());
            projectile.shoot(dir.x, dir.y, dir.z, this.currentSlagshotSpeed(), 0.0F);
            if (projectile instanceof AbstractArrow arrow) {
               arrow.setSilent(true);
               arrow.setCritArrow(false);
               arrow.setBaseDamage(5.0);
               arrow.setKnockback(2);
            }

            this.level().addFreshEntity(projectile);
         }
      }
   }

   private Vec3 rotateHorizontal(Vec3 dir, double radians) {
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      double x = dir.x * cos - dir.z * sin;
      double z = dir.x * sin + dir.z * cos;
      Vec3 rotated = new Vec3(x, dir.y, z);
      return rotated.lengthSqr() < 1.0E-4 ? dir : rotated.normalize();
   }

   private void playSlagshotSound() {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot"));
      if (sound != null) {
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, 1.0F, 0.85F + this.getRandom().nextFloat() * 0.25F);
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.REVEREND.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.4);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 8.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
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

   private static class ReverendRangedSlagshotGoal extends Goal {
      private final ReverendEntity mob;
      private final double speed;
      private final double preferredRange;
      private int attackCooldown = 0;
      private int repathCooldown = 0;

      ReverendRangedSlagshotGoal(ReverendEntity mob, double speed, double preferredRange) {
         this.mob = mob;
         this.speed = speed;
         this.preferredRange = preferredRange;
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

      public void start() {
         this.attackCooldown = 0;
         this.repathCooldown = 0;
      }

      public void stop() {
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distSqr = this.mob.distanceToSqr(target);
            double rangeSqr = this.preferredRange * this.preferredRange;
            if (distSqr > rangeSqr) {
               if (this.repathCooldown-- <= 0) {
                  this.repathCooldown = 10;
                  this.mob.getNavigation().moveTo(target, this.speed);
               }
            } else {
               this.mob.getNavigation().stop();
            }

            if (this.attackCooldown > 0) {
               this.attackCooldown--;
               if (EnragementManager.isEnraged(this.mob)) {
                  int maxEnragedDelay = this.mob.currentFireMaxIntervalTicks();
                  if (this.attackCooldown > maxEnragedDelay) {
                     this.attackCooldown = maxEnragedDelay;
                  }
               }
            }

            if (this.attackCooldown <= 0) {
               if (this.mob.hasLineOfSight(target)) {
                  this.mob.fireSlagshotAttack(target);
                  int min = this.mob.currentFireMinIntervalTicks();
                  int max = this.mob.currentFireMaxIntervalTicks();
                  this.attackCooldown = min + this.mob.getRandom().nextInt(Math.max(1, max - min + 1));
               } else {
                  this.attackCooldown = 8;
               }
            } else {
               this.mob.entityData.set(ReverendEntity.SHOOT, false);
            }
         }
      }
   }
}
