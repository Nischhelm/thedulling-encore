package net.mcreator.thedulling.entity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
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
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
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

public class PreacherEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(PreacherEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(PreacherEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(PreacherEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int DULLFIRE_RANGE = 16;
   private static final int NORMAL_DULLFIRE_INTERVAL_TICKS = 80;
   private static final int ENRAGED_DULLFIRE_INTERVAL_TICKS = 45;
   private long nextDullfireTick = 0L;
   private static final int DULLFIRE_TELEGRAPH_TICKS = 10;
   private static final int DULLFIRE_TELEGRAPH_PARTICLES_PER_TICK = 2;
   private final Map<BlockPos, Integer> pendingDullfire = new HashMap<>();
   private static final int ENRAGED_SLAGSHOT_MIN_INTERVAL_TICKS = 30;
   private static final int ENRAGED_SLAGSHOT_MAX_INTERVAL_TICKS = 40;
   private static final double ENRAGED_SLAGSHOT_FAN_HALF_ANGLE_DEGREES = 30.0;
   private static final float ENRAGED_SLAGSHOT_SPEED = 1.25F;
   private static final double ENRAGED_SLAGSHOT_DAMAGE = 5.0;
   private static final int ENRAGED_SLAGSHOT_KNOCKBACK = 2;
   private int enragedSlagshotCooldown = 0;
   String prevAnim = "empty";

   public PreacherEntity(SpawnEntity packet, Level world) {
      this((EntityType<PreacherEntity>)ThedullingModEntities.PREACHER.get(), world);
   }

   public PreacherEntity(EntityType<PreacherEntity> type, Level world) {
      super(type, world);
      this.xpReward = 90;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "preacher2");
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
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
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
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("EnragedSlagshotCooldown", this.enragedSlagshotCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.enragedSlagshotCooldown = compound.getInt("EnragedSlagshotCooldown");
   }

   public boolean doHurtTarget(Entity entity) {
      boolean hit = super.doHurtTarget(entity);
      if (hit && !this.level().isClientSide) {
         VeilEntity veil = (VeilEntity)((EntityType)ThedullingModEntities.VEIL.get()).create(this.level());
         if (veil != null) {
            veil.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            this.level().addFreshEntity(veil);
         }

         this.setTarget(null);
         this.getNavigation().stop();
      }

      return hit;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel server) {
            this.tickPendingDullfire(server);
            this.tickEnragedSlagshotFan();
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
               long now = this.level().getGameTime();
               int currentDullfireInterval = this.currentDullfireIntervalTicks();
               if (EnragementManager.isEnraged(this) && this.nextDullfireTick > now + (long)currentDullfireInterval) {
                  this.nextDullfireTick = now + (long)currentDullfireInterval;
               }

               if (now >= this.nextDullfireTick) {
                  this.placeDullfirePulse();
                  this.nextDullfireTick = now + (long)currentDullfireInterval;
               }
            }
         }
      }
   }

   private int currentDullfireIntervalTicks() {
      return EnragementManager.isEnraged(this) ? 45 : 80;
   }

   private void tickEnragedSlagshotFan() {
      if (!EnragementManager.isEnraged(this)) {
         this.enragedSlagshotCooldown = 0;
      } else if (this.enragedSlagshotCooldown > 0) {
         this.enragedSlagshotCooldown--;
      } else {
         LivingEntity target = this.getTarget();
         if (target == null || !target.isAlive() || !this.isValidPreacherVictim(target)) {
            this.enragedSlagshotCooldown = 5;
         } else if (!this.hasLineOfSight(target)) {
            this.enragedSlagshotCooldown = 8;
         } else {
            this.fireEnragedSlagshotFan(target);
            this.enragedSlagshotCooldown = 30 + this.getRandom().nextInt(11);
         }
      }
   }

   private void fireEnragedSlagshotFan(LivingEntity target) {
      Vec3 from = this.getEyePosition();
      Vec3 to = target.getEyePosition().subtract(from);
      if (!(to.lengthSqr() < 1.0E-4)) {
         Vec3 baseDir = to.normalize();
         this.shootSingleSlagshot(baseDir, -30.0);
         this.shootSingleSlagshot(baseDir, 0.0);
         this.shootSingleSlagshot(baseDir, 30.0);
         this.playSlagshotSound();
         this.entityData.set(SHOOT, true);
         this.swing(InteractionHand.MAIN_HAND, true);
      }
   }

   private void shootSingleSlagshot(Vec3 baseDir, double yawOffsetDegrees) {
      if (!this.level().isClientSide) {
         if (((EntityType)ThedullingModEntities.SLAGSHOT.get()).create(this.level()) instanceof Projectile projectile) {
            Vec3 dir = this.rotateHorizontal(baseDir, Math.toRadians(yawOffsetDegrees));
            Vec3 from = this.getEyePosition().add(dir.scale(0.35));
            projectile.setOwner(this);
            projectile.moveTo(from.x, from.y - 0.1, from.z, this.getYRot(), this.getXRot());
            projectile.shoot(dir.x, dir.y, dir.z, 1.25F, 0.0F);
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
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, 1.0F, 0.78F + this.getRandom().nextFloat() * 0.2F);
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.PREACHER.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 95.0);
      builder = builder.add(Attributes.ARMOR, 9.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 9.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 4.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 4.0);
   }

   private boolean isValidPreacherVictim(LivingEntity entity) {
      if (entity == null || !entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (entity instanceof VeilEntity) {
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

   private void placeDullfirePulse() {
      if (this.level() instanceof ServerLevel server) {
         LivingEntity target = this.getTarget();
         boolean hasTarget = target != null && target.isAlive();
         if (hasTarget && this.isValidPreacherVictim(target)) {
            this.schedulePlusSignOnTarget(server, target);
         }

         List<LivingEntity> nearby = server.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(16.0), this::isValidPreacherVictim);
         if (!nearby.isEmpty()) {
            for (LivingEntity living : nearby) {
               if (!hasTarget || living != target) {
                  BlockPos pos = living.blockPosition();
                  BlockState stateAt = server.getBlockState(pos);
                  if (stateAt.canBeReplaced()) {
                     this.pendingDullfire.putIfAbsent(pos.immutable(), 10);
                  }
               }
            }
         }

         if (hasTarget) {
            double distSqr = this.distanceToSqr(target);
            if (distSqr > 144.0 && this.isTargetMovingAway(target)) {
               BlockPos selfPos = this.blockPosition();
               if (server.getBlockState(selfPos).canBeReplaced()) {
                  this.pendingDullfire.putIfAbsent(selfPos.immutable(), 10);
               }
            }
         }
      }
   }

   private void schedulePlusSignOnTarget(ServerLevel server, LivingEntity target) {
      BlockPos center = target.blockPosition();
      this.tryScheduleAt(server, center);
      this.tryScheduleOffsetWithSlope(server, center.north());
      this.tryScheduleOffsetWithSlope(server, center.south());
      this.tryScheduleOffsetWithSlope(server, center.east());
      this.tryScheduleOffsetWithSlope(server, center.west());
   }

   private void tryScheduleOffsetWithSlope(ServerLevel server, BlockPos pos) {
      if (!this.tryScheduleAt(server, pos)) {
         if (!this.tryScheduleAt(server, pos.above())) {
            this.tryScheduleAt(server, pos.below());
         }
      }
   }

   private boolean tryScheduleAt(ServerLevel server, BlockPos pos) {
      if (!server.isLoaded(pos)) {
         return false;
      } else {
         BlockState stateAt = server.getBlockState(pos);
         if (!stateAt.canBeReplaced()) {
            return false;
         } else {
            this.pendingDullfire.putIfAbsent(pos.immutable(), 10);
            return true;
         }
      }
   }

   private boolean isTargetMovingAway(LivingEntity target) {
      Vec3 toTarget = target.position().subtract(this.position());
      Vec3 targetVelocity = target.getDeltaMovement();
      toTarget = new Vec3(toTarget.x, 0.0, toTarget.z);
      targetVelocity = new Vec3(targetVelocity.x, 0.0, targetVelocity.z);
      double toLenSqr = toTarget.lengthSqr();
      double velocityLenSqr = targetVelocity.lengthSqr();
      if (!(toLenSqr < 1.0E-6) && !(velocityLenSqr < 1.0E-6)) {
         Vec3 toNormal = toTarget.normalize();
         Vec3 velocityNormal = targetVelocity.normalize();
         double dot = toNormal.dot(velocityNormal);
         return dot > 0.35;
      } else {
         return false;
      }
   }

   private void tickPendingDullfire(ServerLevel server) {
      if (!this.pendingDullfire.isEmpty()) {
         SimpleParticleType effectParticle = (SimpleParticleType)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "effect"));
         Iterator<Entry<BlockPos, Integer>> iterator = this.pendingDullfire.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<BlockPos, Integer> entry = iterator.next();
            BlockPos pos = entry.getKey();
            int ticksLeft = entry.getValue();
            if (!server.isLoaded(pos)) {
               iterator.remove();
            } else {
               if (effectParticle != null) {
                  double x = (double)pos.getX() + 0.5;
                  double y = (double)pos.getY() + 0.1;
                  double z = (double)pos.getZ() + 0.5;
                  server.sendParticles(effectParticle, x, y, z, 2, 0.25, 0.25, 0.25, 0.0);
               }

               if (--ticksLeft <= 0) {
                  BlockState stateAt = server.getBlockState(pos);
                  if (stateAt.canBeReplaced()) {
                     server.setBlock(pos, ((Block)ThedullingModBlocks.DULLFIRE.get()).defaultBlockState(), 3);
                     SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "flames"));
                     if (sound != null) {
                        server.playSound(null, this.blockPosition(), sound, SoundSource.HOSTILE, 1.0F, 0.92F + this.getRandom().nextFloat() * 0.16F);
                     }
                  }

                  iterator.remove();
               } else {
                  entry.setValue(ticksLeft);
               }
            }
         }
      }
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 2, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
