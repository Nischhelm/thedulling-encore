package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.AngelicBeamManager;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.LaserWallManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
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

public class DeaconEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DeaconEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DeaconEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DeaconEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int ABILITY_GAP_TICKS = 100;
   private int abilityIndex = 0;
   private int abilityGap = 40;
   private int abilityState = 0;
   private int teleCount = 0;
   private int teleDelay = 0;
   private boolean waitingToFireTeleportLaser = false;
   private int ringTicks = 0;
   private int beamsFired = 0;
   private Vec3[] storedBeamCenters = null;
   private static final MobEffect ARMOR_CRUSH = (MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get();
   String prevAnim = "empty";

   public DeaconEntity(SpawnEntity packet, Level world) {
      this((EntityType<DeaconEntity>)ThedullingModEntities.DEACON.get(), world);
   }

   public DeaconEntity(EntityType<DeaconEntity> type, Level world) {
      super(type, world);
      this.xpReward = 90;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "deacon1");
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
            return 2.25;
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "prosecutormoan"));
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
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public void aiStep() {
      super.aiStep();
      this.applyFloatyPhysics();
   }

   private void applyFloatyPhysics() {
      if (!this.isInWaterOrBubble() && !this.isInLava()) {
         Vec3 motion = this.getDeltaMovement();
         if (!this.onGround()) {
            double y = motion.y;
            if (y < 0.0) {
               y *= 0.55;
            }

            double x = motion.x * 1.025;
            double z = motion.z * 1.025;
            double maxHorizontal = 0.55;
            double hSqr = x * x + z * z;
            if (hSqr > maxHorizontal * maxHorizontal) {
               double scale = maxHorizontal / Math.sqrt(hSqr);
               x *= scale;
               z *= scale;
            }

            this.setDeltaMovement(x, y, z);
            this.fallDistance = 0.0F;
         }
      }
   }

   public boolean doHurtTarget(Entity target) {
      boolean did = super.doHurtTarget(target);
      if (did && !this.level().isClientSide && target instanceof LivingEntity living && ARMOR_CRUSH != null) {
         living.addEffect(new MobEffectInstance(ARMOR_CRUSH, 100, 0, false, true, true));
      }

      return did;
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
         this.tickAbilitySystem();
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.DEACON.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 60.0);
      builder = builder.add(Attributes.ARMOR, 9.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 10.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.9);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState attackingPredicate(AnimationState event) {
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private void tickAbilitySystem() {
      if (this.isAlive()) {
         if (this.abilityGap > 0) {
            this.abilityGap--;
         } else {
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
               switch (this.abilityState) {
                  case 1:
                     this.tickTeleportLaserCombo(target);
                     break;
                  case 2:
                     this.tickRingTelegraphAndBeams();
                     break;
                  default:
                     this.startNextAbility(target);
               }
            } else {
               this.abilityState = 0;
               this.teleCount = 0;
               this.teleDelay = 0;
               this.waitingToFireTeleportLaser = false;
               this.ringTicks = 0;
               this.beamsFired = 0;
               this.storedBeamCenters = null;
            }
         }
      }
   }

   private void startNextAbility(LivingEntity target) {
      int idx = this.abilityIndex % 3;
      if (idx == 0) {
         this.startTeleportLaserCombo();
         this.abilityIndex = (this.abilityIndex + 1) % 3;
      } else if (idx == 1) {
         this.startRingBeamTelegraph();
         this.abilityIndex = (this.abilityIndex + 1) % 3;
      } else {
         this.doDimensionalEnergyAttack(target);
         this.abilityGap = 100;
         this.abilityIndex = (this.abilityIndex + 1) % 3;
      }
   }

   private void startTeleportLaserCombo() {
      this.abilityState = 1;
      this.teleCount = 0;
      this.teleDelay = 0;
      this.waitingToFireTeleportLaser = false;
   }

   private void tickTeleportLaserCombo(LivingEntity target) {
      if (target != null && target.isAlive()) {
         this.getNavigation().stop();
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (this.waitingToFireTeleportLaser) {
            if (this.teleDelay > 0) {
               this.teleDelay--;
            } else {
               this.castLaserFanAtTarget(target);
               this.teleCount++;
               this.waitingToFireTeleportLaser = false;
               if (this.teleCount >= 3) {
                  this.abilityState = 0;
                  this.abilityGap = 100;
                  this.teleCount = 0;
                  this.teleDelay = 0;
               } else {
                  this.teleDelay = 20;
               }
            }
         } else if (this.teleDelay > 0) {
            this.teleDelay--;
         } else {
            this.teleportNearTarget(target, 8);
            this.waitingToFireTeleportLaser = true;
            this.teleDelay = 5;
         }
      } else {
         this.abilityState = 0;
         this.abilityGap = 100;
         this.teleCount = 0;
         this.teleDelay = 0;
         this.waitingToFireTeleportLaser = false;
      }
   }

   private void teleportNearTarget(LivingEntity target, int radius) {
      ServerLevel level = (ServerLevel)this.level();
      RandomSource random = this.getRandom();
      BlockPos tpos = target.blockPosition();
      int ty = tpos.getY();
      BlockPos best = null;

      for (int i = 0; i < 18; i++) {
         int ox = Mth.nextInt(random, -radius, radius);
         int oz = Mth.nextInt(random, -radius, radius);
         BlockPos base = new BlockPos(tpos.getX() + ox, ty, tpos.getZ() + oz);

         for (int y = ty + 3; y >= ty - 6; y--) {
            BlockPos pos = new BlockPos(base.getX(), y, base.getZ());
            if (this.isStandable(level, pos)) {
               best = pos;
               break;
            }
         }

         if (best != null) {
            break;
         }
      }

      if (best != null) {
         this.getNavigation().stop();
         this.teleportTo((double)best.getX() + 0.5, (double)best.getY(), (double)best.getZ() + 0.5);
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }
   }

   private boolean isStandable(ServerLevel level, BlockPos pos) {
      BlockState at = level.getBlockState(pos);
      BlockState above = level.getBlockState(pos.above());
      BlockState below = level.getBlockState(pos.below());
      if (!at.getCollisionShape(level, pos).isEmpty()) {
         return false;
      } else {
         return !above.getCollisionShape(level, pos.above()).isEmpty()
            ? false
            : below.isFaceSturdy(level, pos.below(), Direction.UP) && level.getFluidState(pos).isEmpty();
      }
   }

   private void castLaserFanAtTarget(LivingEntity target) {
      if (this.level() instanceof ServerLevel level) {
         if (target != null && target.isAlive()) {
            Vec3 origin = new Vec3(this.getX(), this.getY() + 0.05, this.getZ());
            Vec3 baseForward = new Vec3(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
            if (baseForward.lengthSqr() < 1.0E-6) {
               baseForward = new Vec3(this.getLookAngle().x, 0.0, this.getLookAngle().z);
            }

            if (baseForward.lengthSqr() < 1.0E-6) {
               baseForward = new Vec3(0.0, 0.0, 1.0);
            }

            baseForward = baseForward.normalize();
            double[] angles = new double[]{-22.5, 0.0, 22.5};

            for (double angle : angles) {
               Vec3 forward = rotateY(baseForward, angle);
               LaserWallManager.start(
                  level,
                  origin,
                  new LaserWallManager.Settings()
                     .owner(this)
                     .forward(forward)
                     .count(1)
                     .spacing(0.0)
                     .speedPerTick(0.34)
                     .lifetimeTicks(70)
                     .fadeInTicks(5)
                     .riseTicks(8)
                     .beamExtendTicks(5)
                     .fadeOutTicks(6)
                     .riseHeight(3.0)
                     .beamLength(5.0)
                     .sphereRadius(0.55)
                     .beamRadius(0.18)
                     .damageRadius(0.35)
                     .damage(4.0F)
                     .hitIntervalTicks(2)
                     .viewDistance(160.0)
               );
            }
         }
      }
   }

   private void startRingBeamTelegraph() {
      this.abilityState = 2;
      this.ringTicks = 0;
      this.beamsFired = 0;
      this.storedBeamCenters = null;
   }

   private void tickRingTelegraphAndBeams() {
      ServerLevel level = (ServerLevel)this.level();
      if (this.ringTicks != 0) {
         this.ringTicks++;
         if (this.ringTicks == 20 && this.beamsFired == 0) {
            this.fireStoredAngelicBeam(0);
         }

         if (this.ringTicks == 25 && this.beamsFired == 1) {
            this.fireStoredAngelicBeam(1);
         }

         if (this.ringTicks == 30 && this.beamsFired == 2) {
            this.fireStoredAngelicBeam(2);
         }

         if (this.ringTicks >= 31 && this.beamsFired >= 3) {
            this.abilityState = 0;
            this.ringTicks = 0;
            this.beamsFired = 0;
            this.storedBeamCenters = null;
            this.abilityGap = 100;
         }
      } else {
         this.storedBeamCenters = this.ringCenters();

         for (Vec3 c : this.storedBeamCenters) {
            this.spawnRingParticles(level, c.x, c.y, c.z, 1.5);
         }

         this.ringTicks = 1;
      }
   }

   private void fireStoredAngelicBeam(int index) {
      if (this.level() instanceof ServerLevel level) {
         if (this.storedBeamCenters != null && index >= 0 && index < this.storedBeamCenters.length) {
            AngelicBeamManager.trigger(level, this.storedBeamCenters[index], 80, 0.5F);
            this.beamsFired++;
         }
      }
   }

   private Vec3[] ringCenters() {
      Vec3 look = this.getLookAngle();
      Vec3 forward = new Vec3(look.x, 0.0, look.z);
      if (forward.lengthSqr() < 1.0E-6) {
         forward = new Vec3(0.0, 0.0, 1.0);
      }

      forward = forward.normalize();
      Vec3 c0 = forward.scale(2.0);
      Vec3 c1 = rotateY(forward, 120.0).scale(2.0);
      Vec3 c2 = rotateY(forward, 240.0).scale(2.0);
      double y = this.getY() + 0.1;
      return new Vec3[]{
         new Vec3(this.getX() + c0.x, y, this.getZ() + c0.z),
         new Vec3(this.getX() + c1.x, y, this.getZ() + c1.z),
         new Vec3(this.getX() + c2.x, y, this.getZ() + c2.z)
      };
   }

   private static Vec3 rotateY(Vec3 v, double degrees) {
      double rad = Math.toRadians(degrees);
      double cos = Math.cos(rad);
      double sin = Math.sin(rad);
      double x = v.x * cos - v.z * sin;
      double z = v.x * sin + v.z * cos;
      return new Vec3(x, 0.0, z).normalize();
   }

   private void spawnRingParticles(ServerLevel level, double cx, double cy, double cz, double radius) {
      int points = 24;

      for (int i = 0; i < points; i++) {
         double a = (Math.PI * 2) * ((double)i / (double)points);
         double px = cx + Math.cos(a) * radius;
         double pz = cz + Math.sin(a) * radius;
         level.sendParticles(ParticleTypes.END_ROD, px, cy, pz, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   private void doDimensionalEnergyAttack(LivingEntity target) {
      if (this.level() instanceof ServerLevel level) {
         if (target != null && target.isAlive()) {
            Vec3 look = this.getLookAngle();
            Vec3 forward = new Vec3(look.x, 0.0, look.z);
            if (forward.lengthSqr() < 1.0E-6) {
               forward = new Vec3(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
            }

            if (forward.lengthSqr() < 1.0E-6) {
               forward = new Vec3(0.0, 0.0, 1.0);
            }

            forward = forward.normalize();
            Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
            this.spawnDimensionalEnergy(level, target, right.scale(0.9));
            this.spawnDimensionalEnergy(level, target, right.scale(-0.9));
         }
      }
   }

   private void spawnDimensionalEnergy(ServerLevel level, LivingEntity target, Vec3 lateralOffset) {
      if (((EntityType)ThedullingModEntities.DIMENSIONAL_ENERGY.get()).create(level) instanceof DimensionalEnergyEntity energy) {
         Vec3 spawn = this.position().add(0.0, (double)this.getBbHeight() * 0.62, 0.0).add(lateralOffset);
         Vec3 aimAt = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 initialVelocity = aimAt.subtract(spawn);
         if (initialVelocity.lengthSqr() < 1.0E-6) {
            initialVelocity = this.getLookAngle();
         }

         initialVelocity = initialVelocity.normalize().scale(0.28);
         energy.moveTo(spawn.x, spawn.y, spawn.z, this.getYRot(), this.getXRot());
         energy.initFromShooter(this, target, initialVelocity);
         level.addFreshEntity(energy);
      }
   }
}
