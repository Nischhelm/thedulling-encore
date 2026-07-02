package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.ShatteredConstructIceSpikeAttackGoal;
import net.mcreator.thedulling.init.ThedullingModEntities;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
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

public class ShatteredConstructEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ShatteredConstructEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ShatteredConstructEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ShatteredConstructEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";

   public ShatteredConstructEntity(SpawnEntity packet, Level world) {
      this((EntityType<ShatteredConstructEntity>)ThedullingModEntities.SHATTERED_CONSTRUCT.get(), world);
   }

   public ShatteredConstructEntity(EntityType<ShatteredConstructEntity> type, Level world) {
      super(type, world);
      this.xpReward = 20;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
      this.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
      this.setPathfindingMalus(BlockPathTypes.LAVA, 0.0F);
      this.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
      this.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "shatter1");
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
      super.registerGoals();
      this.goalSelector.addGoal(1, new ShatteredConstructIceSpikeAttackGoal(this, 1.1));
      this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.9));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false, false));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.glass.hit")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.glass.place"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.glass.break"));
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

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.SHATTERED_CONSTRUCT.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.275);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 10.0);
      return builder.add(Attributes.FOLLOW_RANGE, 16.0);
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState<?> event) {
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 40L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
      } else {
         return PlayState.CONTINUE;
      }
   }

   private PlayState procedurePredicate(AnimationState<?> event) {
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

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 0, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      return !source.is(DamageTypes.FREEZE)
            && !source.is(DamageTypes.IN_FIRE)
            && !source.is(DamageTypes.ON_FIRE)
            && !source.is(DamageTypes.LAVA)
            && !source.is(DamageTypes.HOT_FLOOR)
         ? super.hurt(source, amount)
         : false;
   }

   public boolean canBeAffected(MobEffectInstance effect) {
      return effect.getEffect() == MobEffects.MOVEMENT_SLOWDOWN ? false : super.canBeAffected(effect);
   }

   public boolean canFreeze() {
      return false;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public void makeStuckInBlock(BlockState state, Vec3 motionMultiplier) {
      if (!state.is(Blocks.POWDER_SNOW)) {
         super.makeStuckInBlock(state, motionMultiplier);
      }
   }

   public boolean canStandOnFluid(FluidState fluidState) {
      return super.canStandOnFluid(fluidState) || fluidState.is(FluidTags.WATER) || fluidState.is(FluidTags.LAVA);
   }

   public void tick() {
      super.tick();
      if (this.isOnFire()) {
         this.clearFire();
      }

      if (this.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
         this.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
      }

      this.handleLiquidSurfaceMotion();
      if (this.level() instanceof ServerLevel serverLevel) {
         if ((this.tickCount & 1) == 0) {
            this.handleGroundInteractions(serverLevel);
         }

         if (this.tickCount % 5 == 0) {
            this.handleSnowGolemConversion(serverLevel);
         }

         if (this.level().dimension() == Level.NETHER) {
            this.handleNetherMelting(serverLevel);
         }
      }
   }

   private void handleLiquidSurfaceMotion() {
      BlockPos feetPos = BlockPos.containing(this.getX(), this.getBoundingBox().minY + 0.05, this.getZ());
      BlockPos belowFeet = feetPos.below();
      FluidState feetFluid = this.level().getFluidState(feetPos);
      FluidState belowFluid = this.level().getFluidState(belowFeet);
      if (feetFluid.is(FluidTags.WATER) || feetFluid.is(FluidTags.LAVA) || belowFluid.is(FluidTags.WATER) || belowFluid.is(FluidTags.LAVA)) {
         Vec3 motion = this.getDeltaMovement();
         if (motion.y < 0.08) {
            this.setDeltaMovement(motion.x, 0.08, motion.z);
         }

         this.fallDistance = 0.0F;
      }
   }

   private void handleGroundInteractions(ServerLevel level) {
      BlockPos feetPos = BlockPos.containing(this.getX(), this.getBoundingBox().minY + 0.05, this.getZ());
      BlockPos belowFeet = feetPos.below();
      this.extinguishIfNeeded(level, feetPos);
      this.extinguishIfNeeded(level, belowFeet);
      BlockState belowState = level.getBlockState(belowFeet);
      FluidState belowFluid = belowState.getFluidState();
      if (belowFluid.is(FluidTags.WATER)) {
         level.setBlock(belowFeet, Blocks.ICE.defaultBlockState(), 3);
      } else if (belowFluid.is(FluidTags.LAVA)) {
         level.setBlock(belowFeet, Blocks.OBSIDIAN.defaultBlockState(), 3);
      } else {
         if (belowState.is(Blocks.SNOW_BLOCK) || belowState.is(Blocks.POWDER_SNOW)) {
            level.setBlock(belowFeet, Blocks.PACKED_ICE.defaultBlockState(), 3);
         }
      }
   }

   private void extinguishIfNeeded(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (!state.is(Blocks.FIRE) && !state.is(Blocks.SOUL_FIRE)) {
         if (state.getBlock() instanceof CampfireBlock && state.hasProperty(CampfireBlock.LIT) && (Boolean)state.getValue(CampfireBlock.LIT)) {
            level.setBlock(pos, (BlockState)state.setValue(CampfireBlock.LIT, Boolean.FALSE), 3);
         }
      } else {
         level.removeBlock(pos, false);
      }
   }

   private void handleSnowGolemConversion(ServerLevel level) {
      for (SnowGolem golem : level.getEntitiesOfClass(SnowGolem.class, this.getBoundingBox().inflate(0.2))) {
         if (golem.isAlive()) {
            ShatteredConstructEntity converted = new ShatteredConstructEntity(
               (EntityType<ShatteredConstructEntity>)ThedullingModEntities.SHATTERED_CONSTRUCT.get(), level
            );
            converted.moveTo(golem.getX(), golem.getY(), golem.getZ(), golem.getYRot(), golem.getXRot());
            converted.finalizeSpawn(level, level.getCurrentDifficultyAt(golem.blockPosition()), MobSpawnType.CONVERSION, null, null);
            if (this.getTarget() != null && this.getTarget().isAlive()) {
               converted.setTarget(this.getTarget());
            }

            level.addFreshEntity(converted);
            golem.discard();
         }
      }
   }

   private void handleNetherMelting(ServerLevel level) {
      if ((this.tickCount & 1) == 0) {
         level.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY(0.5), this.getZ(), 12, 0.35, 0.45, 0.35, 0.12);
      }

      if (this.tickCount % 5 == 0) {
         this.hurt(this.damageSources().dryOut(), 2.0F);
      }
   }
}
