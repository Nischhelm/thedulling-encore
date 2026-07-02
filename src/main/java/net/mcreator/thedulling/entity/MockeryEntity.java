package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DelayedMeleeState;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DullAllyGuard;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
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

public class MockeryEntity extends Monster implements GeoEntity, DelayedMeleeState {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(MockeryEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(MockeryEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(MockeryEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final String TEXTURE_NORMAL = "mockery1";
   private static final String TEXTURE_FRENZIED = "mockery_bloodstained";
   private static final int FRENZY_TICKS = 300;
   private static final int FRENZY_ALLY_ENRAGE_MIN_TICKS = 100;
   private static final ResourceLocation BLOOD_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "blood");
   private static final ResourceLocation SPLAT_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "splat");
   private int frenzyTicks = 0;
   private int frenzyLeapCooldown = 0;
   private boolean delayedMeleeActive = false;
   private int delayedMeleeTick = 0;
   String prevAnim = "empty";

   public MockeryEntity(SpawnEntity packet, Level world) {
      this((EntityType<MockeryEntity>)ThedullingModEntities.MOCKERY.get(), world);
   }

   public MockeryEntity(EntityType<MockeryEntity> type, Level world) {
      super(type, world);
      this.xpReward = 25;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "mockery1");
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
      int ANIM_TICKS = 25;
      int HIT_TICK = 15;
      int COOLDOWN_TICKS = 30;
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.6, false, 25, 15, 30).setHitTickAction((mob, target, hitConnected) -> {
         if (hitConnected && mob instanceof MockeryEntity mockery && target != null) {
            mockery.onMockeryMeleeHit(target);
         }
      }));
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
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "mockery"));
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

   @Override
   public void startDelayedMelee() {
      this.delayedMeleeActive = true;
      this.delayedMeleeTick = 0;
   }

   @Override
   public void stopDelayedMelee() {
      this.delayedMeleeActive = false;
      this.delayedMeleeTick = 0;
   }

   @Override
   public boolean isDelayedMeleeAttacking() {
      return this.delayedMeleeActive;
   }

   @Override
   public void setDelayedMeleeTick(int tick) {
      this.delayedMeleeTick = Math.max(0, tick);
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("FrenzyTicks", this.frenzyTicks);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("FrenzyTicks")) {
         this.frenzyTicks = Math.max(0, compound.getInt("FrenzyTicks"));
      }

      if (this.frenzyTicks > 0) {
         this.setTexture("mockery_bloodstained");
      } else if ("mockery_bloodstained".equals(this.getTexture())) {
         this.setTexture("mockery1");
      }
   }

   private void dealBleedingBonusDamage(LivingEntity victim) {
      if (victim != null && victim.isAlive()) {
         double attackDamage = this.getAttributeValue(Attributes.ATTACK_DAMAGE);
         float bonusDamage = (float)Math.max(0.0, attackDamage * 0.5);
         if (!(bonusDamage <= 0.0F)) {
            victim.hurt(this.damageSources().mobAttack(this), bonusDamage);
         }
      }
   }

   private void onMockeryMeleeHit(LivingEntity victim) {
      if (victim != null && !this.level().isClientSide) {
         boolean victimWasBleeding = victim.hasEffect((MobEffect)ThedullingModMobEffects.BLEEDING.get());
         if (victimWasBleeding && victim.isAlive()) {
            this.dealBleedingBonusDamage(victim);
         }

         if (this.level() instanceof ServerLevel serverLevel) {
            this.spawnMockeryBloodSplash(serverLevel, victim);
            this.playMockerySplat(serverLevel, victim);
         }

         this.startFrenzy(victimWasBleeding);
      }
   }

   private void startFrenzy(boolean extended) {
      int duration = extended ? 600 : 300;
      this.frenzyTicks = duration;
      this.frenzyLeapCooldown = 0;
      this.setTexture("mockery_bloodstained");
      EnragementManager.start(this);
   }

   private void tickFrenzy() {
      if (this.frenzyTicks <= 0) {
         if ("mockery_bloodstained".equals(this.getTexture())) {
            this.setTexture("mockery1");
         }
      } else {
         this.frenzyTicks--;
         if (this.frenzyTicks <= 0) {
            this.setTexture("mockery1");
         } else {
            this.spreadFrenzyToTouchedAllies();
            this.tickFrenzyLeapMovement();
         }
      }
   }

   private void tickFrenzyLeapMovement() {
      if (this.delayedMeleeActive) {
         this.getNavigation().stop();
      } else {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            if (this.frenzyLeapCooldown > 0) {
               this.frenzyLeapCooldown--;
            } else if (this.onGround() || this.verticalCollision) {
               if (!(this.distanceToSqr(target) > 324.0)) {
                  Vec3 toTarget = target.position().subtract(this.position());
                  Vec3 flatToTarget = new Vec3(toTarget.x, 0.0, toTarget.z);
                  if (flatToTarget.lengthSqr() < 1.0E-6) {
                     double angle = this.random.nextDouble() * Math.PI * 2.0;
                     flatToTarget = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
                  } else {
                     flatToTarget = flatToTarget.normalize();
                  }

                  Vec3 chaos = randomFlatDirection(this.random).scale(0.85);
                  Vec3 leapDir = flatToTarget.scale(0.85).add(chaos);
                  if (leapDir.lengthSqr() < 1.0E-6) {
                     leapDir = flatToTarget;
                  } else {
                     leapDir = leapDir.normalize();
                  }

                  double horizontalSpeed = 0.42 + this.random.nextDouble() * 0.38;
                  double verticalSpeed = 0.34 + this.random.nextDouble() * 0.34;
                  Vec3 oldMotion = this.getDeltaMovement();
                  this.setDeltaMovement(
                     oldMotion.x * 0.2 + leapDir.x * horizontalSpeed, Math.max(oldMotion.y, verticalSpeed), oldMotion.z * 0.2 + leapDir.z * horizontalSpeed
                  );
                  this.hasImpulse = true;
                  this.frenzyLeapCooldown = 7 + this.random.nextInt(11);
               }
            }
         }
      }
   }

   private void spreadFrenzyToTouchedAllies() {
      if (this.level() instanceof ServerLevel serverLevel) {
         AABB var5 = this.getBoundingBox().inflate(0.35);

         for (LivingEntity ally : serverLevel.getEntitiesOfClass(
            LivingEntity.class, var5, entity -> entity != null && entity != this && entity.isAlive() && isDullAlly(entity)
         )) {
            EnragementManager.start(ally);
         }
      }
   }

   private void spawnMockeryBloodSplash(ServerLevel serverLevel, LivingEntity victim) {
      ParticleType<?> particleType = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(BLOOD_PARTICLE_ID);
      if (particleType instanceof SimpleParticleType blood) {
         RandomSource random = serverLevel.random;
         Vec3 center = victim.position().add(0.0, (double)victim.getBbHeight() * 0.62, 0.0);

         for (int i = 0; i < 42; i++) {
            Vec3 velocity = randomBloodSprayVelocity(random);
            serverLevel.sendParticles(blood, center.x, center.y, center.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
         }
      }
   }

   private void playMockerySplat(ServerLevel serverLevel, LivingEntity victim) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(SPLAT_SOUND_ID);
      if (sound != null) {
         float pitch = 0.5F + serverLevel.random.nextFloat() * 0.1F;
         serverLevel.playSound(null, victim.getX(), victim.getY() + (double)victim.getBbHeight() * 0.55, victim.getZ(), sound, SoundSource.HOSTILE, 1.0F, pitch);
      }
   }

   private static Vec3 randomBloodSprayVelocity(RandomSource random) {
      double yaw = random.nextDouble() * Math.PI * 2.0;
      double upwardBias = -0.15 + random.nextDouble() * 1.15;
      double horizontal = 0.12 + random.nextDouble() * 0.34;
      double vx = Math.cos(yaw) * horizontal;
      double vz = Math.sin(yaw) * horizontal;
      double vy = 0.04 + upwardBias * 0.33;
      return new Vec3(vx, vy, vz);
   }

   private static Vec3 randomFlatDirection(RandomSource random) {
      double angle = random.nextDouble() * Math.PI * 2.0;
      return new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
   }

   private static void ensureEnragedForAtLeast(LivingEntity entity, int durationTicks) {
      if (entity != null && !entity.level().isClientSide) {
         int remaining = EnragementManager.getRemainingTicks(entity);
         if (remaining != -1) {
            if (remaining < durationTicks) {
               EnragementManager.start(entity, durationTicks);
            }
         }
      }
   }

   private static boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         try {
            if (DullAllyGuard.isDull(entity)) {
               return true;
            }
         } catch (Throwable var4) {
         }

         try {
            if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
               return true;
            }
         } catch (Throwable var3) {
         }

         try {
            if (entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())) {
               return entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
            }
         } catch (Throwable var2) {
         }

         return false;
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         this.tickFrenzy();
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.24);
      builder = builder.add(Attributes.MAX_HEALTH, 50.0);
      builder = builder.add(Attributes.ARMOR, 5.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 10.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty")) {
         return PlayState.STOP;
      } else if ((event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) && !this.isAggressive()) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return this.isAggressive() && event.isMoving()
            ? event.setAndContinue(RawAnimation.begin().thenLoop("run"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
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

      if (this.swinging && this.lastSwing + 25L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
