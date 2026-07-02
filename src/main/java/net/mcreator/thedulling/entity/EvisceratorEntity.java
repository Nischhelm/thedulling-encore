package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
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

public class EvisceratorEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Float> TORSO_YAW = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> TORSO_PITCH = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> RIGHT_BARREL_YAW = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> RIGHT_BARREL_PITCH = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> LEFT_BARREL_YAW = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> LEFT_BARREL_PITCH = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> RIGHT_SPIN = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> LEFT_SPIN = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Boolean> FORCE_WALK = SynchedEntityData.defineId(EvisceratorEntity.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final float TORSO_TRACK_SPEED_DEG = 2.0F;
   private static final float BARREL_TRACK_SPEED_DEG = 1.0F;
   private static final float TORSO_MAX_UP = 35.0F;
   private static final float TORSO_MAX_DOWN = -25.0F;
   private static final float BARREL_MAX_UP = 70.0F;
   private static final float BARREL_MAX_DOWN = -45.0F;
   private static final int SPIN_TRANSITION_TICKS = 40;
   private static final float START_FIRE_INTERVAL_TICKS = 10.0F;
   private static final float MAX_FIRE_INTERVAL_TICKS = 2.0F;
   private static final Vec3 TORSO_PIVOT_LOCAL = new Vec3(0.0, 1.5625, 0.125);
   private static final Vec3 RIGHT_BARRELJOINT_PIVOT_LOCAL = new Vec3(-1.35625, 1.140625, -0.1796875);
   private static final Vec3 LEFT_BARRELJOINT_PIVOT_LOCAL = new Vec3(1.34375, 1.140625, -0.1796875);
   private static final Vec3 RIGHT_BARREL_CENTER_LOCAL = new Vec3(-1.35625, 1.046875, -0.9296875);
   private static final Vec3 LEFT_BARREL_CENTER_LOCAL = new Vec3(1.34375, 1.046875, -0.9296875);
   private static final int OVERHEAT_SHOT_THRESHOLD = 50;
   private static final int OVERHEAT_DURATION_TICKS = 160;
   private static final float MAX_RATE_SPIN_PROGRESS = 0.999F;
   private float torsoYawDeg;
   private float torsoPitchDeg;
   private float rightBarrelYawDeg;
   private float rightBarrelPitchDeg;
   private float leftBarrelYawDeg;
   private float leftBarrelPitchDeg;
   private float rightSpinProgress;
   private float leftSpinProgress;
   private float rightSpinDeg;
   private float leftSpinDeg;
   private boolean forceWalkAnimation;
   private LivingEntity primaryBarrelTarget;
   private LivingEntity secondaryBarrelTarget;
   private float rightShotCooldown;
   private float leftShotCooldown;
   private int rightConsecutiveMaxRateShots;
   private int leftConsecutiveMaxRateShots;
   private int rightOverheatTicks;
   private int leftOverheatTicks;
   String prevAnim = "empty";

   public EvisceratorEntity(SpawnEntity packet, Level world) {
      this((EntityType<EvisceratorEntity>)ThedullingModEntities.EVISCERATOR.get(), world);
   }

   public EvisceratorEntity(EntityType<EvisceratorEntity> type, Level world) {
      super(type, world);
      this.xpReward = 65;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "crushergun");
      this.entityData.define(TORSO_YAW, 0.0F);
      this.entityData.define(TORSO_PITCH, 0.0F);
      this.entityData.define(RIGHT_BARREL_YAW, 0.0F);
      this.entityData.define(RIGHT_BARREL_PITCH, 0.0F);
      this.entityData.define(LEFT_BARREL_YAW, 0.0F);
      this.entityData.define(LEFT_BARREL_PITCH, 0.0F);
      this.entityData.define(RIGHT_SPIN, 0.0F);
      this.entityData.define(LEFT_SPIN, 0.0F);
      this.entityData.define(FORCE_WALK, false);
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

   public boolean displayFireAnimation() {
      return false;
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new EvisceratorEntity.CircleTargetGoal(this));
      this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(5, new NearestAttackableTargetGoal(this, LivingEntity.class, 10, true, false, this::canBarrelTarget));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dull_growl_guttural"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullstomp")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.ON_FIRE)) {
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

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         this.tickBarrelOverheat();
         this.tickGunTracking();
         this.tickGunFire();
      }
   }

   private boolean canBarrelTarget(LivingEntity entity) {
      if (entity != null && entity.isAlive() && entity != this) {
         if (entity.getType() == this.getType()) {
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

               return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                  ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                  : true;
            }
         }
      } else {
         return false;
      }
   }

   private void tickBarrelOverheat() {
      if (this.rightOverheatTicks > 0) {
         this.rightOverheatTicks--;
         this.spawnOverheatSmoke(true);
      }

      if (this.leftOverheatTicks > 0) {
         this.leftOverheatTicks--;
         this.spawnOverheatSmoke(false);
      }
   }

   private void spawnOverheatSmoke(boolean rightBarrel) {
      if (this.level() instanceof ServerLevel server) {
         Vec3 var5 = this.getBarrelMuzzlePos(rightBarrel);
         Vec3 dir = this.getBarrelDirection(rightBarrel);
         server.sendParticles(ParticleTypes.SMOKE, var5.x - dir.x * 0.1, var5.y - dir.y * 0.1, var5.z - dir.z * 0.1, 1, 0.04, 0.04, 0.04, 0.005);
      }
   }

   private boolean isBarrelOverheated(boolean rightBarrel) {
      return rightBarrel ? this.rightOverheatTicks > 0 : this.leftOverheatTicks > 0;
   }

   private boolean areBothBarrelsOverheated() {
      return this.rightOverheatTicks > 0 && this.leftOverheatTicks > 0;
   }

   private void resetConsecutiveShotChain(boolean rightBarrel) {
      if (rightBarrel) {
         this.rightConsecutiveMaxRateShots = 0;
      } else {
         this.leftConsecutiveMaxRateShots = 0;
      }
   }

   private boolean isAtMaxFireRate(float spinProgress) {
      return spinProgress >= 0.999F;
   }

   private void triggerBarrelOverheat(boolean rightBarrel) {
      if (rightBarrel) {
         this.rightOverheatTicks = 160;
         this.rightConsecutiveMaxRateShots = 0;
         this.rightShotCooldown = 0.0F;
      } else {
         this.leftOverheatTicks = 160;
         this.leftConsecutiveMaxRateShots = 0;
         this.leftShotCooldown = 0.0F;
      }

      this.playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 1.0F);
   }

   private void tickGunTracking() {
      LivingEntity primary = this.getPrimaryGunTarget();
      LivingEntity leftTarget = primary == null ? null : this.selectLeftBarrelTarget(primary);
      this.primaryBarrelTarget = primary;
      this.secondaryBarrelTarget = leftTarget;
      this.forceWalkAnimation = primary != null;
      this.entityData.set(FORCE_WALK, this.forceWalkAnimation);
      this.tickTorso(primary);
      this.tickBarrel(true, primary);
      this.tickBarrel(false, leftTarget);
   }

   private LivingEntity getPrimaryGunTarget() {
      LivingEntity target = this.getTarget();
      if (this.canBarrelTarget(target)) {
         return target;
      } else {
         LivingEntity revenge = this.getLastHurtByMob();
         return this.canBarrelTarget(revenge) ? revenge : null;
      }
   }

   private LivingEntity selectLeftBarrelTarget(LivingEntity primary) {
      if (primary == null) {
         return null;
      } else if (this.getHealth() < this.getMaxHealth() * 0.5F) {
         return primary;
      } else {
         double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
         double rangeSqr = range * range;
         LivingEntity revenge = this.getLastHurtByMob();
         if (this.canBarrelTarget(revenge) && revenge != primary && this.distanceToSqr(revenge) <= rangeSqr) {
            return revenge;
         } else {
            List<LivingEntity> candidates = this.level()
               .getEntitiesOfClass(
                  LivingEntity.class,
                  this.getBoundingBox().inflate(range, range * 0.5, range),
                  entity -> entity != null && entity != primary && this.canBarrelTarget(entity)
               );
            LivingEntity best = null;
            double bestDist = Double.MAX_VALUE;

            for (LivingEntity candidate : candidates) {
               double dist = this.distanceToSqr(candidate);
               if (dist < bestDist) {
                  bestDist = dist;
                  best = candidate;
               }
            }

            return best != null ? best : primary;
         }
      }
   }

   private void tickTorso(LivingEntity target) {
      float desiredWorldYaw = this.yBodyRot;
      float desiredPitch = 0.0F;
      if (target != null) {
         Vec3 from = this.getTorsoAimOrigin();
         Vec3 to = this.getTargetAimPoint(target);
         desiredWorldYaw = this.getWorldYaw(from, to);
         desiredPitch = Mth.clamp(this.getWorldPitch(from, to), -25.0F, 35.0F);
      }

      this.torsoYawDeg = approachDegrees(this.torsoYawDeg, desiredWorldYaw, 2.0F);
      this.torsoPitchDeg = approachDegrees(this.torsoPitchDeg, desiredPitch, 2.0F);
      float syncedTorsoYaw = Mth.wrapDegrees(this.torsoYawDeg - this.yBodyRot);
      this.entityData.set(TORSO_YAW, syncedTorsoYaw);
      this.entityData.set(TORSO_PITCH, this.torsoPitchDeg);
   }

   private void tickBarrel(boolean rightBarrel, LivingEntity target) {
      float currentYaw = rightBarrel ? this.rightBarrelYawDeg : this.leftBarrelYawDeg;
      float currentPitch = rightBarrel ? this.rightBarrelPitchDeg : this.leftBarrelPitchDeg;
      float spinProgress = rightBarrel ? this.rightSpinProgress : this.leftSpinProgress;
      float spinDeg = rightBarrel ? this.rightSpinDeg : this.leftSpinDeg;
      float desiredYaw = 0.0F;
      float desiredPitch = 0.0F;
      boolean hasTarget = target != null;
      boolean overheated = this.isBarrelOverheated(rightBarrel);
      if (hasTarget) {
         Vec3 from = this.getBarrelAimOrigin(rightBarrel);
         Vec3 to = this.getTargetAimPoint(target);
         float desiredWorldYaw = this.getWorldYaw(from, to);
         float desiredWorldPitch = this.getWorldPitch(from, to);
         desiredYaw = Mth.wrapDegrees(desiredWorldYaw - this.torsoYawDeg);
         desiredPitch = Mth.clamp(desiredWorldPitch - this.torsoPitchDeg, -45.0F, 70.0F);
      }

      currentYaw = approachDegrees(currentYaw, desiredYaw, 1.0F);
      currentPitch = approachDegrees(currentPitch, desiredPitch, 1.0F);
      if (hasTarget && !overheated) {
         spinProgress = Math.min(1.0F, spinProgress + 0.025F);
      } else {
         spinProgress = Math.max(0.0F, spinProgress - 0.025F);
      }

      if (!hasTarget || overheated || !this.isAtMaxFireRate(spinProgress)) {
         this.resetConsecutiveShotChain(rightBarrel);
      }

      float spinDegPerTick = spinProgress <= 0.0F ? 0.0F : Mth.lerp(spinProgress, 6.0F, 36.0F);
      spinDeg = Mth.wrapDegrees(spinDeg + spinDegPerTick);
      if (rightBarrel) {
         this.rightBarrelYawDeg = currentYaw;
         this.rightBarrelPitchDeg = currentPitch;
         this.rightSpinProgress = spinProgress;
         this.rightSpinDeg = spinDeg;
         this.entityData.set(RIGHT_BARREL_YAW, currentYaw);
         this.entityData.set(RIGHT_BARREL_PITCH, currentPitch);
         this.entityData.set(RIGHT_SPIN, spinDeg);
      } else {
         this.leftBarrelYawDeg = currentYaw;
         this.leftBarrelPitchDeg = currentPitch;
         this.leftSpinProgress = spinProgress;
         this.leftSpinDeg = spinDeg;
         this.entityData.set(LEFT_BARREL_YAW, currentYaw);
         this.entityData.set(LEFT_BARREL_PITCH, currentPitch);
         this.entityData.set(LEFT_SPIN, spinDeg);
      }
   }

   private void tickGunFire() {
      this.rightShotCooldown = Math.max(0.0F, this.rightShotCooldown - 1.0F);
      this.leftShotCooldown = Math.max(0.0F, this.leftShotCooldown - 1.0F);
      this.tickSingleBarrelFire(true, this.primaryBarrelTarget);
      this.tickSingleBarrelFire(false, this.secondaryBarrelTarget);
   }

   private void tickSingleBarrelFire(boolean rightBarrel, LivingEntity target) {
      if (target == null || !target.isAlive()) {
         this.resetConsecutiveShotChain(rightBarrel);
      } else if (!this.isBarrelOverheated(rightBarrel)) {
         float spinProgress = rightBarrel ? this.rightSpinProgress : this.leftSpinProgress;
         float cooldown = rightBarrel ? this.rightShotCooldown : this.leftShotCooldown;
         if (spinProgress <= 0.15F) {
            this.resetConsecutiveShotChain(rightBarrel);
         } else if (!(cooldown > 0.0F)) {
            this.fireTestArrow(rightBarrel);
            if (this.isAtMaxFireRate(spinProgress)) {
               if (rightBarrel) {
                  this.rightConsecutiveMaxRateShots++;
                  if (this.rightConsecutiveMaxRateShots >= 50) {
                     this.triggerBarrelOverheat(true);
                     return;
                  }
               } else {
                  this.leftConsecutiveMaxRateShots++;
                  if (this.leftConsecutiveMaxRateShots >= 50) {
                     this.triggerBarrelOverheat(false);
                     return;
                  }
               }
            } else {
               this.resetConsecutiveShotChain(rightBarrel);
            }

            float nextCooldown = this.getCurrentFireIntervalTicks(spinProgress);
            if (rightBarrel) {
               this.rightShotCooldown = nextCooldown;
            } else {
               this.leftShotCooldown = nextCooldown;
            }
         }
      }
   }

   private float getCurrentFireIntervalTicks(float spinProgress) {
      return Mth.lerp(spinProgress, 10.0F, 2.0F);
   }

   private void fireTestArrow(boolean rightBarrel) {
      Vec3 muzzle = this.getBarrelMuzzlePos(rightBarrel);
      Vec3 direction = this.getBarrelDirection(rightBarrel);
      PlasmaSphereEntity sphere = new PlasmaSphereEntity((EntityType<? extends PlasmaSphereEntity>)ThedullingModEntities.PLASMA_SPHERE.get(), this.level());
      sphere.setOwner(this);
      sphere.setPos(muzzle.x, muzzle.y, muzzle.z);
      sphere.shoot(direction);
      this.level().addFreshEntity(sphere);
      SoundEvent laser = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:laserpew"));
      if (laser != null) {
         this.playSound(laser, 0.9F, 1.0F);
      }
   }

   private Vec3 getBarrelDirection(boolean rightBarrel) {
      float totalYaw = this.yBodyRot + this.getUpperTorsoYawDeg() + (rightBarrel ? this.getRightBarrelYawDeg() : this.getLeftBarrelYawDeg());
      float totalPitch = this.getUpperTorsoPitchDeg() + (rightBarrel ? this.getRightBarrelPitchDeg() : this.getLeftBarrelPitchDeg());
      return Vec3.directionFromRotation(totalPitch, totalYaw);
   }

   private float getWorldYaw(Vec3 from, Vec3 to) {
      double dx = to.x - from.x;
      double dz = to.z - from.z;
      return (float)(Mth.atan2(dz, dx) * 180.0F / (float)Math.PI) - 90.0F;
   }

   private float getWorldPitch(Vec3 from, Vec3 to) {
      double dx = to.x - from.x;
      double dy = to.y - from.y;
      double dz = to.z - from.z;
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      return (float)(-(Math.atan2(dy, horizontal) * 180.0F / (float)Math.PI));
   }

   private Vec3 getBarrelMuzzlePos(boolean rightBarrel) {
      Vec3 torsoPivot = TORSO_PIVOT_LOCAL;
      Vec3 jointPivot = rightBarrel ? RIGHT_BARRELJOINT_PIVOT_LOCAL : LEFT_BARRELJOINT_PIVOT_LOCAL;
      Vec3 barrelCenter = rightBarrel ? RIGHT_BARREL_CENTER_LOCAL : LEFT_BARREL_CENTER_LOCAL;
      float torsoYawRad = -this.getUpperTorsoYawDeg() * (float) (Math.PI / 180.0);
      float torsoPitchRad = -this.getUpperTorsoPitchDeg() * (float) (Math.PI / 180.0);
      float jointYawRad = -(rightBarrel ? this.getRightBarrelYawDeg() : this.getLeftBarrelYawDeg()) * (float) (Math.PI / 180.0);
      float jointPitchRad = -(rightBarrel ? this.getRightBarrelPitchDeg() : this.getLeftBarrelPitchDeg()) * (float) (Math.PI / 180.0);
      Vec3 p = rotateAroundPivotY(barrelCenter, jointPivot, jointYawRad);
      p = rotateAroundPivotX(p, jointPivot, jointPitchRad);
      p = rotateAroundPivotY(p, torsoPivot, torsoYawRad);
      p = rotateAroundPivotX(p, torsoPivot, torsoPitchRad);
      return this.localToWorld(p);
   }

   private Vec3 getTorsoAimOrigin() {
      return this.localToWorld(new Vec3(0.0, 2.0, 0.15));
   }

   private Vec3 getBarrelAimOrigin(boolean rightBarrel) {
      return this.localToWorld(rightBarrel ? new Vec3(-1.05, 2.05, 0.15) : new Vec3(1.05, 2.05, 0.15));
   }

   private Vec3 getTargetAimPoint(LivingEntity target) {
      return target.position().add(0.0, (double)target.getBbHeight() * 0.75, 0.0);
   }

   private Vec3 localToWorld(Vec3 local) {
      float yawRad = -this.yBodyRot * (float) (Math.PI / 180.0);
      double cos = (double)Mth.cos(yawRad);
      double sin = (double)Mth.sin(yawRad);
      double x = local.x * cos - local.z * sin;
      double z = local.z * cos + local.x * sin;
      return new Vec3(this.getX() + x, this.getY() + local.y, this.getZ() + z);
   }

   private static Vec3 rotateAroundPivotY(Vec3 point, Vec3 pivot, float radians) {
      double dx = point.x - pivot.x;
      double dy = point.y - pivot.y;
      double dz = point.z - pivot.z;
      double cos = (double)Mth.cos(radians);
      double sin = (double)Mth.sin(radians);
      double rx = dx * cos + dz * sin;
      double rz = -dx * sin + dz * cos;
      return new Vec3(pivot.x + rx, pivot.y + dy, pivot.z + rz);
   }

   private static Vec3 rotateAroundPivotX(Vec3 point, Vec3 pivot, float radians) {
      double dx = point.x - pivot.x;
      double dy = point.y - pivot.y;
      double dz = point.z - pivot.z;
      double cos = (double)Mth.cos(radians);
      double sin = (double)Mth.sin(radians);
      double ry = dy * cos - dz * sin;
      double rz = dy * sin + dz * cos;
      return new Vec3(pivot.x + dx, pivot.y + ry, pivot.z + rz);
   }

   private float getRelativeYawToBody(Vec3 from, Vec3 to) {
      double dx = to.x - from.x;
      double dz = to.z - from.z;
      float worldYaw = (float)(Mth.atan2(dz, dx) * 180.0F / (float)Math.PI) - 90.0F;
      return Mth.wrapDegrees(worldYaw - this.yBodyRot);
   }

   private float getRelativePitch(Vec3 from, Vec3 to) {
      double dx = to.x - from.x;
      double dy = to.y - from.y;
      double dz = to.z - from.z;
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      return (float)(-(Math.atan2(dy, horizontal) * 180.0F / (float)Math.PI));
   }

   private static float approachDegrees(float current, float target, float maxStep) {
      float delta = Mth.wrapDegrees(target - current);
      return current + Mth.clamp(delta, -maxStep, maxStep);
   }

   public boolean shouldForceWalkAnimation() {
      return (Boolean)this.entityData.get(FORCE_WALK);
   }

   public float getUpperTorsoYawDeg() {
      return (Float)this.entityData.get(TORSO_YAW);
   }

   public float getUpperTorsoPitchDeg() {
      return (Float)this.entityData.get(TORSO_PITCH);
   }

   public float getRightBarrelYawDeg() {
      return (Float)this.entityData.get(RIGHT_BARREL_YAW);
   }

   public float getRightBarrelPitchDeg() {
      return (Float)this.entityData.get(RIGHT_BARREL_PITCH);
   }

   public float getLeftBarrelYawDeg() {
      return (Float)this.entityData.get(LEFT_BARREL_YAW);
   }

   public float getLeftBarrelPitchDeg() {
      return (Float)this.entityData.get(LEFT_BARREL_PITCH);
   }

   public float getRightSpinDeg() {
      return (Float)this.entityData.get(RIGHT_SPIN);
   }

   public float getLeftSpinDeg() {
      return (Float)this.entityData.get(LEFT_SPIN);
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 60.0);
      builder = builder.add(Attributes.ARMOR, 14.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (this.shouldForceWalkAnimation()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         } else {
            return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
               ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         }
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 0, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class CircleTargetGoal extends Goal {
      private final EvisceratorEntity mob;
      private int repathCooldown = 0;
      private static final double MAX_RANGE = 10.0;
      private static final double MAX_RANGE_SQR = 100.0;
      private static final double MOVE_SPEED = 1.1;
      private static final double RETREAT_SPEED = 1.2;
      private static final int RETREAT_HORIZONTAL_RANGE = 16;
      private static final int RETREAT_VERTICAL_RANGE = 7;

      public CircleTargetGoal(EvisceratorEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         return this.mob.getPrimaryGunTarget() != null;
      }

      public boolean canContinueToUse() {
         return this.mob.getPrimaryGunTarget() != null;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.repathCooldown = 0;
      }

      public void stop() {
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getPrimaryGunTarget();
         if (target != null) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.mob.areBothBarrelsOverheated()) {
               if (--this.repathCooldown <= 0 || this.mob.getNavigation().isDone()) {
                  this.repathCooldown = 5;
                  Vec3 retreatPos = DefaultRandomPos.getPosAway(this.mob, 16, 7, target.position());
                  if (retreatPos != null) {
                     this.mob.getNavigation().moveTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.2);
                  } else {
                     this.mob.getNavigation().stop();
                  }
               }
            } else {
               double distSqr = this.mob.distanceToSqr(target);
               if (distSqr > 100.0) {
                  if (--this.repathCooldown <= 0 || this.mob.getNavigation().isDone()) {
                     this.repathCooldown = 5;
                     this.mob.getNavigation().moveTo(target, 1.1);
                  }
               } else {
                  this.mob.getNavigation().stop();
                  this.repathCooldown = 0;
               }
            }
         }
      }
   }
}
