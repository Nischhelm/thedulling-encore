package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DullingChargeSystem;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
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

public class ProsecutorEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ProsecutorEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ProsecutorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ProsecutorEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int TELEPORT_COOLDOWN_TICKS = 60;
   private int teleportCooldown = 0;
   private static final double BLACKGUARD_FOLLOW_SEARCH_RADIUS = 24.0;
   private static final double BLACKGUARD_FOLLOW_FORGET_RADIUS = 36.0;
   private static final double BLACKGUARD_FOLLOW_SPEED = 1.05;
   private static final double BLACKGUARD_FOLLOW_BASE_RADIUS = 2.0;
   private static final double BLACKGUARD_FOLLOW_RING_SPACING = 0.45;
   private static final double BLACKGUARD_FOLLOW_DEST_REPATH_SQR = 1.0;
   private static final double BLACKGUARD_FOLLOW_CATCHUP_TELEPORT_SQR = 484.0;
   private static final int BLACKGUARD_FOLLOW_RESCAN_TICKS = 20;
   private static final int BLACKGUARD_TARGET_SYNC_TICKS = 4;
   private static final double PROSECUTOR_CHARGE_SUPPORT_RADIUS = 4.0;
   private static final double PROSECUTOR_CHARGE_SUPPORT_RADIUS_SQR = 16.0;
   private static final int PROSECUTOR_CHARGE_SPEND_COOLDOWN_TICKS = 40;
   private int prosecutorChargePoints = 0;
   private int prosecutorChargeSpendCooldown = 0;
   private BlackguardEntity followedBlackguard = null;
   private int blackguardFollowRescanTicks = 0;
   private int blackguardTargetSyncTicks = 0;
   String prevAnim = "empty";

   public ProsecutorEntity(SpawnEntity packet, Level world) {
      this((EntityType<ProsecutorEntity>)ThedullingModEntities.PROSECUTOR.get(), world);
   }

   public ProsecutorEntity(EntityType<ProsecutorEntity> type, Level world) {
      super(type, world);
      this.xpReward = 45;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "prosecutor_revamp");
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
      int ANIM_TICKS = 20;
      int HIT_TICK = 15;
      int COOLDOWN_TICKS = 21;
      this.goalSelector.addGoal(0, new ProsecutorEntity.FollowBlackguardGoal(this));
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.7, false, 20, 15, 21));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 0.7));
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
                  if (this.hasActiveBlackguardEscort()) {
                     return false;
                  } else if (entity == null) {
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
      this.targetSelector.addGoal(3, (new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (ProsecutorEntity.this.hasActiveBlackguardEscort()) {
               ProsecutorEntity.this.setLastHurtByMob(null);
               ProsecutorEntity.this.setTarget(null);
               return false;
            } else {
               return super.canUse();
            }
         }

         public void start() {
            if (ProsecutorEntity.this.hasActiveBlackguardEscort()) {
               ProsecutorEntity.this.setLastHurtByMob(null);
               ProsecutorEntity.this.setTarget(null);
            } else {
               super.start();
            }
         }
      }).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "prosecutormoan"));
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

   public boolean doHurtTarget(Entity victim) {
      boolean res = super.doHurtTarget(victim);
      if (res && victim instanceof LivingEntity le && !this.level().isClientSide) {
         le.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.PERSECUTED.get(), 300, 0));
      }

      return res;
   }

   public int getProsecutorChargePoints() {
      return this.prosecutorChargePoints;
   }

   public void addProsecutorChargePoints(int amount) {
      if (amount > 0) {
         this.prosecutorChargePoints = Math.max(0, this.prosecutorChargePoints + amount);
      }
   }

   public boolean consumeProsecutorChargePoint() {
      if (this.prosecutorChargePoints <= 0) {
         return false;
      } else {
         this.prosecutorChargePoints--;
         return true;
      }
   }

   private void tickProsecutorChargeSpending() {
      if (this.prosecutorChargeSpendCooldown > 0) {
         this.prosecutorChargeSpendCooldown--;
      }

      if (this.prosecutorChargePoints > 0) {
         if (this.prosecutorChargeSpendCooldown <= 0) {
            LivingEntity ally = this.findBestProsecutorChargeRecipient();
            if (ally != null) {
               DullingChargeSystem.addCharge(ally);
               this.playProsecutorChargeSound(ally);
               this.prosecutorChargePoints--;
               this.prosecutorChargeSpendCooldown = 40;
            }
         }
      }
   }

   private LivingEntity findBestProsecutorChargeRecipient() {
      if (this.level().isClientSide) {
         return null;
      } else {
         AABB box = this.getBoundingBox().inflate(4.0);
         LivingEntity best = null;
         double bestDist = 16.0;

         for (LivingEntity candidate : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isValidProsecutorChargeRecipient)) {
            double dist = this.distanceToSqr(candidate);
            if (dist <= bestDist) {
               best = candidate;
               bestDist = dist;
            }
         }

         return best;
      }
   }

   private boolean isValidProsecutorChargeRecipient(LivingEntity entity) {
      if (entity != null && entity != this && entity.isAlive()) {
         if (this.distanceToSqr(entity) > 16.0) {
            return false;
         } else {
            return !DullingChargeSystem.isDullingUnit(entity) ? false : !DullingChargeSystem.isCharged(entity);
         }
      } else {
         return false;
      }
   }

   private void playProsecutorChargeSound(LivingEntity ally) {
      if (ally != null && !this.level().isClientSide) {
         SoundEvent electricSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "electricity"));
         if (electricSound != null) {
            this.level()
               .playSound(
                  null,
                  ally.getX(),
                  ally.getY() + (double)ally.getBbHeight() * 0.5,
                  ally.getZ(),
                  electricSound,
                  ally.getSoundSource(),
                  1.25F,
                  0.85F + this.getRandom().nextFloat() * 0.3F
               );
         }
      }
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         this.tickProsecutorChargeSpending();
         if (this.teleportCooldown > 0) {
            this.teleportCooldown--;
         }

         this.updateFollowedBlackguard(false);
         if (this.hasActiveBlackguardEscort()) {
            this.syncTargetFromBlackguard();
            if (this.distanceToSqr(this.followedBlackguard) > 484.0
               && this.teleportCooldown <= 0
               && this.tryTeleportAround(this.followedBlackguard.getX(), this.followedBlackguard.getY(), this.followedBlackguard.getZ(), 3.0)) {
               this.teleportCooldown = 60;
            }
         } else {
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
               double distSq = this.distanceToSqr(target);
               if (distSq > 9.0 && distSq < 256.0 && this.teleportCooldown <= 0) {
                  Vec3 toTarget = target.position().subtract(this.position());
                  Vec3 vel = target.getDeltaMovement();
                  if (toTarget.lengthSqr() > 1.0E-4 && vel.lengthSqr() > 0.01) {
                     Vec3 toTargetNorm = toTarget.normalize();
                     Vec3 velNorm = vel.normalize();
                     double dot = toTargetNorm.dot(velNorm);
                     if (dot > 0.35 && this.teleportToIntercept(target)) {
                        this.teleportCooldown = 60;
                        return;
                     }
                  }
               }

               if (this.teleportCooldown <= 0 && distSq > 36.0 && this.teleportTowards(target)) {
                  this.teleportCooldown = 60;
               }
            } else if (this.teleportCooldown <= 0 && this.getRandom().nextInt(200) == 0 && this.teleportRandomly()) {
               this.teleportCooldown = 60;
            }
         }
      }
   }

   private boolean hasActiveBlackguardEscort() {
      return this.followedBlackguard != null && this.isValidFollowedBlackguard(this.followedBlackguard);
   }

   private boolean isValidFollowedBlackguard(BlackguardEntity blackguard) {
      if (blackguard == null) {
         return false;
      } else if (blackguard.isAlive() && !blackguard.isRemoved()) {
         return blackguard.level() != this.level() ? false : !(this.distanceToSqr(blackguard) > 1296.0);
      } else {
         return false;
      }
   }

   private boolean isValidBlackguardSearchCandidate(BlackguardEntity blackguard) {
      if (blackguard == null) {
         return false;
      } else if (blackguard.isAlive() && !blackguard.isRemoved()) {
         return blackguard.level() != this.level() ? false : !(this.distanceToSqr(blackguard) > 576.0);
      } else {
         return false;
      }
   }

   private void updateFollowedBlackguard(boolean force) {
      if (!force && this.blackguardFollowRescanTicks > 0) {
         this.blackguardFollowRescanTicks--;
         if (this.hasActiveBlackguardEscort()) {
            return;
         }
      }

      this.blackguardFollowRescanTicks = 20 + this.getRandom().nextInt(8);
      BlackguardEntity nearest = null;
      double nearestDistSqr = 576.0;

      for (BlackguardEntity blackguard : this.level()
         .getEntitiesOfClass(BlackguardEntity.class, this.getBoundingBox().inflate(24.0), this::isValidBlackguardSearchCandidate)) {
         double distSqr = this.distanceToSqr(blackguard);
         if (distSqr < nearestDistSqr) {
            nearestDistSqr = distSqr;
            nearest = blackguard;
         }
      }

      this.followedBlackguard = nearest;
      if (nearest == null) {
         this.blackguardTargetSyncTicks = 0;
      }
   }

   private void syncTargetFromBlackguard() {
      if (this.hasActiveBlackguardEscort()) {
         if (this.blackguardTargetSyncTicks > 0) {
            this.blackguardTargetSyncTicks--;
         } else {
            this.blackguardTargetSyncTicks = 4;
            LivingEntity blackguardTarget = this.followedBlackguard.getTarget();
            if (this.isValidBorrowedBlackguardTarget(blackguardTarget)) {
               if (this.getTarget() != blackguardTarget) {
                  this.setTarget(blackguardTarget);
               }
            } else if (this.getTarget() != null) {
               this.setTarget(null);
            }
         }
      }
   }

   private boolean isValidBorrowedBlackguardTarget(LivingEntity target) {
      if (target == null) {
         return false;
      } else if (!target.isAlive() || target.isRemoved()) {
         return false;
      } else if (target == this) {
         return false;
      } else if (target == this.followedBlackguard) {
         return false;
      } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), target)) {
         return false;
      } else {
         if (target instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return false;
         }

         return target.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? target.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      }
   }

   private Vec3 getBlackguardFollowDestination(BlackguardEntity blackguard) {
      int slot = Math.floorMod(this.getId(), 8);
      int ring = Math.floorMod(this.getId() / 8, 3);
      double radius = 2.0 + (double)ring * 0.45;
      double angle = (Math.PI / 4) * (double)slot + (double)blackguard.getId() * 0.37;
      double x = blackguard.getX() + Math.cos(angle) * radius;
      double y = blackguard.getY();
      double z = blackguard.getZ() + Math.sin(angle) * radius;
      return new Vec3(x, y, z);
   }

   private boolean teleportRandomly() {
      Vec3 here = this.position();
      return this.tryTeleportAround(here.x, here.y, here.z, 8.0);
   }

   private boolean teleportTowards(LivingEntity target) {
      Vec3 from = this.position();
      Vec3 to = target.position();
      Vec3 dir = to.subtract(from);
      if (dir.lengthSqr() < 1.0E-4) {
         return false;
      } else {
         dir = dir.normalize();
         double distance = Math.sqrt(from.distanceToSqr(to));
         double step = Mth.clamp(distance - 2.0, 2.0, 8.0);
         Vec3 desired = from.add(dir.scale(step));
         return this.tryTeleportAround(desired.x, desired.y, desired.z, 3.0);
      }
   }

   private boolean tryTeleportAround(double x, double y, double z, double radius) {
      if (this.level() instanceof ServerLevel serverLevel) {
         RandomSource var23 = this.getRandom();
         int minY = serverLevel.getMinBuildHeight() + 1;
         int maxY = serverLevel.getMaxBuildHeight() - 2;

         for (int i = 0; i < 16; i++) {
            double nx = x + (var23.nextDouble() * 2.0 - 1.0) * radius;
            double nz = z + (var23.nextDouble() * 2.0 - 1.0) * radius;
            int ix = Mth.floor(nx);
            int iz = Mth.floor(nz);
            int iy = Mth.clamp((int)Math.round(y) + Mth.nextInt(var23, -4, 4), minY, maxY);
            BlockPos feet = new BlockPos(ix, iy, iz);
            if (serverLevel.isLoaded(feet) && this.isTeleportDestinationSafe(serverLevel, feet)) {
               Vec3 oldPos = this.position();
               if (this.randomTeleport((double)ix + 0.5, (double)iy, (double)iz + 0.5, false)) {
                  serverLevel.playSound(null, oldPos.x, oldPos.y, oldPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
                  serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean isTeleportDestinationSafe(ServerLevel level, BlockPos feet) {
      BlockPos below = feet.below();
      BlockState ground = level.getBlockState(below);
      if (!ground.isSolid()) {
         return false;
      } else {
         EntityDimensions dims = this.getDimensions(Pose.STANDING);
         AABB box = dims.makeBoundingBox((double)feet.getX() + 0.5, (double)feet.getY(), (double)feet.getZ() + 0.5);
         return level.noCollision(this, box);
      }
   }

   private boolean teleportToIntercept(LivingEntity target) {
      Vec3 vel = target.getDeltaMovement();
      if (vel.lengthSqr() < 0.01) {
         return false;
      } else {
         Vec3 dir = vel.normalize();
         double leadBlocks = 4.0 + this.getRandom().nextDouble() * 2.0;
         Vec3 ahead = target.position().add(dir.scale(leadBlocks));
         return this.tryTeleportAround(ahead.x, ahead.y, ahead.z, 2.5);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("ProsecutorChargePoints", this.prosecutorChargePoints);
      compound.putInt("ProsecutorChargeSpendCooldown", this.prosecutorChargeSpendCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.prosecutorChargePoints = Math.max(0, compound.getInt("ProsecutorChargePoints"));
      this.prosecutorChargeSpendCooldown = Math.max(0, compound.getInt("ProsecutorChargeSpendCooldown"));
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 15.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 10.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.5);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState attackingPredicate(AnimationState event) {
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 20L <= this.level().getGameTime()) {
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

   private static class FollowBlackguardGoal extends Goal {
      private final ProsecutorEntity mob;

      private FollowBlackguardGoal(ProsecutorEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         this.mob.updateFollowedBlackguard(false);
         return this.mob.hasActiveBlackguardEscort();
      }

      public boolean canContinueToUse() {
         return this.mob.hasActiveBlackguardEscort();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         BlackguardEntity blackguard = this.mob.followedBlackguard;
         if (blackguard != null && this.mob.isValidFollowedBlackguard(blackguard)) {
            this.mob.syncTargetFromBlackguard();
            LivingEntity blackguardTarget = blackguard.getTarget();
            if (blackguardTarget != null && blackguardTarget.isAlive()) {
               this.mob.getLookControl().setLookAt(blackguardTarget, 30.0F, 30.0F);
            } else {
               this.mob.getLookControl().setLookAt(blackguard, 30.0F, 30.0F);
            }

            Vec3 destination = this.mob.getBlackguardFollowDestination(blackguard);
            if (this.mob.distanceToSqr(destination) > 1.0) {
               this.mob.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.05);
            } else {
               this.mob.getNavigation().stop();
            }
         } else {
            this.mob.followedBlackguard = null;
            this.mob.getNavigation().stop();
         }
      }

      public void stop() {
         if (!this.mob.hasActiveBlackguardEscort()) {
            this.mob.followedBlackguard = null;
         }
      }
   }

   @EventBusSubscriber(
      modid = "thedulling"
   )
   public static class ProsecutorEvents {
      @SubscribeEvent
      public static void onLivingDeath(LivingDeathEvent event) {
         if (event.getSource().getEntity() instanceof ProsecutorEntity prosecutor) {
            if (event.getEntity().level() instanceof ServerLevel level) {
               LivingEntity victim = event.getEntity();
               BlockPos pos = victim.blockPosition();
               level.setBlock(pos, ((Block)ThedullingModBlocks.DULLNODE.get()).defaultBlockState(), 3);
               prosecutor.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 0));
               prosecutor.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 0));
               if (DullingChargeSystem.isCharged(prosecutor)) {
                  prosecutor.addProsecutorChargePoints(1);
               } else {
                  DullingChargeSystem.addCharge(prosecutor);
               }
            }
         }
      }
   }
}
