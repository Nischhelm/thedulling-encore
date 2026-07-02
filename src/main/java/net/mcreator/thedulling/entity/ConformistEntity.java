package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.DullingMobSpawnHandler;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.GoliathBackRideGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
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

public class ConformistEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ConformistEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ConformistEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ConformistEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public double rampartIdleFollowRadius = 24.0;
   public double rampartIdleFollowSpeed = 1.05;
   public double rampartIdlePreferredDistance = 4.0;
   public int rampartIdleRepathTicks = 10;
   String prevAnim = "empty";

   public ConformistEntity(SpawnEntity packet, Level world) {
      this((EntityType<ConformistEntity>)ThedullingModEntities.CONFORMIST.get(), world);
   }

   public ConformistEntity(EntityType<ConformistEntity> type, Level world) {
      super(type, world);
      this.xpReward = 80;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "conformist1");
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
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 2.0, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return 4.0;
         }
      });
      this.goalSelector.addGoal(2, new GoliathBackRideGoal(this));
      this.goalSelector.addGoal(3, new ConformistEntity.ConformistFollowRampartWhenIdleGoal(this));
      this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, entity -> {
         if (entity instanceof Mob m) {
            return m instanceof VeilEntity ? false : VeilMindControl.isVeiled(m);
         } else {
            return false;
         }
      }));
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
      this.targetSelector.addGoal(5, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
   }

   private RampartEntity findNearestRampartForIdleFollow() {
      double radius = Math.max(1.0, this.rampartIdleFollowRadius);
      double radiusSqr = radius * radius;
      List<RampartEntity> ramparts = this.level()
         .getEntitiesOfClass(
            RampartEntity.class,
            this.getBoundingBox().inflate(radius),
            rampart -> rampart != null && rampart.isAlive() && !rampart.isRemoved() && this.distanceToSqr(rampart) <= radiusSqr
         );
      return ramparts.stream().min((a, b) -> Double.compare(this.distanceToSqr(a), this.distanceToSqr(b))).orElse(null);
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "conformist"));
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
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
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
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public boolean doHurtTarget(Entity target) {
      if (!this.level().isClientSide && target instanceof Mob m && !(m instanceof VeilEntity) && VeilMindControl.isVeiled(m)) {
         float finisher = m.getHealth() + 20.0F;
         return m.hurt(this.damageSources().mobAttack(this), finisher);
      }

      return super.doHurtTarget(target);
   }

   public void awardKillScore(Entity entity, int score, DamageSource damageSource) {
      super.awardKillScore(entity, score, damageSource);
      if (!this.level().isClientSide) {
         this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1));
         this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));
         if (this.level() instanceof ServerLevel serverLevel) {
            if (entity instanceof Mob killedMob && VeilMindControl.isVeiled(killedMob)) {
               DullingWorldData data = DullingWorldData.get(serverLevel);
               int tier = Math.min(data.getInfectionTier(), 4);
               EntityType<? extends Mob> spawnType = DullingMobSpawnHandler.pickReplacementForTier0to4(serverLevel, tier, serverLevel.getRandom());
               if (spawnType == null) {
                  return;
               }

               Mob spawned = (Mob)spawnType.create(serverLevel);
               if (spawned == null) {
                  return;
               }

               BlockPos pos = killedMob.blockPosition();
               spawned.moveTo(killedMob.getX(), killedMob.getY(), killedMob.getZ(), killedMob.getYRot(), killedMob.getXRot());
               spawned.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null);
               serverLevel.addFreshEntity(spawned);
            }
         }
      }
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.CONFORMIST.get(),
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
      builder = builder.add(Attributes.ARMOR, 8.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 7.0);
      return builder.add(Attributes.FOLLOW_RANGE, 24.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.getPersistentData().getBoolean("GoliathCombatRider")) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      } else if (!this.animationprocedure.equals("empty")) {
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
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 10L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("animation"));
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

   private static class ConformistFollowRampartWhenIdleGoal extends Goal {
      private final ConformistEntity mob;
      private RampartEntity rampart;
      private int repathCooldown = 0;

      private ConformistFollowRampartWhenIdleGoal(ConformistEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.getTarget() == null && !this.mob.isAggressive()) {
            this.rampart = this.mob.findNearestRampartForIdleFollow();
            return this.rampart != null;
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         if (this.mob.getTarget() == null && !this.mob.isAggressive()) {
            if (this.rampart == null || !this.rampart.isAlive() || this.rampart.isRemoved()) {
               this.rampart = this.mob.findNearestRampartForIdleFollow();
            }

            if (this.rampart == null) {
               return false;
            } else {
               double radius = Math.max(1.0, this.mob.rampartIdleFollowRadius);
               return this.mob.distanceToSqr(this.rampart) <= radius * radius;
            }
         } else {
            return false;
         }
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.repathCooldown = 0;
      }

      public void stop() {
         this.rampart = null;
         this.repathCooldown = 0;
         this.mob.getNavigation().stop();
      }

      public void tick() {
         if (this.rampart != null) {
            this.mob.getLookControl().setLookAt(this.rampart, 20.0F, 20.0F);
            double preferred = Math.max(0.5, this.mob.rampartIdlePreferredDistance);
            if (this.mob.distanceToSqr(this.rampart) <= preferred * preferred) {
               this.mob.getNavigation().stop();
            } else if (this.repathCooldown > 0) {
               this.repathCooldown--;
            } else {
               this.repathCooldown = Math.max(1, this.mob.rampartIdleRepathTicks);
               this.mob.getNavigation().moveTo(this.rampart, Math.max(0.1, this.mob.rampartIdleFollowSpeed));
            }
         }
      }
   }
}
