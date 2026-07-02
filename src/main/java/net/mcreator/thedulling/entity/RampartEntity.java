package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.UUID;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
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

public class RampartEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(RampartEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(RampartEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(RampartEntity.class, EntityDataSerializers.STRING);
   private static final int NORMAL_DULLSHOT_COOLDOWN_TICKS = 40;
   private static final int ENRAGED_DULLSHOT_COOLDOWN_TICKS = 25;
   private static final int SUMMON_COOLDOWN_TICKS = 120;
   private static final double ENRAGED_PERSECUTED_RADIUS = 16.0;
   private static final int ENRAGED_PERSECUTED_PULSE_TICKS = 40;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean carriedByHeavyCarrier = false;
   private UUID heavyCarrierUUID = null;
   private int lastPersecutedTargetId = -1;
   private long nextEnragedPersecutedPulseTick = 0L;
   String prevAnim = "empty";

   public RampartEntity(SpawnEntity packet, Level world) {
      this((EntityType<RampartEntity>)ThedullingModEntities.RAMPART.get(), world);
   }

   public RampartEntity(EntityType<RampartEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
   }

   public boolean isCarriedByHeavyCarrier() {
      return this.carriedByHeavyCarrier;
   }

   public UUID getHeavyCarrierUUID() {
      return this.heavyCarrierUUID;
   }

   public void startHeavyCarrierCarry(Entity carrier) {
      if (carrier != null) {
         this.carriedByHeavyCarrier = true;
         this.heavyCarrierUUID = carrier.getUUID();
         this.setNoGravity(true);
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
      }
   }

   public void stopHeavyCarrierCarry() {
      this.carriedByHeavyCarrier = false;
      this.heavyCarrierUUID = null;
      this.setNoGravity(false);
      this.setDeltaMovement(Vec3.ZERO);
      this.fallDistance = 0.0F;
   }

   private void tickHeavyCarrierValidation() {
      if (this.carriedByHeavyCarrier) {
         if (this.level() instanceof ServerLevel serverLevel) {
            Entity carrier = this.heavyCarrierUUID == null ? null : serverLevel.getEntity(this.heavyCarrierUUID);
            if ((carrier instanceof DullwarkEntity || carrier instanceof PraetorianEntity) && carrier.isAlive() && !carrier.isRemoved()) {
               this.setNoGravity(true);
               this.getNavigation().stop();
               this.setDeltaMovement(Vec3.ZERO);
               this.fallDistance = 0.0F;
            } else {
               this.stopHeavyCarrierCarry();
            }
         }
      }
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "rampart2");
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
      this.goalSelector.addGoal(0, new RampartEntity.RampartTurretAttackGoal(this));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, entity -> this.isValidRampartEnemy(entity)));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
   }

   public SoundEvent getHurtSound(DamageSource damageSource) {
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
      compound.putBoolean("CarriedByHeavyCarrier", this.carriedByHeavyCarrier);
      if (this.heavyCarrierUUID != null) {
         compound.putUUID("HeavyCarrierUUID", this.heavyCarrierUUID);
      }

      compound.putLong("NextEnragedPersecutedPulseTick", this.nextEnragedPersecutedPulseTick);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.carriedByHeavyCarrier = compound.getBoolean("CarriedByHeavyCarrier");
      this.heavyCarrierUUID = compound.hasUUID("HeavyCarrierUUID") ? compound.getUUID("HeavyCarrierUUID") : null;
      this.nextEnragedPersecutedPulseTick = compound.getLong("NextEnragedPersecutedPulseTick");
      if (this.carriedByHeavyCarrier) {
         this.setNoGravity(true);
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         this.tickHeavyCarrierValidation();
      }
   }

   private int currentDullshotCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 25 : 40;
   }

   private DullshotEntity.DullshotVariant currentDullshotVariant() {
      return EnragementManager.isEnraged(this) ? DullshotEntity.DullshotVariant.CURSE : DullshotEntity.DullshotVariant.NORMAL;
   }

   private void fireRampartDullshot(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (this.level() instanceof ServerLevel serverLevel) {
            Entity proj = ((EntityType)ThedullingModEntities.DULLSHOT.get()).create(serverLevel);
            if (proj instanceof DullshotEntity dullshot) {
               double px = this.getX();
               double py = this.getEyeY() - 0.1;
               double pz = this.getZ();
               dullshot.setVariant(this.currentDullshotVariant());
               dullshot.setOwner(this);
               dullshot.setPos(px, py, pz);
               double dx = target.getX() - px;
               double dy = target.getY(0.3333333333333333) - py;
               double dz = target.getZ() - pz;
               dullshot.shoot(dx, dy, dz, 1.6F, 0.5F);
               serverLevel.addFreshEntity(dullshot);
               this.entityData.set(SHOOT, true);
            } else if (proj instanceof Projectile projectile) {
               double px = this.getX();
               double py = this.getEyeY() - 0.1;
               double pz = this.getZ();
               projectile.setOwner(this);
               projectile.setPos(px, py, pz);
               double dx = target.getX() - px;
               double dy = target.getY(0.3333333333333333) - py;
               double dz = target.getZ() - pz;
               projectile.shoot(dx, dy, dz, 1.6F, 0.5F);
               serverLevel.addFreshEntity(projectile);
               this.entityData.set(SHOOT, true);
            }
         }
      }
   }

   private void summonRampartMinion(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (this.level() instanceof ServerLevel serverLevel) {
            boolean targetIsPlayer = target instanceof Player;
            EntityType<?> summonType = targetIsPlayer ? (EntityType)ThedullingModEntities.DULLHOVER.get() : (EntityType)ThedullingModEntities.VEIL.get();
            Entity summon = summonType.create(serverLevel);
            if (summon != null) {
               double sx = this.getX() + (this.getRandom().nextDouble() - 0.5) * 2.0;
               double sy = this.getY();
               double sz = this.getZ() + (this.getRandom().nextDouble() - 0.5) * 2.0;
               summon.moveTo(sx, sy, sz, this.getYRot(), 0.0F);
               if (summon instanceof Mob summonedMob) {
                  summonedMob.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(summonedMob.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
                  summonedMob.setTarget(target);
               }

               if (serverLevel.addFreshEntity(summon) && targetIsPlayer && EnragementManager.isEnraged(this) && summon instanceof LivingEntity livingSummon) {
                  EnragementManager.start(livingSummon);
               }
            }
         }
      }
   }

   private boolean isValidRampartEnemy(LivingEntity target) {
      if (target == null || !target.isAlive()) {
         return false;
      } else if (target == this) {
         return false;
      } else if (target.getType() == this.getType()) {
         return false;
      } else {
         if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (target.getTags().contains("dull")) {
            return false;
         } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), target)) {
            return false;
         } else {
            if (target instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
               return false;
            }

            return target.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? target.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
               : true;
         }
      }
   }

   private void applyPersecutedOnAggro(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (!this.level().isClientSide) {
            if (EnragementManager.isEnraged(this)) {
               this.applyPersecutedInRadius(target);
            } else {
               this.applyPersecutedToTargetOnce(target);
            }
         }
      }
   }

   private void tickEnragedPersecutedPulse(LivingEntity currentTarget) {
      if (EnragementManager.isEnraged(this)) {
         if (this.level() instanceof ServerLevel) {
            long now = this.level().getGameTime();
            if (now >= this.nextEnragedPersecutedPulseTick) {
               this.nextEnragedPersecutedPulseTick = now + 40L;
               this.applyPersecutedInRadius(currentTarget);
            }
         }
      }
   }

   private void applyPersecutedInRadius(LivingEntity currentTarget) {
      if (this.level() instanceof ServerLevel serverLevel) {
         if (currentTarget != null && currentTarget.isAlive() && this.isValidRampartEnemy(currentTarget)) {
            this.applyPersecutedToTarget(currentTarget);
         }

         AABB box = this.getBoundingBox().inflate(16.0);

         for (LivingEntity enemy : serverLevel.getEntitiesOfClass(LivingEntity.class, box, this::isValidRampartEnemy)) {
            this.applyPersecutedToTarget(enemy);
         }
      }
   }

   private void applyPersecutedToTargetOnce(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (!this.level().isClientSide) {
            int id = target.getId();
            if (id != this.lastPersecutedTargetId) {
               this.lastPersecutedTargetId = id;
               this.applyPersecutedToTarget(target);
            }
         }
      }
   }

   private void applyPersecutedToTarget(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (this.isValidRampartEnemy(target)) {
            if (!target.hasEffect((MobEffect)ThedullingModMobEffects.PERSECUTED.get())) {
               int durationTicks = target instanceof Player ? 600 : 300;
               target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.PERSECUTED.get(), durationTicks, 0, false, true, true));
               if (target instanceof Player player) {
                  player.displayClientMessage(Component.literal("We see you.").withStyle(ChatFormatting.RED), false);
               }
            }
         }
      }
   }

   public boolean isPushable() {
      return false;
   }

   protected void doPush(Entity entityIn) {
   }

   protected void pushEntities() {
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 50.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 6.0);
      return builder.add(Attributes.FOLLOW_RANGE, 24.0);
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

   static class RampartTurretAttackGoal extends Goal {
      private final RampartEntity mob;
      private LivingEntity cachedTarget;
      private int dullshotCooldown = 0;
      private int summonCooldown = 0;

      RampartTurretAttackGoal(RampartEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.LOOK));
      }

      private boolean isValidTarget(LivingEntity target) {
         return target != null && target.isAlive() && target.level() == this.mob.level() && this.mob.isValidRampartEnemy(target);
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         if (!this.isValidTarget(target)) {
            return false;
         } else {
            this.cachedTarget = target;
            return true;
         }
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return this.isValidTarget(target) && target == this.cachedTarget;
      }

      public boolean isInterruptable() {
         return true;
      }

      public void start() {
         this.dullshotCooldown = 0;
         this.summonCooldown = 0;
         this.mob.setAggressive(true);
         this.mob.applyPersecutedOnAggro(this.cachedTarget);
      }

      public void stop() {
         this.mob.setAggressive(false);
         this.cachedTarget = null;
         this.mob.lastPersecutedTargetId = -1;
         if (this.mob.getTarget() != null && !this.mob.getTarget().isAlive()) {
            this.mob.setTarget(null);
         }
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (this.isValidTarget(target) && target == this.cachedTarget) {
            this.mob.setAggressive(true);
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.dullshotCooldown > 0) {
               this.dullshotCooldown--;
               if (EnragementManager.isEnraged(this.mob) && this.dullshotCooldown > this.mob.currentDullshotCooldownTicks()) {
                  this.dullshotCooldown = this.mob.currentDullshotCooldownTicks();
               }
            }

            if (this.summonCooldown > 0) {
               this.summonCooldown--;
            }

            this.mob.tickEnragedPersecutedPulse(target);
            if (this.dullshotCooldown <= 0) {
               this.mob.fireRampartDullshot(target);
               this.dullshotCooldown = this.mob.currentDullshotCooldownTicks();
            } else {
               this.mob.entityData.set(RampartEntity.SHOOT, false);
            }

            if (this.summonCooldown <= 0) {
               this.mob.summonRampartMinion(target);
               this.summonCooldown = 120;
            }
         } else {
            this.mob.setTarget(null);
            this.mob.setAggressive(false);
         }
      }
   }
}
