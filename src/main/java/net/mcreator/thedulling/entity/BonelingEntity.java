package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.UUID;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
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

public class BonelingEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(BonelingEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(BonelingEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(BonelingEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private UUID necroOwnerUUID = null;
   private long necroExpireAt = 0L;
   private int leapCooldown = 0;
   String prevAnim = "empty";

   public BonelingEntity(SpawnEntity packet, Level world) {
      this((EntityType<BonelingEntity>)ThedullingModEntities.BONELING.get(), world);
   }

   public BonelingEntity(EntityType<BonelingEntity> type, Level world) {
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
      this.entityData.define(TEXTURE, "boneling");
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
      this.goalSelector.addGoal(3, new FloatGoal(this));
      this.goalSelector.addGoal(1, new BonelingEntity.BonelingLeapMeleeGoal(this, 1.55));
      this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
   }

   public void makeNecromancyMinion(ServerPlayer owner, int lifetimeTicks) {
      this.necroOwnerUUID = owner.getUUID();
      this.necroExpireAt = this.level().getGameTime() + (long)lifetimeTicks;
      this.xpReward = 0;
      this.setPersistenceRequired();
      this.setCanPickUpLoot(false);
   }

   public UUID getNecroOwnerUUID() {
      return this.necroOwnerUUID;
   }

   public boolean isInvalidMinionTarget(Entity entity) {
      if (entity == null) {
         return false;
      } else {
         return this.necroOwnerUUID != null && this.necroOwnerUUID.equals(entity.getUUID())
            ? true
            : RodOfNecromancyMinionManager.sameOwnerMinions(this, entity);
      }
   }

   public void setTarget(LivingEntity target) {
      if (this.isInvalidMinionTarget(target)) {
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
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.skeleton.ambient"));
   }

   public float getVoicePitch() {
      return 1.45F + this.random.nextFloat() * 0.35F;
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound(
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.skeleton.step")), 0.15F, 1.55F + this.random.nextFloat() * 0.25F
      );
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.skeleton.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.skeleton.death"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.WITHER)) {
         return false;
      } else if (source.is(DamageTypes.WITHER_SKULL)) {
         return false;
      } else {
         if (source.getEntity() instanceof LivingEntity livingAttacker && !this.isInvalidMinionTarget(livingAttacker)) {
            this.setTarget(livingAttacker);
         }

         return super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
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

      this.necroExpireAt = compound.getLong("NecroExpireAt");
      if (compound.hasUUID("NecroOwnerUUID")) {
         this.necroOwnerUUID = compound.getUUID("NecroOwnerUUID");
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide()) {
         if (this.necroOwnerUUID == null && this.tickCount > 5) {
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

         if (this.leapCooldown > 0) {
            this.leapCooldown--;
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
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 10.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 4.0);
      return builder.add(Attributes.FOLLOW_RANGE, 16.0);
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

   private static class BonelingLeapMeleeGoal extends Goal {
      private final BonelingEntity boneling;
      private final double speed;

      public BonelingLeapMeleeGoal(BonelingEntity boneling, double speed) {
         this.boneling = boneling;
         this.speed = speed;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.boneling.getTarget();
         return target != null && target.isAlive() && !this.boneling.isInvalidMinionTarget(target);
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.boneling.getTarget();
         return target != null && target.isAlive() && !this.boneling.isInvalidMinionTarget(target);
      }

      public void tick() {
         LivingEntity target = this.boneling.getTarget();
         if (target != null) {
            this.boneling.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.boneling.getNavigation().moveTo(target, this.speed);
            double distSqr = this.boneling.distanceToSqr(target);
            if (this.boneling.leapCooldown <= 0 && this.boneling.onGround() && distSqr > 0.8 && distSqr < 36.0) {
               Vec3 toward = target.position().subtract(this.boneling.position());
               Vec3 horizontal = new Vec3(toward.x, 0.0, toward.z);
               if (horizontal.lengthSqr() > 1.0E-4) {
                  horizontal = horizontal.normalize();
                  double leapStrength = 0.38 + this.boneling.getRandom().nextDouble() * 0.12;
                  double upwardStrength = 0.32 + this.boneling.getRandom().nextDouble() * 0.12;
                  this.boneling
                     .setDeltaMovement(
                        this.boneling.getDeltaMovement().x * 0.25 + horizontal.x * leapStrength,
                        upwardStrength,
                        this.boneling.getDeltaMovement().z * 0.25 + horizontal.z * leapStrength
                     );
                  this.boneling.hasImpulse = true;
                  this.boneling.leapCooldown = 10 + this.boneling.getRandom().nextInt(10);
               }
            }

            if (distSqr <= this.getAttackReachSqr(target)) {
               this.boneling.doHurtTarget(target);
            }
         }
      }

      private double getAttackReachSqr(LivingEntity target) {
         return (double)(this.boneling.getBbWidth() * this.boneling.getBbWidth() + target.getBbWidth());
      }
   }
}
