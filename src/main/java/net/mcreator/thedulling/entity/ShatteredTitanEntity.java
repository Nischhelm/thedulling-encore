package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.event.IceSpikeScheduler;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.BoulderthrowProcedure;
import net.mcreator.thedulling.procedures.LeapandslamProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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

public class ShatteredTitanEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ShatteredTitanEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ShatteredTitanEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ShatteredTitanEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(ShatteredTitanEntity.class, EntityDataSerializers.BOOLEAN);
   public static final int MELEE_SWING_DURATION = 68;
   private static final int AWAKE_TIMEOUT_TICKS = 200;
   private static final float FROZEN_REGEN_PER_TICK = 5.0F;
   private static final String NORMAL_TEXTURE = "shatteredtitan2";
   private static final String CRACKED_TEXTURE = "shatteredtitancracked";
   private static final int PHASE_TWO_MINION_COOLDOWN = 80;
   private static final int MAX_LIVING_MINIONS = 2;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private final ServerBossEvent bossInfo = new ServerBossEvent(this.getDisplayName(), BossBarColor.WHITE, BossBarOverlay.NOTCHED_6);
   private boolean originLocked = false;
   private double originX;
   private double originY;
   private double originZ;
   private float originYRot;
   private float originXRot;
   private int awakeTimeout = 0;
   private boolean phaseTwoActive = false;
   private int minionSpawnCooldown = 80;
   private final List<UUID> summonedConstructs = new ArrayList<>();
   String prevAnim = "empty";

   public ShatteredTitanEntity(SpawnEntity packet, Level world) {
      this((EntityType<ShatteredTitanEntity>)ThedullingModEntities.SHATTERED_TITAN.get(), world);
   }

   public ShatteredTitanEntity(EntityType<ShatteredTitanEntity> type, Level world) {
      super(type, world);
      this.xpReward = 1800;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
      this.setPersistenceRequired();
      this.bossInfo.setVisible(false);
      this.bossInfo.setDarkenScreen(false);
      this.bossInfo.setCreateWorldFog(false);
      this.bossInfo.setPlayBossMusic(false);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "shatteredtitan2");
      this.entityData.define(AWAKE, false);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isShatteredTitanAwake() {
      return (Boolean)this.entityData.get(AWAKE);
   }

   private void setShatteredTitanAwake(boolean awake) {
      if (this.isShatteredTitanAwake() != awake) {
         if (awake && !this.originLocked) {
            this.lockOriginAtCurrentPosition();
         }

         this.entityData.set(AWAKE, awake);
         this.bossInfo.setVisible(awake);
         if (awake && !this.level().isClientSide) {
            this.playLowWardenSound();
         }
      }
   }

   private void lockOriginAtCurrentPosition() {
      this.originLocked = true;
      this.originX = this.getX();
      this.originY = this.getY();
      this.originZ = this.getZ();
      this.originYRot = this.getYRot();
      this.originXRot = this.getXRot();
   }

   private boolean isInPhaseTwoHealthRange() {
      return this.getHealth() <= this.getMaxHealth() * 0.5F;
   }

   private int getAttackCooldownTicks() {
      return this.phaseTwoActive ? 20 : 30;
   }

   private void playLowWardenSound() {
      if (this.level() instanceof ServerLevel level) {
         float var3 = 0.55F + this.getRandom().nextFloat() * 0.1F;
         level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_AMBIENT, SoundSource.HOSTILE, 1.5F, var3);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new ShatteredTitanEntity.ShatteredTitanBossGoal(this, 1.05));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, true));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.iron_golem.step")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.glass.hit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.glass.break"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FREEZE)) {
         return false;
      } else if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return source.is(DamageTypes.EXPLOSION) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("ShatteredTitanAwake", this.isShatteredTitanAwake());
      compound.putInt("AwakeTimeout", this.awakeTimeout);
      compound.putBoolean("TitanOriginLocked", this.originLocked);
      compound.putDouble("TitanOriginX", this.originX);
      compound.putDouble("TitanOriginY", this.originY);
      compound.putDouble("TitanOriginZ", this.originZ);
      compound.putFloat("TitanOriginYRot", this.originYRot);
      compound.putFloat("TitanOriginXRot", this.originXRot);
      compound.putBoolean("PhaseTwoActive", this.phaseTwoActive);
      compound.putInt("MinionSpawnCooldown", this.minionSpawnCooldown);
      ListTag minionList = new ListTag();

      for (UUID uuid : this.summonedConstructs) {
         CompoundTag uuidTag = new CompoundTag();
         uuidTag.putUUID("UUID", uuid);
         minionList.add(uuidTag);
      }

      compound.put("SummonedConstructs", minionList);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("ShatteredTitanAwake")) {
         this.entityData.set(AWAKE, compound.getBoolean("ShatteredTitanAwake"));
      }

      if (compound.contains("AwakeTimeout")) {
         this.awakeTimeout = compound.getInt("AwakeTimeout");
      }

      if (compound.contains("TitanOriginLocked")) {
         this.originLocked = compound.getBoolean("TitanOriginLocked");
      }

      if (compound.contains("TitanOriginX")) {
         this.originX = compound.getDouble("TitanOriginX");
      }

      if (compound.contains("TitanOriginY")) {
         this.originY = compound.getDouble("TitanOriginY");
      }

      if (compound.contains("TitanOriginZ")) {
         this.originZ = compound.getDouble("TitanOriginZ");
      }

      if (compound.contains("TitanOriginYRot")) {
         this.originYRot = compound.getFloat("TitanOriginYRot");
      }

      if (compound.contains("TitanOriginXRot")) {
         this.originXRot = compound.getFloat("TitanOriginXRot");
      }

      if (compound.contains("PhaseTwoActive")) {
         this.phaseTwoActive = compound.getBoolean("PhaseTwoActive");
      }

      if (compound.contains("MinionSpawnCooldown")) {
         this.minionSpawnCooldown = compound.getInt("MinionSpawnCooldown");
      }

      this.summonedConstructs.clear();
      if (compound.contains("SummonedConstructs")) {
         ListTag minionList = compound.getList("SummonedConstructs", 10);

         for (int i = 0; i < minionList.size(); i++) {
            CompoundTag uuidTag = minionList.getCompound(i);
            if (uuidTag.hasUUID("UUID")) {
               this.summonedConstructs.add(uuidTag.getUUID("UUID"));
            }
         }
      }

      this.bossInfo.setVisible(this.isShatteredTitanAwake());
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         this.clearPowderSnowInsideHitbox();
         this.updateTitanState();
         this.updateFrozenBehavior();
         this.updatePhaseTwoState();
         this.updatePhaseTwoMinionSpawning();
      }
   }

   private void updateTitanState() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         this.setShatteredTitanAwake(true);
         this.awakeTimeout = 200;
      } else {
         if (this.isShatteredTitanAwake()) {
            if (this.awakeTimeout > 0) {
               this.awakeTimeout--;
            }

            if (this.awakeTimeout <= 0) {
               this.refreezeAndReturnToOrigin();
            }
         }
      }
   }

   private void updateFrozenBehavior() {
      if (this.isShatteredTitanAwake()) {
         this.setNoGravity(false);
      } else {
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.setSprinting(false);
         this.setNoGravity(true);
         if (this.getHealth() < this.getMaxHealth()) {
            this.heal(5.0F);
         }
      }
   }

   private void updatePhaseTwoState() {
      boolean shouldBePhaseTwo = this.isInPhaseTwoHealthRange();
      if (shouldBePhaseTwo && !this.phaseTwoActive) {
         this.phaseTwoActive = true;
         this.setTexture("shatteredtitancracked");
         this.playPhaseTwoTransitionEffects();
      } else {
         if (!shouldBePhaseTwo && this.phaseTwoActive) {
            this.phaseTwoActive = false;
            this.setTexture("shatteredtitan2");
            this.minionSpawnCooldown = 80;
         }
      }
   }

   private void playPhaseTwoTransitionEffects() {
      if (this.level() instanceof ServerLevel level) {
         level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
         level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(0.6), this.getZ(), 16, 0.8, 0.8, 0.8, 0.04);
      }
   }

   private void updatePhaseTwoMinionSpawning() {
      if (this.phaseTwoActive && this.isShatteredTitanAwake()) {
         if (this.level() instanceof ServerLevel level) {
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
               this.cleanSummonedConstructList(level);
               if (this.getLivingSummonedConstructCount(level) < 2) {
                  if (this.minionSpawnCooldown > 0) {
                     this.minionSpawnCooldown--;
                  } else {
                     if (this.trySpawnShatteredConstructMinion(level, target)) {
                        this.minionSpawnCooldown = 80;
                     } else {
                        this.minionSpawnCooldown = 10;
                     }
                  }
               }
            }
         }
      }
   }

   private void cleanSummonedConstructList(ServerLevel level) {
      Iterator<UUID> it = this.summonedConstructs.iterator();

      while (it.hasNext()) {
         UUID uuid = it.next();
         if (!(level.getEntity(uuid) instanceof LivingEntity living) || !living.isAlive()) {
            it.remove();
         }
      }
   }

   private int getLivingSummonedConstructCount(ServerLevel level) {
      int count = 0;

      for (UUID uuid : this.summonedConstructs) {
         Entity entity = level.getEntity(uuid);
         if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)entity;
            if (living.isAlive()) {
               count++;
            }
         }
      }

      return count;
   }

   private boolean trySpawnShatteredConstructMinion(ServerLevel level, LivingEntity target) {
      BlockPos spawnPos = this.findNearbyStandableMinionPos(level);
      if (spawnPos == null) {
         return false;
      } else if (((EntityType)ThedullingModEntities.SHATTERED_CONSTRUCT.get()).create(level) instanceof Mob minion) {
         double x = (double)spawnPos.getX() + 0.5;
         double y = (double)spawnPos.getY();
         double z = (double)spawnPos.getZ() + 0.5;
         minion.moveTo(x, y, z, this.getYRot(), 0.0F);
         minion.setTarget(target);
         minion.setPersistenceRequired();
         if (!level.noCollision(minion, minion.getBoundingBox())) {
            return false;
         } else {
            level.addFreshEntity(minion);
            this.summonedConstructs.add(minion.getUUID());
            float pitch = 0.7F + this.getRandom().nextFloat() * 0.1F;
            level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, pitch);
            level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 1.0, z, 18, 0.65, 0.85, 0.65, 0.015);
            return true;
         }
      } else {
         return false;
      }
   }

   private BlockPos findNearbyStandableMinionPos(ServerLevel level) {
      BlockPos base = this.blockPosition();

      for (int attempt = 0; attempt < 24; attempt++) {
         int dx = this.getRandom().nextInt(5) - 2;
         int dz = this.getRandom().nextInt(5) - 2;
         if ((dx != 0 || dz != 0) && dx * dx + dz * dz <= 4) {
            BlockPos start = base.offset(dx, 2, dz);
            BlockPos found = findStandableGroundBelow(level, start);
            if (found != null) {
               return found.above();
            }
         }
      }

      return null;
   }

   private static BlockPos findStandableGroundBelow(ServerLevel level, BlockPos start) {
      int minY = Math.max(level.getMinBuildHeight(), start.getY() - 8);

      for (int y = start.getY(); y >= minY; y--) {
         BlockPos support = new BlockPos(start.getX(), y, start.getZ());
         BlockPos feet = support.above();
         BlockPos head = feet.above();
         if (!level.hasChunkAt(support)) {
            return null;
         }

         BlockState supportState = level.getBlockState(support);
         if (!supportState.isAir() && supportState.isCollisionShapeFullBlock(level, support)) {
            BlockState feetState = level.getBlockState(feet);
            BlockState headState = level.getBlockState(head);
            if (feetState.getCollisionShape(level, feet).isEmpty() && headState.getCollisionShape(level, head).isEmpty()) {
               return support;
            }
         }
      }

      return null;
   }

   private void refreezeAndReturnToOrigin() {
      this.setTarget(null);
      this.getNavigation().stop();
      this.setDeltaMovement(Vec3.ZERO);
      this.setSprinting(false);
      this.swinging = false;
      this.animationprocedure = "empty";
      this.setAnimation("undefined");
      if (this.originLocked) {
         this.teleportTo(this.originX, this.originY, this.originZ);
         this.setYRot(this.originYRot);
         this.setXRot(this.originXRot);
         this.yBodyRot = this.originYRot;
         this.yHeadRot = this.originYRot;
      }

      this.setShatteredTitanAwake(false);
      this.bossInfo.setVisible(false);
   }

   private void clearPowderSnowInsideHitbox() {
      if (this.level() instanceof ServerLevel level) {
         AABB box = this.getBoundingBox().inflate(0.05);
         int minX = Mth.floor(box.minX);
         int minY = Mth.floor(box.minY);
         int minZ = Mth.floor(box.minZ);
         int maxX = Mth.floor(box.maxX);
         int maxY = Mth.floor(box.maxY);
         int maxZ = Mth.floor(box.maxZ);
         boolean clearedAny = false;

         for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            if (level.isInWorldBounds(pos)) {
               BlockState state = level.getBlockState(pos);
               if (state.is(Blocks.POWDER_SNOW)) {
                  level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                  clearedAny = true;
               }
            }
         }

         if (clearedAny) {
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(0.5), this.getZ(), 1, 0.15, 0.15, 0.15, 0.0);
         }
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public boolean isPushable() {
      return false;
   }

   protected void doPush(Entity entity) {
   }

   public void push(Entity entity) {
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public int getMaxHeadYRot() {
      return 20;
   }

   public int getMaxHeadXRot() {
      return 20;
   }

   public int getHeadRotSpeed() {
      return 4;
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossInfo.addPlayer(player);
      this.bossInfo.setVisible(this.isShatteredTitanAwake());
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      super.stopSeenByPlayer(player);
      this.bossInfo.removePlayer(player);
   }

   public void customServerAiStep() {
      super.customServerAiStep();
      this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
      this.bossInfo.setVisible(this.isShatteredTitanAwake());
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 200.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (this.isShatteredTitanAwake()) {
            return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
               ? event.setAndContinue(RawAnimation.begin().thenLoop("idleawake"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         } else {
            return event.setAndContinue(RawAnimation.begin().thenLoop("idlefrozen"));
         }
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

      if (this.swinging && this.lastSwing + 68L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("standingslamattack"));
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

   private static class ShatteredTitanBossGoal extends Goal {
      private static final int ATTACK_NONE = 0;
      private static final int ATTACK_ICE_SPIKE_ROWS = 1;
      private static final int ATTACK_BOULDER_THROW = 2;
      private static final int ATTACK_LEAP_SLAM = 3;
      private final ShatteredTitanEntity mob;
      private final double speedModifier;
      private int attackCooldown = 30;
      private int attackTicks = 0;
      private int attackDuration = 0;
      private int currentAttack = 0;
      private int lastAttack = 0;
      private boolean impactDone = false;
      private double lastTargetX;
      private double lastTargetY;
      private double lastTargetZ;

      ShatteredTitanBossGoal(ShatteredTitanEntity mob, double speedModifier) {
         this.mob = mob;
         this.speedModifier = speedModifier;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.mob.setShatteredTitanAwake(true);
         this.mob.awakeTimeout = 200;
      }

      public void stop() {
         this.mob.getNavigation().stop();
         this.attackTicks = 0;
         this.attackDuration = 0;
         this.currentAttack = 0;
         this.impactDone = false;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.setShatteredTitanAwake(true);
            this.mob.awakeTimeout = 200;
            this.lastTargetX = target.getX();
            this.lastTargetY = target.getBoundingBox().minY;
            this.lastTargetZ = target.getZ();
            this.faceTargetSmoothly(target, 4.0F);
            if (this.attackTicks > 0) {
               this.tickCurrentAttack(target);
            } else {
               this.updateMovement(target);
               int wantedCooldown = this.mob.getAttackCooldownTicks();
               if (this.attackCooldown > wantedCooldown) {
                  this.attackCooldown = wantedCooldown;
               }

               if (this.attackCooldown > 0) {
                  if (this.attackCooldown == 2) {
                     this.mob.playLowWardenSound();
                  }

                  this.attackCooldown--;
               } else {
                  this.startRandomAttack(target);
               }
            }
         }
      }

      private void updateMovement(LivingEntity target) {
         double distanceSqr = this.mob.distanceToSqr(target);
         if (distanceSqr > 16.0) {
            this.mob.getNavigation().moveTo(target, this.speedModifier);
         } else {
            this.mob.getNavigation().stop();
            this.freezeHorizontalMovement();
         }
      }

      private void startRandomAttack(LivingEntity target) {
         int chosen = this.chooseAttack();
         this.currentAttack = chosen;
         this.lastAttack = chosen;
         this.impactDone = false;
         this.mob.getNavigation().stop();
         this.freezeHorizontalMovement();
         this.faceTargetSmoothly(target, 5.0F);
         if (chosen == 1) {
            this.attackDuration = 68;
            this.attackTicks = this.attackDuration;
            this.mob.swing(InteractionHand.MAIN_HAND, true);
         } else if (chosen == 2) {
            this.attackDuration = 35;
            this.attackTicks = this.attackDuration;
            BoulderthrowProcedure.execute(this.mob);
         } else if (chosen == 3) {
            this.attackDuration = 40;
            this.attackTicks = this.attackDuration;
            LeapandslamProcedure.execute(this.mob);
         }
      }

      private int chooseAttack() {
         List<Integer> choices = new ArrayList<>();
         choices.add(1);
         choices.add(2);
         choices.add(3);
         if (this.lastAttack != 0) {
            choices.remove(Integer.valueOf(this.lastAttack));
         }

         return choices.get(this.mob.getRandom().nextInt(choices.size()));
      }

      private void tickCurrentAttack(LivingEntity target) {
         this.mob.getNavigation().stop();
         this.freezeHorizontalMovement();
         this.faceTargetSmoothly(target, 3.0F);
         int elapsed = this.attackDuration - this.attackTicks;
         if (!this.impactDone) {
            if (this.currentAttack == 1 && elapsed >= 36) {
               this.impactDone = true;
               this.fireTripleIceSpikeRows(target);
            } else if (this.currentAttack == 2 && elapsed >= 19) {
               this.impactDone = true;
               this.throwIceBoulder(target);
            } else if (this.currentAttack == 3 && elapsed >= 29) {
               this.impactDone = true;
               this.fireIceSpikeRings();
            }
         }

         this.attackTicks--;
         if (this.attackTicks <= 0) {
            this.currentAttack = 0;
            this.attackDuration = 0;
            this.attackCooldown = this.mob.getAttackCooldownTicks();
            this.impactDone = false;
         }
      }

      private void faceTargetSmoothly(LivingEntity target, float maxDegreesPerTick) {
         double dx = target.getX() - this.mob.getX();
         double dz = target.getZ() - this.mob.getZ();
         if (!(Math.abs(dx) < 1.0E-4) || !(Math.abs(dz) < 1.0E-4)) {
            float desiredYaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            float newYaw = Mth.approachDegrees(this.mob.getYRot(), desiredYaw, maxDegreesPerTick);
            this.mob.setYRot(newYaw);
            this.mob.yBodyRot = Mth.approachDegrees(this.mob.yBodyRot, newYaw, maxDegreesPerTick);
            this.mob.yHeadRot = Mth.approachDegrees(this.mob.yHeadRot, desiredYaw, maxDegreesPerTick * 1.25F);
         }
      }

      private void freezeHorizontalMovement() {
         Vec3 motion = this.mob.getDeltaMovement();
         this.mob.setDeltaMovement(0.0, motion.y, 0.0);
         this.mob.setSprinting(false);
      }

      private void playSpikeBurstEffects(ServerLevel level) {
         level.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.8F);
         level.sendParticles(ParticleTypes.EXPLOSION, this.mob.getX(), this.mob.getY(0.6), this.mob.getZ(), 8, 0.35, 0.3, 0.35, 0.02);
      }

      private void fireTripleIceSpikeRows(LivingEntity target) {
         if (this.mob.level() instanceof ServerLevel level) {
            this.playSpikeBurstEffects(level);
            double var26 = this.lastTargetX - this.mob.getX();
            double dz = this.lastTargetZ - this.mob.getZ();
            double len = Math.sqrt(var26 * var26 + dz * dz);
            if (len < 1.0E-4) {
               Vec3 look = this.mob.getLookAngle();
               var26 = look.x;
               dz = look.z;
               len = Math.sqrt(var26 * var26 + dz * dz);
               if (len < 1.0E-4) {
                  return;
               }
            }

            double dirX = var26 / len;
            double dirZ = dz / len;
            double sideX = -dirZ;
            double sideZ = dirX;
            double searchStartY = Math.max(this.mob.getBoundingBox().maxY + 2.0, this.lastTargetY + 2.0);

            for (int i = 0; i < 12; i++) {
               double dist = (double)i + 1.0;
               double centerX = this.mob.getX() + dirX * dist;
               double centerZ = this.mob.getZ() + dirZ * dist;
               this.queueSpikeIfValid(level, centerX, centerZ, searchStartY, i * 5, false);
               this.queueSpikeIfValid(level, centerX + sideX, centerZ + sideZ, searchStartY, i * 5 + 2, false);
               this.queueSpikeIfValid(level, centerX - sideX, centerZ - sideZ, searchStartY, i * 5 + 2, false);
            }
         }
      }

      private void throwIceBoulder(LivingEntity target) {
         if (this.mob.level() instanceof ServerLevel level) {
            Vec3 var12 = this.mob.getLookAngle();
            Vec3 spawn = this.mob.position().add(var12.x * 2.2, (double)this.mob.getBbHeight() * 0.55, var12.z * 2.2);
            IceBoulderEntity boulder = new IceBoulderEntity((EntityType<? extends IceBoulderEntity>)ThedullingModEntities.ICE_BOULDER.get(), level);
            boulder.setOwner(this.mob);
            boulder.moveTo(spawn.x, spawn.y, spawn.z, this.mob.getYRot(), this.mob.getXRot());
            Vec3 targetPos = target.getEyePosition().add(0.0, -0.25, 0.0);
            Vec3 aim = targetPos.subtract(spawn);
            double horizontalDistance = Math.sqrt(aim.x * aim.x + aim.z * aim.z);
            double gravityCompensation = Mth.clamp(horizontalDistance * 0.045, 0.15, 0.85);
            boulder.shoot(aim.x, aim.y + gravityCompensation, aim.z, 0.9F, 0.35F);
            level.addFreshEntity(boulder);
         }
      }

      private void fireIceSpikeRings() {
         if (this.mob.level() instanceof ServerLevel level) {
            SoundEvent impact = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "impact"));
            if (impact != null) {
               level.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), impact, SoundSource.HOSTILE, 2.0F, 1.0F);
            }

            this.playSpikeBurstEffects(level);
            this.queueSpikeRing(level, 1.5, 8, 0);
            this.queueSpikeRing(level, 2.5, 12, 5);
            this.queueSpikeRing(level, 3.5, 16, 10);
         }
      }

      private void queueSpikeRing(ServerLevel level, double radius, int spikeCount, int baseDelay) {
         double searchStartY = this.mob.getBoundingBox().maxY + 3.0;
         List<Double> angles = new ArrayList<>();
         addUniqueAngle(angles, 0.0);
         addUniqueAngle(angles, Math.PI / 2);
         addUniqueAngle(angles, Math.PI);
         addUniqueAngle(angles, Math.PI * 3.0 / 2.0);

         for (int i = 0; i < spikeCount; i++) {
            double angle = (Math.PI * 2) * (double)i / (double)spikeCount;
            addUniqueAngle(angles, angle);
         }

         for (int i = 0; i < angles.size(); i++) {
            double angle = angles.get(i);
            double x = this.mob.getX() + Math.cos(angle) * radius;
            double z = this.mob.getZ() + Math.sin(angle) * radius;
            int group = i / 4;
            int delay = baseDelay + group * 2;
            this.queueSpikeIfValid(level, x, z, searchStartY, delay, false);
         }
      }

      private static void addUniqueAngle(List<Double> angles, double angle) {
         double normalized = normalizeAngle(angle);

         for (double existing : angles) {
            if (Math.abs(normalizeAngle(existing) - normalized) < 1.0E-4) {
               return;
            }
         }

         angles.add(normalized);
      }

      private static double normalizeAngle(double angle) {
         double full = Math.PI * 2;
         angle %= full;
         if (angle < 0.0) {
            angle += full;
         }

         return angle;
      }

      private void queueSpikeIfValid(ServerLevel level, double x, double z, double searchStartY, int delay, boolean protectPlayerAllies) {
         Integer groundY = findGroundYBelow(level, x, z, searchStartY);
         if (groundY != null) {
            BlockPos supportPos = BlockPos.containing(x, (double)groundY.intValue(), z);
            if (isValidSpikeSupport(level, supportPos)) {
               IceSpikeScheduler.queue(level, x, groundY, z, this.mob, delay, protectPlayerAllies);
            }
         }
      }

      private static Integer findGroundYBelow(ServerLevel level, double x, double z, double startY) {
         int bx = Mth.floor(x);
         int bz = Mth.floor(z);
         int yStart = Mth.floor(startY);
         int minY = level.getMinBuildHeight();

         for (int y = yStart; y >= minY; y--) {
            BlockPos pos = new BlockPos(bx, y, bz);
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

      private static boolean isValidSpikeSupport(ServerLevel level, BlockPos supportPos) {
         BlockState supportState = level.getBlockState(supportPos);
         if (!supportState.isAir() && supportState.isCollisionShapeFullBlock(level, supportPos)) {
            BlockPos above = supportPos.above();
            BlockState aboveState = level.getBlockState(above);
            return aboveState.getCollisionShape(level, above).isEmpty();
         } else {
            return false;
         }
      }
   }
}
