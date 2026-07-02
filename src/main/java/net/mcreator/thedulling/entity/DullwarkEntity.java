package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.DullwarkDelayedMeleeGoal;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.EnragementManager;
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
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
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

public class DullwarkEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DullwarkEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DullwarkEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DullwarkEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> SHIELD_BROKEN = SynchedEntityData.defineId(DullwarkEntity.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public double carriedEmplacementYOffset = 0.5;
   public double carriedEmplacementPickupRadius = 3.5;
   public double carriedEmplacementSeekRadius = 18.0;
   public double carriedEmplacementSeekSpeed = 1.0;
   public int carriedEmplacementSeekRepathTicks = 8;
   public double enragedAllyTossRadius = 6.0;
   public double enragedAllyTossHorizontalPower = 1.35;
   public double enragedAllyTossUpPower = 0.55;
   public double enragedAllyTossLaunchForwardOffset = 2.4;
   public double enragedAllyTossLaunchYOffset = 1.0;
   public int enragedAllyTossCooldownTicks = 40;
   private static final int CARRY_NONE = 0;
   private static final int CARRY_HEALING_PYLON = 1;
   private static final int CARRY_RAMPART = 2;
   private UUID carriedEmplacementUUID = null;
   private int carriedEmplacementKind = 0;
   private int allyTossCooldown = 0;
   private static final float SHIELD_CONE_COS = 0.5F;
   private static final float SHIELD_BREAK_HEALTH_THRESHOLD = 65.0F;
   private static final float SHIELD_BREAK_DAMAGE_THRESHOLD = 20.0F;
   private static final double SHIELDED_MOVE_SPEED = 0.2;
   private static final double ENRAGED_MOVE_SPEED = 0.25;
   private static final double SHIELDED_ATTACK_DAMAGE = 5.0;
   private static final double ENRAGED_ATTACK_DAMAGE = 10.0;
   private int enragedKills = 0;
   String prevAnim = "empty";

   public DullwarkEntity(SpawnEntity packet, Level world) {
      this((EntityType<DullwarkEntity>)ThedullingModEntities.DULLWARK.get(), world);
   }

   public DullwarkEntity(EntityType<DullwarkEntity> type, Level world) {
      super(type, world);
      this.xpReward = 50;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "dullwarkshield1");
      this.entityData.define(SHIELD_BROKEN, false);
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
      int HIT_TICK = 10;
      int COOLDOWN_TICKS = 30;
      this.goalSelector.addGoal(1, new DullwarkDelayedMeleeGoal(this, 0.6, false, 20, 10, 30));
      this.goalSelector.addGoal(2, new DullwarkEntity.DullwarkSeekEmplacementCarryGoal(this));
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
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

   private boolean isDullAllyForToss(LivingEntity entity) {
      if (entity == null || !entity.isAlive() || entity == this) {
         return false;
      } else if (entity instanceof HealingPylonEntity) {
         return false;
      } else if (entity instanceof RampartEntity) {
         return false;
      } else if (entity instanceof DullwarkEntity) {
         return false;
      } else if (this.carriedEmplacementUUID != null && this.carriedEmplacementUUID.equals(entity.getUUID())) {
         return false;
      } else {
         if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return true;
         }

         if (entity.getAttributes() != null
            && ThedullingModAttributes.DULL != null
            && ThedullingModAttributes.DULL.get() != null
            && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())) {
            return entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
         } else {
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
            return id != null && "thedulling".equals(id.getNamespace());
         }
      }
   }

   private void tickEnragedAllyToss() {
      if (this.allyTossCooldown > 0) {
         this.allyTossCooldown--;
      }

      if (this.isShieldBroken()) {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            if (this.allyTossCooldown <= 0) {
               List<LivingEntity> allies = this.level()
                  .getEntitiesOfClass(
                     LivingEntity.class,
                     this.getBoundingBox().inflate(this.enragedAllyTossRadius),
                     entity -> this.isDullAllyForToss(entity) && this.distanceToSqr(entity) <= this.enragedAllyTossRadius * this.enragedAllyTossRadius
                  );
               if (!allies.isEmpty()) {
                  LivingEntity ally = allies.get(this.getRandom().nextInt(allies.size()));
                  Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
                  Vec3 dir = targetCenter.subtract(this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0));
                  if (dir.lengthSqr() < 1.0E-6) {
                     dir = this.getLookAngle();
                  }

                  dir = new Vec3(dir.x + (this.getRandom().nextDouble() - 0.5) * 0.35, 0.0, dir.z + (this.getRandom().nextDouble() - 0.5) * 0.35);
                  if (dir.lengthSqr() < 1.0E-6) {
                     dir = new Vec3(0.0, 0.0, 1.0);
                  }

                  dir = dir.normalize();
                  double launchOffset = Math.max(
                     this.enragedAllyTossLaunchForwardOffset, (double)this.getBbWidth() * 0.65 + (double)ally.getBbWidth() * 0.85 + 0.65
                  );
                  double launchX = this.getX() + dir.x * launchOffset;
                  double launchY = this.getY() + this.enragedAllyTossLaunchYOffset;
                  double launchZ = this.getZ() + dir.z * launchOffset;
                  ally.setNoGravity(false);
                  if (ally instanceof Mob allyMob) {
                     allyMob.getNavigation().stop();
                     if (target.isAlive() && target != ally) {
                        allyMob.setTarget(target);
                     }
                  }

                  ally.moveTo(launchX, launchY, launchZ, ally.getYRot(), ally.getXRot());
                  ally.setDeltaMovement(dir.x * this.enragedAllyTossHorizontalPower, this.enragedAllyTossUpPower, dir.z * this.enragedAllyTossHorizontalPower);
                  ally.hurtMarked = true;
                  ally.hasImpulse = true;
                  ally.fallDistance = 0.0F;
                  this.swing(InteractionHand.MAIN_HAND, true);
                  this.level()
                     .playSound(
                        null,
                        this.getX(),
                        this.getY() + (double)this.getBbHeight() * 0.5,
                        this.getZ(),
                        SoundEvents.SNOWBALL_THROW,
                        this.getSoundSource(),
                        1.0F,
                        0.75F + this.getRandom().nextFloat() * 0.35F
                     );
                  this.allyTossCooldown = Math.max(1, this.enragedAllyTossCooldownTicks);
               }
            }
         }
      }
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean isPushable() {
      return false;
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
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else if (!this.isShieldBroken() && this.isAttackInShieldCone(source)) {
         boolean heavyBlockedHit = amount > 20.0F;
         if (source.getDirectEntity() instanceof Projectile projectile) {
            this.deflectProjectile(projectile);
            this.level()
               .playSound(
                  null, this.getX(), this.getY() + (double)this.getBbHeight() * 0.6, this.getZ(), SoundEvents.SHIELD_BLOCK, this.getSoundSource(), 1.0F, 0.5F
               );
            if (heavyBlockedHit || this.getHealth() < 65.0F) {
               this.breakShield();
            }

            return false;
         } else {
            this.level()
               .playSound(
                  null, this.getX(), this.getY() + (double)this.getBbHeight() * 0.6, this.getZ(), SoundEvents.SHIELD_BLOCK, this.getSoundSource(), 1.0F, 0.5F
               );
            boolean result = super.hurt(source, amount * 0.1F);
            if (heavyBlockedHit || this.getHealth() < 65.0F) {
               this.breakShield();
            }

            return result;
         }
      } else {
         boolean result = super.hurt(source, amount);
         if (!this.isShieldBroken() && this.getHealth() < 65.0F) {
            this.breakShield();
         }

         return result;
      }
   }

   public boolean doHurtTarget(Entity entity) {
      boolean result = super.doHurtTarget(entity);
      if (result && this.isShieldBroken() && entity instanceof LivingEntity living) {
         living.setDeltaMovement(0.0, 1.15, 0.0);
         living.hurtMarked = true;
      }

      return result;
   }

   public boolean killedEntity(ServerLevel level, LivingEntity entity) {
      boolean result = super.killedEntity(level, entity);
      if (this.isShieldBroken()) {
         this.enragedKills++;
         if (this.enragedKills >= 2) {
            this.restoreShield();
         }
      }

      return result;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("ShieldBroken", this.isShieldBroken());
      compound.putInt("EnragedKills", this.enragedKills);
      compound.putInt("CarriedEmplacementKind", this.carriedEmplacementKind);
      if (this.carriedEmplacementUUID != null) {
         compound.putUUID("CarriedEmplacementUUID", this.carriedEmplacementUUID);
      }

      compound.putInt("AllyTossCooldown", this.allyTossCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("ShieldBroken")) {
         this.entityData.set(SHIELD_BROKEN, compound.getBoolean("ShieldBroken"));
      }

      this.enragedKills = compound.getInt("EnragedKills");
      this.carriedEmplacementKind = compound.getInt("CarriedEmplacementKind");
      this.carriedEmplacementUUID = compound.hasUUID("CarriedEmplacementUUID") ? compound.getUUID("CarriedEmplacementUUID") : null;
      this.allyTossCooldown = compound.getInt("AllyTossCooldown");
      this.applyCombatStateStats();
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.tickCount == 1) {
            this.applyCombatStateStats();
         }

         this.tickEmplacementCarry();
         this.tickEnragedAllyToss();
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 115.0);
      builder = builder.add(Attributes.ARMOR, 11.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 5.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 1.0);
   }

   public boolean isShieldBroken() {
      return (Boolean)this.entityData.get(SHIELD_BROKEN);
   }

   private void applyCombatStateStats() {
      if (this.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
         this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(this.isShieldBroken() ? 0.25 : 0.2);
      }

      if (this.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
         this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(this.isShieldBroken() ? 10.0 : 5.0);
      }
   }

   private void breakShield() {
      if (!this.isShieldBroken()) {
         this.entityData.set(SHIELD_BROKEN, true);
         EnragementManager.start(this);
         this.enragedKills = 0;
         this.applyCombatStateStats();
         if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
               ParticleTypes.EXPLOSION,
               this.getX(),
               this.getY() + (double)this.getBbHeight() * 0.7,
               this.getZ(),
               8,
               (double)this.getBbWidth() * 0.35,
               (double)this.getBbHeight() * 0.2,
               (double)this.getBbWidth() * 0.35,
               0.02
            );
         }

         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE, this.getSoundSource(), 1.0F, 1.0F);
      }
   }

   private void restoreShield() {
      if (this.isShieldBroken()) {
         this.entityData.set(SHIELD_BROKEN, false);
         EnragementManager.stop(this);
         this.enragedKills = 0;
         this.setHealth(this.getMaxHealth());
         this.applyCombatStateStats();
      }
   }

   private boolean isAttackInShieldCone(DamageSource source) {
      Vec3 sourcePos = source.getSourcePosition();
      if (sourcePos == null && source.getDirectEntity() != null) {
         sourcePos = source.getDirectEntity().position();
      }

      if (sourcePos == null && source.getEntity() != null) {
         sourcePos = source.getEntity().position();
      }

      if (sourcePos == null) {
         return false;
      } else {
         Vec3 toSource = new Vec3(sourcePos.x - this.getX(), 0.0, sourcePos.z - this.getZ());
         if (toSource.lengthSqr() < 1.0E-6) {
            return true;
         } else {
            Vec3 look = this.getLookAngle();
            Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
            return flatLook.lengthSqr() < 1.0E-6 ? false : flatLook.normalize().dot(toSource.normalize()) >= 0.5;
         }
      }
   }

   private void deflectProjectile(Projectile projectile) {
      Vec3 away = new Vec3(projectile.getX() - this.getX(), 0.18, projectile.getZ() - this.getZ());
      if (away.lengthSqr() < 1.0E-6) {
         Vec3 look = this.getLookAngle();
         away = new Vec3(-look.x, 0.18, -look.z);
      }

      away = away.normalize();
      Vec3 incoming = projectile.getDeltaMovement();
      double incomingSpeed = incoming.length();
      double launchSpeed = Math.max(1.35, incomingSpeed * 1.35);
      double ejectDistance = Math.max(1.8, (double)this.getBbWidth() * 0.75 + (double)projectile.getBbWidth() + 1.1);
      double newX = this.getX() + away.x * ejectDistance;
      double newY = this.getY() + (double)this.getBbHeight() * 0.62;
      double newZ = this.getZ() + away.z * ejectDistance;
      projectile.setPos(newX, newY, newZ);
      projectile.setDeltaMovement(away.x * launchSpeed, Math.max(0.25, away.y * launchSpeed), away.z * launchSpeed);
      projectile.hurtMarked = true;
   }

   private PlayState movementPredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty")) {
         return PlayState.STOP;
      } else {
         boolean moving = event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F);
         if (this.isShieldBroken()) {
            return moving ? event.setAndContinue(RawAnimation.begin().thenLoop("walkrage")) : event.setAndContinue(RawAnimation.begin().thenLoop("idlerage"));
         } else {
            return moving
               ? event.setAndContinue(RawAnimation.begin().thenLoop("walkshield"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("idleshield"));
         }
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

      if (this.swinging && this.lastSwing + 20L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay(this.isShieldBroken() ? "rageattack" : "shieldattack"));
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 0, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class DullwarkSeekEmplacementCarryGoal extends Goal {
      private final DullwarkEntity mob;
      private Entity targetEmplacement;
      private int repathCooldown = 0;

      private DullwarkSeekEmplacementCarryGoal(DullwarkEntity mob) {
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
