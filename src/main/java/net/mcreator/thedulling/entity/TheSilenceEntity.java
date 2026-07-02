package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.SilenceKnightModeSwitchGoal;
import net.mcreator.thedulling.SilenceSpiderMeleeGoal;
import net.mcreator.thedulling.SilenceSpiderRangedGoal;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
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

public class TheSilenceEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(TheSilenceEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(TheSilenceEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(TheSilenceEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> MODE_ID = SynchedEntityData.defineId(TheSilenceEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Boolean> CREEPING = SynchedEntityData.defineId(TheSilenceEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Boolean> KNIGHT_RANGED_PHASE = SynchedEntityData.defineId(TheSilenceEntity.class, EntityDataSerializers.BOOLEAN);
   private static final int BRIGHT_LIGHT_THRESHOLD = 12;
   private static final int NON_BASE_BRIGHT_LIGHT_EXHALE_TICKS = 30;
   private static final int LIGHT_BREAK_RADIUS = 24;
   private static final double OBSERVER_RADIUS = 64.0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int brightLightTicks = 0;
   private int unseenCreepTicks = 0;
   private boolean burstTriggered = false;
   String prevAnim = "empty";

   public TheSilenceEntity(SpawnEntity packet, Level world) {
      this((EntityType<TheSilenceEntity>)ThedullingModEntities.THE_SILENCE.get(), world);
   }

   public TheSilenceEntity(EntityType<TheSilenceEntity> type, Level world) {
      super(type, world);
      this.xpReward = 50;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "shadowcreaturebase");
      this.entityData.define(MODE_ID, TheSilenceEntity.SilenceMode.BASE.id);
      this.entityData.define(CREEPING, false);
      this.entityData.define(KNIGHT_RANGED_PHASE, false);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public TheSilenceEntity.SilenceMode getSilenceMode() {
      return TheSilenceEntity.SilenceMode.fromId((Integer)this.entityData.get(MODE_ID));
   }

   public void setSilenceMode(TheSilenceEntity.SilenceMode mode) {
      this.entityData.set(MODE_ID, mode.id);
      this.setTexture(mode.texture);
      this.entityData.set(KNIGHT_RANGED_PHASE, false);
      if (this.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
         this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.2);
      }
   }

   public boolean isCreeping() {
      return (Boolean)this.entityData.get(CREEPING);
   }

   public void setCreeping(boolean creeping) {
      this.entityData.set(CREEPING, creeping);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public boolean isKnightMode() {
      return this.getSilenceMode() == TheSilenceEntity.SilenceMode.KNIGHT;
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new TheSilenceEntity.BaseModeCreepGoal(this));
      this.goalSelector.addGoal(1, new SilenceKnightModeSwitchGoal(this));
      this.goalSelector.addGoal(2, new SilenceSpiderMeleeGoal(this));
      this.goalSelector.addGoal(2, new SilenceSpiderRangedGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.death"));
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("SilenceMode", (Integer)this.entityData.get(MODE_ID));
      compound.putBoolean("SilenceCreeping", this.isCreeping());
      compound.putInt("BrightLightTicks", this.brightLightTicks);
      compound.putBoolean("KnightRangedPhase", this.isKnightRangedPhase());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("SilenceMode")) {
         this.setSilenceMode(TheSilenceEntity.SilenceMode.fromId(compound.getInt("SilenceMode")));
      } else {
         this.setSilenceMode(TheSilenceEntity.SilenceMode.BASE);
      }

      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("SilenceCreeping")) {
         this.setCreeping(compound.getBoolean("SilenceCreeping"));
      }

      if (compound.contains("BrightLightTicks")) {
         this.brightLightTicks = compound.getInt("BrightLightTicks");
      }

      if (compound.contains("KnightRangedPhase")) {
         this.setKnightRangedPhase(compound.getBoolean("KnightRangedPhase"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   protected void customServerAiStep() {
      super.customServerAiStep();
      this.applySharedLightRules();
      TheSilenceEntity.SilenceMode mode = this.getSilenceMode();
      if (mode == TheSilenceEntity.SilenceMode.BASE) {
         this.handleBaseModeStationaryLock();
         this.handleBaseModeUnseenDespawnRoll();
      } else if (this.getTarget() == null) {
         this.setAggressive(false);
         this.setCreeping(false);
         this.setBurstMoveSpeed(false);
         this.freezeHorizontalMovement();
      }
   }

   private void applySharedLightRules() {
      if (!this.level().isClientSide()) {
         int light = this.level().getRawBrightness(this.blockPosition(), 0);
         if (light > 12) {
            this.brightLightTicks++;
            this.setSecondsOnFire(4);
            if (this.getSilenceMode().exhaleInBrightLight && this.brightLightTicks > 30) {
               this.triggerExhaleBurstAndDespawn();
            }
         } else {
            this.brightLightTicks = 0;
         }
      }
   }

   private void handleBaseModeStationaryLock() {
      if (!this.isCreeping()) {
         this.setAggressive(false);
         this.getNavigation().stop();
         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
         this.setYRot(this.getYRot());
         this.setYHeadRot(this.getYRot());
         this.setYBodyRot(this.getYRot());
         this.yRotO = this.getYRot();
         this.yHeadRotO = this.getYHeadRot();
         this.yBodyRotO = this.yBodyRot;
      }
   }

   private void handleBaseModeUnseenDespawnRoll() {
      if (this.isCreeping() && !this.isObservedByAnyPlayer()) {
         this.unseenCreepTicks++;
         if (this.unseenCreepTicks % 20 == 0 && this.random.nextInt(100) == 0) {
            this.discard();
         }
      } else {
         this.unseenCreepTicks = 0;
      }
   }

   private boolean isObservedByAnyPlayer() {
      if (this.level() instanceof ServerLevel server) {
         for (Player player : server.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && !(player.distanceToSqr(this) > 4096.0) && this.isPlayerLookingAtMe(player)
               )
             {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean isPlayerLookingAtMe(Player player) {
      if (!player.hasLineOfSight(this)) {
         return false;
      } else {
         Vec3 look = player.getViewVector(1.0F).normalize();
         Vec3 targetPoint = this.getBoundingBox().getCenter();
         Vec3 toSilence = targetPoint.subtract(player.getEyePosition()).normalize();
         double distance = player.getEyePosition().distanceTo(targetPoint);
         double allowance = 0.12 + (double)this.getBbWidth() * 0.5 / Math.max(distance, 1.0);
         double requiredDot = 1.0 - allowance;
         return look.dot(toSilence) > requiredDot;
      }
   }

   private void triggerExhaleBurstAndDespawn() {
      if (!this.level().isClientSide()) {
         if (this.isAlive()) {
            if (!this.burstTriggered) {
               this.burstTriggered = true;
               if (this.level() instanceof ServerLevel server) {
                  SoundEvent exhale = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "exhale"));
                  if (exhale != null) {
                     server.playSound(null, this.blockPosition(), exhale, SoundSource.HOSTILE, 2.0F, 0.9F + this.random.nextFloat() * 0.2F);
                  }

                  this.breakNearbyLightBlocks(server);
                  server.sendParticles(
                     ParticleTypes.SQUID_INK,
                     this.getX(),
                     this.getY() + (double)this.getBbHeight() * 0.5,
                     this.getZ(),
                     40,
                     (double)this.getBbWidth() * 0.35,
                     (double)this.getBbHeight() * 0.35,
                     (double)this.getBbWidth() * 0.35,
                     0.02
                  );
               }

               this.discard();
            }
         }
      }
   }

   private void breakNearbyLightBlocks(ServerLevel server) {
      BlockPos center = this.blockPosition();
      int r = 24;
      double rSq = (double)(r * r);

      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
         double dx = (double)pos.getX() + 0.5 - this.getX();
         double dy = (double)pos.getY() + 0.5 - this.getY();
         double dz = (double)pos.getZ() + 0.5 - this.getZ();
         if (!(dx * dx + dy * dy + dz * dz > rSq)) {
            BlockState state = server.getBlockState(pos);
            if (!state.isAir() && !(state.getDestroySpeed(server, pos) < 0.0F) && state.getLightEmission(server, pos) > 0) {
               server.destroyBlock(pos, false);
            }
         }
      }
   }

   public boolean isKnightRangedPhase() {
      return (Boolean)this.entityData.get(KNIGHT_RANGED_PHASE);
   }

   public void setKnightRangedPhase(boolean value) {
      this.entityData.set(KNIGHT_RANGED_PHASE, value);
   }

   public boolean usesSpiderMeleeCycle() {
      TheSilenceEntity.SilenceMode mode = this.getSilenceMode();
      return mode == TheSilenceEntity.SilenceMode.DARKBREATHER || mode == TheSilenceEntity.SilenceMode.KNIGHT && !this.isKnightRangedPhase();
   }

   public boolean usesSpiderRangedCycle() {
      TheSilenceEntity.SilenceMode mode = this.getSilenceMode();
      return mode == TheSilenceEntity.SilenceMode.WHISPERER || mode == TheSilenceEntity.SilenceMode.KNIGHT && this.isKnightRangedPhase();
   }

   public void setBurstMoveSpeed(boolean burst) {
      if (this.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
         this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(burst ? 0.4 : 0.2);
      }
   }

   public void freezeHorizontalMovement() {
      this.getNavigation().stop();
      this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
   }

   public void playCastAnimation() {
      this.animationprocedure = "cast";
   }

   public boolean isSilenceBusy() {
      return !this.animationprocedure.equals("empty") || this.swinging;
   }

   public static Vec3 rotateFlat(Vec3 vec, double radians) {
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      return new Vec3(vec.x * cos - vec.z * sin, 0.0, vec.x * sin + vec.z * cos);
   }

   public static double distanceToSegmentSqr(Vec3 point, Vec3 a, Vec3 b) {
      Vec3 ab = b.subtract(a);
      double lenSqr = ab.lengthSqr();
      if (lenSqr <= 1.0E-7) {
         return point.distanceToSqr(a);
      } else {
         double t = point.subtract(a).dot(ab) / lenSqr;
         t = Math.max(0.0, Math.min(1.0, t));
         Vec3 closest = a.add(ab.scale(t));
         return point.distanceToSqr(closest);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide() && this.getSilenceMode() == TheSilenceEntity.SilenceMode.BASE && this.isCreeping()) {
         this.triggerExhaleBurstAndDespawn();
         return true;
      } else {
         return super.hurt(source, amount);
      }
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public void push(double x, double y, double z) {
   }

   public void push(Entity entity) {
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public SpawnGroupData finalizeSpawn(
      ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData spawnData, CompoundTag tag
   ) {
      SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnData, tag);
      this.setSilenceMode(TheSilenceEntity.SilenceMode.pickRandom(this));
      this.setCreeping(false);
      return data;
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.THE_SILENCE.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 8.0);
      return builder.add(Attributes.FOLLOW_RANGE, 24.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      TheSilenceEntity.SilenceMode mode = this.getSilenceMode();
      if (!this.animationprocedure.equals("empty")) {
         return PlayState.STOP;
      } else {
         boolean movingLikeCreep = this.isCreeping() || event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F);
         if (movingLikeCreep && !this.isAggressive()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop(mode.walkAnimation));
         } else {
            return this.isAggressive() && event.isMoving()
               ? event.setAndContinue(RawAnimation.begin().thenLoop(mode.runAnimation))
               : event.setAndContinue(RawAnimation.begin().thenLoop(mode.idleAnimation));
         }
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      TheSilenceEntity.SilenceMode mode = this.getSilenceMode();
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 20L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay(mode.attackAnimation));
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 0, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void doDarkbreatherDashStrike(LivingEntity target, Vec3 targetLastPos) {
      if (this.level() instanceof ServerLevel server) {
         Vec3 var12 = new Vec3(this.getX(), this.getY(), this.getZ());
         Vec3 flatAim = new Vec3(targetLastPos.x, this.getY(), targetLastPos.z);
         Vec3 dir = flatAim.subtract(var12);
         dir = new Vec3(dir.x, 0.0, dir.z);
         if (!(dir.lengthSqr() < 1.0E-6)) {
            dir = dir.normalize();
            Vec3 end = var12.add(dir.scale(4.0));
            server.playSound(
               null,
               this.blockPosition(),
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.player.attack.sweep")),
               SoundSource.HOSTILE,
               2.0F,
               0.6F
            );

            for (int i = 0; i <= 10; i++) {
               double t = (double)i / 10.0;
               Vec3 p = var12.lerp(end, t);
               server.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y + (double)this.getBbHeight() * 0.5, p.z, 2, 0.05, 0.05, 0.05, 0.0);
            }

            Vec3 segA = var12.add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            Vec3 segB = end.add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            Vec3 targetPoint = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            if (distanceToSegmentSqr(targetPoint, segA, segB) <= 6.25) {
               target.hurt(this.damageSources().mobAttack(this), 10.0F);
               target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.SHADOWCREEP.get(), 600, 1));
               target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.NYCTOPHOBIA.get(), 600, 0));
            }

            this.setPos(end.x, end.y, end.z);
         }
      }
   }

   public void fireShadowSpitCone(LivingEntity target) {
      if (this.level() instanceof ServerLevel server) {
         Vec3 var13 = new Vec3(this.getX(), this.getY() + (double)this.getBbHeight() * 0.65, this.getZ());
         Vec3 aim = target.position().add(0.0, (double)target.getBbHeight() * 0.6, 0.0).subtract(var13);
         if (!(aim.lengthSqr() < 1.0E-6)) {
            aim = aim.normalize();

            for (double angleDeg : new double[]{-22.5, 0.0, 22.5}) {
               if (((EntityType)ThedullingModEntities.SHADOW_SPIT.get()).create(server) instanceof Projectile projectile) {
                  Vec3 dir = rotateFlat(aim, Math.toRadians(angleDeg)).normalize();
                  projectile.setPos(var13.x, var13.y, var13.z);
                  projectile.setOwner(this);
                  projectile.shoot(dir.x, dir.y, dir.z, 1.1F, 0.0F);
                  server.addFreshEntity(projectile);
               }
            }
         }
      }
   }

   public void summonKnightSwarmersPair() {
      if (this.level() instanceof ServerLevel server) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.death"));
         if (sound != null) {
            server.playSound(null, this.blockPosition(), sound, SoundSource.HOSTILE, 1.0F, 0.4F);
         }

         for (int i = 0; i < 2; i++) {
            if (((EntityType)ThedullingModEntities.SWARMER.get()).create(server) instanceof Mob swarmer) {
               double angle = Math.PI * (double)i + (this.random.nextDouble() - 0.5) * 0.7;
               double dist = 1.5 + this.random.nextDouble() * 0.6;
               double sx = this.getX() + Math.cos(angle) * dist;
               double sz = this.getZ() + Math.sin(angle) * dist;
               swarmer.moveTo(sx, this.getY(), sz, this.random.nextFloat() * 360.0F, 0.0F);
               server.addFreshEntity(swarmer);
               server.sendParticles(ParticleTypes.SQUID_INK, sx, this.getY() + 0.8, sz, 10, 0.15, 0.15, 0.15, 0.01);
            }
         }
      }
   }

   private static class BaseModeCreepGoal extends Goal {
      private final TheSilenceEntity mob;

      private BaseModeCreepGoal(TheSilenceEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.getSilenceMode() != TheSilenceEntity.SilenceMode.BASE) {
            return false;
         } else {
            LivingEntity target = this.mob.getTarget();
            if (target instanceof Player player) {
               if (!target.isAlive()) {
                  return false;
               } else if (!player.isCreative() && !player.isSpectator()) {
                  double follow = this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
                  return this.mob.distanceToSqr(target) <= follow * follow;
               } else {
                  return false;
               }
            } else {
               return false;
            }
         }
      }

      public boolean canContinueToUse() {
         return this.canUse();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.mob.setAggressive(false);
      }

      public void stop() {
         this.mob.setCreeping(false);
         this.mob.setAggressive(false);
         this.mob.getNavigation().stop();
         this.mob.setDeltaMovement(0.0, this.mob.getDeltaMovement().y, 0.0);
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target instanceof Player player) {
            boolean observed = this.mob.isObservedByAnyPlayer();
            if (observed) {
               this.mob.setCreeping(false);
               this.mob.setAggressive(false);
               this.mob.getNavigation().stop();
               this.mob.setDeltaMovement(0.0, this.mob.getDeltaMovement().y, 0.0);
            } else {
               this.mob.setCreeping(true);
               this.mob.setAggressive(false);
               this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
               this.mob.getNavigation().moveTo(target, 1.0);
               if (this.mob.distanceTo(target) <= 1.0F) {
                  this.mob.triggerExhaleBurstAndDespawn();
               }
            }
         } else {
            this.mob.setCreeping(false);
            this.mob.getNavigation().stop();
         }
      }
   }

   private static enum SilenceMode {
      BASE(0, "shadowcreaturebase", "idle", "walk", "run", "melee", false, 3),
      DARKBREATHER(1, "shadowcreaturedarkbreather", "idle", "walk", "run", "melee", true, 3),
      WHISPERER(2, "shadowcreaturewhisperer", "idle", "walk", "run", "cast", true, 3),
      KNIGHT(3, "shadowcreatureknight", "idle", "walk", "run", "melee", true, 1);

      private final int id;
      private final String texture;
      private final String idleAnimation;
      private final String walkAnimation;
      private final String runAnimation;
      private final String attackAnimation;
      private final boolean exhaleInBrightLight;
      private final int weight;

      private SilenceMode(
         int id,
         String texture,
         String idleAnimation,
         String walkAnimation,
         String runAnimation,
         String attackAnimation,
         boolean exhaleInBrightLight,
         int weight
      ) {
         this.id = id;
         this.texture = texture;
         this.idleAnimation = idleAnimation;
         this.walkAnimation = walkAnimation;
         this.runAnimation = runAnimation;
         this.attackAnimation = attackAnimation;
         this.exhaleInBrightLight = exhaleInBrightLight;
         this.weight = weight;
      }

      private static TheSilenceEntity.SilenceMode fromId(int id) {
         for (TheSilenceEntity.SilenceMode mode : values()) {
            if (mode.id == id) {
               return mode;
            }
         }

         return BASE;
      }

      private static TheSilenceEntity.SilenceMode pickRandom(TheSilenceEntity entity) {
         int total = 0;

         for (TheSilenceEntity.SilenceMode mode : values()) {
            total += mode.weight;
         }

         int roll = entity.random.nextInt(total);

         for (TheSilenceEntity.SilenceMode mode : values()) {
            roll -= mode.weight;
            if (roll < 0) {
               return mode;
            }
         }

         return BASE;
      }
   }
}
