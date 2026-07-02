package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.UUID;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DullingChargeSystem;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.VanityWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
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

public class GoliathEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(GoliathEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(GoliathEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(GoliathEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public double carriedEmplacementYOffset = 0.5;
   public double carriedCombatRiderYOffset = 0.9;
   public double carriedEmplacementPickupRadius = 3.5;
   public double carriedEmplacementSeekRadius = 18.0;
   public double carriedEmplacementSeekSpeed = 1.0;
   public int carriedEmplacementSeekRepathTicks = 8;
   private static final double GOLIATH_CHARGE_SUPPORT_RADIUS = 9.0;
   private static final double GOLIATH_CHARGE_SUPPORT_RADIUS_SQR = 81.0;
   private static final int GOLIATH_CHARGE_SPEND_COOLDOWN_TICKS = 40;
   private int goliathChargePoints = 0;
   private int goliathChargeSpendCooldown = 0;
   private static final int CARRY_NONE = 0;
   private static final int CARRY_HEALING_PYLON = 1;
   private static final int CARRY_RAMPART = 2;
   private static final int CARRY_CONFORMIST = 3;
   private static final int CARRY_HULKING_ABBOT = 4;
   private static final int CARRY_INQUISITOR = 5;
   public static final String GOLIATH_COMBAT_RIDER_TAG = "GoliathCombatRider";
   private UUID carriedEmplacementUUID = null;
   private int carriedEmplacementKind = 0;
   String prevAnim = "empty";

   public GoliathEntity(SpawnEntity packet, Level world) {
      this((EntityType<GoliathEntity>)ThedullingModEntities.GOLIATH.get(), world);
   }

   public GoliathEntity(EntityType<GoliathEntity> type, Level world) {
      super(type, world);
      this.xpReward = 45;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "goliath1");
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
      int ANIM_TICKS = 40;
      int HIT_TICK = 22;
      int COOLDOWN_TICKS = 50;
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.6, false, 40, 22, 50).setHitTickAction((mob, target, hitConnected) -> {
         if (mob instanceof GoliathEntity goliath) {
            goliath.doGoliathImpactShockwave();
         }
      }));
      this.goalSelector.addGoal(2, new GoliathEntity.GoliathSeekEmplacementCarryGoal(this));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            3,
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   private boolean hasCarriedEmplacement() {
      return this.carriedEmplacementKind != 0 && this.carriedEmplacementUUID != null;
   }

   public boolean hasOccupiedShoulders() {
      return this.hasCarriedEmplacement();
   }

   public boolean canAcceptCombatRider(Mob rider) {
      if (rider == null || !rider.isAlive() || rider.isRemoved()) {
         return false;
      } else if (this.level().isClientSide) {
         return false;
      } else if (rider.level() != this.level()) {
         return false;
      } else if (this.hasCarriedEmplacement()) {
         return false;
      } else {
         return !rider.isPassenger() && rider.getVehicle() == null ? this.getCombatRiderCarryKind(rider) != 0 : false;
      }
   }

   public boolean tryStartCarryingCombatRider(Mob rider) {
      if (!this.canAcceptCombatRider(rider)) {
         return false;
      } else {
         int kind = this.getCombatRiderCarryKind(rider);
         if (kind == 0) {
            return false;
         } else {
            this.startCarryingCombatRider(rider, kind);
            return true;
         }
      }
   }

   private void lockCombatRiderPhysics(Mob rider) {
      if (rider != null) {
         rider.noPhysics = true;
         rider.setNoGravity(true);
         rider.setNoAi(true);
         rider.setTarget(null);
         rider.setLastHurtByMob(null);
         rider.setAggressive(false);
         rider.getNavigation().stop();
         rider.setDeltaMovement(Vec3.ZERO);
         rider.fallDistance = 0.0F;
         rider.hasImpulse = true;
         rider.hurtMarked = true;
         rider.getPersistentData().putBoolean("GoliathCombatRider", true);
      }
   }

   private void unlockCombatRiderPhysics(Mob rider) {
      if (rider != null) {
         rider.noPhysics = false;
         rider.setNoGravity(false);
         rider.setNoAi(false);
         rider.setDeltaMovement(Vec3.ZERO);
         rider.fallDistance = 0.0F;
         rider.hasImpulse = true;
         rider.hurtMarked = true;
         rider.getPersistentData().remove("GoliathCombatRider");
      }
   }

   private int getCombatRiderCarryKind(Entity entity) {
      if (entity instanceof ConformistEntity) {
         return 3;
      } else if (entity instanceof HulkingAbbotEntity) {
         return 4;
      } else {
         return entity instanceof InquisitorEntity ? 5 : 0;
      }
   }

   private boolean isCombatRiderKind(int kind) {
      return kind == 3 || kind == 4 || kind == 5;
   }

   private boolean isValidCombatRider(Entity entity) {
      if (entity instanceof Mob mob) {
         return mob.isAlive() && !mob.isRemoved() ? this.getCombatRiderCarryKind(mob) != 0 : false;
      } else {
         return false;
      }
   }

   private void startCarryingCombatRider(Mob rider, int kind) {
      if (rider != null && kind != 0 && this.isCombatRiderKind(kind)) {
         if (!this.hasCarriedEmplacement()) {
            this.carriedEmplacementUUID = rider.getUUID();
            this.carriedEmplacementKind = kind;
            this.lockCombatRiderPhysics(rider);
            DullingChargeSystem.addCharge(rider);
            this.snapCarriedEmplacement();
         }
      }
   }

   private void releaseCombatRiderToTarget(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (this.isCombatRiderKind(this.carriedEmplacementKind)) {
            if (this.getCarriedEmplacement() instanceof Mob rider && rider.isAlive() && !rider.isRemoved()) {
               this.clearCarriedEmplacementReference();
               Vec3 selfCenter = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
               Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
               Vec3 dir = targetCenter.subtract(selfCenter);
               dir = new Vec3(dir.x, 0.0, dir.z);
               if (dir.lengthSqr() < 1.0E-6) {
                  Vec3 look = this.getLookAngle();
                  dir = new Vec3(look.x, 0.0, look.z);
               }

               if (dir.lengthSqr() < 1.0E-6) {
                  dir = new Vec3(1.0, 0.0, 0.0);
               }

               dir = dir.normalize();
               double dismountOffset = Math.max(2.2, (double)this.getBbWidth() * 0.75 + (double)rider.getBbWidth() * 0.75 + 0.9);
               double x = this.getX() + dir.x * dismountOffset;
               double y = this.getY();
               double z = this.getZ() + dir.z * dismountOffset;
               this.unlockCombatRiderPhysics(rider);
               rider.moveTo(x, y, z, rider.getYRot(), rider.getXRot());
               rider.setDeltaMovement(dir.x * 0.35, 0.12, dir.z * 0.35);
               rider.fallDistance = 0.0F;
               rider.hasImpulse = true;
               rider.hurtMarked = true;
               rider.setTarget(target);
               rider.setLastHurtByMob(target);
               rider.setAggressive(true);
               return;
            }

            this.clearCarriedEmplacementReference();
         }
      }
   }

   private void stopCarryingCombatRider(Mob rider) {
      this.unlockCombatRiderPhysics(rider);
   }

   private void tickCombatRiderDeployment() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         this.releaseCombatRiderToTarget(target);
      }
   }

   private Entity getCarriedEmplacement() {
      return this.carriedEmplacementUUID != null && this.level() instanceof ServerLevel serverLevel ? serverLevel.getEntity(this.carriedEmplacementUUID) : null;
   }

   private void clearCarriedEmplacementReference() {
      this.carriedEmplacementUUID = null;
      this.carriedEmplacementKind = 0;
   }

   private void validateCarriedEmplacement() {
      if (this.hasCarriedEmplacement()) {
         Entity carried = this.getCarriedEmplacement();
         if (carried != null && !carried.isRemoved() && carried.isAlive()) {
            if (this.carriedEmplacementKind == 1) {
               if (!(carried instanceof HealingPylonEntity pylon)) {
                  this.clearCarriedEmplacementReference();
                  return;
               }

               UUID carrier = pylon.getHeavyCarrierUUID();
               if (carrier != null && !carrier.equals(this.getUUID())) {
                  this.clearCarriedEmplacementReference();
                  return;
               }

               if (!pylon.isCarriedByHeavyCarrier()) {
                  pylon.startHeavyCarrierCarry(this);
               }
            } else if (this.carriedEmplacementKind == 2) {
               if (!(carried instanceof RampartEntity rampart)) {
                  this.clearCarriedEmplacementReference();
                  return;
               }

               UUID carrierx = rampart.getHeavyCarrierUUID();
               if (carrierx != null && !carrierx.equals(this.getUUID())) {
                  this.clearCarriedEmplacementReference();
                  return;
               }

               if (!rampart.isCarriedByHeavyCarrier()) {
                  rampart.startHeavyCarrierCarry(this);
               }
            } else if (this.isCombatRiderKind(this.carriedEmplacementKind)) {
               if (!this.isValidCombatRider(carried)) {
                  this.clearCarriedEmplacementReference();
                  return;
               }

               Mob rider = (Mob)carried;
               if (rider.level() != this.level()) {
                  this.clearCarriedEmplacementReference();
                  return;
               }

               this.lockCombatRiderPhysics(rider);
               DullingChargeSystem.addCharge(rider);
            } else {
               this.clearCarriedEmplacementReference();
            }
         } else {
            this.clearCarriedEmplacementReference();
         }
      }
   }

   private void snapCarriedEmplacement() {
      Entity carried = this.getCarriedEmplacement();
      if (carried != null && !carried.isRemoved() && carried.isAlive()) {
         double x = this.getX();
         double yOffset = this.isCombatRiderKind(this.carriedEmplacementKind) ? this.carriedCombatRiderYOffset : this.carriedEmplacementYOffset;
         double y = this.getY() + (double)this.getBbHeight() * 0.5 + yOffset;
         double z = this.getZ();
         carried.setNoGravity(true);
         carried.moveTo(x, y, z, carried.getYRot(), carried.getXRot());
         carried.setDeltaMovement(Vec3.ZERO);
         carried.fallDistance = 0.0F;
         if (this.isCombatRiderKind(this.carriedEmplacementKind) && carried instanceof Mob mob) {
            mob.setYBodyRot(this.yBodyRot);
            mob.setYHeadRot(this.getYHeadRot());
         }

         if (carried instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.hurtMarked = true;
            if (this.isCombatRiderKind(this.carriedEmplacementKind)) {
               this.lockCombatRiderPhysics(mob);
            }
         }

         carried.hasImpulse = true;
      } else {
         this.clearCarriedEmplacementReference();
      }
   }

   private int getEmplacementCarryKind(Entity entity) {
      if (entity instanceof HealingPylonEntity) {
         return 1;
      } else {
         return entity instanceof RampartEntity ? 2 : 0;
      }
   }

   private boolean canCarryEmplacementCandidate(Entity entity, double radius) {
      if (entity == null || !entity.isAlive() || entity.isRemoved()) {
         return false;
      } else if (this.hasCarriedEmplacement()) {
         return false;
      } else {
         double r = Math.max(0.5, radius);
         if (this.distanceToSqr(entity) > r * r) {
            return false;
         } else if (entity instanceof HealingPylonEntity pylon) {
            return !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType;
         } else {
            return entity instanceof RampartEntity rampart ? !rampart.isCarriedByHeavyCarrier() : false;
         }
      }
   }

   private Entity findBestEmplacementToCarry(double radius) {
      if (!this.level().isClientSide && !this.hasCarriedEmplacement()) {
         double r = Math.max(0.5, radius);
         double bestDist = r * r;
         Entity best = null;
         AABB box = this.getBoundingBox().inflate(r);

         for (HealingPylonEntity pylon : this.level().getEntitiesOfClass(HealingPylonEntity.class, box, pylonx -> this.canCarryEmplacementCandidate(pylonx, r))) {
            double dist = this.distanceToSqr(pylon);
            if (dist < bestDist) {
               best = pylon;
               bestDist = dist;
            }
         }

         for (RampartEntity rampart : this.level().getEntitiesOfClass(RampartEntity.class, box, rampartx -> this.canCarryEmplacementCandidate(rampartx, r))) {
            double dist = this.distanceToSqr(rampart);
            if (dist < bestDist) {
               best = rampart;
               bestDist = dist;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private void tryPickUpEmplacement() {
      Entity best = this.findBestEmplacementToCarry(this.carriedEmplacementPickupRadius);
      if (best != null) {
         this.startCarryingEmplacement(best, this.getEmplacementCarryKind(best));
      }
   }

   private void startCarryingEmplacement(Entity entity, int kind) {
      if (entity != null && kind != 0) {
         if (kind == 1) {
            if (!(entity instanceof HealingPylonEntity pylon) || pylon.isBeingCarriedByAnyEntity() || !pylon.getPylonType().baseType) {
               return;
            }

            pylon.startHeavyCarrierCarry(this);
         } else {
            if (kind != 2) {
               return;
            }

            if (!(entity instanceof RampartEntity rampart) || rampart.isCarriedByHeavyCarrier()) {
               return;
            }

            rampart.startHeavyCarrierCarry(this);
         }

         this.carriedEmplacementUUID = entity.getUUID();
         this.carriedEmplacementKind = kind;
         this.snapCarriedEmplacement();
      }
   }

   private void releaseCarriedEmplacement() {
      int kind = this.carriedEmplacementKind;
      Entity carried = this.getCarriedEmplacement();
      if (carried instanceof HealingPylonEntity pylon) {
         UUID carrier = pylon.getHeavyCarrierUUID();
         if (carrier == null || carrier.equals(this.getUUID())) {
            pylon.stopHeavyCarrierCarry();
         }
      } else if (carried instanceof RampartEntity rampart) {
         UUID carrier = rampart.getHeavyCarrierUUID();
         if (carrier == null || carrier.equals(this.getUUID())) {
            rampart.stopHeavyCarrierCarry();
         }
      } else if (this.isCombatRiderKind(kind) && carried instanceof Mob rider) {
         this.stopCarryingCombatRider(rider);
      }

      this.clearCarriedEmplacementReference();
   }

   private void tickEmplacementCarry() {
      this.validateCarriedEmplacement();
      if (!this.hasCarriedEmplacement()) {
         this.tryPickUpEmplacement();
      }

      if (this.hasCarriedEmplacement()) {
         this.snapCarriedEmplacement();
      }
   }

   public int getGoliathChargePoints() {
      return this.goliathChargePoints;
   }

   public void addGoliathChargePoints(int amount) {
      if (amount > 0) {
         this.goliathChargePoints = Math.max(0, this.goliathChargePoints + amount);
      }
   }

   public boolean consumeGoliathChargePoint() {
      if (this.goliathChargePoints <= 0) {
         return false;
      } else {
         this.goliathChargePoints--;
         return true;
      }
   }

   private void ensurePermanentGoliathCharge() {
      if (!DullingChargeSystem.isCharged(this)) {
         DullingChargeSystem.addCharge(this);
      }
   }

   private void tickGoliathChargeSpending() {
      if (this.goliathChargeSpendCooldown > 0) {
         this.goliathChargeSpendCooldown--;
      }

      if (this.goliathChargePoints > 0) {
         if (this.goliathChargeSpendCooldown <= 0) {
            LivingEntity ally = this.findBestGoliathChargeRecipient();
            if (ally != null) {
               DullingChargeSystem.addCharge(ally);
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

               this.goliathChargePoints--;
               this.goliathChargeSpendCooldown = 40;
            }
         }
      }
   }

   private LivingEntity findBestGoliathChargeRecipient() {
      if (this.level().isClientSide) {
         return null;
      } else {
         AABB box = this.getBoundingBox().inflate(9.0);
         LivingEntity best = null;
         double bestDist = 81.0;

         for (LivingEntity candidate : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isValidGoliathChargeRecipient)) {
            double dist = this.distanceToSqr(candidate);
            if (dist <= bestDist) {
               best = candidate;
               bestDist = dist;
            }
         }

         return best;
      }
   }

   private boolean isValidGoliathChargeRecipient(LivingEntity entity) {
      if (entity != null && entity != this && entity.isAlive()) {
         if (this.distanceToSqr(entity) > 81.0) {
            return false;
         } else {
            return !DullingChargeSystem.isDullingUnit(entity) ? false : !DullingChargeSystem.isCharged(entity);
         }
      } else {
         return false;
      }
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrumble"));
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
      compound.putInt("CarriedEmplacementKind", this.carriedEmplacementKind);
      if (this.carriedEmplacementUUID != null) {
         compound.putUUID("CarriedEmplacementUUID", this.carriedEmplacementUUID);
      }

      compound.putInt("GoliathChargePoints", this.goliathChargePoints);
      compound.putInt("GoliathChargeSpendCooldown", this.goliathChargeSpendCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.carriedEmplacementKind = compound.getInt("CarriedEmplacementKind");
      this.carriedEmplacementUUID = compound.hasUUID("CarriedEmplacementUUID") ? compound.getUUID("CarriedEmplacementUUID") : null;
      this.goliathChargePoints = Math.max(0, compound.getInt("GoliathChargePoints"));
      this.goliathChargeSpendCooldown = Math.max(0, compound.getInt("GoliathChargeSpendCooldown"));
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         this.ensurePermanentGoliathCharge();
         this.tickEmplacementCarry();
         this.tickCombatRiderDeployment();
         this.tickGoliathChargeSpending();
      }
   }

   private void doGoliathImpactShockwave() {
      if (this.level() instanceof ServerLevel serverLevel) {
         BlockPos center = this.blockPosition();
         BlockPos origin = center.below();
         VanityWaveManager.Settings s = VanityWaveManager.Settings.defaults()
            .maxRing(3)
            .stepTicks(1)
            .findSolidRange(2, 1)
            .baseUpVel(0.62)
            .upVelFalloffPerRing(0.06)
            .upVelClamp(0.22, 0.75)
            .heightFromVel(1.35F, 0.28F, 0.95F)
            .anim(1, 3, 1, 7)
            .transform(0.01F, 1.015F, 2.0F)
            .viewRange(64.0F);
         VanityWaveManager.start(serverLevel, origin, s);

         for (int area = -3; area <= 3; area++) {
            for (int dz = -3; dz <= 3; dz++) {
               BlockPos pos = center.offset(area, -1, dz);
               BlockState state = serverLevel.getBlockState(pos);
               if (!state.isAir()) {
                  serverLevel.sendParticles(
                     new BlockParticleOption(ParticleTypes.BLOCK, state),
                     (double)pos.getX() + 0.5,
                     (double)pos.getY() + 1.0,
                     (double)pos.getZ() + 0.5,
                     8,
                     0.2,
                     0.1,
                     0.2,
                     0.1
                  );
               }
            }
         }

         serverLevel.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, this.getSoundSource(), 10.0F, 1.0F);
         this.sendGoliathImpactScreenShake(serverLevel);
         AABB area = new AABB(center).inflate(3.0, 1.0, 3.0);

         for (LivingEntity e : serverLevel.getEntitiesOfClass(LivingEntity.class, area, ex -> ex != this && ex.isAlive())) {
            boolean hasDullAttr = e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get());
            boolean isDullAligned = hasDullAttr && e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
            if (!isDullAligned) {
               e.hurt(this.damageSources().mobAttack(this), 6.0F);
               e.setDeltaMovement(e.getDeltaMovement().x, 1.5, e.getDeltaMovement().z);
            }
         }
      }
   }

   private void sendGoliathImpactScreenShake(ServerLevel serverLevel) {
      double radius = 16.0;
      int ticks = 20;
      float intensity = 2.0F;
      AABB shakeArea = this.getBoundingBox().inflate(16.0);

      for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, shakeArea, playerx -> playerx.isAlive() && !playerx.isSpectator())) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(20, 2.0F));
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 90.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 20.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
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

      if (this.swinging && this.lastSwing + 40L <= this.level().getGameTime()) {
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
         this.releaseCarriedEmplacement();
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 5, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class GoliathSeekEmplacementCarryGoal extends Goal {
      private final GoliathEntity mob;
      private Entity targetEmplacement;
      private int repathCooldown = 0;

      private GoliathSeekEmplacementCarryGoal(GoliathEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.hasCarriedEmplacement()) {
            return false;
         } else {
            this.targetEmplacement = this.mob.findBestEmplacementToCarry(this.mob.carriedEmplacementSeekRadius);
            return this.targetEmplacement != null;
         }
      }

      public boolean canContinueToUse() {
         if (this.mob.hasCarriedEmplacement()) {
            return false;
         } else {
            if (!this.mob.canCarryEmplacementCandidate(this.targetEmplacement, this.mob.carriedEmplacementSeekRadius)) {
               this.targetEmplacement = this.mob.findBestEmplacementToCarry(this.mob.carriedEmplacementSeekRadius);
            }

            return this.targetEmplacement != null;
         }
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.repathCooldown = 0;
      }

      public void stop() {
         this.targetEmplacement = null;
         this.repathCooldown = 0;
      }

      public void tick() {
         if (this.targetEmplacement != null) {
            this.mob.getLookControl().setLookAt(this.targetEmplacement, 20.0F, 20.0F);
            double pickup = Math.max(0.5, this.mob.carriedEmplacementPickupRadius);
            if (this.mob.distanceToSqr(this.targetEmplacement) <= pickup * pickup) {
               this.mob.getNavigation().stop();
               this.mob.startCarryingEmplacement(this.targetEmplacement, this.mob.getEmplacementCarryKind(this.targetEmplacement));
               this.targetEmplacement = null;
            } else if (this.repathCooldown > 0) {
               this.repathCooldown--;
            } else {
               this.repathCooldown = Math.max(1, this.mob.carriedEmplacementSeekRepathTicks);
               this.mob.getNavigation().moveTo(this.targetEmplacement, Math.max(0.1, this.mob.carriedEmplacementSeekSpeed));
            }
         }
      }
   }
}
