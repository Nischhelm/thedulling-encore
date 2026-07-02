package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.DullingChargeSystem;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.event.RootSpikeScheduler;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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

public class RootReaperEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(RootReaperEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(RootReaperEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(RootReaperEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final int ROOT_ATTACK_CAST_TICKS = 50;
   private static final int ROOT_ATTACK_TRIGGER_AT = 10;
   private static final int ROOT_ATTACK_DELAY = 10;
   private static final int NORMAL_ROOT_ATTACK_COOLDOWN_MIN = 50;
   private static final int NORMAL_ROOT_ATTACK_COOLDOWN_MAX = 70;
   private static final int ENRAGED_ROOT_ATTACK_COOLDOWN_MIN = 25;
   private static final int ENRAGED_ROOT_ATTACK_COOLDOWN_MAX = 35;
   private static final int ROOT_ATTACK_SECONDARY_COUNT = 4;
   private static final double ROOT_ATTACK_MAX_DIST_SQR = 64.0;
   private static final double ROOT_ATTACK_SECONDARY_RADIUS = 16.0;
   private int rootAttackTicks = 0;
   private int rootAttackCooldown = 0;
   private boolean rootAttackVolleyDone = false;
   private int rootAttackMainSpikesScheduled = 0;
   private UUID rootAttackTargetUUID = null;
   String prevAnim = "empty";

   public RootReaperEntity(SpawnEntity packet, Level world) {
      this((EntityType<RootReaperEntity>)ThedullingModEntities.ROOT_REAPER.get(), world);
   }

   public RootReaperEntity(EntityType<RootReaperEntity> type, Level world) {
      super(type, world);
      this.xpReward = 40;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
      this.rootAttackCooldown = this.randomRootAttackCooldown();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "rootreaper1");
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
      this.goalSelector.addGoal(1, new RootReaperEntity.OrbitTargetGoal(this, 1.0));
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
            3,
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
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "rootidle"));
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
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         boolean result = super.hurt(source, amount);
         if (result
            && !this.level().isClientSide
            && this.level() instanceof ServerLevel serverLevel
            && source.getEntity() instanceof LivingEntity living
            && living != this
            && living.isAlive()
            && !living.getType().is(DULL_ENTITY_TAG)
            && (!(living instanceof Player player) || !player.isCreative() && !player.isSpectator())) {
            this.scheduleRootSpikeAtEntity(serverLevel, living, 10, true);
         }

         return result;
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("RootAttackTicks", this.rootAttackTicks);
      compound.putInt("RootAttackCooldown", this.rootAttackCooldown);
      compound.putBoolean("RootAttackVolleyDone", this.rootAttackVolleyDone);
      compound.putInt("RootAttackMainSpikesScheduled", this.rootAttackMainSpikesScheduled);
      if (this.rootAttackTargetUUID != null) {
         compound.putUUID("RootAttackTargetUUID", this.rootAttackTargetUUID);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("RootAttackTicks")) {
         this.rootAttackTicks = compound.getInt("RootAttackTicks");
      }

      if (compound.contains("RootAttackCooldown")) {
         this.rootAttackCooldown = compound.getInt("RootAttackCooldown");
      }

      if (compound.contains("RootAttackVolleyDone")) {
         this.rootAttackVolleyDone = compound.getBoolean("RootAttackVolleyDone");
      }

      if (compound.contains("RootAttackMainSpikesScheduled")) {
         this.rootAttackMainSpikesScheduled = compound.getInt("RootAttackMainSpikesScheduled");
      }

      this.rootAttackTargetUUID = compound.hasUUID("RootAttackTargetUUID") ? compound.getUUID("RootAttackTargetUUID") : null;
   }

   public void travel(Vec3 travelVector) {
      if (this.isPerformingRootAttack()) {
         super.travel(Vec3.ZERO);
         Vec3 deltaMovement = this.getDeltaMovement();
         this.setDeltaMovement(0.0, deltaMovement.y, 0.0);
      } else {
         Vec3 before = this.getDeltaMovement();
         super.travel(travelVector);
         Vec3 after = this.getDeltaMovement();
         if (this.onGround() && !this.isInWaterOrBubble() && !this.isInLava()) {
            double x = Mth.lerp(0.45, after.x, before.x);
            double z = Mth.lerp(0.45, after.z, before.z);
            double maxHoriz = 0.42;
            double horizSqr = x * x + z * z;
            if (horizSqr > maxHoriz * maxHoriz) {
               double scale = maxHoriz / Math.sqrt(horizSqr);
               x *= scale;
               z *= scale;
            }

            this.setDeltaMovement(x * 0.98, after.y, z * 0.98);
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void aiStep() {
      super.aiStep();
      if (!this.onGround() && !this.isInWaterOrBubble() && !this.isInLava()) {
         Vec3 deltaMovement = this.getDeltaMovement();
         if (deltaMovement.y < 0.0) {
            this.setDeltaMovement(deltaMovement.x, Math.max(deltaMovement.y * 0.6, -0.08), deltaMovement.z);
            this.fallDistance = 0.0F;
         }
      }

      if (!this.level().isClientSide) {
         if (!this.isPerformingRootAttack()) {
            if (this.rootAttackCooldown > this.currentRootAttackCooldownMax()) {
               this.rootAttackCooldown = this.currentRootAttackCooldownMax();
            }

            if (this.rootAttackCooldown > 0) {
               this.rootAttackCooldown--;
            }

            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive() && this.rootAttackCooldown <= 0 && this.distanceToSqr(target) <= 64.0 && this.isOnSolidGroundForRootAttack()
               )
             {
               this.startRootAttack();
            }
         } else {
            this.getNavigation().stop();
            Vec3 deltaMovement = this.getDeltaMovement();
            this.setDeltaMovement(0.0, deltaMovement.y, 0.0);
            int elapsed = 50 - this.rootAttackTicks;
            if (!this.rootAttackVolleyDone && elapsed >= 10) {
               this.rootAttackVolleyDone = true;
               this.fireRootAttackVolley();
            }

            while (this.rootAttackMainSpikesScheduled < 3 && elapsed >= 10 + this.rootAttackMainSpikesScheduled * 10) {
               this.scheduleNextPrimaryRootSpike();
               this.rootAttackMainSpikesScheduled++;
            }

            this.rootAttackTicks--;
            if (this.rootAttackTicks <= 0) {
               this.rootAttackTicks = 0;
               this.rootAttackVolleyDone = false;
               this.rootAttackMainSpikesScheduled = 0;
               this.rootAttackTargetUUID = null;
               this.rootAttackCooldown = this.randomRootAttackCooldown();
            }
         }
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 30.0);
      builder = builder.add(Attributes.ARMOR, 18.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
   }

   private boolean isPerformingRootAttack() {
      return this.rootAttackTicks > 0;
   }

   private int currentRootAttackCooldownMin() {
      return EnragementManager.isEnraged(this) ? 25 : 50;
   }

   private int currentRootAttackCooldownMax() {
      return EnragementManager.isEnraged(this) ? 35 : 70;
   }

   private int randomRootAttackCooldown() {
      int min = this.currentRootAttackCooldownMin();
      int max = this.currentRootAttackCooldownMax();
      return min + this.random.nextInt(Math.max(1, max - min + 1));
   }

   private boolean isOnSolidGroundForRootAttack() {
      if (!this.onGround()) {
         return false;
      } else {
         BlockPos belowPos = this.blockPosition().below();
         if (!this.level().hasChunkAt(belowPos)) {
            return false;
         } else {
            BlockState below = this.level().getBlockState(belowPos);
            if (below.isAir()) {
               return false;
            } else {
               return !below.getFluidState().isEmpty() ? false : below.isFaceSturdy(this.level(), belowPos, Direction.UP);
            }
         }
      }
   }

   private void startRootAttack() {
      this.rootAttackTicks = 50;
      this.rootAttackVolleyDone = false;
      this.rootAttackMainSpikesScheduled = 0;
      LivingEntity target = this.getTarget();
      this.rootAttackTargetUUID = target != null ? target.getUUID() : null;
      this.getNavigation().stop();
      Vec3 deltaMovement = this.getDeltaMovement();
      this.setDeltaMovement(0.0, deltaMovement.y, 0.0);
      this.swing(InteractionHand.MAIN_HAND);
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "rootattack"));
      if (sound != null) {
         this.level()
            .playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, 1.0F, EnragementManager.isEnraged(this) ? 0.78F : 1.0F);
      }
   }

   private void fireRootAttackVolley() {
      if (this.level() instanceof ServerLevel serverLevel) {
         LivingEntity mainTarget = this.getLockedRootAttackTarget(serverLevel);
         if (mainTarget != null && mainTarget.isAlive()) {
            List<LivingEntity> secondaries = serverLevel.getEntitiesOfClass(
               LivingEntity.class,
               new AABB(this.blockPosition()).inflate(16.0),
               entity -> entity != null
                     && entity.isAlive()
                     && entity != this
                     && entity != mainTarget
                     && !entity.getType().is(DULL_ENTITY_TAG)
                     && (!(entity instanceof Player player) || !player.isCreative() && !player.isSpectator())
            );
            secondaries.sort(Comparator.comparingDouble(this::distanceToSqr));
            int count = 0;

            for (LivingEntity living : secondaries) {
               if (count >= 4) {
                  break;
               }

               if (this.scheduleRootSpikeAtEntity(serverLevel, living, 10, true)) {
                  count++;
               }
            }
         }
      }
   }

   private LivingEntity getLockedRootAttackTarget(ServerLevel level) {
      if (this.rootAttackTargetUUID == null) {
         return null;
      } else {
         if (level.getEntity(this.rootAttackTargetUUID) instanceof LivingEntity living && living.isAlive()) {
            return living;
         }

         return null;
      }
   }

   private void scheduleNextPrimaryRootSpike() {
      if (this.level() instanceof ServerLevel serverLevel) {
         LivingEntity mainTarget = this.getLockedRootAttackTarget(serverLevel);
         if (mainTarget != null) {
            this.scheduleRootSpikeAtEntity(serverLevel, mainTarget, 10, true);
         }
      }
   }

   private boolean scheduleRootSpikeAtEntity(ServerLevel level, LivingEntity target, int delayTicks, boolean dullingOwned) {
      Integer groundY = this.findRootSpikeGroundY(level, target);
      if (groundY == null) {
         return false;
      } else {
         RootSpikeScheduler.queue(level, target.getX(), groundY, target.getZ(), this, delayTicks, dullingOwned);
         return true;
      }
   }

   public static void applyEnragedChargeToSummonedRootSpike(Entity owner, Entity spike) {
      if (owner instanceof RootReaperEntity) {
         if (EnragementManager.isEnraged(owner)) {
            if (spike instanceof LivingEntity livingSpike) {
               EnragementManager.start(livingSpike);
               DullingChargeSystem.addCharge(livingSpike);
            }
         }
      }
   }

   private Integer findRootSpikeGroundY(ServerLevel level, LivingEntity target) {
      int x = Mth.floor(target.getX());
      int z = Mth.floor(target.getZ());
      int startY = Mth.floor(target.getBoundingBox().minY - 0.2);
      int minY = level.getMinBuildHeight();

      for (int y = startY; y >= minY; y--) {
         BlockPos pos = new BlockPos(x, y, z);
         if (!level.hasChunkAt(pos)) {
            return null;
         }

         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.isCollisionShapeFullBlock(level, pos)) {
            return y;
         }
      }

      return null;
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

      if (this.swinging && this.lastSwing + 40L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("roots"));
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class OrbitTargetGoal extends Goal {
      private final RootReaperEntity mob;
      private final double speedModifier;
      private int orbitDir = 1;
      private int repathCooldown = 5;
      private int stuckTicks = 0;
      private double lastX;
      private double lastZ;

      OrbitTargetGoal(RootReaperEntity mob, double speedModifier) {
         this.mob = mob;
         this.speedModifier = speedModifier;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return !this.mob.isPerformingRootAttack() && target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return !this.mob.isPerformingRootAttack() && target != null && target.isAlive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.orbitDir = this.mob.getRandom().nextBoolean() ? 1 : -1;
         this.repathCooldown = 0;
         this.stuckTicks = 0;
         this.lastX = this.mob.getX();
         this.lastZ = this.mob.getZ();
      }

      public void stop() {
         this.mob.getNavigation().stop();
         this.stuckTicks = 0;
      }

      public void tick() {
         if (this.mob.isPerformingRootAttack()) {
            this.mob.getNavigation().stop();
         } else {
            LivingEntity target = this.mob.getTarget();
            if (target != null) {
               this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
               Vec3 toMob = this.mob.position().subtract(target.position());
               Vec3 flat = new Vec3(toMob.x, 0.0, toMob.z);
               if (flat.lengthSqr() < 1.0E-4) {
                  flat = new Vec3(1.0, 0.0, 0.0);
               }

               Vec3 radial = flat.normalize();
               double dist = flat.length();
               double desiredRadius = 6.5 + Math.sin((double)(this.mob.tickCount + this.mob.getId() * 13) * 0.12) * 0.7;
               if (dist > 7.5) {
                  this.mob.getNavigation().moveTo(target, this.speedModifier * 1.08);
                  this.checkFlipFromCollisionOrStall();
               } else {
                  Vec3 tangent = new Vec3(-radial.z, 0.0, radial.x).scale((double)this.orbitDir);
                  double radialWeight = 0.0;
                  if (dist < desiredRadius - 0.55) {
                     radialWeight = 1.05;
                  } else if (dist > desiredRadius + 0.55) {
                     radialWeight = -1.05;
                  }

                  Vec3 orbitPoint = target.position().add(radial.scale(desiredRadius)).add(tangent.scale(2.25)).add(radial.scale(radialWeight));
                  if (--this.repathCooldown <= 0) {
                     this.repathCooldown = 3;
                     this.mob.getNavigation().moveTo(orbitPoint.x, target.getY(), orbitPoint.z, this.speedModifier);
                  }

                  this.checkFlipFromCollisionOrStall();
               }
            }
         }
      }

      private void checkFlipFromCollisionOrStall() {
         if (this.mob.horizontalCollision) {
            this.flipOrbit();
         } else {
            double movedSqr = this.mob.distanceToSqr(this.lastX, this.mob.getY(), this.lastZ);
            if (movedSqr < 0.015) {
               this.stuckTicks++;
            } else {
               this.stuckTicks = 0;
            }

            this.lastX = this.mob.getX();
            this.lastZ = this.mob.getZ();
            if (this.stuckTicks >= 8) {
               this.flipOrbit();
            }
         }
      }

      private void flipOrbit() {
         this.orbitDir = -this.orbitDir;
         this.repathCooldown = 0;
         this.stuckTicks = 0;
         this.mob.getNavigation().stop();
      }
   }
}
