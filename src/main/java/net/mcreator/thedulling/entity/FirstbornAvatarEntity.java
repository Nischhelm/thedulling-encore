package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.FirstbornBossSequenceManager;
import net.mcreator.thedulling.FirstbornPhaseManager;
import net.mcreator.thedulling.FirstbornVortexTendrilManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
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

public class FirstbornAvatarEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Boolean> FLYING_COMBAT = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> PERFORMING_ATTACK = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<String> IDLE_ANIM = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> CURRENT_ATTACK = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ATTACK_TICK = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> FIRSTBORN_PHASE = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> VORTEX_RADIUS = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> VORTEX_TARGET_RADIUS = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> VORTEX_RADIUS_STEP = SynchedEntityData.defineId(FirstbornAvatarEntity.class, EntityDataSerializers.FLOAT);
   public static final int FIRSTBORN_ATTACK_NONE = 0;
   public static final int FIRSTBORN_ATTACK_DEVOUR_TENDRILS = 1;
   public static final int FIRSTBORN_ATTACK_ANCHOR_ORBS = 2;
   public static final int FIRSTBORN_ATTACK_TARGET_FACE_ANCHORS = 3;
   public static final int FIRSTBORN_ATTACK_GROUND_BURST_ANCHORS = 4;
   public static final int FIRSTBORN_ATTACK_TENDRIL_STABS = 5;
   public static final int FIRSTBORN_ATTACK_SOUL_SPREAD = 6;
   public static final int FIRSTBORN_ATTACK_PHASE_2_NULLIFIER_RAIN = 20;
   public static final int FIRSTBORN_ATTACK_PHASE_2_SPIRAL_ORB_STREAM = 21;
   public static final int FIRSTBORN_ATTACK_PHASE_2_VORTEX_SUMMON = 22;
   public static final int FIRSTBORN_ATTACK_PHASE_2_HYPERNOVA_CORES = 23;
   public static final int FIRSTBORN_ATTACK_PHASE_2_PLACEHOLDER = 20;
   public static final int FIRSTBORN_ATTACK_PHASE_3_UNIVERSE_BEAM_HIDE = 30;
   public static final int FIRSTBORN_ATTACK_PHASE_3_DARK_LANCE_VOLLEY = 31;
   public static final int FIRSTBORN_ATTACK_PHASE_3_FAST_HYPERNOVA_CORES = 32;
   public static final int FIRSTBORN_ATTACK_PHASE_3_LIGHTNING_ORB_RINGS = 33;
   public static final int FIRSTBORN_ATTACK_PHASE_3_DARK_ENERGY_AIR_STRIKE = 34;
   public static final int FIRSTBORN_ATTACK_PHASE_3_PLACEHOLDER = 30;
   public static final int FIRSTBORN_ATTACK_DEATH_CUTSCENE = 40;
   public static final int FIRSTBORN_PHASE_1 = 1;
   public static final int FIRSTBORN_PHASE_2 = 2;
   public static final int FIRSTBORN_PHASE_3 = 3;
   public static final String IDLE_DEFAULT = "idle";
   public static final String IDLE_CONCEALED = "idleconcealed";
   public static final String IDLE_CASTING = "idlecasting";
   public static final float DEFAULT_VORTEX_RADIUS = 5.0F;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";
   private float vortexRadiusOld = 5.0F;
   public static final double PHASE_1_DEFAULT_TARGET_XZ_RADIUS = 20.0;
   public static final double PHASE_1_DEFAULT_TARGET_Y_OFFSET = 7.0;
   public static final double PHASE_2_DEFAULT_TARGET_XZ_RADIUS = 30.0;
   public static final double PHASE_2_DEFAULT_TARGET_Y_OFFSET = 6.0;
   public static final double PHASE_3_DEFAULT_TARGET_XZ_RADIUS = 32.0;
   public static final double PHASE_3_DEFAULT_TARGET_Y_OFFSET = 7.0;
   public double preferredTargetXZRadius = 20.0;
   public double preferredTargetYOffset = 7.0;
   public double movementMinSpeed = 0.04;
   public double movementMaxSpeed = 0.62;
   public double movementAcceleration = 0.085;
   public double movementDrag = 0.91;
   private boolean forcedRelativeHoverOffset = false;
   private double forcedHoverOffsetX = 0.0;
   private double forcedHoverOffsetY = 16.0;
   private double forcedHoverOffsetZ = 0.0;
   private double hoverOffsetX = 16.0;
   private double hoverOffsetY = 16.0;
   private double hoverOffsetZ = 0.0;
   private int hoverOffsetTicks = 0;
   private boolean forcedWorldHoverPosition = false;
   private double forcedWorldHoverX = 0.0;
   private double forcedWorldHoverY = 0.0;
   private double forcedWorldHoverZ = 0.0;
   private static final double FIRSTBORN_PLAYER_TARGET_SEARCH_HORIZONTAL = 96.0;
   private static final double FIRSTBORN_PLAYER_TARGET_SEARCH_VERTICAL = 128.0;
   private static final int FIRSTBORN_PLAYER_TARGET_SCAN_INTERVAL = 40;
   private static final float MAX_DAMAGE_PER_HIT = 40.0F;
   private static final int PASSIVE_REGEN_INTERVAL_TICKS = 10;
   private static final float PASSIVE_REGEN_AMOUNT = 1.0F;
   private static final double PASSIVE_TOUCH_PURGE_INFLATE = 0.08;
   private static final double BLOCK_DEMOLISH_INFLATE = 0.35;

   public FirstbornAvatarEntity(SpawnEntity packet, Level world) {
      this((EntityType<FirstbornAvatarEntity>)ThedullingModEntities.FIRSTBORN_AVATAR.get(), world);
   }

   public FirstbornAvatarEntity(EntityType<FirstbornAvatarEntity> type, Level world) {
      super(type, world);
      this.xpReward = 10000;
      this.setNoAi(false);
      this.setMaxUpStep(2.0F);
      this.setPersistenceRequired();
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "firstborn7");
      this.entityData.define(FLYING_COMBAT, false);
      this.entityData.define(PERFORMING_ATTACK, false);
      this.entityData.define(IDLE_ANIM, "idleconcealed");
      this.entityData.define(CURRENT_ATTACK, 0);
      this.entityData.define(ATTACK_TICK, 0);
      this.entityData.define(FIRSTBORN_PHASE, 1);
      this.entityData.define(VORTEX_RADIUS, 5.0F);
      this.entityData.define(VORTEX_TARGET_RADIUS, 5.0F);
      this.entityData.define(VORTEX_RADIUS_STEP, 0.0F);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isFlyingCombat() {
      return (Boolean)this.entityData.get(FLYING_COMBAT);
   }

   public void setFlyingCombat(boolean value) {
      this.entityData.set(FLYING_COMBAT, value);
   }

   public boolean isPerformingAttack() {
      return (Boolean)this.entityData.get(PERFORMING_ATTACK);
   }

   public void setPerformingAttack(boolean value) {
      this.entityData.set(PERFORMING_ATTACK, value);
   }

   public String getIdleAnimName() {
      return (String)this.entityData.get(IDLE_ANIM);
   }

   public void setIdleAnimName(String name) {
      if (name != null && !name.isBlank()) {
         this.entityData.set(IDLE_ANIM, name);
      } else {
         this.entityData.set(IDLE_ANIM, "idle");
      }
   }

   public void useDefaultIdleAnim() {
      this.setIdleAnimName("idle");
   }

   public void useConcealedIdleAnim() {
      this.setIdleAnimName("idleconcealed");
   }

   public void useCastingIdleAnim() {
      this.setIdleAnimName("idlecasting");
   }

   public int getCurrentFirstbornAttack() {
      return (Integer)this.entityData.get(CURRENT_ATTACK);
   }

   private void setCurrentFirstbornAttack(int attack) {
      this.entityData.set(CURRENT_ATTACK, attack);
   }

   public int getFirstbornAttackTick() {
      return (Integer)this.entityData.get(ATTACK_TICK);
   }

   public int getFirstbornPhase() {
      return (Integer)this.entityData.get(FIRSTBORN_PHASE);
   }

   public void setFirstbornPhase(int phase) {
      this.entityData.set(FIRSTBORN_PHASE, Math.max(1, phase));
   }

   public boolean isFirstbornPhaseTwoOrLater() {
      return this.getFirstbornPhase() >= 2;
   }

   private void setFirstbornAttackTick(int tick) {
      this.entityData.set(ATTACK_TICK, Math.max(0, tick));
   }

   public void beginManagedFirstbornAttack(int attackId, String idleAnim) {
      this.setPerformingAttack(true);
      this.setCurrentFirstbornAttack(attackId);
      this.setFirstbornAttackTick(0);
      this.setIdleAnimName(idleAnim);
   }

   public void tickManagedFirstbornAttack(int tick) {
      this.setFirstbornAttackTick(tick);
   }

   public void endManagedFirstbornAttack() {
      this.setPerformingAttack(false);
      this.setCurrentFirstbornAttack(0);
      this.setFirstbornAttackTick(0);
      this.useDefaultIdleAnim();
      this.clearRelativeHoverOffset();
      this.clearForcedWorldHoverPosition();
   }

   public float getVortexRadius() {
      return (Float)this.entityData.get(VORTEX_RADIUS);
   }

   public float getVortexTargetRadius() {
      return (Float)this.entityData.get(VORTEX_TARGET_RADIUS);
   }

   public float getVortexVisualRadius(float partialTick) {
      return Mth.lerp(partialTick, this.vortexRadiusOld, this.getVortexRadius());
   }

   public void setVortexRadiusImmediate(float radius) {
      radius = Math.max(0.1F, radius);
      this.entityData.set(VORTEX_RADIUS, radius);
      this.entityData.set(VORTEX_TARGET_RADIUS, radius);
      this.entityData.set(VORTEX_RADIUS_STEP, 0.0F);
      this.vortexRadiusOld = radius;
   }

   public void setVortexRadiusOverTime(float targetRadius, int durationTicks) {
      targetRadius = Math.max(0.1F, targetRadius);
      float current = this.getVortexRadius();
      if (durationTicks <= 0) {
         this.setVortexRadiusImmediate(targetRadius);
      } else {
         float step = Math.abs(targetRadius - current) / (float)Math.max(1, durationTicks);
         this.entityData.set(VORTEX_TARGET_RADIUS, targetRadius);
         this.entityData.set(VORTEX_RADIUS_STEP, Math.max(1.0E-4F, step));
      }
   }

   public void setVortexRadiusScaleOverTime(float scale, int durationTicks) {
      this.setVortexRadiusOverTime(5.0F * Math.max(0.02F, scale), durationTicks);
   }

   public void applyDefaultHoverForCurrentPhase() {
      this.setHoverParameters(getDefaultTargetXZRadiusForPhase(this.getFirstbornPhase()), getDefaultTargetYOffsetForPhase(this.getFirstbornPhase()));
      this.randomizeHoverOffsetNow();
   }

   public static double getDefaultTargetXZRadiusForPhase(int phase) {
      if (phase >= 3) {
         return 32.0;
      } else {
         return phase >= 2 ? 30.0 : 20.0;
      }
   }

   public static double getDefaultTargetYOffsetForPhase(int phase) {
      if (phase >= 3) {
         return 7.0;
      } else {
         return phase >= 2 ? 6.0 : 7.0;
      }
   }

   public void setHoverParameters(double xzRadius, double yOffset) {
      this.preferredTargetXZRadius = Math.max(0.0, xzRadius);
      this.preferredTargetYOffset = yOffset;
      if (!this.forcedRelativeHoverOffset) {
         this.hoverOffsetTicks = 0;
      }
   }

   public void setForcedWorldHoverPosition(Vec3 pos) {
      if (pos == null) {
         this.clearForcedWorldHoverPosition();
      } else {
         this.forcedWorldHoverPosition = true;
         this.forcedWorldHoverX = pos.x;
         this.forcedWorldHoverY = pos.y;
         this.forcedWorldHoverZ = pos.z;
      }
   }

   public void clearForcedWorldHoverPosition() {
      this.forcedWorldHoverPosition = false;
   }

   public void setTargetXZRadius(double xzRadius) {
      this.preferredTargetXZRadius = Math.max(0.0, xzRadius);
      if (!this.forcedRelativeHoverOffset) {
         this.hoverOffsetTicks = 0;
      }
   }

   public void setTargetYOffset(double yOffset) {
      this.preferredTargetYOffset = yOffset;
      if (!this.forcedRelativeHoverOffset) {
         this.hoverOffsetY = yOffset;
      }
   }

   public void setMovementTuning(double minSpeed, double maxSpeed, double acceleration, double drag) {
      this.movementMinSpeed = Math.max(0.0, minSpeed);
      this.movementMaxSpeed = Math.max(this.movementMinSpeed, maxSpeed);
      this.movementAcceleration = Mth.clamp(acceleration, 0.0, 1.0);
      this.movementDrag = Mth.clamp(drag, 0.0, 1.0);
   }

   public void setRelativeHoverOffset(double xOffset, double yOffset, double zOffset) {
      this.forcedRelativeHoverOffset = true;
      this.forcedHoverOffsetX = xOffset;
      this.forcedHoverOffsetY = yOffset;
      this.forcedHoverOffsetZ = zOffset;
      this.hoverOffsetX = xOffset;
      this.hoverOffsetY = yOffset;
      this.hoverOffsetZ = zOffset;
   }

   public void clearRelativeHoverOffset() {
      this.forcedRelativeHoverOffset = false;
      this.hoverOffsetTicks = 0;
   }

   public void randomizeHoverOffsetNow() {
      this.pickNewHoverOffset();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new FirstbornAvatarEntity.FirstbornManualFlightGoal(this));
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (!super.canUse()) {
               return false;
            } else {
               LivingEntity attacker = this.mob.getLastHurtByMob();
               if (attacker != null && FirstbornAvatarEntity.isDullAlly(attacker)) {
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
            if (attacker != null && FirstbornAvatarEntity.isDullAlly(attacker)) {
               this.mob.setLastHurtByMob(null);
               this.mob.setTarget(null);
            } else {
               super.start();
               this.alertOthers();
            }
         }
      });
   }

   private static boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (entity instanceof FirstbornAvatarEntity) {
         return true;
      } else {
         return !entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? false
            : entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
      }
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public void finishFirstbornCutsceneDeath() {
      if (!this.level().isClientSide) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide) {
         boolean suppressRemovalCallbacks = FirstbornPhaseManager.consumeSuppressedRemovalCallbacks(this);
         if (reason == RemovalReason.KILLED) {
            FirstbornPhaseManager.onFirstbornKilled(this);
         }

         if (!suppressRemovalCallbacks) {
            FirstbornPhaseManager.clearFirstborn(this);
            FirstbornBossSequenceManager.onFirstbornAvatarRemoved(this);
         }
      }

      super.remove(reason);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.stone.hit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.stone.hit"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (FirstbornPhaseManager.isFinalDeathCutsceneActive(this)) {
         this.setHealth(1.0F);
         return false;
      } else if (source.is(DamageTypes.GENERIC_KILL)) {
         return super.hurt(source, amount);
      } else if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else if (source.is(DamageTypes.FALLING_ANVIL)) {
         return false;
      } else if (source.is(DamageTypes.DRAGON_BREATH)) {
         return false;
      } else if (source.is(DamageTypes.WITHER)) {
         return false;
      } else if (source.is(DamageTypes.WITHER_SKULL)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         amount = Math.min(amount, 40.0F);
         return FirstbornPhaseManager.tryStartFinalDeathCutscene(this, source, amount) ? true : super.hurt(source, amount);
      }
   }

   public boolean canBeAffected(MobEffectInstance effectInstance) {
      if (effectInstance != null && effectInstance.getEffect() != null) {
         MobEffectCategory category = effectInstance.getEffect().getCategory();
         return category != MobEffectCategory.HARMFUL && category != MobEffectCategory.NEUTRAL ? super.canBeAffected(effectInstance) : false;
      } else {
         return false;
      }
   }

   private void removeForbiddenEffects() {
      if (!this.level().isClientSide) {
         List<MobEffect> toRemove = new ArrayList<>();

         for (MobEffectInstance effectInstance : this.getActiveEffects()) {
            if (effectInstance != null && effectInstance.getEffect() != null) {
               MobEffectCategory category = effectInstance.getEffect().getCategory();
               if (category == MobEffectCategory.HARMFUL || category == MobEffectCategory.NEUTRAL) {
                  toRemove.add(effectInstance.getEffect());
               }
            }
         }

         for (MobEffect effect : toRemove) {
            this.removeEffect(effect);
         }
      }
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putString("IdleAnim", this.getIdleAnimName());
      compound.putInt("FirstbornPhase", this.getFirstbornPhase());
      compound.putFloat("VortexRadius", this.getVortexRadius());
      compound.putFloat("VortexTargetRadius", this.getVortexTargetRadius());
      compound.putFloat("VortexRadiusStep", (Float)this.entityData.get(VORTEX_RADIUS_STEP));
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("IdleAnim")) {
         this.setIdleAnimName(compound.getString("IdleAnim"));
      } else {
         this.useConcealedIdleAnim();
      }

      if (compound.contains("FirstbornPhase")) {
         this.setFirstbornPhase(compound.getInt("FirstbornPhase"));
      } else {
         this.setFirstbornPhase(1);
      }

      float radius = compound.contains("VortexRadius") ? compound.getFloat("VortexRadius") : 5.0F;
      float targetRadius = compound.contains("VortexTargetRadius") ? compound.getFloat("VortexTargetRadius") : radius;
      float step = compound.contains("VortexRadiusStep") ? compound.getFloat("VortexRadiusStep") : 0.0F;
      this.entityData.set(VORTEX_RADIUS, Math.max(0.1F, radius));
      this.entityData.set(VORTEX_TARGET_RADIUS, Math.max(0.1F, targetRadius));
      this.entityData.set(VORTEX_RADIUS_STEP, Math.max(0.0F, step));
      this.vortexRadiusOld = this.getVortexRadius();
      this.setFlyingCombat(false);
      this.setPerformingAttack(false);
      this.setCurrentFirstbornAttack(0);
      this.setFirstbornAttackTick(0);
   }

   public void baseTick() {
      this.vortexRadiusOld = this.getVortexRadius();
      super.baseTick();
      this.refreshDimensions();
      this.setNoGravity(true);
      this.noPhysics = true;
      if (!this.level().isClientSide) {
         this.tickVortexRadiusTransition();
         this.removeForbiddenEffects();
         this.tickPassiveRegeneration();
         this.demolishBlocksInPath();
         this.discardNonDullLivingTouchingHitbox();
         if (this.tickCount % 40 == 0) {
            this.acquireNearestSurvivalPlayerTarget();
         }

         LivingEntity target = this.getTarget();
         this.setFlyingCombat(target != null && target.isAlive());
         if (target == null || !target.isAlive()) {
            this.setPerformingAttack(false);
            this.setCurrentFirstbornAttack(0);
            this.setFirstbornAttackTick(0);
            this.setDeltaMovement(this.getDeltaMovement().scale(0.82));
         }

         FirstbornPhaseManager.tickFirstborn(this);
      }
   }

   private void acquireNearestSurvivalPlayerTarget() {
      if (this.level() instanceof ServerLevel level) {
         if (this.getTarget() instanceof Player currentPlayer) {
            if (this.isValidFirstbornPlayerTarget(currentPlayer)) {
               return;
            }

            this.setTarget(null);
            LivingEntity var11 = null;
         }

         Player best = null;
         double bestDist = Double.MAX_VALUE;

         for (ServerPlayer player : level.players()) {
            if (this.isValidFirstbornPlayerTarget(player) && this.isWithinFirstbornPlayerTargetRange(player)) {
               double dist = this.distanceToSqr(player);
               if (dist < bestDist) {
                  bestDist = dist;
                  best = player;
               }
            }
         }

         if (best != null) {
            this.setTarget(best);
         }
      }
   }

   private boolean isValidFirstbornPlayerTarget(Player player) {
      if (player != null && player.isAlive() && !player.isRemoved()) {
         return player.level() != this.level() ? false : !player.isSpectator() && !player.isCreative();
      } else {
         return false;
      }
   }

   private boolean isWithinFirstbornPlayerTargetRange(Player player) {
      double dx = player.getX() - this.getX();
      double dz = player.getZ() - this.getZ();
      double dy = Math.abs(player.getY() + (double)player.getBbHeight() * 0.5 - (this.getY() + (double)this.getBbHeight() * 0.5));
      double horizontalRange = Math.max(96.0, this.getAttributeValue(Attributes.FOLLOW_RANGE));
      return dx * dx + dz * dz <= horizontalRange * horizontalRange && dy <= 128.0;
   }

   private boolean isValidFirstbornTarget(LivingEntity entity) {
      if (entity != null && entity != this && entity.isAlive() && !entity.isRemoved()) {
         if (entity instanceof Player player && (player.isSpectator() || player.isCreative())) {
            return false;
         }

         if (isDullAlly(entity)) {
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
      } else {
         return false;
      }
   }

   private void discardNonDullLivingTouchingHitbox() {
      if (!this.level().isClientSide) {
         if ((this.tickCount & 1) == 0) {
            AABB box = this.getBoundingBox().inflate(0.08);

            for (LivingEntity entity : this.level()
               .getEntitiesOfClass(
                  LivingEntity.class,
                  box,
                  entityx -> entityx != null
                        && entityx != this
                        && entityx.isAlive()
                        && !(entityx instanceof Player)
                        && !(entityx instanceof FirstbornAvatarEntity)
                        && !FirstbornVortexTendrilManager.isEntityGrabbedByFirstbornTendril(entityx)
                        && !entityx.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               )) {
               entity.discard();
            }
         }
      }
   }

   private void demolishBlocksInPath() {
      if ((this.tickCount & 1) == 0) {
         if (this.level() instanceof ServerLevel serverLevel) {
            Vec3 var13 = this.getDeltaMovement();
            AABB sweep = this.getBoundingBox().expandTowards(var13).inflate(0.35);
            int minX = Mth.floor(sweep.minX);
            int minY = Mth.floor(sweep.minY);
            int minZ = Mth.floor(sweep.minZ);
            int maxX = Mth.floor(sweep.maxX);
            int maxY = Mth.floor(sweep.maxY);
            int maxZ = Mth.floor(sweep.maxZ);

            for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
               if (new AABB(pos).intersects(sweep)) {
                  BlockState state = serverLevel.getBlockState(pos);
                  if (this.canDemolishBlock(state, serverLevel, pos)) {
                     serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                     if (serverLevel.random.nextInt(4) == 0) {
                        serverLevel.sendParticles(
                           ParticleTypes.EXPLOSION, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private boolean canDemolishBlock(BlockState state, ServerLevel level, BlockPos pos) {
      if (state.isAir()) {
         return false;
      } else {
         return !state.getFluidState().isEmpty() ? false : !(state.getDestroySpeed(level, pos) < 0.0F);
      }
   }

   private void tickPassiveRegeneration() {
      if (this.tickCount % 10 == 0) {
         boolean var10000;
         label25: {
            if (this.getTarget() instanceof Player player && player.isAlive() && !player.isSpectator()) {
               var10000 = true;
               break label25;
            }

            var10000 = false;
         }

         boolean hasPlayerTarget = var10000;
         if (!hasPlayerTarget) {
            if (this.getHealth() < this.getMaxHealth()) {
               this.heal(1.0F);
            }
         }
      }
   }

   private void tickVortexRadiusTransition() {
      float current = this.getVortexRadius();
      float target = this.getVortexTargetRadius();
      float step = (Float)this.entityData.get(VORTEX_RADIUS_STEP);
      if (!(Math.abs(current - target) <= 1.0E-4F) && !(step <= 0.0F)) {
         float diff = target - current;
         if (Math.abs(diff) <= step) {
            this.entityData.set(VORTEX_RADIUS, target);
            this.entityData.set(VORTEX_RADIUS_STEP, 0.0F);
         } else {
            this.entityData.set(VORTEX_RADIUS, current + Math.signum(diff) * step);
         }
      } else {
         if (current != target) {
            this.entityData.set(VORTEX_RADIUS, target);
         }
      }
   }

   public void travel(Vec3 travelVector) {
      if (this.isEffectiveAi() && this.isFlyingCombat()) {
         this.move(MoverType.SELF, this.getDeltaMovement());
         Vec3 motion = this.getDeltaMovement().scale(this.movementDrag);
         if (motion.lengthSqr() > this.movementMaxSpeed * this.movementMaxSpeed) {
            motion = motion.normalize().scale(this.movementMaxSpeed);
         }

         this.setDeltaMovement(motion);
      } else {
         super.travel(travelVector);
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.5)
         .add(Attributes.MAX_HEALTH, 624.0)
         .add(Attributes.ARMOR, 20.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 96.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
         .add(Attributes.FLYING_SPEED, 0.5);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop(this.getIdleAnimName())) : PlayState.STOP;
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 10, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 10, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private void updateHoverOffset() {
      if (this.forcedRelativeHoverOffset) {
         this.hoverOffsetX = this.forcedHoverOffsetX;
         this.hoverOffsetY = this.forcedHoverOffsetY;
         this.hoverOffsetZ = this.forcedHoverOffsetZ;
      } else if (this.hoverOffsetTicks > 0) {
         this.hoverOffsetTicks--;
      } else {
         this.pickNewHoverOffset();
      }
   }

   private void pickNewHoverOffset() {
      double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
      double minRadius = this.preferredTargetXZRadius * 0.35;
      double maxRadius = Math.max(minRadius, this.preferredTargetXZRadius);
      double radius = minRadius + this.getRandom().nextDouble() * (maxRadius - minRadius);
      this.hoverOffsetX = Math.cos(angle) * radius;
      this.hoverOffsetY = this.preferredTargetYOffset + (this.getRandom().nextDouble() - 0.5) * 3.0;
      this.hoverOffsetZ = Math.sin(angle) * radius;
      this.hoverOffsetTicks = 65 + this.getRandom().nextInt(90);
   }

   private Vec3 getDesiredHoverPosition(LivingEntity target) {
      if (this.forcedWorldHoverPosition) {
         return new Vec3(this.forcedWorldHoverX, this.forcedWorldHoverY, this.forcedWorldHoverZ);
      } else {
         this.updateHoverOffset();
         return new Vec3(target.getX() + this.hoverOffsetX, target.getY() + this.hoverOffsetY, target.getZ() + this.hoverOffsetZ);
      }
   }

   private void driveToward(Vec3 desiredPos) {
      Vec3 currentPos = this.position();
      Vec3 to = desiredPos.subtract(currentPos);
      double dist = to.length();
      Vec3 desiredVelocity;
      if (dist < 0.25) {
         desiredVelocity = Vec3.ZERO;
      } else {
         double speed = Mth.clamp(dist * 0.045, this.movementMinSpeed, this.movementMaxSpeed);
         if (dist > 40.0) {
            speed = Math.min(this.movementMaxSpeed * 1.45, speed + 0.35);
         }

         desiredVelocity = to.normalize().scale(speed);
      }

      Vec3 currentVelocity = this.getDeltaMovement();
      Vec3 blended = currentVelocity.scale(1.0 - this.movementAcceleration).add(desiredVelocity.scale(this.movementAcceleration));
      double hardCap = this.movementMaxSpeed * 1.55;
      if (blended.lengthSqr() > hardCap * hardCap) {
         blended = blended.normalize().scale(hardCap);
      }

      this.setDeltaMovement(blended);
      this.hasImpulse = true;
   }

   private void faceTargetManually(LivingEntity target) {
      if (target != null) {
         Vec3 eye = this.position().add(0.0, (double)this.getBbHeight() * 0.52, 0.0);
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 dir = targetCenter.subtract(eye);
         if (!(dir.lengthSqr() < 1.0E-7)) {
            double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
            float yaw = (float)(Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
            float pitch = -((float)(Mth.atan2(dir.y, horizontal) * (180.0 / Math.PI)));
            pitch = Mth.clamp(pitch, -70.0F, 70.0F);
            this.setYRot(yaw);
            this.setYHeadRot(yaw);
            this.yBodyRot = yaw;
            this.yBodyRotO = yaw;
            this.setXRot(pitch);
         }
      }
   }

   private static final class FirstbornManualFlightGoal extends Goal {
      private final FirstbornAvatarEntity mob;

      private FirstbornManualFlightGoal(FirstbornAvatarEntity mob) {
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
         this.mob.setFlyingCombat(true);
         this.mob.setNoGravity(true);
         this.mob.noPhysics = true;
         if (!this.mob.isPerformingAttack()) {
            if (this.mob.isFirstbornPhaseTwoOrLater()) {
               this.mob.useDefaultIdleAnim();
            } else {
               this.mob.useConcealedIdleAnim();
            }
         }

         this.mob.hoverOffsetTicks = 0;
      }

      public void stop() {
         this.mob.setFlyingCombat(false);
         if (!this.mob.isPerformingAttack()) {
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.45));
         }
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.setFlyingCombat(true);
            this.mob.setNoGravity(true);
            this.mob.noPhysics = true;
            Vec3 desiredPos = this.mob.getDesiredHoverPosition(target);
            this.mob.driveToward(desiredPos);
            this.mob.faceTargetManually(target);
         }
      }
   }
}
