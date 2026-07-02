package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.RodOfNecromancyMinionManager;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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

public class SavageSkeletonEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SavageSkeletonEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SavageSkeletonEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SavageSkeletonEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean necromancyMinion = false;
   private UUID necroOwnerUUID = null;
   private long necroExpireAt = 0L;
   String prevAnim = "empty";

   public SavageSkeletonEntity(SpawnEntity packet, Level world) {
      this((EntityType<SavageSkeletonEntity>)ThedullingModEntities.SAVAGE_SKELETON.get(), world);
   }

   public SavageSkeletonEntity(EntityType<SavageSkeletonEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "skellingtonbones");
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
      int ANIM_TICKS = 10;
      int HIT_TICK = 5;
      int COOLDOWN_TICKS = 15;
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.6, false, 10, 5, 15));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<Player>(this, Player.class, true, true) {
         public boolean canUse() {
            return !SavageSkeletonEntity.this.isNecromancyMinion() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !SavageSkeletonEntity.this.isNecromancyMinion() && super.canContinueToUse();
         }
      });
      this.targetSelector.addGoal(4, (new HurtByTargetGoal(this) {
         public boolean canUse() {
            return !SavageSkeletonEntity.this.isNecromancyMinion() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !SavageSkeletonEntity.this.isNecromancyMinion() && super.canContinueToUse();
         }
      }).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public void makeNecromancyMinion(ServerPlayer owner, int lifetimeTicks) {
      this.necromancyMinion = true;
      this.necroOwnerUUID = owner.getUUID();
      this.necroExpireAt = this.level().getGameTime() + (long)lifetimeTicks;
      this.xpReward = 0;
      this.setPersistenceRequired();
      this.setCanPickUpLoot(false);
   }

   public boolean isNecromancyMinion() {
      return this.necromancyMinion;
   }

   public UUID getNecroOwnerUUID() {
      return this.necroOwnerUUID;
   }

   public boolean isInvalidMinionTarget(Entity entity) {
      if (!this.isNecromancyMinion()) {
         return false;
      } else if (entity == null) {
         return false;
      } else {
         return this.necroOwnerUUID != null && this.necroOwnerUUID.equals(entity.getUUID())
            ? true
            : RodOfNecromancyMinionManager.sameOwnerMinions(this, entity);
      }
   }

   public void setTarget(LivingEntity target) {
      if (this.isNecromancyMinion() && this.isInvalidMinionTarget(target)) {
         super.setTarget(null);
      } else {
         super.setTarget(target);
      }
   }

   public MobType getMobType() {
      return MobType.UNDEAD;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "savageidle"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.skeleton.step")), 0.15F, 0.8F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "savagehurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "savagedeath"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.WITHER)) {
         return false;
      } else if (source.is(DamageTypes.WITHER_SKULL)) {
         return false;
      } else {
         if (this.isNecromancyMinion() && source.getEntity() instanceof LivingEntity livingAttacker && !this.isInvalidMinionTarget(livingAttacker)) {
            this.setTarget(livingAttacker);
         }

         return super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("NecromancyMinion", this.necromancyMinion);
      compound.putLong("NecroExpireAt", this.necroExpireAt);
      if (this.necroOwnerUUID != null) {
         compound.putUUID("NecroOwnerUUID", this.necroOwnerUUID);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.necromancyMinion = compound.getBoolean("NecromancyMinion");
      this.necroExpireAt = compound.getLong("NecroExpireAt");
      if (compound.hasUUID("NecroOwnerUUID")) {
         this.necroOwnerUUID = compound.getUUID("NecroOwnerUUID");
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide() && this.isNecromancyMinion()) {
         if (this.necroOwnerUUID == null) {
            this.discard();
            return;
         }

         if (this.level() instanceof ServerLevel serverLevel && serverLevel.getGameTime() >= this.necroExpireAt) {
            RodOfNecromancyMinionManager.spawnSmoke(serverLevel, this);
            this.discard();
            return;
         }

         LivingEntity target = this.getTarget();
         if (target != null && (!target.isAlive() || this.isInvalidMinionTarget(target))) {
            this.setTarget(null);
         }
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.28);
      builder = builder.add(Attributes.MAX_HEALTH, 30.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 8.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.5);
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
         return event.setAndContinue(RawAnimation.begin().thenPlay("bite"));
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 5, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
