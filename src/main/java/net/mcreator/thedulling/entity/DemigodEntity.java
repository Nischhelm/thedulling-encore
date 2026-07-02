package net.mcreator.thedulling.entity;

import java.util.Optional;
import net.mcreator.thedulling.DemigodDelayedMeleeGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ProbeBanHandler;
import net.mcreator.thedulling.ThroughWallsNearestTargetGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.DemigodBossAttackDirectorProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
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

public class DemigodEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DemigodEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DemigodEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DemigodEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> SLAM_SEQ = SynchedEntityData.defineId(DemigodEntity.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private int lastSlamSeqSeen = 0;
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final ResourceLocation JUSTICE_DAMAGE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "justice_damage");
   private static final ResourceLocation JUSTICE_ITEM_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "justice");
   private static final float MAX_TURN_DEG_PER_TICK = 3.0F;
   private boolean slamLocked = false;
   private boolean allowRealDeath = false;
   private boolean probeBanTriggeredOnDeath = false;
   private static final int AUTO_STOMP_INTERVAL_TICKS = 10;
   private static final int AUTO_STOMP_PAD = 1;
   private static final double AUTO_STOMP_EPS = 1.0E-4;
   private static final double AUTO_STOMP_SUPPORT_RATIO = 0.2;
   private static final int SMASH_RADIUS_XZ = 7;
   private static final int SMASH_INTERVAL_TICKS = 90;
   private int smashCooldown = 0;
   private static final float HITBOX_SCALE = 5.0F;
   private final ServerBossEvent bossInfo = new ServerBossEvent(this.getDisplayName(), BossBarColor.PURPLE, BossBarOverlay.NOTCHED_10);
   String prevAnim = "empty";

   public void setSlamLocked(boolean locked) {
      this.slamLocked = locked;
      if (locked) {
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
      }
   }

   public boolean isSlamLocked() {
      return this.slamLocked;
   }

   public void triggerSlamAnim() {
      this.entityData.set(SLAM_SEQ, (Integer)this.entityData.get(SLAM_SEQ) + 1);
   }

   private void clampTurnRate(float maxDegPerTick) {
      float prev = this.yRotO;
      float cur = this.getYRot();
      float delta = Mth.wrapDegrees(cur - prev);
      if (!(Math.abs(delta) < 0.75F)) {
         float clamped = Mth.clamp(delta, -maxDegPerTick, maxDegPerTick);
         float newYaw = prev + clamped;
         this.setYRot(newYaw);
         this.setYHeadRot(newYaw);
         this.yBodyRot = newYaw;
         this.yBodyRotO = newYaw;
      }
   }

   public DemigodEntity(SpawnEntity packet, Level world) {
      this((EntityType<DemigodEntity>)ThedullingModEntities.DEMIGOD.get(), world);
   }

   public DemigodEntity(EntityType<DemigodEntity> type, Level world) {
      super(type, world);
      this.xpReward = 5400;
      this.setNoAi(false);
      this.setMaxUpStep(5.6F);
      this.setPersistenceRequired();
      this.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
      this.setPathfindingMalus(BlockPathTypes.WATER_BORDER, 0.0F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "demigodrev1");
      this.entityData.define(SLAM_SEQ, 0);
   }

   public boolean displayFireAnimation() {
      return false;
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

   protected PathNavigation createNavigation(Level level) {
      return new AmphibiousPathNavigation(this, level);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new DemigodDelayedMeleeGoal(this, 1.2, true, 67, 50, 40));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            3,
            new ThroughWallsNearestTargetGoal<LivingEntity>(
               this,
               LivingEntity.class,
               40,
               false,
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
      this.targetSelector
         .addGoal(
            4,
            new HurtByTargetGoal(this) {
               private boolean isDullAlly(LivingEntity e) {
                  if (e == null) {
                     return false;
                  } else {
                     if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
                        return true;
                     }

                     return e.getAttributes() != null
                           && ThedullingModAttributes.DULL != null
                           && ThedullingModAttributes.DULL.get() != null
                           && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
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
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "colossustep")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   private boolean isAllowedDamageSource(DamageSource source) {
      return this.isAllowedDamageType(source) || this.isJusticeMeleeDamage(source);
   }

   private boolean isAllowedDamageType(DamageSource source) {
      Optional<ResourceKey<DamageType>> keyOpt = source.typeHolder().unwrapKey();
      return keyOpt.isPresent() && keyOpt.get().location().equals(JUSTICE_DAMAGE_ID);
   }

   private boolean isJusticeMeleeDamage(DamageSource source) {
      if (source == null) {
         return false;
      } else {
         Entity attacker = source.getEntity();
         Entity direct = source.getDirectEntity();
         if (attacker instanceof LivingEntity livingAttacker) {
            if (direct != null && direct != attacker) {
               return false;
            } else {
               Item justiceItem = (Item)ForgeRegistries.ITEMS.getValue(JUSTICE_ITEM_ID);
               return justiceItem != null && justiceItem != Items.AIR ? livingAttacker.getMainHandItem().is(justiceItem) : false;
            }
         } else {
            return false;
         }
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      return this.isAllowedDamageSource(source) ? super.hurt(source, amount) : false;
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

   public int getHeadRotSpeed() {
      return 3;
   }

   public int getMaxHeadYRot() {
      return 15;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (this.slamLocked) {
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
      }

      if (!this.level().isClientSide) {
         if (this.tickCount % 10 == 0) {
            this.doAutoStompIfUnsupported((ServerLevel)this.level());
         }

         DemigodBossAttackDirectorProcedure.execute(this);
      }
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossInfo.addPlayer(player);
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      super.stopSeenByPlayer(player);
      this.bossInfo.removePlayer(player);
   }

   public void customServerAiStep() {
      super.customServerAiStep();
      this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
   }

   public static void init() {
   }

   private boolean shouldAutoSmash() {
      LivingEntity t = this.getTarget();
      return t == null || !t.isAlive() ? false : this.smashCooldown <= 0;
   }

   private boolean canSmashBlock(ServerLevel level, BlockPos p, BlockState bs) {
      if (bs.isAir()) {
         return false;
      } else if (!bs.getFluidState().isEmpty()) {
         return false;
      } else {
         return !bs.is(Blocks.BEDROCK) && !bs.is(Blocks.BARRIER) && !bs.is(Blocks.END_PORTAL_FRAME) ? !(bs.getDestroySpeed(level, p) < 0.0F) : false;
      }
   }

   private double getFootprintSupportRatio(ServerLevel level) {
      AABB bb = this.getBoundingBox();
      int y = Mth.floor(bb.minY - 0.05);
      int minX = Mth.floor(bb.minX + 1.0E-4);
      int maxX = Mth.floor(bb.maxX - 1.0E-4);
      int minZ = Mth.floor(bb.minZ + 1.0E-4);
      int maxZ = Mth.floor(bb.maxZ - 1.0E-4);
      if (minX <= maxX && minZ <= maxZ) {
         int total = 0;
         int supported = 0;
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
               total++;
               pos.set(x, y, z);
               BlockState bs = level.getBlockState(pos);
               if (!bs.isAir() && bs.getFluidState().isEmpty() && !bs.getCollisionShape(level, pos).isEmpty() && bs.isFaceSturdy(level, pos, Direction.UP)) {
                  supported++;
               }
            }
         }

         return total <= 0 ? 1.0 : (double)supported / (double)total;
      } else {
         return 1.0;
      }
   }

   private void doAutoStompIfUnsupported(ServerLevel level) {
      if (this.onGround()) {
         AABB bb = this.getBoundingBox();
         int y = Mth.floor(bb.minY - 0.05);
         int minX = Mth.floor(bb.minX + 1.0E-4);
         int maxX = Mth.floor(bb.maxX - 1.0E-4);
         int minZ = Mth.floor(bb.minZ + 1.0E-4);
         int maxZ = Mth.floor(bb.maxZ - 1.0E-4);
         if (minX <= maxX && minZ <= maxZ) {
            if (!(this.getFootprintSupportRatio(level) >= 0.2)) {
               int breakMinX = minX - 1;
               int breakMaxX = maxX + 1;
               int breakMinZ = minZ - 1;
               int breakMaxZ = maxZ + 1;
               MutableBlockPos pos = new MutableBlockPos();

               for (int x = breakMinX; x <= breakMaxX; x++) {
                  for (int z = breakMinZ; z <= breakMaxZ; z++) {
                     pos.set(x, y, z);
                     BlockState bs = level.getBlockState(pos);
                     if (this.canSmashBlock(level, pos, bs) && !bs.hasBlockEntity()) {
                        level.destroyBlock(pos, false, this);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isSupportedBySolidUnderfoot() {
      Level level = this.level();
      AABB bb = this.getBoundingBox();
      double y0 = bb.minY - 0.05;
      double[] xs = new double[]{bb.minX + 0.2, (bb.minX + bb.maxX) * 0.5, bb.maxX - 0.2};
      double[] zs = new double[]{bb.minZ + 0.2, (bb.minZ + bb.maxZ) * 0.5, bb.maxZ - 0.2};

      for (double x : xs) {
         for (double z : zs) {
            for (int down = 0; down <= 2; down++) {
               BlockPos p = BlockPos.containing(x, y0 - (double)down, z);
               BlockState bs = level.getBlockState(p);
               if (!bs.getCollisionShape(level, p).isEmpty()) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public void travel(Vec3 travelVec) {
      if (this.isEffectiveAi() && this.isInWater()) {
         boolean supported = this.isSupportedBySolidUnderfoot();
         if (supported) {
            float speed = (float)this.getAttributeValue(Attributes.MOVEMENT_SPEED);
            this.setSpeed(speed);
            this.moveRelative(this.getSpeed(), travelVec);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.91, 0.98, 0.91));
         } else {
            super.travel(travelVec);
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(dm.multiply(0.5, 1.0, 0.5));
         }
      } else {
         super.travel(travelVec);
      }
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 900.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 42.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 128.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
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
      int seq = (Integer)this.entityData.get(SLAM_SEQ);
      if (seq != this.lastSlamSeqSeen) {
         this.lastSlamSeqSeen = seq;
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("slamm"));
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

   public void die(DamageSource source) {
      if (!this.isAllowedDamageSource(source)) {
         this.allowRealDeath = false;
         this.setHealth(this.getMaxHealth());
         this.deathTime = 0;
         this.invulnerableTime = 40;
         this.clearFire();
      } else {
         if (!this.level().isClientSide && !this.probeBanTriggeredOnDeath && this.level() instanceof ServerLevel sl) {
            this.probeBanTriggeredOnDeath = true;
            ProbeBanHandler.setTimedProbeBan(sl, true, 30.0);
         }

         this.allowRealDeath = true;
         super.die(source);
      }
   }

   protected void tickDeath() {
      if (this.allowRealDeath) {
         super.tickDeath();
      } else {
         this.setHealth(this.getMaxHealth());
         this.deathTime = 0;
         this.invulnerableTime = 40;
         this.clearFire();
      }
   }

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 10, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 10, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
