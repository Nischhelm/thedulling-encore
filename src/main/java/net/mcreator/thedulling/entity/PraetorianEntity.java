package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.CursebringerBeamVfxManager;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.procedures.PraetorianEntityDiesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class PraetorianEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(PraetorianEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(PraetorianEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(PraetorianEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private long lastSwing;
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   public double carriedEmplacementYOffset = 0.5;
   public double carriedEmplacementPickupRadius = 3.5;
   public double carriedEmplacementSeekRadius = 18.0;
   public double carriedEmplacementSeekSpeed = 1.05;
   public int carriedEmplacementSeekRepathTicks = 8;
   private static final int CARRY_NONE = 0;
   private static final int CARRY_HEALING_PYLON = 1;
   private static final int CARRY_RAMPART = 2;
   private UUID carriedEmplacementUUID = null;
   private int carriedEmplacementKind = 0;
   private static final int BULWARK_DURATION_TICKS = 120;
   private static final int BULWARK_COOLDOWN_TICKS = 400;
   private static final int BULWARK_TRIGGER_COUNT = 4;
   private static final double BULWARK_TRIGGER_RADIUS = 6.0;
   private static final double BULWARK_TAUNT_RADIUS = 8.0;
   private boolean bulwarkActive = false;
   private int bulwarkTicks = 0;
   private int bulwarkCooldown = 0;
   private static final double PHALANX_RADIUS = 10.0;
   private static final float PHALANX_SHARE = 0.3F;
   private boolean phalanxRouting = false;
   private static final int NORMAL_SLOW_BEAM_COOLDOWN = 100;
   private static final int ENRAGED_SLOW_BEAM_COOLDOWN = 40;
   private static final int SLOW_BEAM_AIM_DELAY_TICKS = 10;
   private static final double NORMAL_SLOW_BEAM_RANGE = 16.0;
   private static final double ENRAGED_SLOW_BEAM_RANGE = 26.0;
   private static final double SLOW_BEAM_HIT_RADIUS = 0.9;
   private static final String TEMP_BEAM_MARKER_TAG = "thedulling_temp_praetorian_beam_marker";
   private static final String TEMP_BEAM_MARKER_EXPIRE_TAG = "thedulling_temp_praetorian_beam_marker_expire";
   private int slowBeamCd = 0;
   private int slowBeamAimTicks = 0;
   private Vec3 slowBeamLockedDir = null;

   public PraetorianEntity(SpawnEntity packet, Level world) {
      this((EntityType<PraetorianEntity>)ThedullingModEntities.PRAETORIAN.get(), world);
   }

   public PraetorianEntity(EntityType<PraetorianEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   private boolean hasCarriedEmplacement() {
      return this.carriedEmplacementKind != 0 && this.carriedEmplacementUUID != null;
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
         double y = this.getY() + (double)this.getBbHeight() * 0.5 + this.carriedEmplacementYOffset;
         double z = this.getZ();
         carried.setNoGravity(true);
         carried.moveTo(x, y, z, carried.getYRot(), carried.getXRot());
         carried.setDeltaMovement(Vec3.ZERO);
         carried.fallDistance = 0.0F;
         if (carried instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.hurtMarked = true;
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

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "praetorianfinal");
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
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return 6.76;
         }
      });
      this.goalSelector.addGoal(2, new PraetorianEntity.PraetorianSeekEmplacementCarryGoal(this));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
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
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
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
      } else if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else if (source.is(DamageTypes.WITHER)) {
         return false;
      } else if (source.is(DamageTypes.WITHER_SKULL)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else if (this.bulwarkActive && source.getDirectEntity() instanceof Projectile) {
         return false;
      } else {
         if (!this.phalanxRouting && amount > 0.0F) {
            List<PraetorianEntity> allies = this.getNearbyPraetorians(10.0);
            if (!allies.isEmpty()) {
               float share = amount * 0.3F;
               float selfTakes = amount - share;
               float each = share / (float)allies.size();
               boolean res = super.hurt(source, selfTakes);
               if (res) {
                  try {
                     this.phalanxRouting = true;

                     for (PraetorianEntity p : allies) {
                        if (p.isAlive()) {
                           p.hurt(this.damageSources().generic(), each);
                        }
                     }
                  } finally {
                     this.phalanxRouting = false;
                  }
               }

               return res;
            }
         }

         if (!this.level().isClientSide
            && source.getDirectEntity() instanceof LivingEntity attacker
            && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))) {
            double dx = attacker.getX() - this.getX();
            double dz = attacker.getZ() - this.getZ();
            double dist = Math.max(1.0E-4, Math.sqrt(dx * dx + dz * dz));
            dx /= dist;
            dz /= dist;
            double strength = 1.0;
            double up = 0.4;
            attacker.setDeltaMovement(
               attacker.getDeltaMovement().x + dx * strength, attacker.getDeltaMovement().y + up, attacker.getDeltaMovement().z + dz * strength
            );
            attacker.hurtMarked = true;
         }

         return super.hurt(source, amount);
      }
   }

   private List<PraetorianEntity> getNearbyPraetorians(double radius) {
      AABB box = this.getBoundingBox().inflate(radius);
      List<PraetorianEntity> list = this.level().getEntitiesOfClass(PraetorianEntity.class, box);
      List<PraetorianEntity> out = new ArrayList<>();

      for (PraetorianEntity p : list) {
         if (p != this) {
            out.add(p);
         }
      }

      return out;
   }

   public boolean doHurtTarget(Entity target) {
      boolean hit = super.doHurtTarget(target);
      if (hit && target instanceof LivingEntity le) {
         double dx = le.getX() - this.getX();
         double dz = le.getZ() - this.getZ();
         double norm = Math.max(1.0E-4, Math.sqrt(dx * dx + dz * dz));
         dx /= norm;
         dz /= norm;
         le.setDeltaMovement(le.getDeltaMovement().x + dx * 0.5, 0.4, le.getDeltaMovement().z + dz * 0.5);
         le.hurtMarked = true;
      }

      return hit;
   }

   public void die(DamageSource source) {
      if (!this.level().isClientSide) {
         this.releaseCarriedEmplacement();
      }

      super.die(source);
      PraetorianEntityDiesProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ());
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
      tag.putInt("CarriedEmplacementKind", this.carriedEmplacementKind);
      if (this.carriedEmplacementUUID != null) {
         tag.putUUID("CarriedEmplacementUUID", this.carriedEmplacementUUID);
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }

      this.carriedEmplacementKind = tag.getInt("CarriedEmplacementKind");
      this.carriedEmplacementUUID = tag.hasUUID("CarriedEmplacementUUID") ? tag.getUUID("CarriedEmplacementUUID") : null;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         this.tickEmplacementCarry();
      }

      if (this.bulwarkCooldown > 0) {
         this.bulwarkCooldown--;
      }

      if (this.bulwarkActive) {
         this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10, 3, true, true, true));
         this.getNavigation().stop();
         this.setDeltaMovement(this.getDeltaMovement().multiply(0.0, 1.0, 0.0));
         if (--this.bulwarkTicks <= 0) {
            this.bulwarkActive = false;
            this.bulwarkCooldown = 400;
         }
      } else if (this.bulwarkCooldown == 0 && this.countNonDullNearby(6.0) >= 4) {
         this.activateBulwark();
      }

      if (this.level() instanceof ServerLevel server) {
         this.tickSlownessBeam(server);
         this.cleanupTempBeamMarkers(server);
      }
   }

   private int currentSlowBeamCooldown() {
      return EnragementManager.isEnraged(this) ? 40 : 100;
   }

   private double currentSlowBeamRange() {
      return EnragementManager.isEnraged(this) ? 26.0 : 16.0;
   }

   private void tickSlownessBeam(ServerLevel server) {
      int currentCooldown = this.currentSlowBeamCooldown();
      if (EnragementManager.isEnraged(this) && this.slowBeamCd > currentCooldown) {
         this.slowBeamCd = currentCooldown;
      }

      if (this.slowBeamCd > 0) {
         this.slowBeamCd--;
      }

      if (this.slowBeamAimTicks > 0) {
         this.getNavigation().stop();
         this.slowBeamAimTicks--;
         if (this.slowBeamAimTicks <= 0 && this.slowBeamLockedDir != null) {
            this.fireSlownessBeam(server, this.slowBeamLockedDir);
            this.slowBeamLockedDir = null;
         }
      } else {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            if (this.slowBeamCd <= 0) {
               if (this.isValidBeamVictim(target)) {
                  double range = this.currentSlowBeamRange();
                  if (!(this.distanceToSqr(target) > range * range)) {
                     if (this.hasLineOfSight(target)) {
                        this.beginSlownessBeamAim(server, target);
                     }
                  }
               }
            }
         }
      }
   }

   private void beginSlownessBeamAim(ServerLevel server, LivingEntity target) {
      Vec3 start = this.getEyePosition();
      Vec3 targetPos = target.getEyePosition();
      Vec3 dir = targetPos.subtract(start);
      if (!(dir.lengthSqr() < 1.0E-4)) {
         this.slowBeamLockedDir = dir.normalize();
         this.slowBeamAimTicks = 10;
         this.slowBeamCd = this.currentSlowBeamCooldown();
         this.getNavigation().stop();
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         this.playSlownessBeamTelegraph(server, target);
      }
   }

   private void activateBulwark() {
      this.bulwarkActive = true;
      this.bulwarkTicks = 120;
      this.playSound(
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.anvil.use")), 0.8F, 0.8F + this.getRandom().nextFloat() * 0.2F
      );
      AABB box = this.getBoundingBox().inflate(8.0);

      for (LivingEntity le : this.level().getEntitiesOfClass(LivingEntity.class, box, e -> e instanceof Mob)) {
         if (le instanceof Mob) {
            Mob mob = (Mob)le;
            if (isNonDull(mob)) {
               mob.setTarget(this);
               mob.setLastHurtByMob(this);
            }
         }
      }
   }

   private int countNonDullNearby(double radius) {
      AABB box = this.getBoundingBox().inflate(radius);
      List<LivingEntity> list = this.level().getEntitiesOfClass(LivingEntity.class, box, e -> e instanceof Mob);
      int count = 0;

      for (LivingEntity le : list) {
         if (le instanceof Mob) {
            Mob mob = (Mob)le;
            if (isNonDull(mob)) {
               count++;
            }
         }
      }

      return count;
   }

   private static boolean isNonDull(LivingEntity e) {
      if (ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null) {
         return e.getAttributes() != null && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      } else {
         return true;
      }
   }

   private void playSlownessBeamTelegraph(ServerLevel server, LivingEntity target) {
      Vec3 start = this.position().add(0.0, (double)this.getBbHeight() * 0.55, 0.0);
      Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.55, 0.0);
      Vec3 dir = targetCenter.subtract(start);
      if (dir.lengthSqr() < 1.0E-4) {
         dir = this.getLookAngle();
      }

      if (dir.lengthSqr() < 1.0E-4) {
         dir = new Vec3(0.0, 0.0, 1.0);
      }

      dir = dir.normalize();
      Vec3 particlePos = start.add(dir.scale(2.0));
      server.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(), particlePos.x, particlePos.y, particlePos.z, 1, 0.0, 0.0, 0.0, 0.0);
      SoundEvent telegraph = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "telegraph"));
      if (telegraph != null) {
         server.playSound(null, particlePos.x, particlePos.y, particlePos.z, telegraph, SoundSource.HOSTILE, 1.0F, 0.92F + this.getRandom().nextFloat() * 0.16F);
      }
   }

   private void fireSlownessBeam(ServerLevel server, Vec3 lockedDir) {
      if (lockedDir != null && !(lockedDir.lengthSqr() < 1.0E-4)) {
         Vec3 start = this.getEyePosition();
         Vec3 rawEnd = start.add(lockedDir.normalize().scale(this.currentSlowBeamRange()));
         HitResult blockHit = this.level().clip(new ClipContext(start, rawEnd, Block.COLLIDER, Fluid.NONE, this));
         Vec3 end = blockHit.getType() == Type.MISS ? rawEnd : blockHit.getLocation();
         this.fireFixedLengthCurseBeam(server, end);
         SoundEvent laser = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew"));
         if (laser != null) {
            server.playSound(null, this.getX(), this.getEyeY(), this.getZ(), laser, SoundSource.HOSTILE, 1.0F, 0.7F + this.getRandom().nextFloat() * 0.1F);
         }

         this.applySlownessBeamEffectsAlongLine(server, start, end);
      }
   }

   private void fireFixedLengthCurseBeam(ServerLevel server, Vec3 end) {
      ArmorStand marker = (ArmorStand)EntityType.ARMOR_STAND.create(server);
      if (marker != null) {
         marker.moveTo(end.x, end.y, end.z, 0.0F, 0.0F);
         marker.setInvisible(true);
         marker.setNoGravity(true);
         marker.setSilent(true);
         marker.setInvulnerable(true);
         marker.addTag("thedulling_temp_praetorian_beam_marker");
         marker.getPersistentData().putLong("thedulling_temp_praetorian_beam_marker_expire", server.getGameTime() + 20L);
         server.addFreshEntity(marker);
         CursebringerBeamVfxManager.fireBeam(server, this, marker, 6);
      }
   }

   private void cleanupTempBeamMarkers(ServerLevel server) {
      if (this.tickCount % 20 == 0) {
         long now = server.getGameTime();

         for (ArmorStand marker : server.getEntitiesOfClass(
            ArmorStand.class, this.getBoundingBox().inflate(80.0), e -> e.getTags().contains("thedulling_temp_praetorian_beam_marker")
         )) {
            if (marker.getPersistentData().getLong("thedulling_temp_praetorian_beam_marker_expire") <= now) {
               marker.discard();
            }
         }
      }
   }

   private void applySlownessBeamEffectsAlongLine(ServerLevel server, Vec3 start, Vec3 end) {
      AABB box = new AABB(start, end).inflate(0.9);

      for (LivingEntity hit : server.getEntitiesOfClass(
         LivingEntity.class,
         box,
         e -> this.isValidBeamVictim(e) && distanceToSegmentSqr(e.position().add(0.0, (double)e.getBbHeight() * 0.5, 0.0), start, end) <= 0.81
      )) {
         hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2, true, true, true));
         hit.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.GROUNDED.get(), 200, 0, true, true, true));
      }
   }

   private boolean isValidBeamVictim(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (!e.isAlive()) {
         return false;
      } else if (e == this) {
         return false;
      } else if (e.getType() == this.getType()) {
         return false;
      } else if (!isNonDull(e)) {
         return false;
      } else {
         if (e instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return false;
         }

         if (NoTargetNamespaceData.isEntityBlocked(this.level(), e)) {
            return false;
         } else {
            if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
               return false;
            }

            return true;
         }
      }
   }

   private static double distanceToSegmentSqr(Vec3 point, Vec3 a, Vec3 b) {
      Vec3 ab = b.subtract(a);
      double abLenSqr = ab.lengthSqr();
      if (abLenSqr < 1.0E-4) {
         return point.distanceToSqr(a);
      } else {
         double t = point.subtract(a).dot(ab) / abLenSqr;
         t = Math.max(0.0, Math.min(1.0, t));
         Vec3 closest = a.add(ab.scale(t));
         return point.distanceToSqr(closest);
      }
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.PRAETORIAN.get(),
         net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.21);
      builder = builder.add(Attributes.MAX_HEALTH, 140.0);
      builder = builder.add(Attributes.ARMOR, 12.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 9.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 4.0);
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class PraetorianSeekEmplacementCarryGoal extends Goal {
      private final PraetorianEntity mob;
      private Entity targetEmplacement;
      private int repathCooldown = 0;

      private PraetorianSeekEmplacementCarryGoal(PraetorianEntity mob) {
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
