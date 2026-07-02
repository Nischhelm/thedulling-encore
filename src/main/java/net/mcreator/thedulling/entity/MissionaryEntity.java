package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import net.mcreator.thedulling.MissionaryPortalTacticsGoal;
import net.mcreator.thedulling.MissionaryRangedAttackGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ThroughWallsNearestTargetGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.MissionaryProgressData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class MissionaryEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(MissionaryEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(MissionaryEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(MissionaryEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Float> PORTAL_SCALE = SynchedEntityData.defineId(MissionaryEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Boolean> PORTAL_SHRINK_WANTED = SynchedEntityData.defineId(MissionaryEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Boolean> ESCAPE_RECOVERING = SynchedEntityData.defineId(MissionaryEntity.class, EntityDataSerializers.BOOLEAN);
   private static final String NBT_ESCAPE_RECOVERING = "thedulling_missionary_escape_recovering";
   public static final float NORMAL_SCALE = 1.0F;
   public static final float PORTAL_SMALL_SCALE = 0.45F;
   private static final float PORTAL_SCALE_STEP = 0.055F;
   public boolean CanUsePortals = true;
   private int missionaryPortalLockoutTicks = 0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int personalKills = 0;
   private int shrinkHoldTicks = 0;
   public float missionaryPortalScaleOld = 1.0F;
   String prevAnim = "empty";

   public MissionaryEntity(SpawnEntity packet, Level world) {
      this((EntityType<MissionaryEntity>)ThedullingModEntities.MISSIONARY.get(), world);
   }

   public MissionaryEntity(EntityType<MissionaryEntity> type, Level world) {
      super(type, world);
      this.xpReward = 50;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "missionaryfinal1");
      this.entityData.define(PORTAL_SCALE, 1.0F);
      this.entityData.define(PORTAL_SHRINK_WANTED, false);
      this.entityData.define(ESCAPE_RECOVERING, false);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public float getMissionaryPortalScale() {
      return (Float)this.entityData.get(PORTAL_SCALE);
   }

   public boolean isMissionaryPortalSmallEnough() {
      return this.getMissionaryPortalScale() <= 0.48499998F;
   }

   public boolean isMissionaryFullSizeAgain() {
      return this.getMissionaryPortalScale() >= 0.965F;
   }

   public void disableMissionaryPortalsTemporarily(int ticks) {
      this.CanUsePortals = false;
      this.missionaryPortalLockoutTicks = Math.max(this.missionaryPortalLockoutTicks, ticks);
   }

   public void requestMissionaryPortalShrink(int ticks) {
      if (ticks > this.shrinkHoldTicks) {
         this.shrinkHoldTicks = ticks;
      }

      if (!this.level().isClientSide) {
         this.entityData.set(PORTAL_SHRINK_WANTED, true);
      }
   }

   public void stopMissionaryPortalShrink() {
      this.shrinkHoldTicks = 0;
      if (!this.level().isClientSide) {
         this.entityData.set(PORTAL_SHRINK_WANTED, false);
      }
   }

   public boolean isMissionaryEscapeRecovering() {
      return (Boolean)this.entityData.get(ESCAPE_RECOVERING);
   }

   public void setMissionaryEscapeRecovering(boolean recovering) {
      if (!this.level().isClientSide) {
         this.entityData.set(ESCAPE_RECOVERING, recovering);
      }
   }

   public void spawnMissionaryHealingPylon() {
      this.spawnHealingPylonOnKill();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new MissionaryPortalTacticsGoal(this));
      this.goalSelector.addGoal(1, new MissionaryRangedAttackGoal(this, 1.1));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            3,
            new ThroughWallsNearestTargetGoal<LivingEntity>(
               this,
               LivingEntity.class,
               10,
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
            2,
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

   public void awardKillScore(Entity entity, int score, DamageSource damageSource) {
      super.awardKillScore(entity, score, damageSource);
      if (!this.level().isClientSide) {
         this.applyKillSurvivalBonuses();
         this.spawnHealingPylonOnKill();
         VeilEntity veil = (VeilEntity)((EntityType)ThedullingModEntities.VEIL.get()).create(this.level());
         if (veil != null) {
            veil.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            this.level().addFreshEntity(veil);
         }

         this.setTarget(null);
         this.getNavigation().stop();
         if (this.level() instanceof ServerLevel serverLevel) {
            MissionaryProgressData.get(serverLevel).addPointAndMaybeSpawn(serverLevel, this);
         }
      }
   }

   private void applyKillSurvivalBonuses() {
      this.heal(this.getMaxHealth() * 0.25F);

      for (MobEffectInstance effect : new ArrayList<>(this.getActiveEffects())) {
         if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            this.removeEffect(effect.getEffect());
         }
      }

      this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
   }

   private void spawnHealingPylonOnKill() {
      if (this.level() instanceof ServerLevel serverLevel) {
         Entity pylon = ((EntityType)ThedullingModEntities.HEALING_PYLON.get()).create(serverLevel);
         if (pylon != null) {
            pylon.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            serverLevel.addFreshEntity(pylon);
         }
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("thedulling_missionary_escape_recovering", this.isMissionaryEscapeRecovering());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("thedulling_missionary_escape_recovering")) {
         this.entityData.set(ESCAPE_RECOVERING, compound.getBoolean("thedulling_missionary_escape_recovering"));
      }
   }

   public boolean transformIntoProphet() {
      if (this.level().isClientSide) {
         return false;
      } else if (!(this.level() instanceof ServerLevel level)) {
         return false;
      } else if (!this.isAlive()) {
         return false;
      } else {
         ProphetEntity prophet = (ProphetEntity)((EntityType)ThedullingModEntities.PROPHET.get()).create(level);
         if (prophet == null) {
            return false;
         } else {
            prophet.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            level.addFreshEntity(prophet);
            String coords = "[" + this.blockPosition().getX() + ", " + this.blockPosition().getY() + ", " + this.blockPosition().getZ() + "]";
            Component msg = Component.literal("A Prophet has risen at " + coords + ".").withStyle(ChatFormatting.GOLD);

            for (ServerPlayer player : level.players()) {
               player.sendSystemMessage(msg);
            }

            this.discard();
            return true;
         }
      }
   }

   public void baseTick() {
      this.missionaryPortalScaleOld = this.getMissionaryPortalScale();
      super.baseTick();
      if (!this.level().isClientSide) {
         this.tickMissionaryScaleServer();
         if (this.missionaryPortalLockoutTicks > 0) {
            this.missionaryPortalLockoutTicks--;
            if (this.missionaryPortalLockoutTicks <= 0) {
               this.CanUsePortals = true;
            }
         } else {
            this.CanUsePortals = true;
         }

         if (this.isMissionaryEscapeRecovering() && (this.getHealth() > 30.0F || this.getHealth() >= this.getMaxHealth() - 0.5F)) {
            this.setMissionaryEscapeRecovering(false);
         }
      }

      this.refreshDimensions();
   }

   private void tickMissionaryScaleServer() {
      if (this.shrinkHoldTicks > 0) {
         this.shrinkHoldTicks--;
         this.entityData.set(PORTAL_SHRINK_WANTED, true);
      } else {
         this.entityData.set(PORTAL_SHRINK_WANTED, false);
      }

      float current = (Float)this.entityData.get(PORTAL_SCALE);
      float target = this.entityData.get(PORTAL_SHRINK_WANTED) ? 0.45F : 1.0F;
      float next;
      if (current < target) {
         next = Math.min(target, current + 0.055F);
      } else if (current > target) {
         next = Math.max(target, current - 0.055F);
      } else {
         next = current;
      }

      if (Math.abs(next - current) > 1.0E-4F) {
         this.entityData.set(PORTAL_SCALE, next);
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(this.getMissionaryPortalScale());
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.MISSIONARY.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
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
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 35L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("cast"));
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
}
