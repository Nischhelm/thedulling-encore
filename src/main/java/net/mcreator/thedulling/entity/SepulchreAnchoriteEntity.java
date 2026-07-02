package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.AnchoriteAttack;
import net.mcreator.thedulling.AnchoriteCrushLineAttack;
import net.mcreator.thedulling.AnchoriteHexBeamAttack;
import net.mcreator.thedulling.AnchoriteTripleCollapseAttack;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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

public class SepulchreAnchoriteEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SepulchreAnchoriteEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SepulchreAnchoriteEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SepulchreAnchoriteEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(SepulchreAnchoriteEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> IDLE_ANIMATION = SynchedEntityData.defineId(SepulchreAnchoriteEntity.class, EntityDataSerializers.STRING);
   private static final int AWAKE_TIMEOUT_TICKS = 200;
   private static final float FROZEN_REGEN_PER_TICK = 5.0F;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean playedAttackAnimation;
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
   String prevAnim = "empty";

   public SepulchreAnchoriteEntity(SpawnEntity packet, Level world) {
      this((EntityType<SepulchreAnchoriteEntity>)ThedullingModEntities.SEPULCHRE_ANCHORITE.get(), world);
   }

   public SepulchreAnchoriteEntity(EntityType<SepulchreAnchoriteEntity> type, Level world) {
      super(type, world);
      this.xpReward = 500;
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
      this.entityData.define(TEXTURE, "sepulcher1");
      this.entityData.define(AWAKE, false);
      this.entityData.define(IDLE_ANIMATION, "idle");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isSepulchreAnchoriteAwake() {
      return (Boolean)this.entityData.get(AWAKE);
   }

   private void setSepulchreAnchoriteAwake(boolean awake) {
      if (this.isSepulchreAnchoriteAwake() != awake) {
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

   private void playLowWardenSound() {
      if (this.level() instanceof ServerLevel level) {
         float var3 = 0.55F + this.getRandom().nextFloat() * 0.1F;
         level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_AMBIENT, SoundSource.HOSTILE, 1.5F, var3);
      }
   }

   public void setAnchoriteIdleAnimation(String animation) {
      this.entityData.set(IDLE_ANIMATION, animation != null && !animation.isEmpty() ? animation : "idle");
   }

   public void resetAnchoriteIdleAnimation() {
      this.entityData.set(IDLE_ANIMATION, "idle");
   }

   public String getAnchoriteIdleAnimation() {
      return (String)this.entityData.get(IDLE_ANIMATION);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new SepulchreAnchoriteEntity.SepulchreAnchoriteBossGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (!super.canUse()) {
               return false;
            } else {
               LivingEntity attacker = this.mob.getLastHurtByMob();
               if (attacker != null && !SepulchreAnchoriteEntity.this.isValidAnchoriteTarget(attacker)) {
                  this.mob.setLastHurtByMob(null);
                  this.mob.setTarget(null);
                  return false;
               } else {
                  return true;
               }
            }
         }
      });
      this.targetSelector
         .addGoal(
            2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, entity -> entity != null && this.isValidAnchoriteTarget(entity))
         );
   }

   private boolean isValidAnchoriteTarget(LivingEntity entity) {
      if (entity == null || entity == this) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (entity.getType() == this.getType()) {
         return false;
      } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
         return false;
      } else {
         if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return false;
         }

         return entity.getAttributes() != null
               && ThedullingModAttributes.DULL != null
               && ThedullingModAttributes.DULL.get() != null
               && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      }
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "anchorite"));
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
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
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
      compound.putBoolean("SepulchreAnchoriteAwake", this.isSepulchreAnchoriteAwake());
      compound.putInt("AwakeTimeout", this.awakeTimeout);
      compound.putBoolean("AnchoriteOriginLocked", this.originLocked);
      compound.putDouble("AnchoriteOriginX", this.originX);
      compound.putDouble("AnchoriteOriginY", this.originY);
      compound.putDouble("AnchoriteOriginZ", this.originZ);
      compound.putFloat("AnchoriteOriginYRot", this.originYRot);
      compound.putFloat("AnchoriteOriginXRot", this.originXRot);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("SepulchreAnchoriteAwake")) {
         this.entityData.set(AWAKE, compound.getBoolean("SepulchreAnchoriteAwake"));
      }

      if (compound.contains("AwakeTimeout")) {
         this.awakeTimeout = compound.getInt("AwakeTimeout");
      }

      if (compound.contains("AnchoriteOriginLocked")) {
         this.originLocked = compound.getBoolean("AnchoriteOriginLocked");
      }

      if (compound.contains("AnchoriteOriginX")) {
         this.originX = compound.getDouble("AnchoriteOriginX");
      }

      if (compound.contains("AnchoriteOriginY")) {
         this.originY = compound.getDouble("AnchoriteOriginY");
      }

      if (compound.contains("AnchoriteOriginZ")) {
         this.originZ = compound.getDouble("AnchoriteOriginZ");
      }

      if (compound.contains("AnchoriteOriginYRot")) {
         this.originYRot = compound.getFloat("AnchoriteOriginYRot");
      }

      if (compound.contains("AnchoriteOriginXRot")) {
         this.originXRot = compound.getFloat("AnchoriteOriginXRot");
      }

      this.bossInfo.setVisible(this.isSepulchreAnchoriteAwake());
      this.resetAnchoriteIdleAnimation();
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         this.updateAnchoriteState();
         this.updateFrozenBehavior();
         this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
      }
   }

   private void updateAnchoriteState() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         this.setSepulchreAnchoriteAwake(true);
         this.awakeTimeout = 200;
      } else {
         if (this.isSepulchreAnchoriteAwake()) {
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
      if (this.isSepulchreAnchoriteAwake()) {
         this.setNoGravity(false);
      } else {
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.setSprinting(false);
         this.setNoGravity(true);
         this.resetAnchoriteIdleAnimation();
         if (this.getHealth() < this.getMaxHealth()) {
            this.heal(5.0F);
         }
      }
   }

   private void refreezeAndReturnToOrigin() {
      this.setTarget(null);
      this.getNavigation().stop();
      this.setDeltaMovement(Vec3.ZERO);
      this.setSprinting(false);
      this.swinging = false;
      this.playedAttackAnimation = false;
      this.animationprocedure = "empty";
      this.setAnimation("undefined");
      this.resetAnchoriteIdleAnimation();
      if (this.originLocked) {
         this.teleportTo(this.originX, this.originY, this.originZ);
         this.setYRot(this.originYRot);
         this.setXRot(this.originXRot);
         this.yBodyRot = this.originYRot;
         this.yHeadRot = this.originYRot;
      }

      this.setSepulchreAnchoriteAwake(false);
      this.bossInfo.setVisible(false);
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossInfo.addPlayer(player);
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      this.bossInfo.removePlayer(player);
      super.stopSeenByPlayer(player);
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 180.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (!this.isSepulchreAnchoriteAwake()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("idlefrozen"));
         } else {
            return !event.isMoving() && !(this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-6)
               ? event.setAndContinue(RawAnimation.begin().thenLoop(this.getAnchoriteIdleAnimation()))
               : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         }
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      boolean swingActive = this.getAttackAnim(event.getPartialTick()) > 0.0F;
      if (swingActive && !this.swinging) {
         this.swinging = true;
         this.playedAttackAnimation = false;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && !this.playedAttackAnimation && event.getController().getAnimationState() == State.STOPPED) {
         this.playedAttackAnimation = true;
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
      } else {
         if (this.swinging && this.lastSwing + 25L <= this.level().getGameTime()) {
            this.swinging = false;
            this.playedAttackAnimation = false;
         }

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

   private static class SepulchreAnchoriteBossGoal extends Goal {
      private static final int ATTACK_NONE = 0;
      private static final int ATTACK_CRUSH_LINE = 1;
      private static final int ATTACK_TRIPLE_COLLAPSE = 2;
      private static final int ATTACK_HEX_BEAM = 3;
      private final SepulchreAnchoriteEntity mob;
      private int attackCooldown = 20;
      private int currentAttackId = 0;
      private int lastAttackId = 0;
      private int attackTick = 0;
      private AnchoriteAttack currentAttack = null;

      SepulchreAnchoriteBossGoal(SepulchreAnchoriteEntity mob) {
         this.mob = mob;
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
         this.mob.setSepulchreAnchoriteAwake(true);
         this.mob.awakeTimeout = 200;
      }

      public void stop() {
         this.mob.getNavigation().stop();
         this.mob.resetAnchoriteIdleAnimation();
         if (this.currentAttack != null) {
            this.currentAttack.stop(this.mob);
         }

         this.currentAttack = null;
         this.currentAttackId = 0;
         this.attackTick = 0;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.setSepulchreAnchoriteAwake(true);
            this.mob.awakeTimeout = 200;
            if (this.currentAttack != null) {
               this.tickCurrentAttack(target);
            } else {
               this.updateMovement(target);
               this.faceTargetSmoothly(target, 6.0F);
               if (this.attackCooldown > 0) {
                  this.attackCooldown--;
               } else {
                  this.startRandomAttack(target);
               }
            }
         }
      }

      private void updateMovement(LivingEntity target) {
         double dx = target.getX() - this.mob.getX();
         double dz = target.getZ() - this.mob.getZ();
         double horizontalDistSqr = dx * dx + dz * dz;
         if (horizontalDistSqr > 16.0) {
            this.mob.getNavigation().moveTo(target, 1.0);
         } else {
            this.mob.getNavigation().stop();
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
         }
      }

      private void startRandomAttack(LivingEntity target) {
         List<Integer> choices = new ArrayList<>();
         choices.add(1);
         choices.add(2);
         choices.add(3);
         if (this.lastAttackId != 0 && choices.size() > 1) {
            choices.remove(Integer.valueOf(this.lastAttackId));
         }

         int chosen = choices.get(this.mob.getRandom().nextInt(choices.size()));
         this.currentAttackId = chosen;
         this.lastAttackId = chosen;
         this.attackTick = 0;
         if (chosen == 1) {
            this.currentAttack = new AnchoriteCrushLineAttack();
         } else if (chosen == 2) {
            this.currentAttack = new AnchoriteTripleCollapseAttack();
         } else {
            this.currentAttack = new AnchoriteHexBeamAttack();
         }

         this.currentAttack.start(this.mob, target);
      }

      private void tickCurrentAttack(LivingEntity target) {
         this.attackTick++;
         this.mob.getNavigation().stop();
         this.currentAttack.tick(this.mob, target, this.attackTick);
         if (this.attackTick >= this.currentAttack.getDurationTicks()) {
            this.currentAttack.stop(this.mob);
            this.currentAttack = null;
            this.currentAttackId = 0;
            this.attackTick = 0;
            this.attackCooldown = 15 + this.mob.getRandom().nextInt(11);
         }
      }

      private void faceTargetSmoothly(LivingEntity target, float maxTurnDegrees) {
         double dx = target.getX() - this.mob.getX();
         double dz = target.getZ() - this.mob.getZ();
         if (!(dx * dx + dz * dz < 1.0E-6)) {
            float wantedYaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            float newYaw = Mth.rotateIfNecessary(this.mob.getYRot(), wantedYaw, maxTurnDegrees);
            this.mob.setYRot(newYaw);
            this.mob.yBodyRot = newYaw;
            this.mob.yHeadRot = newYaw;
         }
      }
   }
}
