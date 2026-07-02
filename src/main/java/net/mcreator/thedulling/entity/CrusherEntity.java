package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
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

public class CrusherEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(CrusherEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(CrusherEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(CrusherEntity.class, EntityDataSerializers.STRING);
   private static final int ENRAGED_BOULDER_COOLDOWN = 40;
   private static final int NORMAL_BOULDER_COOLDOWN_MIN = 70;
   private static final int NORMAL_BOULDER_COOLDOWN_RANDOM = 21;
   private static final double NORMAL_MIN_BOULDER_DISTANCE_SQR = 36.0;
   private static final double MAX_BOULDER_DISTANCE_SQR = 1600.0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int boulderCooldown = 50;
   String prevAnim = "empty";

   public CrusherEntity(SpawnEntity packet, Level world) {
      this((EntityType<CrusherEntity>)ThedullingModEntities.CRUSHER.get(), world);
   }

   public CrusherEntity(EntityType<CrusherEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(1.2F);
      this.boulderCooldown = this.normalBoulderCooldown();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "crusherfixed");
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
      int ANIM_TICKS = 9;
      int HIT_TICK = 5;
      int COOLDOWN_TICKS = 20;
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.6, false, 9, 5, 20));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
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
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHitIn) {
      super.dropCustomDeathLoot(source, looting, recentlyHitIn);
      this.spawnAtLocation(new ItemStack((ItemLike)ThedullingModItems.REMAINS.get()));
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
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (!EnragementManager.isEnraged(this) || !source.is(DamageTypes.EXPLOSION) && !source.is(DamageTypes.PLAYER_EXPLOSION)) {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      } else {
         return false;
      }
   }

   public void die(DamageSource source) {
      super.die(source);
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

   public void awardKillScore(Entity entity, int score, DamageSource damageSource) {
      super.awardKillScore(entity, score, damageSource);
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      if (!this.level().isClientSide) {
         if (this.boulderCooldown > 0) {
            this.boulderCooldown--;
         }

         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive() && this.boulderCooldown <= 0) {
            double distSqr = this.distanceToSqr(target);
            boolean enraged = EnragementManager.isEnraged(this);
            boolean distanceAllowed = enraged ? distSqr <= 1600.0 : distSqr >= 36.0 && distSqr <= 1600.0;
            if (distanceAllowed && this.hasLineOfSight(target)) {
               this.throwDullstoneBoulderAt(target);
               this.boulderCooldown = enraged ? 40 : this.normalBoulderCooldown();
            }
         }
      }

      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.4F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.CRUSHER.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 80.0);
      builder = builder.add(Attributes.ARMOR, 9.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 10.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 20.0);
   }

   private int normalBoulderCooldown() {
      return 70 + this.random.nextInt(21);
   }

   private void throwDullstoneBoulderAt(LivingEntity target) {
      if (!this.level().isClientSide) {
         DullstoneBoulderEntity boulder = new DullstoneBoulderEntity(
            (EntityType<? extends DullstoneBoulderEntity>)ThedullingModEntities.DULLSTONE_BOULDER.get(), this.level()
         );
         boulder.setOwner(this);
         double spawnX = this.getX();
         double spawnY = this.getY() + 1.4;
         double spawnZ = this.getZ();
         boulder.setPos(spawnX, spawnY, spawnZ);
         double dx = target.getX() - spawnX;
         double dz = target.getZ() - spawnZ;
         double distXZ = Math.sqrt(dx * dx + dz * dz);
         double dy = target.getY(0.35) - boulder.getY() + distXZ * 0.12;
         boulder.shoot(dx, dy, dz, 1.15F, 4.0F);
         this.level().addFreshEntity(boulder);
      }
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

      if (this.swinging && this.lastSwing + 3L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
