package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.VanityWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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

public class BishopEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(BishopEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(BishopEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(BishopEntity.class, EntityDataSerializers.STRING);
   private static final int NORMAL_SHOCKWAVE_RADIUS = 3;
   private static final int ENRAGED_SHOCKWAVE_RADIUS = 5;
   private static final int ENRAGED_BLOCK_SMASH_LIMIT_PER_TICK = 4;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int jumpCooldown = 0;
   private boolean isJumpingAttack = false;
   private int jumpTicks = 0;
   public static final String BISHOP_GOSPELER_RIDER_TAG = "BishopGospelerRider";
   public double gospelerRiderHeightFactor = 0.6;
   public double gospelerRiderBackOffset = 0.18;
   private UUID carriedGospelerUUID = null;
   private static final double SLAM_JUMP_CLEARANCE_Y = 6.5;
   private static final double SLAM_JUMP_CLEARANCE_STEP = 0.5;
   private static final int SLAM_NO_HEADROOM_COOLDOWN = 10;
   String prevAnim = "empty";

   public BishopEntity(SpawnEntity packet, Level world) {
      this((EntityType<BishopEntity>)ThedullingModEntities.BISHOP.get(), world);
   }

   public BishopEntity(EntityType<BishopEntity> type, Level world) {
      super(type, world);
      this.xpReward = 18;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "bishopfinal");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   private boolean hasJumpHeadroomForSlam() {
      if (!this.onGround()) {
         return false;
      } else {
         AABB box = this.getBoundingBox();
         Level level = this.level();

         for (double dy = 0.5; dy <= 6.5; dy += 0.5) {
            if (!level.noCollision(this, box.move(0.0, dy, 0.0))) {
               return false;
            }
         }

         return true;
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return (double)(this.mob.getBbWidth() * this.mob.getBbWidth() + entity.getBbWidth());
         }
      });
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
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public boolean hasGospelerRider() {
      return this.carriedGospelerUUID != null;
   }

   public boolean canAcceptGospelerRider(GospelerEntity rider) {
      if (rider == null || !rider.isAlive() || rider.isRemoved()) {
         return false;
      } else if (this.level().isClientSide) {
         return false;
      } else if (rider.level() != this.level()) {
         return false;
      } else {
         return this.hasGospelerRider() ? false : !rider.isPassenger() && rider.getVehicle() == null;
      }
   }

   public boolean tryStartCarryingGospeler(GospelerEntity rider) {
      if (!this.canAcceptGospelerRider(rider)) {
         return false;
      } else {
         this.carriedGospelerUUID = rider.getUUID();
         this.lockGospelerRiderPhysics(rider);
         this.snapGospelerRider();
         return true;
      }
   }

   private GospelerEntity getCarriedGospeler() {
      if (this.carriedGospelerUUID != null && this.level() instanceof ServerLevel serverLevel) {
         return serverLevel.getEntity(this.carriedGospelerUUID) instanceof GospelerEntity gospeler ? gospeler : null;
      } else {
         return null;
      }
   }

   private void clearGospelerRiderReference() {
      this.carriedGospelerUUID = null;
   }

   private void lockGospelerRiderPhysics(GospelerEntity rider) {
      if (rider != null) {
         rider.noPhysics = true;
         rider.setNoGravity(true);
         rider.setNoAi(false);
         rider.getNavigation().stop();
         rider.setDeltaMovement(Vec3.ZERO);
         rider.fallDistance = 0.0F;
         rider.hasImpulse = true;
         rider.hurtMarked = true;
         rider.getPersistentData().putBoolean("BishopGospelerRider", true);
      }
   }

   private void unlockGospelerRiderPhysics(GospelerEntity rider) {
      if (rider != null) {
         rider.noPhysics = false;
         rider.setNoGravity(false);
         rider.setNoAi(false);
         rider.setDeltaMovement(Vec3.ZERO);
         rider.fallDistance = 0.0F;
         rider.hasImpulse = true;
         rider.hurtMarked = true;
         rider.getPersistentData().remove("BishopGospelerRider");
      }
   }

   private void validateGospelerRider() {
      if (this.carriedGospelerUUID != null) {
         GospelerEntity rider = this.getCarriedGospeler();
         if (rider != null && rider.isAlive() && !rider.isRemoved() && rider.level() == this.level()) {
            this.lockGospelerRiderPhysics(rider);
         } else {
            this.clearGospelerRiderReference();
         }
      }
   }

   private void snapGospelerRider() {
      GospelerEntity rider = this.getCarriedGospeler();
      if (rider != null && rider.isAlive() && !rider.isRemoved()) {
         Vec3 look = this.getLookAngle();
         Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
         if (flatLook.lengthSqr() < 1.0E-6) {
            flatLook = new Vec3(0.0, 0.0, 1.0);
         }

         Vec3 back = flatLook.normalize().scale(-this.gospelerRiderBackOffset);
         double x = this.getX() + back.x;
         double y = this.getY() + (double)this.getBbHeight() * this.gospelerRiderHeightFactor;
         double z = this.getZ() + back.z;
         this.lockGospelerRiderPhysics(rider);
         rider.moveTo(x, y, z, this.getYRot(), rider.getXRot());
         rider.setYBodyRot(this.yBodyRot);
         rider.setYHeadRot(this.getYHeadRot());
         rider.setDeltaMovement(Vec3.ZERO);
         rider.fallDistance = 0.0F;
         rider.hasImpulse = true;
         rider.hurtMarked = true;
      } else {
         this.clearGospelerRiderReference();
      }
   }

   private void releaseGospelerRider() {
      GospelerEntity rider = this.getCarriedGospeler();
      if (rider != null) {
         this.unlockGospelerRiderPhysics(rider);
      }

      this.clearGospelerRiderReference();
   }

   private void tickGospelerRider() {
      this.validateGospelerRider();
      if (this.carriedGospelerUUID != null) {
         this.snapGospelerRider();
      }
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
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      if (this.carriedGospelerUUID != null) {
         compound.putUUID("CarriedGospelerUUID", this.carriedGospelerUUID);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.carriedGospelerUUID = compound.hasUUID("CarriedGospelerUUID") ? compound.getUUID("CarriedGospelerUUID") : null;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      boolean enraged = EnragementManager.isEnraged(this);
      if (this.jumpCooldown > 0) {
         this.jumpCooldown--;
      }

      LivingEntity target = this.getTarget();
      if (target != null) {
         double distanceSq = this.distanceToSqr(target);
         if (distanceSq <= 4.0 && this.onGround() && this.jumpCooldown == 0 && !this.isJumpingAttack) {
            if (!enraged && !this.hasJumpHeadroomForSlam()) {
               this.jumpCooldown = 10;
               return;
            }

            this.setDeltaMovement(this.getDeltaMovement().x, 1.0, this.getDeltaMovement().z);
            this.hasImpulse = true;
            this.isJumpingAttack = true;
            this.jumpTicks = 0;
            this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "grunt")), 2.0F, enraged ? 0.55F : 1.0F);
         }
      }

      if (this.isJumpingAttack) {
         this.jumpTicks++;
         if (!this.level().isClientSide && enraged && this.level() instanceof ServerLevel serverLevel) {
            this.smashEnragedLeapObstructions(serverLevel);
         }

         if (this.onGround() && this.jumpTicks >= 8) {
            this.isJumpingAttack = false;
            this.jumpCooldown = 40;
            BlockPos center = this.blockPosition();
            int radius = this.currentShockwaveRadius();
            if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
               BlockPos origin = center.below();
               VanityWaveManager.Settings settings = VanityWaveManager.Settings.defaults()
                  .maxRing(radius)
                  .stepTicks(1)
                  .findSolidRange(2, 1)
                  .baseUpVel(enraged ? 0.76 : 0.62)
                  .upVelFalloffPerRing(0.06)
                  .upVelClamp(0.22, enraged ? 0.9 : 0.75)
                  .heightFromVel(1.35F, 0.28F, 0.95F)
                  .anim(1, 3, 1, 7)
                  .transform(0.01F, 1.015F, 2.0F)
                  .viewRange(64.0F);
               VanityWaveManager.start(serverLevel, origin, settings);
            }

            if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
               for (int dx = -radius; dx <= radius; dx++) {
                  for (int dz = -radius; dz <= radius; dz++) {
                     BlockPos pos = center.offset(dx, -1, dz);
                     BlockState state = serverLevel.getBlockState(pos);
                     if (!state.isAir()) {
                        serverLevel.sendParticles(
                           new BlockParticleOption(ParticleTypes.BLOCK, state),
                           (double)pos.getX() + 0.5,
                           (double)pos.getY() + 1.0,
                           (double)pos.getZ() + 0.5,
                           enraged ? 12 : 8,
                           0.2,
                           0.1,
                           0.2,
                           0.1
                        );
                     }
                  }
               }
            }

            this.level()
               .playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, this.getSoundSource(), enraged ? 12.0F : 10.0F, enraged ? 0.75F : 1.0F);
            AABB area = new AABB(center).inflate((double)radius, enraged ? 1.5 : 1.0, (double)radius);

            for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, area, ex -> ex != this && ex.isAlive())) {
               boolean hasDullAttr = e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get());
               boolean isDullAligned = hasDullAttr && e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
               if (!isDullAligned) {
                  e.hurt(this.damageSources().mobAttack(this), 6.0F);
                  e.setDeltaMovement(e.getDeltaMovement().x, enraged ? 1.8 : 1.5, e.getDeltaMovement().z);
               }
            }
         }
      }

      if (!this.level().isClientSide) {
         this.tickGospelerRider();
      }
   }

   private int currentShockwaveRadius() {
      return EnragementManager.isEnraged(this) ? 5 : 3;
   }

   private void smashEnragedLeapObstructions(ServerLevel serverLevel) {
      AABB box = this.getBoundingBox();
      Vec3 motion = this.getDeltaMovement();
      AABB smashBox = new AABB(box.minX - 0.08, box.minY + 0.15, box.minZ - 0.08, box.maxX + 0.08, box.maxY + 0.45, box.maxZ + 0.08)
         .expandTowards(motion.x, Math.max(0.0, motion.y) + 0.35, motion.z);
      int minX = Mth.floor(smashBox.minX);
      int minY = Mth.floor(smashBox.minY);
      int minZ = Mth.floor(smashBox.minZ);
      int maxX = Mth.floor(smashBox.maxX);
      int maxY = Mth.floor(smashBox.maxY);
      int maxZ = Mth.floor(smashBox.maxZ);
      int broken = 0;
      MutableBlockPos mutable = new MutableBlockPos();

      for (int y = minY; y <= maxY && broken < 4; y++) {
         for (int x = minX; x <= maxX && broken < 4; x++) {
            for (int z = minZ; z <= maxZ && broken < 4; z++) {
               mutable.set(x, y, z);
               BlockPos pos = mutable.immutable();
               if (this.canEnragedSmashBlock(serverLevel, pos)) {
                  BlockState state = serverLevel.getBlockState(pos);
                  serverLevel.levelEvent(2001, pos, Block.getId(state));
                  serverLevel.removeBlock(pos, false);
                  broken++;
               }
            }
         }
      }
   }

   private boolean canEnragedSmashBlock(ServerLevel serverLevel, BlockPos pos) {
      if (!serverLevel.isLoaded(pos)) {
         return false;
      } else {
         BlockState state = serverLevel.getBlockState(pos);
         if (state.isAir()) {
            return false;
         } else if (!state.blocksMotion()) {
            return false;
         } else {
            return !state.hasBlockEntity() && serverLevel.getBlockEntity(pos) == null ? !(state.getDestroySpeed(serverLevel, pos) < 0.0F) : false;
         }
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.BISHOP.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 50.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 6.0);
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
      if (this.deathTime == 1 && !this.level().isClientSide) {
         this.releaseGospelerRider();
      }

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
}
