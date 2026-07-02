package net.mcreator.thedulling.entity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.mcreator.thedulling.DullingChargeSystem;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.HealingPylonNetworkManager;
import net.mcreator.thedulling.init.ThedullingModEntities;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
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

public class HealingPylonEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(HealingPylonEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(HealingPylonEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(HealingPylonEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Optional<UUID>> HEAL_TARGET_0 = SynchedEntityData.defineId(
      HealingPylonEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Optional<UUID>> HEAL_TARGET_1 = SynchedEntityData.defineId(
      HealingPylonEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Optional<UUID>> HEAL_TARGET_2 = SynchedEntityData.defineId(
      HealingPylonEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Optional<UUID>> HEAL_TARGET_3 = SynchedEntityData.defineId(
      HealingPylonEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Optional<UUID>> HEAL_TARGET_4 = SynchedEntityData.defineId(
      HealingPylonEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Optional<UUID>> NETWORK_TARGET = SynchedEntityData.defineId(
      HealingPylonEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Integer> PYLON_TYPE = SynchedEntityData.defineId(HealingPylonEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> TASK_TICKS_REMAINING = SynchedEntityData.defineId(HealingPylonEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> STORED_EXPERIENCE = SynchedEntityData.defineId(HealingPylonEntity.class, EntityDataSerializers.INT);
   public static final double HEAL_ORB_Y_OFFSET = 1.9;
   public static final int MAX_BEAM_TARGETS = 3;
   public static final double BASE_EFFECT_RADIUS = 7.0;
   private static final int SCAN_INTERVAL_TICKS = 10;
   private static final int EFFECT_INTERVAL_TICKS = 10;
   private static final float HEAL_AMOUNT = 1.0F;
   private static final int MAX_BASE_EFFECT_CANDIDATES_TO_PROCESS = 16;
   private static final double PYLON_SPAWN_BLOCK_RADIUS = 6.0;
   private static final UUID SPEED_MODIFIER_UUID = UUID.fromString("dd66f3e6-8d9e-4f8c-9d67-3cb1d5a1d811");
   private static final UUID SPEED_KNOCKBACK_MODIFIER_UUID = UUID.fromString("d1c4cb32-ec23-4b6b-bc88-3d2fb0b2b71b");
   private static final UUID ARMOR_MODIFIER_UUID = UUID.fromString("fd7ec8cc-5b68-4c5b-9e7c-d3a09dd94f7b");
   private static final UUID STRENGTH_DAMAGE_MODIFIER_UUID = UUID.fromString("8e2e4c3b-0875-46b2-96f3-1f64a79c7a74");
   private static final UUID STRENGTH_KNOCKBACK_MODIFIER_UUID = UUID.fromString("6cdb993e-9d02-4a73-a10a-f56e0d799f6f");
   private static final String SPEED_LINK_COUNT_KEY = "DullingPylonSpeedLinks";
   private static final String ARMOR_LINK_COUNT_KEY = "DullingPylonArmorLinks";
   private static final String STRENGTH_LINK_COUNT_KEY = "DullingPylonStrengthLinks";
   private static final int SPECIAL_BASE_EFFECT_NETWORK_MIN_SIZE = 9;
   private static final TagKey<EntityType<?>> BOSS_ENTITY_TYPE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "boss"));
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean checkedNearbyPylonsOnSpawn = false;
   private boolean pylonTypeInitialized = false;
   public int localDullAllyCount = 0;
   public int localDullEnemyCount = 0;
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean carriedByGrasper = false;
   private UUID grasperCarrierUUID = null;
   private boolean carriedByHeavyCarrier = false;
   private UUID heavyCarrierUUID = null;
   String prevAnim = "empty";

   public HealingPylonEntity(SpawnEntity packet, Level world) {
      this((EntityType<HealingPylonEntity>)ThedullingModEntities.HEALING_PYLON.get(), world);
   }

   public HealingPylonEntity(EntityType<HealingPylonEntity> type, Level world) {
      super(type, world);
      this.xpReward = 10;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "healingpylon2");
      this.entityData.define(HEAL_TARGET_0, Optional.empty());
      this.entityData.define(HEAL_TARGET_1, Optional.empty());
      this.entityData.define(HEAL_TARGET_2, Optional.empty());
      this.entityData.define(HEAL_TARGET_3, Optional.empty());
      this.entityData.define(HEAL_TARGET_4, Optional.empty());
      this.entityData.define(NETWORK_TARGET, Optional.empty());
      this.entityData.define(PYLON_TYPE, HealingPylonNetworkManager.PylonType.HEALING.id);
      this.entityData.define(TASK_TICKS_REMAINING, 0);
      this.entityData.define(STORED_EXPERIENCE, 0);
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public HealingPylonNetworkManager.PylonType getPylonType() {
      return HealingPylonNetworkManager.PylonType.byId((Integer)this.entityData.get(PYLON_TYPE));
   }

   public void setPylonType(HealingPylonNetworkManager.PylonType type) {
      if (type == null) {
         type = HealingPylonNetworkManager.PylonType.HEALING;
      }

      HealingPylonNetworkManager.PylonType old = this.getPylonType();
      if (old != type && !this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
         this.clearAllBeamTargets(serverLevel);
      }

      this.entityData.set(PYLON_TYPE, type.id);
      this.pylonTypeInitialized = true;
   }

   public int getStoredExperience() {
      return Math.max(0, (Integer)this.entityData.get(STORED_EXPERIENCE));
   }

   public int addStoredExperience(int amount) {
      if (amount <= 0) {
         return this.getStoredExperience();
      } else {
         int next = Math.max(0, this.getStoredExperience() + amount);
         this.entityData.set(STORED_EXPERIENCE, next);
         return next;
      }
   }

   public int subtractStoredExperience(int amount) {
      if (amount <= 0) {
         return this.getStoredExperience();
      } else {
         int current = this.getStoredExperience();
         int removed = Math.min(current, amount);
         this.entityData.set(STORED_EXPERIENCE, current - removed);
         return removed;
      }
   }

   public void setStoredExperience(int amount) {
      this.entityData.set(STORED_EXPERIENCE, Math.max(0, amount));
   }

   public int getPylonTypeId() {
      return (Integer)this.entityData.get(PYLON_TYPE);
   }

   public int getTaskTicksRemaining() {
      return (Integer)this.entityData.get(TASK_TICKS_REMAINING);
   }

   public void setTaskTicksRemaining(int ticks) {
      this.entityData.set(TASK_TICKS_REMAINING, Math.max(0, ticks));
   }

   public Optional<UUID> getNetworkTargetUUID() {
      return (Optional<UUID>)this.entityData.get(NETWORK_TARGET);
   }

   public void setNetworkTargetUUID(UUID uuid) {
      this.entityData.set(NETWORK_TARGET, uuid == null ? Optional.empty() : Optional.of(uuid));
   }

   public Optional<UUID> getHealTargetUUID(int index) {
      return switch (index) {
         case 0 -> (Optional)this.entityData.get(HEAL_TARGET_0);
         case 1 -> (Optional)this.entityData.get(HEAL_TARGET_1);
         case 2 -> (Optional)this.entityData.get(HEAL_TARGET_2);
         case 3 -> (Optional)this.entityData.get(HEAL_TARGET_3);
         case 4 -> (Optional)this.entityData.get(HEAL_TARGET_4);
         default -> Optional.empty();
      };
   }

   public void setRawBeamTargetUUID(int index, UUID uuid) {
      Optional<UUID> value = uuid == null ? Optional.empty() : Optional.of(uuid);
      switch (index) {
         case 0:
            this.entityData.set(HEAL_TARGET_0, value);
            break;
         case 1:
            this.entityData.set(HEAL_TARGET_1, value);
            break;
         case 2:
            this.entityData.set(HEAL_TARGET_2, value);
            break;
         case 3:
            this.entityData.set(HEAL_TARGET_3, value);
            break;
         case 4:
            this.entityData.set(HEAL_TARGET_4, value);
      }
   }

   private void setBeamTargetUUID(int index, UUID uuid, ServerLevel serverLevel) {
      Optional<UUID> old = this.getHealTargetUUID(index);
      HealingPylonNetworkManager.PylonType currentType = this.getPylonType();
      if (old.isPresent() && !old.get().equals(uuid) && serverLevel.getEntity(old.get()) instanceof LivingEntity living) {
         releaseBaseLink(living, currentType);
      }

      this.setRawBeamTargetUUID(index, uuid);
      if (uuid != null && serverLevel.getEntity(uuid) instanceof LivingEntity living) {
         applyBaseLink(living, currentType, serverLevel, this);
      }
   }

   public void clearAllBeamTargets(ServerLevel serverLevel) {
      for (int i = 0; i < 3; i++) {
         this.setBeamTargetUUID(i, null, serverLevel);
      }
   }

   public Vec3 getHealingOrbWorldPos(float partialTick) {
      double x = Mth.lerp((double)partialTick, this.xOld, this.getX());
      double y = Mth.lerp((double)partialTick, this.yOld, this.getY()) + 1.9;
      double z = Mth.lerp((double)partialTick, this.zOld, this.getZ());
      return new Vec3(x, y, z);
   }

   public boolean isCarriedByGrasper() {
      return this.carriedByGrasper || this.carriedByHeavyCarrier;
   }

   public boolean isBeingCarriedByAnyEntity() {
      return this.carriedByGrasper || this.carriedByHeavyCarrier;
   }

   public boolean isCarriedByHeavyCarrier() {
      return this.carriedByHeavyCarrier;
   }

   public UUID getHeavyCarrierUUID() {
      return this.heavyCarrierUUID;
   }

   public UUID getGrasperCarrierUUID() {
      return this.grasperCarrierUUID;
   }

   public void startGrasperCarry(Entity carrier) {
      if (carrier != null) {
         if (this.level() instanceof ServerLevel serverLevel) {
            this.clearAllBeamTargets(serverLevel);
            HealingPylonNetworkManager.onPylonCarried(this);
         }

         this.carriedByGrasper = true;
         this.grasperCarrierUUID = carrier.getUUID();
         this.setNoGravity(true);
         this.setNoAi(true);
         this.setTarget(null);
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
      }
   }

   public void stopGrasperCarry() {
      this.carriedByGrasper = false;
      this.grasperCarrierUUID = null;
      this.setNoGravity(this.carriedByHeavyCarrier);
      this.setNoAi(false);
      this.setDeltaMovement(Vec3.ZERO);
      this.fallDistance = 0.0F;
   }

   public void startHeavyCarrierCarry(Entity carrier) {
      if (carrier != null && !this.carriedByGrasper) {
         if (this.level() instanceof ServerLevel serverLevel) {
            this.clearAllBeamTargets(serverLevel);
            HealingPylonNetworkManager.onPylonCarried(this);
         }

         this.carriedByHeavyCarrier = true;
         this.heavyCarrierUUID = carrier.getUUID();
         this.setNoGravity(true);
         this.setNoAi(true);
         this.setTarget(null);
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
      }
   }

   public void stopHeavyCarrierCarry() {
      this.carriedByHeavyCarrier = false;
      this.heavyCarrierUUID = null;
      this.setNoGravity(this.carriedByGrasper);
      this.setNoAi(false);
      this.setDeltaMovement(Vec3.ZERO);
      this.fallDistance = 0.0F;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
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
      } else if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else if (source.is(DamageTypes.FALLING_ANVIL)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            double resistance = HealingPylonNetworkManager.getPylonDamageResistance(serverLevel, this);
            amount *= (float)(1.0 - resistance);
            if (amount <= 0.01F) {
               return false;
            }
         }

         boolean result = super.hurt(source, amount);
         if (result && !this.level().isClientSide && source.getEntity() instanceof LivingEntity attacker && attacker.isAlive()) {
            HealingPylonNetworkManager.onPylonHurt(this, attacker);
            this.commandBeamRecipientsToAttack(attacker);
         }

         return result;
      }
   }

   private boolean shouldDespawnBecauseNearbyPylonExists(ServerLevel serverLevel) {
      AABB box = this.getBoundingBox().inflate(6.0);
      List<HealingPylonEntity> nearbyPylons = serverLevel.getEntitiesOfClass(
         HealingPylonEntity.class, box, pylon -> pylon != this && pylon.isAlive() && !pylon.isRemoved() && this.distanceToSqr(pylon) <= 36.0
      );
      return !nearbyPylons.isEmpty();
   }

   private void tickPylonBaseEffects(ServerLevel serverLevel) {
      HealingPylonNetworkManager.PylonType type = this.getPylonType();
      if (type.baseType && !this.isBeingCarriedByAnyEntity()) {
         if (this.tickCount % 100 == 0) {
            this.clearUnusedLegacyBeamTargets(serverLevel);
         }

         int validateInterval = Math.max(1, HealingPylonNetworkManager.getBaseEffectValidateInterval(serverLevel, this));
         if (this.tickCount % validateInterval == 0) {
            this.validateBeamTargets(serverLevel);
         }

         int scanInterval = Math.max(1, HealingPylonNetworkManager.getBaseEffectScanInterval(serverLevel, this));
         if (this.tickCount % scanInterval == 0) {
            this.acquireBeamTargets(serverLevel);
         }

         if (this.tickCount % 10 == 0) {
            this.applyCurrentBaseEffect(serverLevel);
         }
      } else {
         if (this.isCurrentlyBeaming()) {
            this.clearAllBeamTargets(serverLevel);
         }

         if (this.tickCount % 100 == 0) {
            this.clearUnusedLegacyBeamTargets(serverLevel);
         }
      }
   }

   private void clearUnusedLegacyBeamTargets(ServerLevel serverLevel) {
      this.setBeamTargetUUID(3, null, serverLevel);
      this.setBeamTargetUUID(4, null, serverLevel);
   }

   private void validateBeamTargets(ServerLevel serverLevel) {
      double radius = HealingPylonNetworkManager.getEffectiveBaseRadius(serverLevel, this, 7.0);
      double radiusSqr = radius * radius;

      for (int i = 0; i < 3; i++) {
         Optional<UUID> uuid = this.getHealTargetUUID(i);
         if (uuid.isPresent()) {
            Entity entity = serverLevel.getEntity(uuid.get());
            if (entity instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)entity;
               if (this.isValidBaseEffectRecipient(living) && !(this.distanceToSqr(living) > radiusSqr) && !this.isAffectedBySameTypePylon(serverLevel, living)
                  )
                {
                  if (this.getPylonType() == HealingPylonNetworkManager.PylonType.HEALING && living.getHealth() >= living.getMaxHealth()) {
                     this.setBeamTargetUUID(i, null, serverLevel);
                  }
                  continue;
               }
            }

            this.setBeamTargetUUID(i, null, serverLevel);
         }
      }
   }

   private void acquireBeamTargets(ServerLevel serverLevel) {
      int openSlots = this.countOpenBeamSlots();
      if (openSlots > 0) {
         double radius = HealingPylonNetworkManager.getEffectiveBaseRadius(serverLevel, this, 7.0);
         double radiusSqr = radius * radius;
         AABB box = this.getBoundingBox().inflate(radius);
         List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
            LivingEntity.class,
            box,
            entity -> this.isValidBaseEffectRecipient(entity)
                  && this.distanceToSqr(entity) <= radiusSqr
                  && !this.isAlreadyBeaming(entity)
                  && !this.isAffectedBySameTypePylon(serverLevel, entity)
                  && this.shouldAcquireForCurrentType(entity)
         );
         HealingPylonNetworkManager.PylonType type = this.getPylonType();
         if (type == HealingPylonNetworkManager.PylonType.HEALING) {
            candidates.sort((a, b) -> {
               double aFrac = healthFraction(a);
               double bFrac = healthFraction(b);
               int byFraction = Double.compare(aFrac, bFrac);
               if (byFraction != 0) {
                  return byFraction;
               } else {
                  double aMissing = (double)(a.getMaxHealth() - a.getHealth());
                  double bMissing = (double)(b.getMaxHealth() - b.getHealth());
                  int byMissing = Double.compare(bMissing, aMissing);
                  return byMissing != 0 ? byMissing : Double.compare(this.distanceToSqr(a), this.distanceToSqr(b));
               }
            });
         } else {
            candidates.sort((a, b) -> Double.compare(this.distanceToSqr(a), this.distanceToSqr(b)));
         }

         int processed = 0;

         for (LivingEntity candidate : candidates) {
            if (processed++ >= 16) {
               return;
            }

            int slot = this.firstOpenBeamSlot();
            if (slot < 0) {
               return;
            }

            this.setBeamTargetUUID(slot, candidate.getUUID(), serverLevel);
         }
      }
   }

   private static double healthFraction(LivingEntity entity) {
      return entity != null && !(entity.getMaxHealth() <= 0.0F) ? (double)(entity.getHealth() / entity.getMaxHealth()) : 1.0;
   }

   private boolean shouldAcquireForCurrentType(LivingEntity entity) {
      HealingPylonNetworkManager.PylonType type = this.getPylonType();
      if (type == HealingPylonNetworkManager.PylonType.HEALING) {
         return entity.getHealth() < entity.getMaxHealth();
      } else {
         return entity instanceof DullchestEntity
            ? false
            : type == HealingPylonNetworkManager.PylonType.SPEED
               || type == HealingPylonNetworkManager.PylonType.ARMOR
               || type == HealingPylonNetworkManager.PylonType.STRENGTH;
      }
   }

   private void applyCurrentBaseEffect(ServerLevel serverLevel) {
      for (int i = 0; i < 3; i++) {
         Optional<UUID> uuid = this.getHealTargetUUID(i);
         if (uuid.isPresent()) {
            Entity entity = serverLevel.getEntity(uuid.get());
            if (entity instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)entity;
               if (!this.isValidBaseEffectRecipient(living)) {
                  this.setBeamTargetUUID(i, null, serverLevel);
               } else {
                  HealingPylonNetworkManager.PylonType type = this.getPylonType();
                  if (type == HealingPylonNetworkManager.PylonType.HEALING) {
                     if (living.getHealth() >= living.getMaxHealth()) {
                        this.setBeamTargetUUID(i, null, serverLevel);
                     } else {
                        living.heal(1.0F);
                        if (living.getHealth() >= living.getMaxHealth()) {
                           this.setBeamTargetUUID(i, null, serverLevel);
                        }
                     }
                  }
               }
            } else {
               this.setBeamTargetUUID(i, null, serverLevel);
            }
         }
      }
   }

   private boolean isValidBaseEffectRecipient(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (entity instanceof HealingPylonEntity) {
         return false;
      } else if (!(entity instanceof DullchestEntity)) {
         return this.isBaseEffectException(entity) ? false : HealingPylonNetworkManager.isDullAlly(entity);
      } else {
         return this.getPylonType() == HealingPylonNetworkManager.PylonType.HEALING && entity.getHealth() < entity.getMaxHealth();
      }
   }

   private boolean isBaseEffectException(LivingEntity entity) {
      if (entity.getType() == null) {
         return true;
      } else if (entity.getType().is(BOSS_ENTITY_TYPE_TAG)) {
         return true;
      } else {
         ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
         if (id != null && "thedulling".equals(id.getNamespace())) {
            String path = id.getPath();
            if ("veil".equals(path)) {
               return true;
            }

            if ("probe".equals(path)) {
               return true;
            }

            if ("healing_pylon".equals(path)) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean isAlreadyBeaming(LivingEntity entity) {
      for (int i = 0; i < 3; i++) {
         Optional<UUID> uuid = this.getHealTargetUUID(i);
         if (uuid.isPresent() && uuid.get().equals(entity.getUUID())) {
            return true;
         }
      }

      return false;
   }

   private boolean isAffectedBySameTypePylon(ServerLevel serverLevel, LivingEntity entity) {
      double radius = HealingPylonNetworkManager.getEffectiveBaseRadius(serverLevel, this, 7.0);
      HealingPylonNetworkManager.PylonType myType = this.getPylonType();

      for (HealingPylonEntity pylon : serverLevel.getEntitiesOfClass(
         HealingPylonEntity.class,
         entity.getBoundingBox().inflate(radius + 2.0),
         pylonx -> pylonx != this && pylonx.isAlive() && !pylonx.isRemoved() && !pylonx.isBeingCarriedByAnyEntity() && pylonx.getPylonType() == myType
      )) {
         if (pylon.isAlreadyBeaming(entity)) {
            return true;
         }
      }

      return false;
   }

   private int countOpenBeamSlots() {
      int count = 0;

      for (int i = 0; i < 3; i++) {
         if (!this.getHealTargetUUID(i).isPresent()) {
            count++;
         }
      }

      return count;
   }

   private int firstOpenBeamSlot() {
      for (int i = 0; i < 3; i++) {
         if (!this.getHealTargetUUID(i).isPresent()) {
            return i;
         }
      }

      return -1;
   }

   private boolean isCurrentlyBeaming() {
      for (int i = 0; i < 3; i++) {
         if (this.getHealTargetUUID(i).isPresent()) {
            return true;
         }
      }

      return false;
   }

   private void commandBeamRecipientsToAttack(LivingEntity attacker) {
      if (this.level() instanceof ServerLevel serverLevel) {
         for (int var7 = 0; var7 < 3; var7++) {
            Optional<UUID> uuid = this.getHealTargetUUID(var7);
            if (uuid.isPresent()) {
               Entity entity = serverLevel.getEntity(uuid.get());
               if (entity instanceof Mob) {
                  Mob mob = (Mob)entity;
                  if (mob.isAlive()) {
                     mob.setTarget(attacker);
                     mob.setLastHurtByMob(attacker);
                     mob.setAggressive(true);
                  }
               }
            }
         }
      }
   }

   private static void applyBaseLink(LivingEntity living, HealingPylonNetworkManager.PylonType type, ServerLevel serverLevel, HealingPylonEntity sourcePylon) {
      if (living != null && type != null) {
         boolean specialEffectsUnlocked = hasSpecialBaseEffectNetworkSize(serverLevel, sourcePylon);
         if (type == HealingPylonNetworkManager.PylonType.SPEED) {
            incrementLinkedModifier(living, "DullingPylonSpeedLinks", () -> addSpeedModifiers(living));
            if (specialEffectsUnlocked && DullingChargeSystem.isDullingUnit(living)) {
               DullingChargeSystem.addCharge(living);
            }
         } else if (type == HealingPylonNetworkManager.PylonType.ARMOR) {
            incrementLinkedModifier(living, "DullingPylonArmorLinks", () -> addArmorModifiers(living));
         } else if (type == HealingPylonNetworkManager.PylonType.STRENGTH) {
            incrementLinkedModifier(living, "DullingPylonStrengthLinks", () -> addStrengthModifiers(living));
            if (specialEffectsUnlocked && DullingChargeSystem.isDullingUnit(living)) {
               EnragementManager.start(living);
            }
         }
      }
   }

   private static boolean hasSpecialBaseEffectNetworkSize(ServerLevel serverLevel, HealingPylonEntity sourcePylon) {
      return serverLevel != null && sourcePylon != null ? HealingPylonNetworkManager.getNetworkSize(serverLevel, sourcePylon) >= 9 : false;
   }

   private static void releaseBaseLink(LivingEntity living, HealingPylonNetworkManager.PylonType type) {
      if (living != null && type != null) {
         if (type == HealingPylonNetworkManager.PylonType.SPEED) {
            decrementLinkedModifier(living, "DullingPylonSpeedLinks", () -> removeSpeedModifiers(living));
         } else if (type == HealingPylonNetworkManager.PylonType.ARMOR) {
            decrementLinkedModifier(living, "DullingPylonArmorLinks", () -> removeArmorModifiers(living));
         } else if (type == HealingPylonNetworkManager.PylonType.STRENGTH) {
            decrementLinkedModifier(living, "DullingPylonStrengthLinks", () -> removeStrengthModifiers(living));
         }
      }
   }

   private static void incrementLinkedModifier(LivingEntity living, String key, Runnable add) {
      CompoundTag pd = living.getPersistentData();
      int current = pd.getInt(key);
      if (current <= 0) {
         add.run();
      }

      pd.putInt(key, current + 1);
   }

   private static void decrementLinkedModifier(LivingEntity living, String key, Runnable remove) {
      CompoundTag pd = living.getPersistentData();
      int current = pd.getInt(key);
      if (current <= 1) {
         pd.remove(key);
         remove.run();
      } else {
         pd.putInt(key, current - 1);
      }
   }

   private static void addSpeedModifiers(LivingEntity living) {
      AttributeInstance movement = living.getAttribute(Attributes.MOVEMENT_SPEED);
      if (movement != null && movement.getModifier(SPEED_MODIFIER_UUID) == null) {
         movement.addTransientModifier(new AttributeModifier(SPEED_MODIFIER_UUID, "Speed Pylon movement bonus", 0.2, Operation.MULTIPLY_TOTAL));
      }

      AttributeInstance knockback = living.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
      if (knockback != null && knockback.getModifier(SPEED_KNOCKBACK_MODIFIER_UUID) == null) {
         knockback.addTransientModifier(new AttributeModifier(SPEED_KNOCKBACK_MODIFIER_UUID, "Speed Pylon knockback resistance bonus", 0.1, Operation.ADDITION));
      }
   }

   private static void removeSpeedModifiers(LivingEntity living) {
      AttributeInstance movement = living.getAttribute(Attributes.MOVEMENT_SPEED);
      if (movement != null && movement.getModifier(SPEED_MODIFIER_UUID) != null) {
         movement.removeModifier(SPEED_MODIFIER_UUID);
      }

      AttributeInstance knockback = living.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
      if (knockback != null && knockback.getModifier(SPEED_KNOCKBACK_MODIFIER_UUID) != null) {
         knockback.removeModifier(SPEED_KNOCKBACK_MODIFIER_UUID);
      }
   }

   private static void addArmorModifiers(LivingEntity living) {
      AttributeInstance armor = living.getAttribute(Attributes.ARMOR);
      if (armor != null && armor.getModifier(ARMOR_MODIFIER_UUID) == null) {
         armor.addTransientModifier(new AttributeModifier(ARMOR_MODIFIER_UUID, "Armor Pylon armor bonus", 4.0, Operation.ADDITION));
      }
   }

   private static void removeArmorModifiers(LivingEntity living) {
      AttributeInstance armor = living.getAttribute(Attributes.ARMOR);
      if (armor != null && armor.getModifier(ARMOR_MODIFIER_UUID) != null) {
         armor.removeModifier(ARMOR_MODIFIER_UUID);
      }
   }

   private static void addStrengthModifiers(LivingEntity living) {
      AttributeInstance damage = living.getAttribute(Attributes.ATTACK_DAMAGE);
      if (damage != null && damage.getModifier(STRENGTH_DAMAGE_MODIFIER_UUID) == null) {
         damage.addTransientModifier(new AttributeModifier(STRENGTH_DAMAGE_MODIFIER_UUID, "Strength Pylon damage bonus", 4.0, Operation.ADDITION));
      }

      AttributeInstance knockback = living.getAttribute(Attributes.ATTACK_KNOCKBACK);
      if (knockback != null && knockback.getModifier(STRENGTH_KNOCKBACK_MODIFIER_UUID) == null) {
         knockback.addTransientModifier(
            new AttributeModifier(STRENGTH_KNOCKBACK_MODIFIER_UUID, "Strength Pylon attack knockback bonus", 1.0, Operation.ADDITION)
         );
      }
   }

   private static void removeStrengthModifiers(LivingEntity living) {
      AttributeInstance damage = living.getAttribute(Attributes.ATTACK_DAMAGE);
      if (damage != null && damage.getModifier(STRENGTH_DAMAGE_MODIFIER_UUID) != null) {
         damage.removeModifier(STRENGTH_DAMAGE_MODIFIER_UUID);
      }

      AttributeInstance knockback = living.getAttribute(Attributes.ATTACK_KNOCKBACK);
      if (knockback != null && knockback.getModifier(STRENGTH_KNOCKBACK_MODIFIER_UUID) != null) {
         knockback.removeModifier(STRENGTH_KNOCKBACK_MODIFIER_UUID);
      }
   }

   public boolean isPushable() {
      return false;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("CheckedNearbyPylonsOnSpawn", this.checkedNearbyPylonsOnSpawn);
      compound.putBoolean("PylonTypeInitialized", this.pylonTypeInitialized);
      compound.putInt("PylonType", this.getPylonTypeId());
      compound.putInt("TaskTicksRemaining", this.getTaskTicksRemaining());
      compound.putBoolean("CarriedByGrasper", this.carriedByGrasper);
      if (this.grasperCarrierUUID != null) {
         compound.putUUID("GrasperCarrierUUID", this.grasperCarrierUUID);
      }

      compound.putBoolean("CarriedByHeavyCarrier", this.carriedByHeavyCarrier);
      if (this.heavyCarrierUUID != null) {
         compound.putUUID("HeavyCarrierUUID", this.heavyCarrierUUID);
      }

      compound.putInt("StoredExperience", this.getStoredExperience());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.checkedNearbyPylonsOnSpawn = compound.getBoolean("CheckedNearbyPylonsOnSpawn");
      this.pylonTypeInitialized = compound.getBoolean("PylonTypeInitialized");
      if (compound.contains("PylonType")) {
         this.entityData.set(PYLON_TYPE, compound.getInt("PylonType"));
      }

      if (compound.contains("TaskTicksRemaining")) {
         this.setTaskTicksRemaining(compound.getInt("TaskTicksRemaining"));
      }

      this.carriedByGrasper = compound.getBoolean("CarriedByGrasper");
      this.grasperCarrierUUID = compound.hasUUID("GrasperCarrierUUID") ? compound.getUUID("GrasperCarrierUUID") : null;
      this.carriedByHeavyCarrier = compound.getBoolean("CarriedByHeavyCarrier");
      this.heavyCarrierUUID = compound.hasUUID("HeavyCarrierUUID") ? compound.getUUID("HeavyCarrierUUID") : null;
      if (this.carriedByGrasper || this.carriedByHeavyCarrier) {
         this.setNoGravity(true);
         this.setNoAi(true);
      }

      if (compound.contains("StoredExperience")) {
         this.setStoredExperience(compound.getInt("StoredExperience"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
         if (!this.pylonTypeInitialized) {
            this.setPylonType(HealingPylonNetworkManager.randomBaseType(this.getRandom()));
            this.pylonTypeInitialized = true;
         }

         if (this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.0F);
         }

         if (this.carriedByGrasper) {
            Entity carrier = this.grasperCarrierUUID == null ? null : serverLevel.getEntity(this.grasperCarrierUUID);
            if (!(carrier instanceof GrasperEntity) || !carrier.isAlive() || carrier.isRemoved()) {
               this.stopGrasperCarry();
            }
         }

         if (this.carriedByHeavyCarrier) {
            Entity carrier = this.heavyCarrierUUID == null ? null : serverLevel.getEntity(this.heavyCarrierUUID);
            if ((carrier instanceof DullwarkEntity || carrier instanceof PraetorianEntity || carrier instanceof GoliathEntity)
               && carrier.isAlive()
               && !carrier.isRemoved()) {
               this.setNoGravity(true);
               this.getNavigation().stop();
               this.setDeltaMovement(Vec3.ZERO);
               this.fallDistance = 0.0F;
            } else {
               this.stopHeavyCarrierCarry();
            }
         }

         if (!this.checkedNearbyPylonsOnSpawn) {
            this.checkedNearbyPylonsOnSpawn = true;
            if (this.shouldDespawnBecauseNearbyPylonExists(serverLevel)) {
               this.discard();
               return;
            }
         }

         HealingPylonNetworkManager.serverTickPylon(this, serverLevel);
         this.tickPylonBaseEffects(serverLevel);
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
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
         if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            this.clearAllBeamTargets(serverLevel);
            HealingPylonNetworkManager.onPylonCarried(this);
         }

         if (!this.level().isClientSide && this.getStoredExperience() > 0) {
            ExperienceOrb orb = new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5, this.getZ(), this.getStoredExperience());
            this.level().addFreshEntity(orb);
            this.setStoredExperience(0);
         }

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
}
