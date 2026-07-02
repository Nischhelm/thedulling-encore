package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.UUID;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.control.MoveControl.Operation;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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

public class HaruspexEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(HaruspexEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(HaruspexEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(HaruspexEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> CARRYING_PASSENGER = SynchedEntityData.defineId(HaruspexEntity.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int DASH_COOLDOWN_TICKS = 120;
   private static final double DASH_MIN_DIST_SQR = 36.0;
   private static final double DASH_SPEED = 1.45;
   private long nextDashAllowedGameTime = 0L;
   public static final String HARUSPEX_CARRIED_PASSENGER_TAG = "HaruspexCarriedPassenger";
   private static final TagKey<EntityType<?>> HARUSPEX_PASSENGER_TYPE_TAG = TagKey.create(
      Registries.ENTITY_TYPE, new ResourceLocation("thedulling", "haruspex_passenger")
   );
   private static final double PASSENGER_SEARCH_RADIUS = 18.0;
   private static final double PASSENGER_PICKUP_HORIZONTAL_RADIUS = 2.25;
   private static final double PASSENGER_TARGET_DROP_RANGE = 7.0;
   private static final double PASSENGER_TARGET_DROP_RANGE_SQR = 49.0;
   private static final double PASSENGER_GROUND_CLEARANCE = 2.0;
   private static final double PASSENGER_CARRY_SPEED = 1.2;
   private static final int PASSENGER_REPATH_TICKS = 20;
   private static final double GROUND_HUG_MIN_HEIGHT = 3.0;
   private static final double GROUND_HUG_MAX_HEIGHT = 6.0;
   private static final double GROUND_HUG_TARGET_HEIGHT = 4.75;
   private static final double GROUND_HUG_SCAN_ABOVE = 18.0;
   private static final double GROUND_HUG_DOWN_PULL = 0.18;
   private static final double GROUND_HUG_UP_PULL = 0.1;
   private UUID carriedPassengerUUID = null;
   String prevAnim = "empty";

   public HaruspexEntity(SpawnEntity packet, Level world) {
      this((EntityType<HaruspexEntity>)ThedullingModEntities.HARUSPEX.get(), world);
   }

   public HaruspexEntity(EntityType<HaruspexEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new HaruspexEntity.HaruspexFlightControl(this);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "haruspex1");
      this.entityData.define(CARRYING_PASSENGER, false);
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

   protected PathNavigation createNavigation(Level world) {
      return new FlyingPathNavigation(this, world);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new HaruspexEntity.HaruspexPickupPassengerGoal(this));
      this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.5, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return 4.0;
         }
      });
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0, 20) {
         protected Vec3 getPosition() {
            RandomSource random = HaruspexEntity.this.getRandom();
            double dir_x = HaruspexEntity.this.getX() + ((double)random.nextFloat() * 2.0 - 1.0) * 16.0;
            double dir_z = HaruspexEntity.this.getZ() + ((double)random.nextFloat() * 2.0 - 1.0) * 16.0;
            double dir_y = HaruspexEntity.this.getRandomGroundHugY(dir_x, HaruspexEntity.this.getY(), dir_z, random);
            return new Vec3(dir_x, dir_y, dir_z);
         }
      });
      this.targetSelector
         .addGoal(
            5,
            new NearestAttackableTargetGoal(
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(7, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:haruspex"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullcrumble"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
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
      if (this.carriedPassengerUUID != null) {
         compound.putUUID("HaruspexCarriedPassengerUUID", this.carriedPassengerUUID);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.carriedPassengerUUID = compound.hasUUID("HaruspexCarriedPassengerUUID") ? compound.getUUID("HaruspexCarriedPassengerUUID") : null;
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      if (!this.level().isClientSide) {
         this.tickCarriedPassenger();
         if (!this.hasCarriedPassenger()) {
            this.applyGroundHugCorrection();
         }

         if (!this.hasCarriedPassenger() && this.getTarget() != null) {
            this.tryDashAtTarget();
         }
      }
   }

   public static void init() {
   }

   public boolean doHurtTarget(Entity entity) {
      boolean hit = super.doHurtTarget(entity);
      if (hit && !this.level().isClientSide && entity != null && this.random.nextBoolean()) {
         BlockPos p = entity.blockPosition();
         BlockState at = this.level().getBlockState(p);
         boolean replaceable = at.isAir() || at.canBeReplaced() || at.getFluidState().isSource();
         if (replaceable) {
            this.level().setBlock(p, ((Block)ThedullingModBlocks.DULLGEL.get()).defaultBlockState(), 3);
         }
      }

      return hit;
   }

   private boolean hasCarriedPassenger() {
      return this.carriedPassengerUUID != null;
   }

   private LivingEntity getCarriedPassenger() {
      if (this.carriedPassengerUUID != null && this.level() instanceof ServerLevel serverLevel) {
         return serverLevel.getEntity(this.carriedPassengerUUID) instanceof LivingEntity living ? living : null;
      } else {
         return null;
      }
   }

   private void clearCarriedPassengerReference() {
      this.carriedPassengerUUID = null;
      this.entityData.set(CARRYING_PASSENGER, false);
   }

   private boolean hasHaruspexPassengerTag(LivingEntity entity) {
      return entity != null && entity.getType() != null
         ? entity.getType().is(HARUSPEX_PASSENGER_TYPE_TAG) || entity.getTags().contains("thedulling:haruspex_passenger")
         : false;
   }

   private boolean isDullAllyForCarry(LivingEntity entity) {
      if (entity != null && entity.isAlive() && entity != this) {
         if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
            return true;
         }

         if (entity.getTags().contains("dull")) {
            return true;
         } else {
            return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
               : false;
         }
      } else {
         return false;
      }
   }

   private boolean canCarryPassengerCandidate(LivingEntity entity) {
      if (entity == null || !entity.isAlive() || entity.isRemoved()) {
         return false;
      } else if (this.hasCarriedPassenger()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (!entity.isPassenger() && entity.getVehicle() == null) {
         if (entity.getPersistentData().getBoolean("HaruspexCarriedPassenger")) {
            return false;
         } else {
            return !this.hasHaruspexPassengerTag(entity) ? false : this.isDullAllyForCarry(entity);
         }
      } else {
         return false;
      }
   }

   private LivingEntity findBestCarryPassenger(double radius) {
      if (!this.level().isClientSide && !this.hasCarriedPassenger()) {
         double r = Math.max(1.0, radius);
         double bestDist = r * r;
         LivingEntity best = null;
         AABB box = this.getBoundingBox().inflate(r);

         for (LivingEntity candidate : this.level().getEntitiesOfClass(LivingEntity.class, box, this::canCarryPassengerCandidate)) {
            double dist = this.distanceToSqr(candidate);
            if (dist <= bestDist) {
               best = candidate;
               bestDist = dist;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private void startCarryingPassenger(LivingEntity passenger) {
      if (this.canCarryPassengerCandidate(passenger)) {
         this.carriedPassengerUUID = passenger.getUUID();
         this.entityData.set(CARRYING_PASSENGER, true);
         this.lockPassengerPhysics(passenger);
         this.snapCarriedPassenger();
      }
   }

   private void lockPassengerPhysics(LivingEntity passenger) {
      if (passenger != null) {
         passenger.noPhysics = true;
         passenger.setNoGravity(true);
         passenger.setDeltaMovement(Vec3.ZERO);
         passenger.fallDistance = 0.0F;
         passenger.hasImpulse = true;
         passenger.hurtMarked = true;
         passenger.getPersistentData().putBoolean("HaruspexCarriedPassenger", true);
         if (passenger instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
            mob.setAggressive(false);
            mob.getNavigation().stop();
         }
      }
   }

   private void unlockPassengerPhysics(LivingEntity passenger) {
      if (passenger != null) {
         passenger.noPhysics = false;
         passenger.setNoGravity(false);
         passenger.setDeltaMovement(Vec3.ZERO);
         passenger.fallDistance = 0.0F;
         passenger.hasImpulse = true;
         passenger.hurtMarked = true;
         passenger.getPersistentData().remove("HaruspexCarriedPassenger");
         if (passenger instanceof Mob mob) {
            mob.setNoAi(false);
         }
      }
   }

   private void validateCarriedPassenger() {
      if (this.hasCarriedPassenger()) {
         LivingEntity passenger = this.getCarriedPassenger();
         if (passenger == null || !passenger.isAlive() || passenger.isRemoved() || passenger.level() != this.level()) {
            this.clearCarriedPassengerReference();
         } else if (!this.hasHaruspexPassengerTag(passenger)) {
            this.releaseCarriedPassenger(null);
         } else {
            this.lockPassengerPhysics(passenger);
         }
      }
   }

   private void snapCarriedPassenger() {
      LivingEntity passenger = this.getCarriedPassenger();
      if (passenger != null && passenger.isAlive() && !passenger.isRemoved()) {
         this.lockPassengerPhysics(passenger);
         this.enforceCarryGroundClearance(passenger);
         double x = this.getX();
         double y = this.getY() - (double)passenger.getBbHeight();
         double z = this.getZ();
         passenger.moveTo(x, y, z, this.getYRot(), passenger.getXRot());
         passenger.setDeltaMovement(Vec3.ZERO);
         passenger.fallDistance = 0.0F;
         passenger.hasImpulse = true;
         passenger.hurtMarked = true;
         if (passenger instanceof Mob mob) {
            mob.setYBodyRot(this.yBodyRot);
            mob.setYHeadRot(this.getYHeadRot());
         }
      } else {
         this.clearCarriedPassengerReference();
      }
   }

   private void releaseCarriedPassenger(LivingEntity assistTarget) {
      LivingEntity passenger = this.getCarriedPassenger();
      if (passenger != null) {
         this.unlockPassengerPhysics(passenger);
         if (assistTarget != null && assistTarget.isAlive() && passenger instanceof Mob mob) {
            mob.setTarget(assistTarget);
            mob.setLastHurtByMob(assistTarget);
            mob.setAggressive(true);
            Vec3 dir = assistTarget.position().subtract(this.position());
            dir = new Vec3(dir.x, 0.0, dir.z);
            if (dir.lengthSqr() < 1.0E-6) {
               dir = this.getLookAngle();
               dir = new Vec3(dir.x, 0.0, dir.z);
            }

            if (dir.lengthSqr() < 1.0E-6) {
               dir = new Vec3(1.0, 0.0, 0.0);
            }

            dir = dir.normalize();
            passenger.setDeltaMovement(dir.x * 0.25, 0.08, dir.z * 0.25);
            passenger.hasImpulse = true;
            passenger.hurtMarked = true;
         }
      }

      this.clearCarriedPassengerReference();
   }

   private void tickCarriedPassenger() {
      this.validateCarriedPassenger();
      if (this.hasCarriedPassenger()) {
         LivingEntity passenger = this.getCarriedPassenger();
         if (passenger == null) {
            this.clearCarriedPassengerReference();
         } else {
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
               this.flyCarriedPassengerTowardTarget(passenger, target);
               if (this.distanceToSqr(target) <= 49.0) {
                  this.releaseCarriedPassenger(target);
                  return;
               }
            }

            this.snapCarriedPassenger();
         }
      }
   }

   private void flyCarriedPassengerTowardTarget(LivingEntity passenger, LivingEntity target) {
      if (passenger != null && target != null) {
         double wantedX = target.getX();
         double wantedZ = target.getZ();
         double wantedY = this.getSafeCarrierYForPassengerAt(passenger, wantedX, target.getY() + (double)target.getBbHeight() * 0.75, wantedZ);
         this.getNavigation().moveTo(wantedX, wantedY, wantedZ, 1.2);
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }
   }

   private double getSafeCarrierYForPassengerAt(LivingEntity passenger, double x, double fallbackY, double z) {
      double groundTop = this.findGroundTopYBelow(x, Math.max(fallbackY + (double)passenger.getBbHeight() + 8.0, this.getY() + 8.0), z);
      return Double.isNaN(groundTop) ? fallbackY : Math.max(fallbackY, groundTop + 2.0 + (double)passenger.getBbHeight());
   }

   private void enforceCarryGroundClearance(LivingEntity passenger) {
      if (passenger != null) {
         double minCarrierY = this.getSafeCarrierYForPassengerAt(passenger, this.getX(), this.getY(), this.getZ());
         if (this.getY() < minCarrierY) {
            this.moveTo(this.getX(), minCarrierY, this.getZ(), this.getYRot(), this.getXRot());
            Vec3 v = this.getDeltaMovement();
            if (v.y < 0.0) {
               this.setDeltaMovement(v.x, 0.0, v.z);
            }

            this.hasImpulse = true;
         }
      }
   }

   private double getGroundHugTargetY(double x, double fallbackY, double z) {
      double scanFromY = Math.max(fallbackY + 18.0, this.getY() + 18.0);
      double groundTop = this.findGroundTopYBelow(x, scanFromY, z);
      return Double.isNaN(groundTop) ? fallbackY : groundTop + 4.75;
   }

   private double getRandomGroundHugY(double x, double fallbackY, double z, RandomSource random) {
      double scanFromY = Math.max(fallbackY + 18.0, this.getY() + 18.0);
      double groundTop = this.findGroundTopYBelow(x, scanFromY, z);
      if (Double.isNaN(groundTop)) {
         return fallbackY;
      } else {
         double height = 3.0 + random.nextDouble() * 3.0;
         return groundTop + height;
      }
   }

   private void applyGroundHugCorrection() {
      if (!this.level().isClientSide) {
         if (!this.hasCarriedPassenger()) {
            double groundTop = this.findGroundTopYBelow(this.getX(), this.getY() + 18.0, this.getZ());
            if (!Double.isNaN(groundTop)) {
               double minY = groundTop + 3.0;
               double maxY = groundTop + 6.0;
               Vec3 v = this.getDeltaMovement();
               if (this.getY() > maxY) {
                  double excess = this.getY() - maxY;
                  double pull = Math.min(0.35, 0.18 + excess * 0.035);
                  this.setDeltaMovement(v.x, Math.max(v.y - pull, -0.42), v.z);
                  this.hasImpulse = true;
               } else if (this.getY() < minY) {
                  double shortage = minY - this.getY();
                  double pull = Math.min(0.25, 0.1 + shortage * 0.025);
                  this.setDeltaMovement(v.x, Math.min(v.y + pull, 0.3), v.z);
                  this.hasImpulse = true;
               }
            }
         }
      }
   }

   private double findGroundTopYBelow(double x, double fromY, double z) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int startY = Mth.clamp(Mth.floor(fromY), this.level().getMinBuildHeight(), this.level().getMaxBuildHeight() - 1);

      for (int y = startY; y >= this.level().getMinBuildHeight(); y--) {
         BlockPos pos = new BlockPos(bx, y, bz);
         BlockState state = this.level().getBlockState(pos);
         if (!state.getCollisionShape(this.level(), pos).isEmpty()) {
            return (double)y + 1.0;
         }
      }

      return Double.NaN;
   }

   private double horizontalDistanceSqrTo(Entity entity) {
      if (entity == null) {
         return Double.MAX_VALUE;
      } else {
         double dx = this.getX() - entity.getX();
         double dz = this.getZ() - entity.getZ();
         return dx * dx + dz * dz;
      }
   }

   private void tryDashAtTarget() {
      if (!this.level().isClientSide) {
         LivingEntity tgt = this.getTarget();
         if (tgt != null && tgt.isAlive()) {
            long now = this.level().getGameTime();
            if (now >= this.nextDashAllowedGameTime) {
               if (!(this.distanceToSqr(tgt) < 36.0)) {
                  if (this.hasLineOfSight(tgt)) {
                     this.nextDashAllowedGameTime = now + 120L;
                     this.getNavigation().stop();
                     Vec3 from = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
                     Vec3 to = tgt.position().add(0.0, (double)tgt.getBbHeight() * 0.5, 0.0);
                     Vec3 dir = to.subtract(from);
                     if (!(dir.lengthSqr() < 1.0E-6)) {
                        dir = dir.normalize();
                        RandomSource r = this.getRandom();
                        float deg = 5.0F + r.nextFloat() * 5.0F;
                        if (r.nextBoolean()) {
                           deg = -deg;
                        }

                        float rad = deg * (float) (Math.PI / 180.0);
                        float cos = Mth.cos(rad);
                        float sin = Mth.sin(rad);
                        dir = new Vec3(dir.x * (double)cos - dir.z * (double)sin, dir.y, dir.x * (double)sin + dir.z * (double)cos).normalize();
                        Vec3 dash = dir.scale(1.45);
                        this.setDeltaMovement(dash);
                        this.hasImpulse = true;
                     }
                  }
               }
            }
         }
      }
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 6.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 5.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 48.0);
      return builder.add(Attributes.FLYING_SPEED, 0.3);
   }

   private static float approachAngle(float current, float target, float maxDelta) {
      float delta = Mth.wrapDegrees(target - current);
      if (delta > maxDelta) {
         delta = maxDelta;
      }

      if (delta < -maxDelta) {
         delta = -maxDelta;
      }

      return current + delta;
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         return this.entityData.get(CARRYING_PASSENGER)
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idlecarry"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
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
      if (this.deathTime == 1 && !this.level().isClientSide) {
         this.releaseCarriedPassenger(null);
      }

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

   static class HaruspexFlightControl extends MoveControl {
      private final HaruspexEntity mob;
      private static final double ACCEL = 0.16;
      private static final double DRAG = 0.92;
      private static final float TURN_RATE = 10.0F;

      HaruspexFlightControl(HaruspexEntity mob) {
         super(mob);
         this.mob = mob;
      }

      public void tick() {
         this.mob.setNoGravity(true);
         if (this.operation != Operation.MOVE_TO) {
            Vec3 v = this.mob.getDeltaMovement();
            this.mob.setDeltaMovement(v.x * 0.92, v.y * 0.92, v.z * 0.92);
         } else {
            this.operation = Operation.WAIT;
            Vec3 pos = this.mob.position();
            Vec3 to = new Vec3(this.wantedX - pos.x, this.wantedY - pos.y, this.wantedZ - pos.z);
            double dist = to.length();
            if (!(dist < 1.0E-4)) {
               Vec3 dir = to.scale(1.0 / dist);
               double base = Math.max(0.05, this.mob.getAttributeValue(Attributes.FLYING_SPEED));
               double speed = base * this.speedModifier;
               Vec3 desiredVel = dir.scale(speed);
               if (!this.mob.hasCarriedPassenger()) {
                  double groundTop = this.mob.findGroundTopYBelow(this.mob.getX(), this.mob.getY() + 18.0, this.mob.getZ());
                  if (!Double.isNaN(groundTop)) {
                     double maxY = groundTop + 6.0;
                     double minY = groundTop + 3.0;
                     if (this.mob.getY() > maxY) {
                        double excess = this.mob.getY() - maxY;
                        desiredVel = new Vec3(desiredVel.x, desiredVel.y - Math.min(0.45, 0.18 + excess * 0.04), desiredVel.z);
                     } else if (this.mob.getY() < minY) {
                        double shortage = minY - this.mob.getY();
                        desiredVel = new Vec3(desiredVel.x, desiredVel.y + Math.min(0.25, 0.1 + shortage * 0.025), desiredVel.z);
                     }
                  }
               }

               Vec3 currentVel = this.mob.getDeltaMovement();
               Vec3 newVel = currentVel.add(desiredVel.subtract(currentVel).scale(0.16));
               newVel = new Vec3(newVel.x, Mth.clamp(newVel.y, -0.42, 0.35), newVel.z);
               this.mob.setDeltaMovement(newVel);
               this.mob.hasImpulse = true;
               if (newVel.lengthSqr() > 1.0E-4) {
                  float desiredYaw = (float)(Mth.atan2(newVel.z, newVel.x) * (180.0 / Math.PI)) - 90.0F;
                  float newYaw = HaruspexEntity.approachAngle(this.mob.getYRot(), desiredYaw, 10.0F);
                  this.mob.setYRot(newYaw);
                  this.mob.yBodyRot = newYaw;
               }
            }
         }
      }
   }

   private static class HaruspexPickupPassengerGoal extends Goal {
      private final HaruspexEntity mob;
      private LivingEntity passenger;
      private int repathCooldown = 0;

      private HaruspexPickupPassengerGoal(HaruspexEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.hasCarriedPassenger()) {
            return false;
         } else if (this.mob.getTarget() != null) {
            return false;
         } else {
            this.passenger = this.mob.findBestCarryPassenger(18.0);
            return this.passenger != null;
         }
      }

      public boolean canContinueToUse() {
         if (this.mob.hasCarriedPassenger()) {
            return false;
         } else if (this.mob.getTarget() != null) {
            return false;
         } else {
            if (!this.mob.canCarryPassengerCandidate(this.passenger)) {
               this.passenger = this.mob.findBestCarryPassenger(18.0);
            }

            return this.passenger != null;
         }
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.repathCooldown = 0;
      }

      public void stop() {
         this.passenger = null;
         this.repathCooldown = 0;
         this.mob.getNavigation().stop();
      }

      public void tick() {
         if (this.passenger != null) {
            this.mob.getLookControl().setLookAt(this.passenger, 20.0F, 20.0F);
            double pickup = 2.25;
            double wantedY = this.mob
               .getSafeCarrierYForPassengerAt(
                  this.passenger, this.passenger.getX(), this.passenger.getY() + (double)this.passenger.getBbHeight() + 2.0, this.passenger.getZ()
               );
            if (this.mob.horizontalDistanceSqrTo(this.passenger) <= pickup * pickup && Math.abs(this.mob.getY() - wantedY) <= 2.0) {
               this.mob.getNavigation().stop();
               this.mob.startCarryingPassenger(this.passenger);
               this.passenger = null;
            } else if (this.repathCooldown > 0) {
               this.repathCooldown--;
            } else {
               this.repathCooldown = 20;
               this.mob.getNavigation().moveTo(this.passenger.getX(), wantedY, this.passenger.getZ(), 1.2);
            }
         }
      }
   }
}
