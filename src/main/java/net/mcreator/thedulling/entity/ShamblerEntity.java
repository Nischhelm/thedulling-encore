package net.mcreator.thedulling.entity;

import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.FollowYourLeaderGoal;
import net.mcreator.thedulling.IMergeSizeEntity;
import net.mcreator.thedulling.MergeWithSameTypeGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.PortalTacticsGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.ShamblerEntityDiesProcedure;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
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

public class ShamblerEntity extends Monster implements GeoEntity, IMergeSizeEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ShamblerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ShamblerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ShamblerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> MERGE_SIZE_POINTS = SynchedEntityData.defineId(ShamblerEntity.class, EntityDataSerializers.INT);
   private static final UUID MERGE_HEALTH_MOD_UUID = UUID.fromString("5b7c3c8a-2f7c-4c9f-9f8f-6e9d2b07c1a1");
   private static final UUID MERGE_DAMAGE_MOD_UUID = UUID.fromString("7b2c2c8b-2f4a-4c2f-8a5d-7b0b0b77c7c1");
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public boolean CanUsePortals = true;
   public boolean PortalEscapist = false;
   public boolean PortalCrowd = false;
   public boolean PortalBum = true;
   String prevAnim = "empty";

   public ShamblerEntity(SpawnEntity packet, Level world) {
      this((EntityType<ShamblerEntity>)ThedullingModEntities.SHAMBLER.get(), world);
   }

   public ShamblerEntity(EntityType<ShamblerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(1.2F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "shamblersmaller");
      this.entityData.define(MERGE_SIZE_POINTS, 0);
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
      this.goalSelector.addGoal(0, new PortalTacticsGoal(this));
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return 2.89;
         }
      });
      this.goalSelector.addGoal(2, new MergeWithSameTypeGoal(this, 1.1));
      this.goalSelector.addGoal(3, new FollowYourLeaderGoal(this, 1.05));
      this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            5,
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
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void die(DamageSource source) {
      super.die(source);
      ShamblerEntityDiesProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ());
   }

   public SpawnGroupData finalizeSpawn(
      ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData livingdata, @Nullable CompoundTag tag
   ) {
      SpawnGroupData retval = super.finalizeSpawn(world, difficulty, reason, livingdata, tag);
      this.onMergeSizeChanged();
      return retval;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("MergeSizePoints", this.getMergeSizePoints());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("MergeSizePoints")) {
         this.setMergeSizePoints(compound.getInt("MergeSizePoints"));
      } else {
         this.setMergeSizePoints(0);
      }

      this.onMergeSizeChanged();
   }

   public void awardKillScore(Entity entity, int score, DamageSource damageSource) {
      super.awardKillScore(entity, score, damageSource);
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(this.getMergeScale());
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.SHAMBLER.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 16.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 6.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.2);
   }

   @Override
   public int getMergeSizePoints() {
      return (Integer)this.entityData.get(MERGE_SIZE_POINTS);
   }

   @Override
   public void setMergeSizePoints(int points) {
      if (points < 0) {
         points = 0;
      }

      this.entityData.set(MERGE_SIZE_POINTS, points);
   }

   public float getMergeScale() {
      return 1.0F + 0.2F * (float)this.getMergeSizePoints();
   }

   @Override
   public void onMergeSizeChanged() {
      AttributeInstance mh = this.getAttribute(Attributes.MAX_HEALTH);
      if (mh != null) {
         mh.removeModifier(MERGE_HEALTH_MOD_UUID);
         int p = this.getMergeSizePoints();
         if (p > 0) {
            double amount = 0.2 * (double)p;
            mh.addPermanentModifier(new AttributeModifier(MERGE_HEALTH_MOD_UUID, "Dulling merge max health", amount, Operation.MULTIPLY_BASE));
         }
      }

      AttributeInstance dmg = this.getAttribute(Attributes.ATTACK_DAMAGE);
      if (dmg != null) {
         dmg.removeModifier(MERGE_DAMAGE_MOD_UUID);
         int p = this.getMergeSizePoints();
         if (p > 0) {
            double S = 1.0 + 0.2 * (double)p;
            double D = Math.sqrt(S);
            double mult = D - 1.0;
            dmg.addPermanentModifier(new AttributeModifier(MERGE_DAMAGE_MOD_UUID, "Dulling merge attack damage", mult, Operation.MULTIPLY_BASE));
         }
      }

      if (this.getHealth() > this.getMaxHealth()) {
         this.setHealth(this.getMaxHealth());
      }

      this.refreshDimensions();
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

      if (this.swinging && this.lastSwing + 7L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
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
