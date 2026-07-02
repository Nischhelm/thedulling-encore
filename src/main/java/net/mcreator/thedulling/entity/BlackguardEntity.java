package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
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

public class BlackguardEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(BlackguardEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(BlackguardEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(BlackguardEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int LUNGE_COOLDOWN_TICKS = 45;
   private static final double LUNGE_MIN_DISTANCE_SQR = 9.0;
   private static final double LUNGE_MAX_DISTANCE_SQR = 144.0;
   private static final double LUNGE_HORIZONTAL_BOOST = 2.45;
   private static final double LUNGE_UP_BOOST = 0.34;
   private static final int LUNGE_ACTIVE_SLASH_TICKS = 14;
   private static final float LUNGE_SLASH_DAMAGE = 5.0F;
   private static final int PROJECTILE_DODGE_COOLDOWN_TICKS = 12;
   private static final int PROJECTILE_SCAN_INTERVAL = 2;
   private static final double PROJECTILE_SCAN_RADIUS = 7.5;
   private static final double PROJECTILE_DODGE_LINE_RADIUS = 1.45;
   private static final double PROJECTILE_DODGE_STRENGTH = 1.15;
   private static final double PROJECTILE_DODGE_SAFETY_CHECK_DISTANCE = 2.0;
   private static final int SHADE_TELEPORT_MIN_COOLDOWN = 60;
   private static final int SHADE_TELEPORT_RANDOM_COOLDOWN = 21;
   private static final int SHADE_TELEPORT_SHOT_DELAY = 2;
   private static final int SHADE_TELEPORT_LOCKOUT_TICKS = 20;
   private static final double SHADE_TELEPORT_MIN_RANGE = 6.0;
   private static final double SHADE_TELEPORT_MAX_RANGE = 9.0;
   private static final int SHADE_TELEPORT_ATTEMPTS = 48;
   private static final int PAIR_SCAN_INTERVAL_TICKS = 20;
   private static final double PAIR_SEARCH_RADIUS = 10.0;
   private static final double PAIR_APPROACH_SPEED = 1.05;
   private static final double PAIR_FORM_DISTANCE_SQR = 5.522500000000001;
   private static final float PAIR_FULL_HEALTH_EPSILON = 0.05F;
   private static final double RIDER_BACK_OFFSET = 0.36;
   private static final double RIDER_Y_FACTOR = 0.77;
   private static final int RIDER_SOUL_MIN_COOLDOWN = 32;
   private static final int RIDER_SOUL_RANDOM_COOLDOWN = 17;
   private int lungeCooldownTicks = 0;
   private int activeLungeSlashTicks = 0;
   private boolean lungeSlashHit = false;
   private UUID lungeSlashTargetUuid = null;
   private int dodgeCooldownTicks = 0;
   private int projectileScanCooldown = 0;
   private int shadeTeleportCooldown = 40;
   private int shadeTeleportShotDelay = 0;
   private int shadeTeleportLockoutTicks = 0;
   private UUID shadeTeleportTargetUuid = null;
   private UUID syntheticMountUuid = null;
   private UUID syntheticRiderUuid = null;
   private UUID pairingTargetUuid = null;
   private int pairScanCooldownTicks = 10;
   private int riderSoulCooldownTicks = 20;
   String prevAnim = "empty";

   public BlackguardEntity(SpawnEntity packet, Level world) {
      this((EntityType<BlackguardEntity>)ThedullingModEntities.BLACKGUARD.get(), world);
   }

   public BlackguardEntity(EntityType<BlackguardEntity> type, Level world) {
      super(type, world);
      this.xpReward = 50;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "blackguard3");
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
      int COOLDOWN_TICKS = 11;
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.8, false, 10, 5, 11));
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
                  if (this.isSyntheticBackRider()) {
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dull_growl_guttural"));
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
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         boolean result = super.hurt(source, amount);
         if (result && !this.level().isClientSide) {
            this.checkSyntheticPairHealthAndDismount();
         }

         return result;
      }
   }

   public boolean canAttack(LivingEntity target) {
      return this.isSyntheticBackRider() ? false : super.canAttack(target);
   }

   public boolean doHurtTarget(Entity victim) {
      if (this.isSyntheticBackRider()) {
         return false;
      } else {
         boolean res = super.doHurtTarget(victim);
         if (res && victim instanceof LivingEntity le && !this.level().isClientSide) {
            le.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.BLEEDING.get(), 200, 0, false, false, false));
         }

         return res;
      }
   }

   public boolean isPushable() {
      return !this.isSyntheticBackRider() && super.isPushable();
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("BlackguardLungeCooldown", this.lungeCooldownTicks);
      compound.putInt("BlackguardDodgeCooldown", this.dodgeCooldownTicks);
      compound.putInt("BlackguardShadeCooldown", this.shadeTeleportCooldown);
      compound.putInt("BlackguardShadeShotDelay", this.shadeTeleportShotDelay);
      compound.putInt("BlackguardShadeLockout", this.shadeTeleportLockoutTicks);
      if (this.shadeTeleportTargetUuid != null) {
         compound.putUUID("BlackguardShadeTarget", this.shadeTeleportTargetUuid);
      }

      if (this.syntheticMountUuid != null) {
         compound.putUUID("BlackguardSyntheticMount", this.syntheticMountUuid);
      }

      if (this.syntheticRiderUuid != null) {
         compound.putUUID("BlackguardSyntheticRider", this.syntheticRiderUuid);
      }

      compound.putInt("BlackguardPairScanCooldown", this.pairScanCooldownTicks);
      compound.putInt("BlackguardRiderSoulCooldown", this.riderSoulCooldownTicks);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.lungeCooldownTicks = compound.getInt("BlackguardLungeCooldown");
      this.dodgeCooldownTicks = compound.getInt("BlackguardDodgeCooldown");
      this.shadeTeleportCooldown = compound.getInt("BlackguardShadeCooldown");
      this.shadeTeleportShotDelay = compound.getInt("BlackguardShadeShotDelay");
      this.shadeTeleportLockoutTicks = compound.getInt("BlackguardShadeLockout");
      this.shadeTeleportTargetUuid = compound.hasUUID("BlackguardShadeTarget") ? compound.getUUID("BlackguardShadeTarget") : null;
      this.syntheticMountUuid = compound.hasUUID("BlackguardSyntheticMount") ? compound.getUUID("BlackguardSyntheticMount") : null;
      this.syntheticRiderUuid = compound.hasUUID("BlackguardSyntheticRider") ? compound.getUUID("BlackguardSyntheticRider") : null;
      this.pairScanCooldownTicks = compound.getInt("BlackguardPairScanCooldown");
      this.riderSoulCooldownTicks = compound.getInt("BlackguardRiderSoulCooldown");
      if (this.syntheticMountUuid != null) {
         this.lockSyntheticRiderPhysics();
      } else {
         this.noPhysics = false;
      }
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         if (this.isAlive()) {
            this.tickSyntheticPairLinkValidity();
            this.checkSyntheticPairHealthAndDismount();
            if (this.isSyntheticBackRider()) {
               this.tickSyntheticRiderBehavior();
            } else {
               this.tickBlackguardTimers();
               this.tickLungeSlashHitCheck();
               this.tickShadeTeleportShot();
               if (this.shadeTeleportLockoutTicks <= 0) {
                  this.tickProjectileDodge();
               }

               if (!this.tickIdlePairingBehavior()) {
                  LivingEntity target = this.getTarget();
                  if (target != null && target.isAlive()) {
                     this.tickShadeTeleport(target);
                     if (this.shadeTeleportLockoutTicks <= 0) {
                        this.tickBlackguardLunge(target);
                     }
                  }
               }
            }
         }
      }
   }

   private void tickBlackguardTimers() {
      if (this.lungeCooldownTicks > 0) {
         this.lungeCooldownTicks--;
      }

      if (this.dodgeCooldownTicks > 0) {
         this.dodgeCooldownTicks--;
      }

      if (this.projectileScanCooldown > 0) {
         this.projectileScanCooldown--;
      }

      if (this.shadeTeleportCooldown > 0) {
         this.shadeTeleportCooldown--;
      }

      if (this.shadeTeleportLockoutTicks > 0) {
         this.shadeTeleportLockoutTicks--;
      }
   }

   private boolean isSyntheticBackRider() {
      return this.syntheticMountUuid != null;
   }

   private boolean isSyntheticMount() {
      return this.syntheticRiderUuid != null;
   }

   private boolean hasSyntheticPair() {
      return this.syntheticMountUuid != null || this.syntheticRiderUuid != null;
   }

   private void lockSyntheticRiderPhysics() {
      this.noPhysics = true;
      this.setNoGravity(true);
      this.setDeltaMovement(Vec3.ZERO);
      this.fallDistance = 0.0F;
      this.hasImpulse = true;
      this.hurtMarked = true;
   }

   private void unlockSyntheticRiderPhysics() {
      this.noPhysics = false;
      this.setNoGravity(false);
      this.setDeltaMovement(Vec3.ZERO);
      this.fallDistance = 0.0F;
      this.hasImpulse = true;
      this.hurtMarked = true;
   }

   private BlackguardEntity getSyntheticMount() {
      if (this.syntheticMountUuid == null) {
         return null;
      } else if (this.level() instanceof ServerLevel serverLevel) {
         return serverLevel.getEntity(this.syntheticMountUuid) instanceof BlackguardEntity blackguard ? blackguard : null;
      } else {
         return null;
      }
   }

   private BlackguardEntity getSyntheticRider() {
      if (this.syntheticRiderUuid == null) {
         return null;
      } else if (this.level() instanceof ServerLevel serverLevel) {
         return serverLevel.getEntity(this.syntheticRiderUuid) instanceof BlackguardEntity blackguard ? blackguard : null;
      } else {
         return null;
      }
   }

   private boolean isFullHealthForPairing() {
      return this.getHealth() >= this.getMaxHealth() - 0.05F;
   }

   private boolean canStartPairing() {
      if (!this.isAlive()) {
         return false;
      } else if (this.hasSyntheticPair()) {
         return false;
      } else if (this.getTarget() != null) {
         return false;
      } else if (!this.isFullHealthForPairing()) {
         return false;
      } else {
         return this.shadeTeleportShotDelay > 0 ? false : this.activeLungeSlashTicks <= 0;
      }
   }

   private boolean isValidPairPartner(BlackguardEntity other) {
      if (other == null) {
         return false;
      } else if (other == this) {
         return false;
      } else if (!other.isAlive()) {
         return false;
      } else if (other.level() != this.level()) {
         return false;
      } else if (other.hasSyntheticPair()) {
         return false;
      } else if (other.getTarget() != null) {
         return false;
      } else if (!other.isFullHealthForPairing()) {
         return false;
      } else {
         return other.pairingTargetUuid != null && !this.getUUID().equals(other.pairingTargetUuid) ? false : this.hasLineOfSight(other);
      }
   }

   private boolean tickIdlePairingBehavior() {
      if (!this.canStartPairing()) {
         this.clearPairingTargetOnly();
         return false;
      } else if (this.pairingTargetUuid != null) {
         BlackguardEntity partner = this.getBlackguardByUuid(this.pairingTargetUuid);
         if (!this.isValidPairPartner(partner)) {
            if (partner != null && this.getUUID().equals(partner.pairingTargetUuid)) {
               partner.pairingTargetUuid = null;
            }

            this.clearPairingTargetOnly();
            return false;
         } else {
            this.getNavigation().moveTo(partner, 1.05);
            if (partner.pairingTargetUuid == null) {
               partner.pairingTargetUuid = this.getUUID();
            }

            if (this.distanceToSqr(partner) <= 5.522500000000001 && this.getId() <= partner.getId()) {
               this.establishSyntheticPair(this, partner);
            }

            return true;
         }
      } else if (this.pairScanCooldownTicks > 0) {
         this.pairScanCooldownTicks--;
         return false;
      } else {
         this.pairScanCooldownTicks = 20 + this.getRandom().nextInt(8);
         BlackguardEntity best = null;
         double bestDistSqr = Double.MAX_VALUE;
         AABB scanBox = this.getBoundingBox().inflate(10.0);

         for (BlackguardEntity other : this.level().getEntitiesOfClass(BlackguardEntity.class, scanBox)) {
            if (this.isValidPairPartner(other)) {
               double distSqr = this.distanceToSqr(other);
               if (distSqr < bestDistSqr) {
                  bestDistSqr = distSqr;
                  best = other;
               }
            }
         }

         if (best != null) {
            this.pairingTargetUuid = best.getUUID();
            best.pairingTargetUuid = this.getUUID();
            this.getNavigation().moveTo(best, 1.05);
            best.getNavigation().moveTo(this, 1.05);
            return true;
         } else {
            return false;
         }
      }
   }

   private BlackguardEntity getBlackguardByUuid(UUID uuid) {
      if (uuid == null) {
         return null;
      } else if (this.level() instanceof ServerLevel serverLevel) {
         return serverLevel.getEntity(uuid) instanceof BlackguardEntity blackguard ? blackguard : null;
      } else {
         return null;
      }
   }

   private void establishSyntheticPair(BlackguardEntity a, BlackguardEntity b) {
      if (a != null && b != null) {
         if (a.isAlive() && b.isAlive()) {
            if (!a.hasSyntheticPair() && !b.hasSyntheticPair()) {
               if (a.isFullHealthForPairing() && b.isFullHealthForPairing()) {
                  if (a.getTarget() == null && b.getTarget() == null) {
                     BlackguardEntity mount;
                     BlackguardEntity rider;
                     if (a.getId() <= b.getId()) {
                        mount = a;
                        rider = b;
                     } else {
                        mount = b;
                        rider = a;
                     }

                     mount.syntheticMountUuid = null;
                     mount.syntheticRiderUuid = rider.getUUID();
                     mount.pairingTargetUuid = null;
                     rider.syntheticMountUuid = mount.getUUID();
                     rider.syntheticRiderUuid = null;
                     rider.pairingTargetUuid = null;
                     rider.riderSoulCooldownTicks = 12 + rider.getRandom().nextInt(16);
                     mount.getNavigation().stop();
                     rider.getNavigation().stop();
                     rider.setTarget(null);
                     rider.lockSyntheticRiderPhysics();
                     rider.attachToSyntheticMount(mount);
                  }
               }
            }
         }
      }
   }

   private void clearPairingTargetOnly() {
      this.pairingTargetUuid = null;
   }

   private void tickSyntheticPairLinkValidity() {
      if (this.isSyntheticBackRider()) {
         BlackguardEntity mount = this.getSyntheticMount();
         if (mount == null || !mount.isAlive() || mount.syntheticRiderUuid == null || !this.getUUID().equals(mount.syntheticRiderUuid)) {
            this.syntheticMountUuid = null;
            this.pairingTargetUuid = null;
            this.unlockSyntheticRiderPhysics();
         }
      }

      if (this.isSyntheticMount()) {
         BlackguardEntity rider = this.getSyntheticRider();
         if (rider == null || !rider.isAlive() || rider.syntheticMountUuid == null || !this.getUUID().equals(rider.syntheticMountUuid)) {
            this.syntheticRiderUuid = null;
            this.pairingTargetUuid = null;
         }
      }
   }

   private void checkSyntheticPairHealthAndDismount() {
      if (this.hasSyntheticPair()) {
         BlackguardEntity mount = this.isSyntheticBackRider() ? this.getSyntheticMount() : this;
         BlackguardEntity rider = this.isSyntheticBackRider() ? this : this.getSyntheticRider();
         if (mount != null && rider != null) {
            boolean mountLow = mount.getHealth() <= mount.getMaxHealth() * 0.5F;
            boolean riderLow = rider.getHealth() <= rider.getMaxHealth() * 0.5F;
            if (mountLow || riderLow) {
               mount.dismountSyntheticPair();
            }
         } else {
            this.dismountSyntheticPair();
         }
      }
   }

   private void dismountSyntheticPair() {
      BlackguardEntity mount = this.isSyntheticBackRider() ? this.getSyntheticMount() : this;
      BlackguardEntity rider = this.isSyntheticBackRider() ? this : this.getSyntheticRider();
      if (mount != null) {
         mount.syntheticRiderUuid = null;
         mount.syntheticMountUuid = null;
         mount.pairingTargetUuid = null;
         mount.pairScanCooldownTicks = 20;
      }

      if (rider != null) {
         rider.syntheticMountUuid = null;
         rider.syntheticRiderUuid = null;
         rider.pairingTargetUuid = null;
         rider.pairScanCooldownTicks = 20;
         rider.unlockSyntheticRiderPhysics();
         rider.getNavigation().stop();
         if (mount != null) {
            Vec3 side = mount.getLookAngle();
            side = new Vec3(-side.z, 0.0, side.x);
            if (side.lengthSqr() < 1.0E-6) {
               side = new Vec3(1.0, 0.0, 0.0);
            }

            side = side.normalize().scale(0.9);
            rider.moveTo(mount.getX() + side.x, mount.getY(), mount.getZ() + side.z, rider.getYRot(), rider.getXRot());
            rider.hasImpulse = true;
         }
      }
   }

   private void tickSyntheticRiderBehavior() {
      BlackguardEntity mount = this.getSyntheticMount();
      if (mount != null && mount.isAlive()) {
         this.attachToSyntheticMount(mount);
         this.getNavigation().stop();
         this.setTarget(null);
         LivingEntity target = mount.getTarget();
         if (target != null && target.isAlive()) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.setYHeadRot(mount.getYHeadRot());
            if (this.riderSoulCooldownTicks > 0) {
               this.riderSoulCooldownTicks--;
            } else if (!this.hasLineOfSight(target)) {
               this.riderSoulCooldownTicks = 8;
            } else {
               this.fireTorturedSoulCone(target);
               this.playRiderSoulCastEffects();
               this.riderSoulCooldownTicks = 32 + this.getRandom().nextInt(18);
            }
         } else {
            if (this.riderSoulCooldownTicks > 12) {
               this.riderSoulCooldownTicks = 12;
            }
         }
      } else {
         this.syntheticMountUuid = null;
         this.unlockSyntheticRiderPhysics();
      }
   }

   private void attachToSyntheticMount(BlackguardEntity mount) {
      if (mount != null) {
         Vec3 look = mount.getLookAngle();
         Vec3 horizontalLook = new Vec3(look.x, 0.0, look.z);
         if (horizontalLook.lengthSqr() < 1.0E-6) {
            horizontalLook = new Vec3(0.0, 0.0, 1.0);
         }

         Vec3 backOffset = horizontalLook.normalize().scale(-0.36);
         double x = mount.getX() + backOffset.x;
         double y = mount.getY() + (double)mount.getBbHeight() * 0.77;
         double z = mount.getZ() + backOffset.z;
         this.lockSyntheticRiderPhysics();
         this.moveTo(x, y, z, mount.getYRot(), this.getXRot());
         this.setYBodyRot(mount.yBodyRot);
         this.setYHeadRot(mount.getYHeadRot());
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
         this.hasImpulse = true;
         this.hurtMarked = true;
      }
   }

   private void playRiderSoulCastEffects() {
      if (this.level() instanceof ServerLevel serverLevel) {
         Vec3 var3 = this.getEyePosition().subtract(0.0, 0.08, 0.0);
         this.swing(InteractionHand.MAIN_HAND, true);
         this.playBlackguardSound("flames", var3.x, var3.y, var3.z, 0.9F, 0.82F, 0.28F);
         serverLevel.sendParticles(ParticleTypes.SQUID_INK, var3.x, var3.y, var3.z, 8, 0.22, 0.18, 0.22, 0.045);
      }
   }

   private void tickBlackguardLunge(LivingEntity target) {
      if (!this.isSyntheticBackRider()) {
         if (target != null && target.isAlive()) {
            if (this.lungeCooldownTicks <= 0) {
               if (this.onGround()) {
                  if (this.hasLineOfSight(target)) {
                     double distSqr = this.distanceToSqr(target);
                     if (!(distSqr < 9.0) && !(distSqr > 144.0)) {
                        Vec3 selfCenter = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
                        Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
                        double dx = targetCenter.x - selfCenter.x;
                        double dz = targetCenter.z - selfCenter.z;
                        double dy = Math.max(0.0, targetCenter.y - selfCenter.y);
                        Vec3 dir = new Vec3(dx, dy, dz);
                        if (!(dir.lengthSqr() < 1.0E-6)) {
                           dir = dir.normalize();
                           this.setDeltaMovement(this.getDeltaMovement().add(dir.x * 2.45, 0.34 + dir.y * 0.55, dir.z * 2.45));
                           this.hasImpulse = true;
                           this.lungeCooldownTicks = 45;
                           this.activeLungeSlashTicks = 14;
                           this.lungeSlashHit = false;
                           this.lungeSlashTargetUuid = target.getUUID();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void tickLungeSlashHitCheck() {
      if (this.activeLungeSlashTicks <= 0) {
         this.lungeSlashTargetUuid = null;
         this.lungeSlashHit = false;
      } else {
         this.activeLungeSlashTicks--;
         if (!this.lungeSlashHit && this.lungeSlashTargetUuid != null) {
            if (this.level() instanceof ServerLevel serverLevel) {
               if (serverLevel.getEntity(this.lungeSlashTargetUuid) instanceof LivingEntity target && target.isAlive()) {
                  AABB myBox = this.getBoundingBox().inflate(0.45);
                  AABB targetBox = target.getBoundingBox().inflate(0.45);
                  if (!myBox.intersects(targetBox)) {
                     double hitRange = (double)this.getBbWidth() * 0.5 + (double)target.getBbWidth() * 0.5 + 0.85;
                     if (this.distanceToSqr(target) > hitRange * hitRange) {
                        return;
                     }
                  }

                  this.lungeSlashHit = true;
                  target.hurt(this.blackguardBoneDamage(), 5.0F);
                  serverLevel.sendParticles(
                     ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + (double)target.getBbHeight() * 0.55, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0
                  );
                  this.playBlackguardSound("scytheslice", target.getX(), target.getY(), target.getZ(), 1.0F, 0.88F, 0.24F);
                  this.swing(InteractionHand.MAIN_HAND, true);
                  return;
               }
            }
         }
      }
   }

   private DamageSource blackguardBoneDamage() {
      if (this.level() instanceof ServerLevel serverLevel) {
         ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "bone_damage"));
         Holder<DamageType> holder = serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
         return new DamageSource(holder, this);
      } else {
         return this.damageSources().mobAttack(this);
      }
   }

   private void tickProjectileDodge() {
      if (!this.isSyntheticBackRider()) {
         if (this.dodgeCooldownTicks <= 0) {
            if (this.onGround()) {
               if (!this.isInWaterRainOrBubble() && !this.isInLava()) {
                  if (this.projectileScanCooldown <= 0) {
                     this.projectileScanCooldown = 2;
                     AABB box = this.getBoundingBox().inflate(7.5);

                     for (Projectile projectile : this.level().getEntitiesOfClass(Projectile.class, box)) {
                        if (projectile != null
                           && projectile.isAlive()
                           && projectile.getType() != ThedullingModEntities.DULLSHOT.get()
                           && projectile.getOwner() != this) {
                           Vec3 velocity = projectile.getDeltaMovement();
                           double velocitySqr = velocity.lengthSqr();
                           if (!(velocitySqr < 1.0E-6)) {
                              Vec3 projectileCenter = projectile.position().add(0.0, (double)projectile.getBbHeight() * 0.5, 0.0);
                              Vec3 myCenter = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
                              Vec3 toMe = myCenter.subtract(projectileCenter);
                              double closing = velocity.dot(toMe);
                              if (!(closing <= 0.0)) {
                                 Vec3 cross = toMe.cross(velocity);
                                 double distToLine = cross.length() / Math.sqrt(velocitySqr);
                                 if (distToLine <= 1.45) {
                                    if (this.performSmartSideDash(velocity, projectile)) {
                                       this.dodgeCooldownTicks = 12;
                                    }
                                    break;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean performSmartSideDash(Vec3 projectileVelocity, Projectile projectile) {
      Vec3 lateral = new Vec3(-projectileVelocity.z, 0.0, projectileVelocity.x);
      if (lateral.lengthSqr() < 1.0E-6) {
         return false;
      } else {
         lateral = lateral.normalize();
         Vec3 left = lateral.scale(1.15);
         Vec3 right = left.scale(-1.0);
         boolean leftSafe = this.isSafeDodgeVector(left);
         boolean rightSafe = this.isSafeDodgeVector(right);
         if (!leftSafe && !rightSafe) {
            return false;
         } else {
            Vec3 chosen;
            if (leftSafe && rightSafe) {
               Vec3 leftDestination = this.position().add(left.normalize().scale(2.0));
               Vec3 rightDestination = this.position().add(right.normalize().scale(2.0));
               double leftDist = leftDestination.distanceToSqr(projectile.position());
               double rightDist = rightDestination.distanceToSqr(projectile.position());
               chosen = leftDist >= rightDist ? left : right;
            } else {
               chosen = leftSafe ? left : right;
            }

            this.setDeltaMovement(this.getDeltaMovement().add(chosen.x, 0.16, chosen.z));
            this.hasImpulse = true;
            return true;
         }
      }
   }

   private boolean isSafeDodgeVector(Vec3 dodgeVector) {
      if (dodgeVector.lengthSqr() < 1.0E-6) {
         return false;
      } else {
         Vec3 check = this.position().add(dodgeVector.normalize().scale(2.0));
         BlockPos feet = BlockPos.containing(check.x, this.getY(), check.z);
         return this.isStandablePosition(feet);
      }
   }

   private void tickShadeTeleport(LivingEntity target) {
      if (!this.isSyntheticBackRider()) {
         if (target != null && target.isAlive()) {
            if (this.shadeTeleportCooldown <= 0) {
               if (this.shadeTeleportShotDelay <= 0) {
                  BlockPos teleportPos = this.findShadeTeleportPosition(target);
                  if (teleportPos == null) {
                     this.shadeTeleportCooldown = 10;
                  } else {
                     this.performShadeTeleport(teleportPos, target);
                  }
               }
            }
         }
      }
   }

   private BlockPos findShadeTeleportPosition(LivingEntity target) {
      if (target != null && target.isAlive()) {
         for (int i = 0; i < 48; i++) {
            double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
            double range = 6.0 + this.getRandom().nextDouble() * 3.0;
            double x = target.getX() + Math.cos(angle) * range;
            double z = target.getZ() + Math.sin(angle) * range;
            int yOffset = this.getRandom().nextInt(7) - 3;
            BlockPos base = BlockPos.containing(x, target.getY() + (double)yOffset, z);
            BlockPos standable = this.findNearbyStandablePosition(base);
            if (standable != null) {
               double centerX = (double)standable.getX() + 0.5;
               double centerY = (double)standable.getY();
               double centerZ = (double)standable.getZ() + 0.5;
               double distSqr = target.distanceToSqr(centerX, centerY, centerZ);
               if (!(distSqr < 36.0)
                  && !(distSqr > 81.0)
                  && this.hasClearLineFromPositionToTarget(new Vec3(centerX, centerY + (double)this.getEyeHeight(), centerZ), target)) {
                  return standable;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private BlockPos findNearbyStandablePosition(BlockPos base) {
      for (int dy = 2; dy >= -4; dy--) {
         BlockPos pos = base.offset(0, dy, 0);
         if (this.isStandablePosition(pos)) {
            return pos;
         }
      }

      return null;
   }

   private boolean isStandablePosition(BlockPos feet) {
      if (feet == null) {
         return false;
      } else {
         BlockPos below = feet.below();
         BlockPos head = feet.above();
         BlockState belowState = this.level().getBlockState(below);
         BlockState feetState = this.level().getBlockState(feet);
         BlockState headState = this.level().getBlockState(head);
         FluidState belowFluid = this.level().getFluidState(below);
         FluidState feetFluid = this.level().getFluidState(feet);
         FluidState headFluid = this.level().getFluidState(head);
         if (belowFluid.isEmpty() && feetFluid.isEmpty() && headFluid.isEmpty()) {
            if (!belowState.isFaceSturdy(this.level(), below, Direction.UP)) {
               return false;
            } else {
               return !feetState.getCollisionShape(this.level(), feet).isEmpty() ? false : headState.getCollisionShape(this.level(), head).isEmpty();
            }
         } else {
            return false;
         }
      }
   }

   private boolean hasClearLineFromPositionToTarget(Vec3 fromEye, LivingEntity target) {
      Vec3 targetEye = target.getEyePosition();
      HitResult hit = this.level().clip(new ClipContext(fromEye, targetEye, Block.COLLIDER, Fluid.NONE, this));
      return hit.getType() == Type.MISS;
   }

   private void performShadeTeleport(BlockPos teleportPos, LivingEntity target) {
      if (this.level() instanceof ServerLevel serverLevel) {
         BlackguardEntity var11 = this.getSyntheticRider();
         this.spawnShadeBurst(serverLevel, this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0));
         if (var11 != null && var11.isAlive()) {
            this.spawnShadeBurst(serverLevel, var11.position().add(0.0, (double)var11.getBbHeight() * 0.5, 0.0));
         }

         double x = (double)teleportPos.getX() + 0.5;
         double y = (double)teleportPos.getY();
         double z = (double)teleportPos.getZ() + 0.5;
         this.moveTo(x, y, z, this.getYRot(), this.getXRot());
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
         this.hasImpulse = true;
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (var11 != null && var11.isAlive()) {
            var11.attachToSyntheticMount(this);
         }

         this.spawnShadeBurst(serverLevel, new Vec3(x, y + (double)this.getBbHeight() * 0.5, z));
         if (var11 != null && var11.isAlive()) {
            this.spawnShadeBurst(serverLevel, var11.position().add(0.0, (double)var11.getBbHeight() * 0.5, 0.0));
         }

         this.playBlackguardSound("wraithteleport", x, y, z, 1.1F, 0.85F, 0.3F);
         this.shadeTeleportShotDelay = 2;
         this.shadeTeleportTargetUuid = target.getUUID();
         this.shadeTeleportLockoutTicks = 20;
         this.shadeTeleportCooldown = 60 + this.getRandom().nextInt(21);
         this.lungeCooldownTicks = Math.max(this.lungeCooldownTicks, 20);
         this.dodgeCooldownTicks = Math.max(this.dodgeCooldownTicks, 20);
      }
   }

   private void spawnShadeBurst(ServerLevel serverLevel, Vec3 pos) {
      serverLevel.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y, pos.z, 28, 0.45, 0.45, 0.45, 0.08);
   }

   private void tickShadeTeleportShot() {
      if (this.shadeTeleportShotDelay > 0) {
         this.shadeTeleportShotDelay--;
         if (this.shadeTeleportShotDelay <= 0) {
            if (this.level() instanceof ServerLevel serverLevel) {
               if (this.shadeTeleportTargetUuid != null) {
                  if (serverLevel.getEntity(this.shadeTeleportTargetUuid) instanceof LivingEntity target && target.isAlive()) {
                     this.fireTorturedSoulCone(target);
                     return;
                  }
               }
            }
         }
      }
   }

   private void fireTorturedSoulCone(LivingEntity target) {
      if (target != null && target.isAlive()) {
         Vec3 from = this.getEyePosition().subtract(0.0, 0.1, 0.0);
         Vec3 to = target.getEyePosition();
         Vec3 dir = to.subtract(from);
         if (!(dir.lengthSqr() < 1.0E-6)) {
            double dx = dir.x;
            double dy = dir.y;
            double dz = dir.z;
            double[] spread = new double[]{-30.0, 0.0, 30.0};

            for (double deg : spread) {
               if (((EntityType)ThedullingModEntities.TORTURED_SOUL.get()).create(this.level()) instanceof Projectile projectile) {
                  projectile.setOwner(this);
                  projectile.setPos(from.x, from.y, from.z);
                  double rad = Math.toRadians(deg);
                  double cos = Math.cos(rad);
                  double sin = Math.sin(rad);
                  double rdx = dx * cos - dz * sin;
                  double rdz = dx * sin + dz * cos;
                  projectile.shoot(rdx, dy, rdz, 1.25F, 0.0F);
                  this.level().addFreshEntity(projectile);
               }
            }
         }
      }
   }

   private void playBlackguardSound(String path, double x, double y, double z, float volume, float basePitch, float randomPitchRange) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", path));
      if (sound != null) {
         this.level().playSound(null, x, y, z, sound, SoundSource.HOSTILE, volume, basePitch + this.getRandom().nextFloat() * randomPitchRange);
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
      builder = builder.add(Attributes.MAX_HEALTH, 50.0);
      builder = builder.add(Attributes.ARMOR, 6.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 7.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (this.isSyntheticBackRider()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
         } else if ((event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) && !this.isAggressive()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         } else {
            return this.isAggressive() && event.isMoving()
               ? event.setAndContinue(RawAnimation.begin().thenLoop("walk2"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
         }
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
