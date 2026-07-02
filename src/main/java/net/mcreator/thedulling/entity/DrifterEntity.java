package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.List;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleType;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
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

public class DrifterEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DrifterEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DrifterEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DrifterEntity.class, EntityDataSerializers.STRING);
   private static final ResourceLocation DRIFTER_WARP_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "drifterwarp");
   private static final ResourceLocation DRIFTER_TELEPORT_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "drifterteleport");
   private static final int PROJECTILE_DODGE_COOLDOWN = 10;
   private static final double PROJECTILE_DODGE_SCAN_RADIUS = 8.0;
   private static final double PROJECTILE_DODGE_LOOKAHEAD_DISTANCE = 8.0;
   private static final int IDLE_TELEPORT_MIN_COOLDOWN = 200;
   private static final int IDLE_TELEPORT_RANDOM_COOLDOWN = 240;
   private static final int TARGET_TELEPORT_COOLDOWN = 40;
   private static final double TARGET_TELEPORT_DISTANCE_SQR = 49.0;
   private static final double TARGET_FAR_DISTANCE_SQR = 196.0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int idleTeleportCooldown = 80;
   private int targetTeleportCooldown = 0;
   private int idleWarpParticleCooldown = 0;
   private int projectileDodgeCooldown = 0;
   String prevAnim = "empty";

   public DrifterEntity(SpawnEntity packet, Level world) {
      this((EntityType<DrifterEntity>)ThedullingModEntities.DRIFTER.get(), world);
   }

   public DrifterEntity(EntityType<DrifterEntity> type, Level world) {
      super(type, world);
      this.xpReward = 10;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
      this.idleTeleportCooldown = this.nextIdleTeleportCooldown();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "drifter");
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
      int ANIM_TICKS = 30;
      int HIT_TICK = 15;
      int COOLDOWN_TICKS = 40;
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.6, false, 30, 15, 40));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(5, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "drifteridle"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "drifterhurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "drifterdeath"));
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

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide
         && this.isAlive()
         && source.getDirectEntity() instanceof Projectile projectile
         && this.tryTeleportAwayFromProjectile(projectile)) {
         this.projectileDodgeCooldown = 10;
         return false;
      } else {
         return super.hurt(source, amount);
      }
   }

   public void aiStep() {
      super.aiStep();
      if (this.level().isClientSide) {
         this.spawnIdleWarpParticlesClient();
      } else {
         this.tickServerTeleportLogic();
      }
   }

   private void tickServerTeleportLogic() {
      if (this.isAlive() && !this.isNoAi()) {
         if (this.projectileDodgeCooldown > 0) {
            this.projectileDodgeCooldown--;
         }

         if (!this.tryDodgeIncomingProjectile()) {
            if (!(this.getAttackAnim(1.0F) > 0.0F)) {
               LivingEntity target = this.getTarget();
               if (this.targetTeleportCooldown > 0) {
                  this.targetTeleportCooldown--;
               }

               if (target != null && target.isAlive()) {
                  this.idleTeleportCooldown = this.nextIdleTeleportCooldown();
                  this.tickTargetTeleport(target);
               } else {
                  this.tickIdleTeleport();
               }
            }
         }
      }
   }

   private void tickTargetTeleport(LivingEntity target) {
      double distSqr = this.distanceToSqr(target);
      if (this.targetTeleportCooldown <= 0) {
         if (distSqr > 196.0) {
            if (this.teleportTowards(target)) {
               this.targetTeleportCooldown = 40;
            }
         } else {
            if (distSqr > 49.0 && this.random.nextInt(20) == 0 && this.teleportTowards(target)) {
               this.targetTeleportCooldown = 40;
            }
         }
      }
   }

   private void tickIdleTeleport() {
      if (!this.getNavigation().isInProgress()) {
         this.idleTeleportCooldown--;
         if (this.idleTeleportCooldown <= 0) {
            this.idleTeleportCooldown = this.nextIdleTeleportCooldown();

            for (int i = 0; i < 8; i++) {
               double x = this.getX() + (this.random.nextDouble() - 0.5) * 64.0;
               double y = this.getY() + (double)(this.random.nextInt(64) - 32);
               double z = this.getZ() + (this.random.nextDouble() - 0.5) * 64.0;
               if (this.tryDrifterTeleport(x, y, z)) {
                  return;
               }
            }
         }
      }
   }

   private boolean tryDodgeIncomingProjectile() {
      if (this.projectileDodgeCooldown > 0) {
         return false;
      } else {
         AABB scanBox = this.getBoundingBox().inflate(8.0);
         List<Projectile> projectiles = this.level().getEntitiesOfClass(Projectile.class, scanBox, this::isDangerousIncomingProjectile);
         if (projectiles.isEmpty()) {
            return false;
         } else {
            projectiles.sort(Comparator.comparingDouble(this::distanceToSqr));

            for (Projectile projectile : projectiles) {
               if (this.tryTeleportAwayFromProjectile(projectile)) {
                  this.projectileDodgeCooldown = 10;
                  return true;
               }
            }

            return false;
         }
      }
   }

   private boolean isDangerousIncomingProjectile(Projectile projectile) {
      if (projectile.isAlive() && !projectile.isRemoved()) {
         if (projectile.getOwner() == this) {
            return false;
         } else {
            Vec3 velocity = projectile.getDeltaMovement();
            if (velocity.lengthSqr() < 0.001) {
               return false;
            } else {
               Vec3 projectilePos = projectile.position();
               Vec3 drifterCenter = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
               Vec3 toDrifter = drifterCenter.subtract(projectilePos);
               Vec3 direction = velocity.normalize();
               double forwardDistance = toDrifter.dot(direction);
               if (!(forwardDistance < 0.0) && !(forwardDistance > 8.0)) {
                  Vec3 closestPoint = projectilePos.add(direction.scale(forwardDistance));
                  double missDistanceSqr = closestPoint.distanceToSqr(drifterCenter);
                  double dodgeRadius = Math.max(0.8, (double)this.getBbWidth() * 0.9);
                  return missDistanceSqr <= dodgeRadius * dodgeRadius;
               } else {
                  return false;
               }
            }
         }
      } else {
         return false;
      }
   }

   private boolean tryTeleportAwayFromProjectile(Projectile projectile) {
      Vec3 velocity = projectile.getDeltaMovement();
      if (velocity.lengthSqr() < 0.001) {
         return this.tryRandomDefensiveTeleport();
      } else {
         Vec3 direction = velocity.normalize();
         double sideX = -direction.z;
         double sideZ = direction.x;

         for (int i = 0; i < 16; i++) {
            double sideSign = this.random.nextBoolean() ? 1.0 : -1.0;
            double sideDistance = 10.0 + this.random.nextDouble() * 14.0;
            double backDistance = 4.0 + this.random.nextDouble() * 10.0;
            double x = this.getX() + sideX * sideSign * sideDistance - direction.x * backDistance + (this.random.nextDouble() - 0.5) * 4.0;
            double y = this.getY() + (double)(this.random.nextInt(12) - 6);
            double z = this.getZ() + sideZ * sideSign * sideDistance - direction.z * backDistance + (this.random.nextDouble() - 0.5) * 4.0;
            if (this.tryDrifterTeleport(x, y, z)) {
               return true;
            }
         }

         return this.tryRandomDefensiveTeleport();
      }
   }

   private boolean tryRandomDefensiveTeleport() {
      for (int i = 0; i < 16; i++) {
         double x = this.getX() + (this.random.nextDouble() - 0.5) * 32.0;
         double y = this.getY() + (double)(this.random.nextInt(16) - 8);
         double z = this.getZ() + (this.random.nextDouble() - 0.5) * 32.0;
         if (this.tryDrifterTeleport(x, y, z)) {
            return true;
         }
      }

      return false;
   }

   private boolean teleportTowards(LivingEntity target) {
      Vec3 awayFromTarget = new Vec3(this.getX() - target.getX(), this.getY(0.5) - target.getEyeY(), this.getZ() - target.getZ());
      if (awayFromTarget.lengthSqr() < 1.0E-6) {
         return false;
      } else {
         awayFromTarget = awayFromTarget.normalize();
         double x = this.getX() + (this.random.nextDouble() - 0.5) * 8.0 - awayFromTarget.x * 16.0;
         double y = this.getY() + (double)(this.random.nextInt(16) - 8) - awayFromTarget.y * 16.0;
         double z = this.getZ() + (this.random.nextDouble() - 0.5) * 8.0 - awayFromTarget.z * 16.0;

         for (int i = 0; i < 8; i++) {
            double ox = x + (this.random.nextDouble() - 0.5) * 6.0;
            double oy = y + (double)(this.random.nextInt(8) - 4);
            double oz = z + (this.random.nextDouble() - 0.5) * 6.0;
            if (this.tryDrifterTeleport(ox, oy, oz)) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean tryDrifterTeleport(double targetX, double targetY, double targetZ) {
      if (this.level() instanceof ServerLevel serverLevel) {
         double var15 = this.getX();
         double oldY = this.getY();
         double oldZ = this.getZ();
         DrifterEntity.TeleportDestination destination = this.findSafeTeleportDestination(targetX, targetY, targetZ);
         if (destination == null) {
            return false;
         } else {
            this.spawnWarpParticlesServer(serverLevel, var15, oldY, oldZ, 36);
            this.getNavigation().stop();
            this.teleportTo(destination.x, destination.y, destination.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.hasImpulse = true;
            this.spawnWarpParticlesServer(serverLevel, destination.x, destination.y, destination.z, 36);
            this.playDrifterTeleportSound(serverLevel, var15, oldY, oldZ);
            this.playDrifterTeleportSound(serverLevel, destination.x, destination.y, destination.z);
            return true;
         }
      } else {
         return false;
      }
   }

   private DrifterEntity.TeleportDestination findSafeTeleportDestination(double x, double y, double z) {
      int minY = this.level().getMinBuildHeight();
      int maxY = this.level().getMaxBuildHeight();
      MutableBlockPos mutable = BlockPos.containing(x, y, z).mutable();
      if (mutable.getY() >= maxY) {
         mutable.setY(maxY - 1);
      }

      if (mutable.getY() <= minY) {
         mutable.setY(minY + 1);
      }

      while (mutable.getY() > minY && !this.level().getBlockState(mutable).blocksMotion()) {
         mutable.move(Direction.DOWN);
      }

      BlockState supportState = this.level().getBlockState(mutable);
      if (!supportState.blocksMotion()) {
         return null;
      } else {
         mutable.move(Direction.UP);
         if (mutable.getY() <= minY || mutable.getY() >= maxY) {
            return null;
         } else if (!this.level().getFluidState(mutable).isEmpty()) {
            return null;
         } else {
            double finalY = (double)mutable.getY();
            AABB movedBox = this.getBoundingBox().move(x - this.getX(), finalY - this.getY(), z - this.getZ());
            return !this.level().noCollision(this, movedBox) ? null : new DrifterEntity.TeleportDestination(x, finalY, z);
         }
      }
   }

   private void spawnIdleWarpParticlesClient() {
      if (this.idleWarpParticleCooldown > 0) {
         this.idleWarpParticleCooldown--;
      } else {
         this.idleWarpParticleCooldown = 60 + this.random.nextInt(81);
         SimpleParticleType particle = getDrifterWarpParticle();
         if (particle != null) {
            double x = this.getX() + (this.random.nextDouble() - 0.5) * (double)this.getBbWidth();
            double y = this.getY() + this.random.nextDouble() * (double)this.getBbHeight();
            double z = this.getZ() + (this.random.nextDouble() - 0.5) * (double)this.getBbWidth();
            double vx = (this.random.nextDouble() - 0.5) * 0.025;
            double vy = 0.015 + this.random.nextDouble() * 0.025;
            double vz = (this.random.nextDouble() - 0.5) * 0.025;
            this.level().addParticle(particle, x, y, z, vx, vy, vz);
         }
      }
   }

   private void spawnWarpParticlesServer(ServerLevel level, double x, double y, double z, int count) {
      SimpleParticleType particle = getDrifterWarpParticle();
      if (particle != null) {
         level.sendParticles(
            particle,
            x,
            y + (double)this.getBbHeight() * 0.5,
            z,
            count,
            (double)this.getBbWidth() * 0.65,
            (double)this.getBbHeight() * 0.55,
            (double)this.getBbWidth() * 0.65,
            0.08
         );
      }
   }

   private void playDrifterTeleportSound(ServerLevel level, double x, double y, double z) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(DRIFTER_TELEPORT_SOUND_ID);
      if (sound != null) {
         float pitch = 0.85F + this.random.nextFloat() * 0.35F;
         level.playSound(null, x, y, z, sound, SoundSource.HOSTILE, 1.0F, pitch);
      }
   }

   private static SimpleParticleType getDrifterWarpParticle() {
      ParticleType<?> type = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(DRIFTER_WARP_PARTICLE_ID);
      return type instanceof SimpleParticleType ? (SimpleParticleType)type : null;
   }

   private int nextIdleTeleportCooldown() {
      return 200 + this.random.nextInt(241);
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.DRIFTER.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 4.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 20.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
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

      if (this.swinging && this.lastSwing + 30L <= this.level().getGameTime()) {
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

   private static record TeleportDestination(double x, double y, double z) {
   }
}
