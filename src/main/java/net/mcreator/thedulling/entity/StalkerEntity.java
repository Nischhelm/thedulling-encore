package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.PortalTacticsGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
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

public class StalkerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.BYTE);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public boolean CanUsePortals = true;
   public boolean PortalEscapist = false;
   public boolean PortalCrowd = true;
   public boolean PortalBum = false;
   private static final int DULLGEL_SCAN_INTERVAL = 10;
   private static final int DULLGEL_REQUIRED_TICKS = 80;
   private final Map<UUID, Integer> dullgelTimers = new HashMap<>();
   String prevAnim = "empty";

   public StalkerEntity(SpawnEntity packet, Level world) {
      this((EntityType<StalkerEntity>)ThedullingModEntities.STALKER.get(), world);
   }

   public StalkerEntity(EntityType<StalkerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 6;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "stalkerfinal2");
      this.entityData.define(DATA_FLAGS_ID, (byte)0);
   }

   public boolean onClimbable() {
      return this.isClimbing();
   }

   public boolean isClimbing() {
      return ((Byte)this.entityData.get(DATA_FLAGS_ID) & 1) != 0;
   }

   public void setClimbing(boolean climbing) {
      byte flags = (Byte)this.entityData.get(DATA_FLAGS_ID);
      if (climbing) {
         flags = (byte)(flags | 1);
      } else {
         flags = (byte)(flags & -2);
      }

      this.entityData.set(DATA_FLAGS_ID, flags);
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
      this.goalSelector.addGoal(0, new PortalTacticsGoal(this));
      this.goalSelector.addGoal(1, new StalkerEntity.StalkerWallClimbingMeleeGoal(this, 1.2, false));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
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
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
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
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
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
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         this.tickDullgelPlacement();
      }
   }

   public void aiStep() {
      super.aiStep();
      this.tickWallClimbMotion();
   }

   private void playDullgelPlacementEffects() {
      if (this.level() instanceof ServerLevel serverLevel) {
         serverLevel.sendParticles(
            (SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(),
            this.getX(),
            this.getY() + (double)this.getBbHeight() * 0.45,
            this.getZ(),
            1,
            0.0,
            0.0,
            0.0,
            0.0
         );
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "gelspill"));
         if (sound != null) {
            serverLevel.playSound(null, this.blockPosition(), sound, SoundSource.HOSTILE, 1.0F, 0.92F + this.getRandom().nextFloat() * 0.16F);
         }
      }
   }

   private void tickDullgelPlacement() {
      if ((this.tickCount + this.getId()) % 10 == 0) {
         List<LivingEntity> nearbyTargets = this.level()
            .getEntitiesOfClass(
               LivingEntity.class, this.getBoundingBox().inflate(2.0), entity -> entity != this && entity.isAlive() && !(entity instanceof SnatcherEntity)
            );
         HashSet<UUID> seenThisScan = new HashSet<>();

         for (LivingEntity target : nearbyTargets) {
            UUID id = target.getUUID();
            seenThisScan.add(id);
            int timer = this.dullgelTimers.getOrDefault(id, 0) + 10;
            if (timer >= 80) {
               BlockPos pos = target.blockPosition();
               if (this.level().getBlockState(pos).canBeReplaced()) {
                  boolean placed = this.level().setBlock(pos, ((Block)ThedullingModBlocks.DULLGEL.get()).defaultBlockState(), 3);
                  if (placed) {
                     this.playDullgelPlacementEffects();
                  }
               }

               this.dullgelTimers.remove(id);
            } else {
               this.dullgelTimers.put(id, timer);
            }
         }

         this.dullgelTimers.keySet().removeIf(idx -> !seenThisScan.contains(idx));
      }
   }

   private void tickWallClimbMotion() {
      if (!this.level().isClientSide) {
         LivingEntity target = this.getTarget();
         if (target == null || !target.isAlive()) {
            boolean shouldClimb = this.horizontalCollision;
            this.setClimbing(shouldClimb);
            if (shouldClimb) {
               Vec3 motion = this.getDeltaMovement();
               this.setDeltaMovement(motion.x * 0.35, Math.max(motion.y, 0.22), motion.z * 0.35);
               this.fallDistance = 0.0F;
            }
         }
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.STALKER.get(),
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
      builder = builder.add(Attributes.ARMOR, 2.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 5.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 128.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.4);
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

      if (this.swinging && this.lastSwing + 7L <= this.level().getGameTime()) {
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

   private static class StalkerWallClimbingMeleeGoal extends Goal {
      private final StalkerEntity mob;
      private final double speed;
      private final boolean longMemory;
      private int attackCooldown = 0;
      private int pathRecalcCooldown = 0;
      private static final double ATTACK_REACH_SQR = 4.0;

      private StalkerWallClimbingMeleeGoal(StalkerEntity mob, double speed, boolean longMemory) {
         this.mob = mob;
         this.speed = speed;
         this.longMemory = longMemory;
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
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive() ? this.longMemory || !this.mob.getNavigation().isDone() || this.mob.distanceToSqr(target) <= 256.0 : false;
      }

      public void start() {
         this.attackCooldown = 0;
         this.pathRecalcCooldown = 0;
         this.mob.setAggressive(true);
      }

      public void stop() {
         this.mob.setAggressive(false);
         this.mob.setClimbing(false);
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.attackCooldown > 0) {
               this.attackCooldown--;
            }

            double distSqr = this.mob.distanceToSqr(target);
            if (distSqr <= 4.0) {
               this.mob.setClimbing(false);
               this.mob.getNavigation().stop();
               if (this.attackCooldown <= 0) {
                  this.attackCooldown = 20;
                  this.mob.swing(InteractionHand.MAIN_HAND);
                  this.mob.doHurtTarget(target);
               }
            } else if (this.mob.horizontalCollision) {
               this.tickCombatClimb(target);
            } else {
               this.mob.setClimbing(false);
               if (this.pathRecalcCooldown > 0) {
                  this.pathRecalcCooldown--;
               }

               if (this.pathRecalcCooldown <= 0) {
                  this.pathRecalcCooldown = 4 + this.mob.getRandom().nextInt(4);
                  this.mob.getNavigation().moveTo(target, this.speed);
               }
            }
         }
      }

      private void tickCombatClimb(LivingEntity target) {
         this.mob.setClimbing(true);
         this.mob.getNavigation().stop();
         Vec3 motion = this.mob.getDeltaMovement();
         Vec3 toTarget = target.position().subtract(this.mob.position());
         double xPush = clamp(toTarget.x * 0.035, -0.08, 0.08);
         double zPush = clamp(toTarget.z * 0.035, -0.08, 0.08);
         double climbSpeed = target.getY() > this.mob.getY() + 1.0 ? 0.34 : 0.28;
         this.mob.setDeltaMovement(motion.x * 0.2 + xPush, Math.max(motion.y, climbSpeed), motion.z * 0.2 + zPush);
         this.mob.fallDistance = 0.0F;
      }

      private static double clamp(double value, double min, double max) {
         return Math.max(min, Math.min(max, value));
      }
   }
}
