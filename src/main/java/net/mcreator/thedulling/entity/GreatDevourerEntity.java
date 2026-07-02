package net.mcreator.thedulling.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DrillerTunnelGoal;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.ThroughWallsNearestTargetGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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

public class GreatDevourerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(GreatDevourerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(GreatDevourerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(GreatDevourerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final int DEVOUR_DAMAGE_INTERVAL = 10;
   private static final int PLAYER_DEVOUR_MAX_DAMAGE_TICKS = 3;
   private static final long PLAYER_REGRAB_COOLDOWN_TICKS = 200L;
   private static final int ROAR_EFFECT_DURATION_TICKS = 600;
   private static final int AUTO_FOOT_CRUSH_INTERVAL_TICKS = 10;
   private static final int AUTO_FOOT_CRUSH_PAD = 1;
   private static final double AUTO_FOOT_CRUSH_EPS = 1.0E-4;
   private static final int AUTO_FOOT_CRUSH_UNSUPPORTED_THRESHOLD = 4;
   private static final double DEVOUR_FRONT_OFFSET = 1.0;
   private static final double DEVOUR_UP_OFFSET = 3.0;
   public static final EntityDataAccessor<Optional<UUID>> DEVOUR_TARGET_UUID = SynchedEntityData.defineId(
      GreatDevourerEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Float> DEVOUR_START_HEALTH = SynchedEntityData.defineId(GreatDevourerEntity.class, EntityDataSerializers.FLOAT);
   private static final float INSTANT_DEVOUR_MAX_HP = 12.0F;
   private static final float NORMAL_DEVOUR_CHUNK_DAMAGE_FRACTION = 0.15F;
   private static final float ENRAGED_DEVOUR_CHUNK_DAMAGE_FRACTION = 0.3F;
   private LivingEntity devouredTarget;
   private int devourDamageTimer = 10;
   private int devourDamageTicksDone = 0;
   private int roarCooldown = 80;
   private final Map<UUID, Long> playerDevourCooldowns = new HashMap<>();
   String prevAnim = "empty";

   private float currentDevourChunkDamageFraction() {
      return EnragementManager.isEnraged(this) ? 0.3F : 0.15F;
   }

   public GreatDevourerEntity(SpawnEntity packet, Level world) {
      this((EntityType<GreatDevourerEntity>)ThedullingModEntities.GREAT_DEVOURER.get(), world);
   }

   public GreatDevourerEntity(EntityType<GreatDevourerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 140;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "devourer1");
      this.entityData.define(DEVOUR_TARGET_UUID, Optional.empty());
      this.entityData.define(DEVOUR_START_HEALTH, 0.0F);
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

   public Optional<UUID> getSyncedDevouredTargetUuid() {
      return (Optional<UUID>)this.entityData.get(DEVOUR_TARGET_UUID);
   }

   public float getSyncedDevourStartHealth() {
      return (Float)this.entityData.get(DEVOUR_START_HEALTH);
   }

   private boolean shouldInstantDevour(LivingEntity victim) {
      return victim != null && victim.getMaxHealth() < 12.0F;
   }

   private void syncDevourVisualState(LivingEntity victim) {
      if (victim == null) {
         this.entityData.set(DEVOUR_TARGET_UUID, Optional.empty());
         this.entityData.set(DEVOUR_START_HEALTH, 0.0F);
      } else {
         this.entityData.set(DEVOUR_TARGET_UUID, Optional.of(victim.getUUID()));
         this.entityData.set(DEVOUR_START_HEALTH, Math.max(victim.getHealth(), 0.1F));
      }
   }

   private void clearDevourVisualState() {
      this.entityData.set(DEVOUR_TARGET_UUID, Optional.empty());
      this.entityData.set(DEVOUR_START_HEALTH, 0.0F);
   }

   private void playDevourCrunchSound() {
      SoundEvent crunch = this.getModSound("devourcrunch");
      if (crunch != null) {
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), crunch, this.getSoundSource(), 1.5F, 0.97F + this.random.nextFloat() * 0.06F);
      }
   }

   private void finishSuccessfulDevour() {
      this.heal((float)((double)this.getMaxHealth() * 0.5));
      this.releaseDevouredTarget();
   }

   private float getInstantDevourDamage(LivingEntity victim) {
      return Math.max(9999.0F, victim.getHealth() + 100.0F);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      int ANIM_TICKS = 20;
      int HIT_TICK = 15;
      int COOLDOWN_TICKS = 30;
      this.goalSelector.addGoal(1, new DrillerTunnelGoal(this, 1.0));
      this.goalSelector.addGoal(2, new DestroyerDelayedMeleeGoal(this, 1.0, false, 20, 15, 30));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(5, new ThroughWallsNearestTargetGoal<LivingEntity>(this, LivingEntity.class, 10, false, false, this::isValidCombatTarget));
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public void setTarget(LivingEntity target) {
      if (target != null && target == this.devouredTarget) {
         super.setTarget(this.findAlternateCombatTarget());
      } else {
         super.setTarget(target);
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
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "colossustep")), 0.15F, 1.0F);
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

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   protected void customServerAiStep() {
      super.customServerAiStep();
      if (this.tickCount % 10 == 0) {
         this.doAutoFootCrushIfUnsupported((ServerLevel)this.level());
      }

      this.tickDevouredTarget();
      if (this.devouredTarget != null) {
         if (this.tickCount % 10 == 0) {
            LivingEntity current = this.getTarget();
            if (current == null || !current.isAlive() || current == this.devouredTarget) {
               super.setTarget(this.findAlternateCombatTarget());
            }
         }
      } else {
         LivingEntity target = this.getTarget();
         if (this.canStartDevour(target)) {
            this.beginDevour(target);
         }
      }

      this.tickRoarAttack();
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
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 5.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty")) {
         return PlayState.STOP;
      } else if ((event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) && !this.isAggressive()) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return this.isAggressive() && event.isMoving()
            ? event.setAndContinue(RawAnimation.begin().thenLoop("run"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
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

   private boolean canSmashBlock(ServerLevel level, BlockPos p, BlockState bs) {
      if (bs.isAir()) {
         return false;
      } else if (!bs.getFluidState().isEmpty()) {
         return false;
      } else {
         return !bs.is(Blocks.BEDROCK) && !bs.is(Blocks.BARRIER) && !bs.is(Blocks.END_PORTAL_FRAME) ? !(bs.getDestroySpeed(level, p) < 0.0F) : false;
      }
   }

   private boolean isSolidFootSupport(ServerLevel level, BlockPos pos, BlockState bs) {
      if (bs.isAir()) {
         return false;
      } else if (!bs.getFluidState().isEmpty()) {
         return false;
      } else {
         return bs.getCollisionShape(level, pos).isEmpty() ? false : bs.isFaceSturdy(level, pos, Direction.UP);
      }
   }

   private int getUnsupportedFootprintCount(ServerLevel level) {
      AABB bb = this.getBoundingBox();
      int y = Mth.floor(bb.minY - 0.05);
      int minX = Mth.floor(bb.minX + 1.0E-4);
      int maxX = Mth.floor(bb.maxX - 1.0E-4);
      int minZ = Mth.floor(bb.minZ + 1.0E-4);
      int maxZ = Mth.floor(bb.maxZ - 1.0E-4);
      if (minX <= maxX && minZ <= maxZ) {
         int unsupported = 0;
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
               pos.set(x, y, z);
               BlockState bs = level.getBlockState(pos);
               if (!this.isSolidFootSupport(level, pos, bs)) {
                  if (++unsupported >= 4) {
                     return unsupported;
                  }
               }
            }
         }

         return unsupported;
      } else {
         return 0;
      }
   }

   private void doAutoFootCrushIfUnsupported(ServerLevel level) {
      if (this.onGround()) {
         AABB bb = this.getBoundingBox();
         int y = Mth.floor(bb.minY - 0.05);
         int minX = Mth.floor(bb.minX + 1.0E-4);
         int maxX = Mth.floor(bb.maxX - 1.0E-4);
         int minZ = Mth.floor(bb.minZ + 1.0E-4);
         int maxZ = Mth.floor(bb.maxZ - 1.0E-4);
         if (minX <= maxX && minZ <= maxZ) {
            if (this.getUnsupportedFootprintCount(level) >= 4) {
               int breakMinX = minX - 1;
               int breakMaxX = maxX + 1;
               int breakMinZ = minZ - 1;
               int breakMaxZ = maxZ + 1;
               MutableBlockPos pos = new MutableBlockPos();

               for (int x = breakMinX; x <= breakMaxX; x++) {
                  for (int z = breakMinZ; z <= breakMaxZ; z++) {
                     pos.set(x, y, z);
                     BlockState bs = level.getBlockState(pos);
                     if (this.canSmashBlock(level, pos, bs) && !bs.hasBlockEntity()) {
                        level.destroyBlock(pos, false, this);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isValidCombatTarget(LivingEntity entity) {
      if (entity == null || !entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (entity == this.devouredTarget) {
         return false;
      } else if (entity.getType() == this.getType()) {
         return false;
      } else {
         if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return false;
         }

         return !entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            || !(entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0);
      }
   }

   private LivingEntity findAlternateCombatTarget() {
      double range = Math.max(8.0, this.getAttributeValue(Attributes.FOLLOW_RANGE));
      LivingEntity best = null;
      double bestDist = Double.MAX_VALUE;

      for (LivingEntity candidate : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(range, range * 0.5, range))) {
         if (this.isValidCombatTarget(candidate)) {
            double dist = this.distanceToSqr(candidate);
            if (dist < bestDist) {
               bestDist = dist;
               best = candidate;
            }
         }
      }

      return best;
   }

   private boolean canStartDevour(LivingEntity target) {
      if (target == null || !target.isAlive()) {
         return false;
      } else if (this.devouredTarget != null) {
         return false;
      } else if (!this.isValidCombatTarget(target)) {
         return false;
      } else if (!this.getSensing().hasLineOfSight(target)) {
         return false;
      } else if (this.distanceToSqr(target) > this.getDevourReachSqr(target)) {
         return false;
      } else {
         if (target instanceof Player player) {
            long now = this.level().getGameTime();
            Long until = this.playerDevourCooldowns.get(player.getUUID());
            if (until != null) {
               if (until > now) {
                  return false;
               }

               this.playerDevourCooldowns.remove(player.getUUID());
            }
         }

         return true;
      }
   }

   private double getDevourReachSqr(LivingEntity target) {
      double reach = (double)this.getBbWidth() * 2.0;
      return reach * reach + (double)target.getBbWidth();
   }

   private void beginDevour(LivingEntity target) {
      this.devouredTarget = target;
      this.devourDamageTimer = 10;
      this.devourDamageTicksDone = 0;
      this.syncDevourVisualState(target);
      target.stopRiding();
      target.setDeltaMovement(0.0, 0.0, 0.0);
      target.fallDistance = 0.0F;
      this.lockTargetInMouth(target);
      if (this.getTarget() == target) {
         super.setTarget(this.findAlternateCombatTarget());
      }

      if (this.shouldInstantDevour(target)) {
         this.playDevourCrunchSound();
         target.hurt(this.makeDevourDamageSource(), this.getInstantDevourDamage(target));
         if (!target.isAlive() || target.isDeadOrDying()) {
            this.finishSuccessfulDevour();
            return;
         }
      }
   }

   private void tickDevouredTarget() {
      LivingEntity victim = this.devouredTarget;
      if (victim != null) {
         if (victim.isRemoved()) {
            this.releaseDevouredTarget();
         } else if (victim.isAlive() && !victim.isDeadOrDying()) {
            this.lockTargetInMouth(victim);
            this.devourDamageTimer--;
            if (this.devourDamageTimer <= 0) {
               this.devourDamageTimer = 10;
               this.devourDamageTicksDone++;
               this.playDevourCrunchSound();
               float damage = Math.max(1.0F, victim.getMaxHealth() * this.currentDevourChunkDamageFraction());
               victim.hurt(this.makeDevourDamageSource(), damage);
               if (victim.isAlive() && !victim.isDeadOrDying()) {
                  if (victim instanceof Player player && this.devourDamageTicksDone >= 3) {
                     this.playerDevourCooldowns.put(player.getUUID(), this.level().getGameTime() + 200L);
                     this.releaseDevouredTarget();
                  }
               } else {
                  this.finishSuccessfulDevour();
               }
            }
         } else {
            this.finishSuccessfulDevour();
         }
      }
   }

   private void releaseDevouredTarget() {
      this.devouredTarget = null;
      this.devourDamageTimer = 10;
      this.devourDamageTicksDone = 0;
      this.clearDevourVisualState();
   }

   private void lockTargetInMouth(LivingEntity victim) {
      Vec3 look = this.getLookAngle();
      Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
      if (flatLook.lengthSqr() < 1.0E-4) {
         flatLook = Vec3.directionFromRotation(0.0F, this.getYRot());
      }

      flatLook = flatLook.normalize();
      double x = this.getX() + flatLook.x * 1.0;
      double y = this.getY() + 3.0;
      double z = this.getZ() + flatLook.z * 1.0;
      float yaw = this.getYRot() + 180.0F;
      float pitch = 0.0F;
      victim.setDeltaMovement(0.0, 0.0, 0.0);
      victim.fallDistance = 0.0F;
      if (victim instanceof ServerPlayer serverPlayer) {
         serverPlayer.connection.teleport(x, y, z, yaw, pitch);
      } else {
         victim.moveTo(x, y, z, yaw, pitch);
      }
   }

   private void tickRoarAttack() {
      if (this.roarCooldown > 0) {
         this.roarCooldown--;
      }

      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         if (this.roarCooldown <= 0) {
            this.doDevourRoar();
            this.roarCooldown = 80 + this.random.nextInt(81);
         }
      }
   }

   private void doDevourRoar() {
      SoundEvent growl = this.getModSound("devourgrowl");
      if (growl != null) {
         this.level().playSound(null, this.getX(), this.getY(), this.getZ(), growl, this.getSoundSource(), 2.0F, 0.9F + this.random.nextFloat() * 0.2F);
      }

      MobEffect shadowcreep = this.getModEffect("shadowcreep");
      MobEffect nyctophobia = this.getModEffect("nyctophobia");

      for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(12.0))) {
         if (this.isRoarVictim(living)) {
            double distSqr = this.distanceToSqr(living);
            if (distSqr <= 36.0) {
               double dx = living.getX() - this.getX();
               double dz = living.getZ() - this.getZ();
               double len = Math.sqrt(dx * dx + dz * dz);
               if (len < 1.0E-4) {
                  float angle = this.random.nextFloat() * (float) (Math.PI * 2);
                  dx = Math.cos((double)angle);
                  dz = Math.sin((double)angle);
                  len = 1.0;
               }

               living.push(dx / len * 1.35, 0.28, dz / len * 1.35);
               living.hurtMarked = true;
            }

            if (shadowcreep != null) {
               living.addEffect(new MobEffectInstance(shadowcreep, 600, 0));
            }

            if (nyctophobia != null) {
               living.addEffect(new MobEffectInstance(nyctophobia, 600, 0));
            }

            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0));
         }
      }
   }

   private boolean isRoarVictim(LivingEntity living) {
      return living != null && living.isAlive() && living != this && living != this.devouredTarget && !living.getType().is(DULL_TAG);
   }

   private DamageSource makeDevourDamageSource() {
      ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "devour_damage"));
      return new DamageSource(this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), this);
   }

   private SoundEvent getModSound(String id) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", id));
   }

   private MobEffect getModEffect(String id) {
      return (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", id));
   }
}
