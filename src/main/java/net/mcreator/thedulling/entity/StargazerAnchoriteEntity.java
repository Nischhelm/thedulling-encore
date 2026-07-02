package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.StargazerAnchoriteAttack;
import net.mcreator.thedulling.StargazerDeathBeamAttack;
import net.mcreator.thedulling.StargazerDefenseWaveAttack;
import net.mcreator.thedulling.StargazerSoulCollapseRingAttack;
import net.mcreator.thedulling.StargazerSummonDeaconsAttack;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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

public class StargazerAnchoriteEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(StargazerAnchoriteEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(StargazerAnchoriteEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(StargazerAnchoriteEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> IDLE_ANIMATION = SynchedEntityData.defineId(StargazerAnchoriteEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean playedAttackAnimation;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";

   public StargazerAnchoriteEntity(SpawnEntity packet, Level world) {
      this((EntityType<StargazerAnchoriteEntity>)ThedullingModEntities.STARGAZER_ANCHORITE.get(), world);
   }

   public StargazerAnchoriteEntity(EntityType<StargazerAnchoriteEntity> type, Level world) {
      super(type, world);
      this.xpReward = 1000;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "sepulcherstargazer");
      this.entityData.define(IDLE_ANIMATION, "idle");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public void setStargazerIdleAnimation(String animation) {
      this.entityData.set(IDLE_ANIMATION, animation != null && !animation.isEmpty() ? animation : "idle");
   }

   public void resetStargazerIdleAnimation() {
      this.entityData.set(IDLE_ANIMATION, "idle");
   }

   public String getStargazerIdleAnimation() {
      return (String)this.entityData.get(IDLE_ANIMATION);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new StargazerAnchoriteEntity.StargazerAnchoriteBossGoal(this));
      this.goalSelector.addGoal(6, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(8, new FloatGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (!super.canUse()) {
               return false;
            } else {
               LivingEntity attacker = this.mob.getLastHurtByMob();
               if (attacker != null && !StargazerAnchoriteEntity.this.isValidStargazerTarget(attacker)) {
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
            2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, entity -> entity != null && this.isValidStargazerTarget(entity))
         );
   }

   private boolean isValidStargazerTarget(LivingEntity entity) {
      if (entity == null || entity == this) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (entity.getType() == this.getType()) {
         return false;
      } else {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "anchorite"));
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

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.resetStargazerIdleAnimation();
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.STARGAZER_ANCHORITE.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 180.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && !(this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-6)
            ? event.setAndContinue(RawAnimation.begin().thenLoop(this.getStargazerIdleAnimation()))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class StargazerAnchoriteBossGoal extends Goal {
      private final StargazerAnchoriteEntity mob;
      private int attackCooldown = 20;
      private StargazerAnchoriteAttack currentAttack = null;
      private int currentAttackId = 0;
      private int lastAttackId = 0;
      private int attackTick = 0;

      StargazerAnchoriteBossGoal(StargazerAnchoriteEntity mob) {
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

      public void stop() {
         this.mob.getNavigation().stop();
         this.mob.resetStargazerIdleAnimation();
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
            if (this.currentAttack != null) {
               this.tickCurrentAttack(target);
            } else {
               this.updatePursuitMovement(target);
               this.faceTargetSmoothly(target, 8.0F);
               if (this.attackCooldown > 0) {
                  this.attackCooldown--;
               } else {
                  this.startRandomAvailableAttack(target);
               }
            }
         }
      }

      private void updatePursuitMovement(LivingEntity target) {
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

      private void startRandomAvailableAttack(LivingEntity target) {
         List<StargazerAnchoriteAttack> choices = new ArrayList<>();
         choices.add(new StargazerDeathBeamAttack());
         choices.add(new StargazerDefenseWaveAttack());
         choices.add(new StargazerSoulCollapseRingAttack());
         StargazerSummonDeaconsAttack summon = new StargazerSummonDeaconsAttack();
         if (summon.canStart(this.mob, target)) {
            choices.add(summon);
         }

         if (choices.isEmpty()) {
            this.attackCooldown = 15 + this.mob.getRandom().nextInt(11);
         } else {
            if (choices.size() > 1 && this.lastAttackId != 0) {
               choices.removeIf(a -> a.getAttackId() == this.lastAttackId);
               if (choices.isEmpty()) {
                  choices.add(new StargazerDeathBeamAttack());
                  choices.add(new StargazerDefenseWaveAttack());
                  choices.add(new StargazerSoulCollapseRingAttack());
               }
            }

            this.currentAttack = choices.get(this.mob.getRandom().nextInt(choices.size()));
            this.currentAttackId = this.currentAttack.getAttackId();
            this.lastAttackId = this.currentAttackId;
            this.attackTick = 0;
            this.currentAttack.start(this.mob, target);
         }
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
