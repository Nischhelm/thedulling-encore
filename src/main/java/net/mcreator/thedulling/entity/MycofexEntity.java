package net.mcreator.thedulling.entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.BurrowCoordinator;
import net.mcreator.thedulling.BurrowTunnelMapper;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.world.VanityRumbleManager;
import net.mcreator.thedulling.world.VanityWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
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

public class MycofexEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(MycofexEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(MycofexEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(MycofexEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Float> SYNCED_BODY_YAW = SynchedEntityData.defineId(MycofexEntity.class, EntityDataSerializers.FLOAT);
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final int NORMAL_SPIT_MIN_CD = 40;
   private static final int NORMAL_SPIT_MAX_CD = 60;
   private static final int ENRAGED_SPIT_MIN_CD = 24;
   private static final int ENRAGED_SPIT_MAX_CD = 36;
   private static final int SPIT_WINDUP = 10;
   private static final int SPIT_DURATION = 5;
   private static final double SPIT_RANGE = 8.0;
   private static final double SPIT_WIDTH = 1.0;
   private static final int NORMAL_BURROW_MIN_CD = 110;
   private static final int NORMAL_BURROW_MAX_CD = 130;
   private static final int ENRAGED_BURROW_MIN_CD = 65;
   private static final int ENRAGED_BURROW_MAX_CD = 85;
   private static final int BURROW_DESCEND_TICKS = 10;
   private static final int NORMAL_BURROW_HIDDEN_MIN = 50;
   private static final int NORMAL_BURROW_HIDDEN_MAX = 70;
   private static final int ENRAGED_BURROW_HIDDEN_MIN = 25;
   private static final int ENRAGED_BURROW_HIDDEN_MAX = 35;
   private static final int BURROW_TELEGRAPH_TICKS = 20;
   private static final int BURROW_ASCEND_TICKS = 10;
   private static final int BURROW_CHAIN_BUFFER = 20;
   private static final int BURROW_TUNNEL_SEARCH_RADIUS = 3;
   private static final int BURROW_TUNNEL_VERTICAL_SCAN = 18;
   private static final int BURROW_TUNNEL_MAX_NODES = 384;
   private static final int BURROW_TUNNEL_MAX_RESULTS = 8;
   private static final int BURROW_EMERGE_SEPARATION_BLOCKS = 2;
   private static final float BODY_TURN_SPEED = 12.0F;
   private static final float CLIENT_BODY_TURN_SPEED = 18.0F;
   private static final float SYNCED_YAW_EPSILON = 0.25F;
   private static final Map<UUID, MycofexEntity.BurrowReservation> BURROW_RESERVATIONS = new HashMap<>();
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int spitCooldown = randomInclusive(40, 60);
   private int spitWindupTicks = 0;
   private int spitActiveTicks = 0;
   private Vec3 spitStart = Vec3.ZERO;
   private Vec3 spitEnd = Vec3.ZERO;
   private MycofexEntity.BurrowState burrowState = MycofexEntity.BurrowState.NONE;
   private int burrowTicks = 0;
   private int burrowCooldown = randomInclusive(110, 130);
   private int burrowHiddenTicks = 0;
   private Vec3 burrowSurfacePos = null;
   private Vec3 burrowHiddenPos = null;
   private BlockPos burrowGroundBlock = null;
   private BlockPos burrowSourceGroundBlock = null;
   String prevAnim = "empty";

   public MycofexEntity(SpawnEntity packet, Level world) {
      this((EntityType<MycofexEntity>)ThedullingModEntities.MYCOFEX.get(), world);
   }

   public MycofexEntity(EntityType<MycofexEntity> type, Level world) {
      super(type, world);
      this.xpReward = 95;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "mycofex6");
      this.entityData.define(SYNCED_BODY_YAW, 0.0F);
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
            return 9.0;
         }

         public boolean canUse() {
            return !MycofexEntity.this.isBurrowHidden() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !MycofexEntity.this.isBurrowHidden() && super.canContinueToUse();
         }
      });
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class[0]));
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
                     if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) {
                        return false;
                     }

                     if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
                        return false;
                     }

                     if (entity.getType().is(DULL_TAG)) {
                        return false;
                     } else {
                        return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                           ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                           : true;
                     }
                  }
               }
            )
         );
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "rootidle"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   private SoundEvent getSpitSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofex_spit"));
   }

   private SoundEvent getBurrowSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofex_emerge"));
   }

   public boolean doHurtTarget(Entity victim) {
      boolean hit = super.doHurtTarget(victim);
      if (hit && victim instanceof LivingEntity le) {
         le.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.BLEEDING.get(), 400, 0, false, false, false));
      }

      return hit;
   }

   public boolean killedEntity(ServerLevel level, LivingEntity victim) {
      boolean result = super.killedEntity(level, victim);
      this.heal((float)((double)this.getMaxHealth() * 0.2));
      return result;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         return this.isBurrowHidden() ? false : super.hurt(source, amount);
      }
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean isPickable() {
      return !this.isBurrowHidden() && super.isPickable();
   }

   public void push(Entity entity) {
   }

   public void knockback(double strength, double xRatio, double zRatio) {
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("SpitCooldown", this.spitCooldown);
      compound.putInt("BurrowCooldown", this.burrowCooldown);
      compound.putString("BurrowState", this.burrowState.name());
      compound.putInt("BurrowTicks", this.burrowTicks);
      compound.putInt("BurrowHiddenTicks", this.burrowHiddenTicks);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("SpitCooldown")) {
         this.spitCooldown = compound.getInt("SpitCooldown");
      }

      if (compound.contains("BurrowCooldown")) {
         this.burrowCooldown = compound.getInt("BurrowCooldown");
      }

      if (compound.contains("BurrowState")) {
         try {
            this.burrowState = MycofexEntity.BurrowState.valueOf(compound.getString("BurrowState"));
         } catch (Exception var3) {
            this.burrowState = MycofexEntity.BurrowState.NONE;
         }
      }

      if (compound.contains("BurrowTicks")) {
         this.burrowTicks = compound.getInt("BurrowTicks");
      }

      if (compound.contains("BurrowHiddenTicks")) {
         this.burrowHiddenTicks = compound.getInt("BurrowHiddenTicks");
      }
   }

   private int currentSpitMinCooldown() {
      return EnragementManager.isEnraged(this) ? 24 : 40;
   }

   private int currentSpitMaxCooldown() {
      return EnragementManager.isEnraged(this) ? 36 : 60;
   }

   private int randomSpitCooldown() {
      return randomInclusive(this.currentSpitMinCooldown(), this.currentSpitMaxCooldown());
   }

   private int currentBurrowMinCooldown() {
      return EnragementManager.isEnraged(this) ? 65 : 110;
   }

   private int currentBurrowMaxCooldown() {
      return EnragementManager.isEnraged(this) ? 85 : 130;
   }

   private int randomBurrowCooldown() {
      return randomInclusive(this.currentBurrowMinCooldown(), this.currentBurrowMaxCooldown());
   }

   private int currentBurrowHiddenMinTicks() {
      return EnragementManager.isEnraged(this) ? 25 : 50;
   }

   private int currentBurrowHiddenMaxTicks() {
      return EnragementManager.isEnraged(this) ? 35 : 70;
   }

   private int randomBurrowHiddenTicks() {
      return randomInclusive(this.currentBurrowHiddenMinTicks(), this.currentBurrowHiddenMaxTicks());
   }

   private void faceTargetSmoothly(LivingEntity target) {
      if (target != null && target.isAlive()) {
         double dx = target.getX() - this.getX();
         double dz = target.getZ() - this.getZ();
         if (!(dx * dx + dz * dz < 1.0E-4)) {
            float desiredYaw = yawFromDelta(dx, dz);
            float nextYaw = Mth.approachDegrees(this.getYRot(), desiredYaw, 12.0F);
            this.applyFullBodyYaw(nextYaw, false);
            this.syncBodyYaw(nextYaw);
         }
      }
   }

   private void tickClientBodyFacing() {
      float syncedYaw = (Float)this.entityData.get(SYNCED_BODY_YAW);
      float nextYaw = Mth.approachDegrees(this.getYRot(), syncedYaw, 18.0F);
      this.applyFullBodyYaw(nextYaw, false);
   }

   private void applyFullBodyYaw(float yaw, boolean snapOldYaw) {
      yaw = Mth.wrapDegrees(yaw);
      if (snapOldYaw) {
         this.yRotO = yaw;
         this.yBodyRotO = yaw;
         this.yHeadRotO = yaw;
      } else {
         this.yRotO = this.getYRot();
         this.yBodyRotO = this.yBodyRot;
         this.yHeadRotO = this.yHeadRot;
      }

      this.setYRot(yaw);
      this.yBodyRot = yaw;
      this.setYHeadRot(yaw);
   }

   private void syncBodyYaw(float yaw) {
      yaw = quantizeYaw(yaw);
      float old = (Float)this.entityData.get(SYNCED_BODY_YAW);
      if (Math.abs(Mth.wrapDegrees(yaw - old)) >= 0.25F) {
         this.entityData.set(SYNCED_BODY_YAW, yaw);
      }
   }

   private static float yawFromDelta(double dx, double dz) {
      return (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
   }

   private static float quantizeYaw(float yaw) {
      return (float)Math.round(Mth.wrapDegrees(yaw) * 4.0F) / 4.0F;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide()) {
         this.tickClientBodyFacing();
      } else {
         this.getNavigation().stop();
         if (this.burrowState == MycofexEntity.BurrowState.NONE) {
            Vec3 vel = this.getDeltaMovement();
            if (Math.abs(vel.x) > 1.0E-4 || Math.abs(vel.z) > 1.0E-4) {
               this.setDeltaMovement(0.0, vel.y, 0.0);
            }
         }

         if (this.level() instanceof ServerLevel server) {
            BurrowCoordinator.prune(server);
         }

         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            this.faceTargetSmoothly(target);
         }

         this.updateBurrowLogic();
         this.updateSpitLogic();
         this.setInvisible(this.isBurrowHidden());
         this.noPhysics = this.burrowState == MycofexEntity.BurrowState.DESCENDING
            || this.burrowState == MycofexEntity.BurrowState.HIDDEN
            || this.burrowState == MycofexEntity.BurrowState.TELEGRAPHING;
      }
   }

   private void updateSpitLogic() {
      if (this.burrowState == MycofexEntity.BurrowState.NONE) {
         LivingEntity target = this.getTarget();
         if (this.spitWindupTicks > 0) {
            this.spitWindupTicks--;
            if (this.spitWindupTicks <= 0) {
               this.spitActiveTicks = 5;
               SoundEvent spit = this.getSpitSound();
               if (spit != null) {
                  this.level().playSound(null, this.blockPosition(), spit, this.getSoundSource(), 1.0F, EnragementManager.isEnraged(this) ? 0.85F : 1.0F);
               }
            }
         } else if (this.spitActiveTicks > 0) {
            this.performSpitTick();
            this.spitActiveTicks--;
            if (this.spitActiveTicks <= 0) {
               this.spitCooldown = this.randomSpitCooldown();
            }
         } else {
            if (this.spitCooldown > this.currentSpitMaxCooldown()) {
               this.spitCooldown = this.currentSpitMaxCooldown();
            }

            if (this.spitCooldown > 0) {
               this.spitCooldown--;
            }

            if (target != null && target.isAlive()) {
               if (!(this.distanceToSqr(target) > 64.0)) {
                  if (this.hasLineOfSight(target)) {
                     if (this.hasClearSpitPath(target)) {
                        if (this.spitCooldown <= 0) {
                           this.beginSpitAttack(target);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean hasClearSpitPath(LivingEntity target) {
      Vec3 start = this.getSpitOrigin();
      Vec3 end = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
      HitResult hit = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
      return hit.getType() == Type.MISS;
   }

   private void beginSpitAttack(LivingEntity target) {
      Vec3 start = this.getSpitOrigin();
      Vec3 storedTargetPos = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
      Vec3 dir = storedTargetPos.subtract(start);
      if (dir.lengthSqr() < 1.0E-6) {
         dir = this.getLookAngle();
      }

      dir = dir.normalize();
      this.spitStart = start;
      this.spitEnd = start.add(dir.scale(8.0));
      this.spitWindupTicks = 10;
      this.spitActiveTicks = 0;
   }

   private void performSpitTick() {
      if (this.level() instanceof ServerLevel server) {
         Vec3 dir = this.spitEnd.subtract(this.spitStart);
         if (!(dir.lengthSqr() < 1.0E-6)) {
            dir = dir.normalize();
            Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
            Vec3 spawn = this.getSpitOrigin();

            for (int i = 0; i < 8; i++) {
               double forwardScale = 0.9 + this.random.nextDouble() * 0.2;
               double sideScale = (this.random.nextDouble() - 0.5) * 0.16;
               double yScale = (this.random.nextDouble() - 0.5) * 0.05;
               Vec3 motion = dir.scale(forwardScale).add(side.scale(sideScale)).add(0.0, yScale, 0.0);
               server.sendParticles((SimpleParticleType)ThedullingModParticleTypes.BLOOD.get(), spawn.x, spawn.y, spawn.z, 0, motion.x, motion.y, motion.z, 1.0);
            }

            AABB hitBox = new AABB(this.spitStart, this.spitEnd).inflate(1.25);

            for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, hitBox, this::canBeHitBySpit)) {
               Vec3 victimCenter = victim.position().add(0.0, (double)victim.getBbHeight() * 0.5, 0.0);
               double maxDist = 0.5 + (double)victim.getBbWidth() * 0.5;
               if (distanceSqToSegment(victimCenter, this.spitStart, this.spitEnd) <= maxDist * maxDist) {
                  victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0, false, true, true));
                  victim.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.BLEEDING.get(), 200, 0, false, true, true));
                  victim.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 200, 0, false, true, true));
               }
            }
         }
      }
   }

   private boolean canBeHitBySpit(LivingEntity entity) {
      if (entity != null && entity != this && entity.isAlive()) {
         if (entity.getType().is(DULL_TAG)) {
            return false;
         } else {
            if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
               return false;
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private Vec3 getSpitOrigin() {
      return this.position().add(0.0, (double)this.getBbHeight() * 0.62, 0.0);
   }

   private void updateBurrowLogic() {
      if (this.burrowState != MycofexEntity.BurrowState.NONE && this.burrowState != MycofexEntity.BurrowState.ASCENDING && this.shouldAbortCurrentBurrow()) {
         this.abortBurrowAndEmerge();
      }

      switch (this.burrowState) {
         case NONE:
            this.handleUnburrowedState();
            break;
         case DESCENDING:
            this.handleDescendingState();
            break;
         case HIDDEN:
            this.handleHiddenState();
            break;
         case TELEGRAPHING:
            this.handleTelegraphState();
            break;
         case ASCENDING:
            this.handleAscendingState();
      }
   }

   private void handleUnburrowedState() {
      if (!this.isUsingSpitAttack()) {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            if (this.burrowCooldown > this.currentBurrowMaxCooldown()) {
               this.burrowCooldown = this.currentBurrowMaxCooldown();
            }

            if (this.burrowCooldown > 0) {
               this.burrowCooldown--;
            }

            if (this.burrowCooldown <= 0) {
               this.beginBurrowDescent();
            }
         }
      }
   }

   private void beginBurrowDescent() {
      this.burrowState = MycofexEntity.BurrowState.DESCENDING;
      this.burrowTicks = 0;
      this.spitWindupTicks = 0;
      this.spitActiveTicks = 0;
      this.burrowSurfacePos = this.position();
      BlockPos currentGround = this.findVisibleEmergenceGround(this.getX(), this.getY(), this.getZ());
      if (currentGround == null) {
         currentGround = this.blockPosition().below();
      }

      this.burrowSourceGroundBlock = currentGround.immutable();
      this.burrowGroundBlock = currentGround.immutable();
      this.burrowHiddenPos = this.position().subtract(0.0, (double)this.getBbHeight() + 0.05, 0.0);
      SoundEvent burrowSound = this.getBurrowSound();
      if (burrowSound != null) {
         this.level().playSound(null, this.blockPosition(), burrowSound, this.getSoundSource(), 1.0F, EnragementManager.isEnraged(this) ? 0.82F : 1.0F);
      }
   }

   private void handleDescendingState() {
      this.burrowTicks++;
      double t = Math.min(1.0, (double)this.burrowTicks / 10.0);
      Vec3 pos = lerpVec(this.burrowSurfacePos, this.burrowHiddenPos, t);
      this.setPos(pos.x, pos.y, pos.z);
      this.spawnBurrowDebris();
      if (this.burrowTicks >= 10) {
         this.burrowState = MycofexEntity.BurrowState.HIDDEN;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = this.randomBurrowHiddenTicks();
         this.setInvisible(true);
      }
   }

   private void handleHiddenState() {
      if (this.burrowHiddenPos != null) {
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
      }

      if (this.burrowHiddenTicks > this.currentBurrowHiddenMaxTicks()) {
         this.burrowHiddenTicks = this.currentBurrowHiddenMaxTicks();
      }

      if (this.burrowHiddenTicks > 0) {
         this.burrowHiddenTicks--;
      } else {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            this.beginTelegraphUnderTarget(target);
         } else {
            this.beginTelegraphAtCurrentPosition();
         }
      }
   }

   private boolean shouldAbortCurrentBurrow() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         if (target.level() != this.level()) {
            return true;
         } else {
            if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
               return true;
            }

            return target.getType().is(DULL_TAG);
         }
      } else {
         return true;
      }
   }

   private void abortBurrowAndEmerge() {
      BurrowCoordinator.clearOwner(this.getUUID());
      BlockPos ground = this.burrowGroundBlock;
      double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY() + (double)this.getBbHeight();
      if (ground == null || !this.hasVisibleSurfaceAbove(ground)) {
         ground = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
      }

      if (ground == null) {
         this.burrowState = MycofexEntity.BurrowState.NONE;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.setInvisible(false);
         this.noPhysics = false;
         this.burrowCooldown = this.randomBurrowCooldown();
         this.burrowSourceGroundBlock = null;
      } else {
         double sx = (double)ground.getX() + 0.5;
         double sy = (double)ground.getY() + 1.0;
         double sz = (double)ground.getZ() + 0.5;
         this.burrowGroundBlock = ground.immutable();
         this.burrowSurfacePos = new Vec3(sx, sy, sz);
         this.burrowHiddenPos = this.position();
         this.burrowState = MycofexEntity.BurrowState.ASCENDING;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.setInvisible(false);
         this.playBurrowEmergeEffects();
      }
   }

   private void clearOwnBurrowReservation() {
      BURROW_RESERVATIONS.entrySet().removeIf(entry -> entry.getValue() != null && this.getUUID().equals(entry.getValue().ownerUuid));
   }

   private boolean hasVisibleSurfaceAbove(BlockPos ground) {
      if (this.level() instanceof ServerLevel server && ground != null) {
         BlockState state = server.getBlockState(ground);
         if (state.isAir()) {
            return false;
         }

         if (!state.getFluidState().isEmpty()) {
            return false;
         }

         if (!state.blocksMotion()) {
            return false;
         }

         if (!state.isFaceSturdy(server, ground, Direction.UP)) {
            return false;
         }

         BlockPos above = ground.above();
         BlockState aboveState = server.getBlockState(above);
         if (!aboveState.getFluidState().isEmpty()) {
            return false;
         }

         if (!aboveState.getCollisionShape(server, above).isEmpty()) {
            return false;
         }

         return true;
      }

      return false;
   }

   private BlockPos findVisibleEmergenceGround(double x, double startY, double z) {
      if (this.level() instanceof ServerLevel server) {
         int var14 = Mth.floor(x);
         int iz = Mth.floor(z);
         int maxY = Mth.clamp(Mth.floor(startY), server.getMinBuildHeight(), server.getMaxBuildHeight() - 2);
         int minY = server.getMinBuildHeight();
         MutableBlockPos cursor = new MutableBlockPos();

         for (int y = maxY; y >= minY; y--) {
            cursor.set(var14, y, iz);
            if (this.hasVisibleSurfaceAbove(cursor)) {
               return cursor.immutable();
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private void beginTelegraphAtGround(BlockPos ground) {
      if (ground == null) {
         this.beginTelegraphAtCurrentPosition();
      } else {
         double sx = (double)ground.getX() + 0.5;
         double sy = (double)ground.getY() + 1.0;
         double sz = (double)ground.getZ() + 0.5;
         this.burrowGroundBlock = ground.immutable();
         this.burrowSurfacePos = new Vec3(sx, sy, sz);
         this.burrowHiddenPos = new Vec3(sx, sy - (double)this.getBbHeight() - 0.05, sz);
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
         this.startEmergenceTelegraph();
      }
   }

   private void beginTelegraphAtCurrentPosition() {
      double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY() + (double)this.getBbHeight();
      BlockPos ground = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
      if (ground == null) {
         ground = this.burrowGroundBlock != null ? this.burrowGroundBlock : this.blockPosition().below();
      }

      this.beginTelegraphAtGround(ground);
   }

   private void beginTelegraphUnderTarget(LivingEntity target) {
      if (!(this.level() instanceof ServerLevel server)) {
         this.beginTelegraphAtCurrentPosition();
      } else {
         BlockPos sourceGround = this.burrowSourceGroundBlock;
         if (sourceGround == null || !this.hasVisibleSurfaceAbove(sourceGround)) {
            double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY();
            sourceGround = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
         }

         if (sourceGround == null) {
            this.beginTelegraphAtCurrentPosition();
         } else {
            this.burrowSourceGroundBlock = sourceGround.immutable();
            List<BlockPos> candidates = BurrowTunnelMapper.findConnectedEmergenceGrounds(server, sourceGround, target, 3, 18, 384, 8);
            if (candidates.isEmpty()) {
               this.beginTelegraphAtCurrentPosition();
            } else {
               BurrowCoordinator.Plan plan = BurrowCoordinator.reserve(server, this, target, candidates, 20, 20, 2);
               if (!plan.success || plan.ground == null) {
                  this.beginTelegraphAtCurrentPosition();
               } else if (plan.delayTicks > 0) {
                  this.burrowGroundBlock = plan.ground.immutable();
                  this.burrowHiddenTicks = plan.delayTicks;
               } else {
                  this.beginTelegraphAtGround(plan.ground);
               }
            }
         }
      }
   }

   private void startEmergenceTelegraph() {
      this.burrowState = MycofexEntity.BurrowState.TELEGRAPHING;
      this.burrowTicks = 20;
      SoundEvent burrowSound = this.getBurrowSound();
      if (burrowSound != null) {
         this.level()
            .playSound(
               null,
               this.burrowGroundBlock != null ? this.burrowGroundBlock : BlockPos.containing(this.burrowSurfacePos),
               burrowSound,
               this.getSoundSource(),
               1.0F,
               EnragementManager.isEnraged(this) ? 0.82F : 1.0F
            );
      }

      if (this.level() instanceof ServerLevel server) {
         VanityRumbleManager.Settings rumble = new VanityRumbleManager.Settings()
            .radius(2)
            .durationTicks(20)
            .findSolidRange(0, 0)
            .transform(0.01F, 1.01F, 2.0F)
            .requireSturdyBelow(true)
            .jitterY(0.03F, 0.16F)
            .horizJitter(0.02F)
            .updateEveryTicks(3)
            .interpTicks(2, 5)
            .initSpawnsPerTick(100);
         BlockPos rumbleOrigin = this.burrowGroundBlock != null ? this.burrowGroundBlock : BlockPos.containing(this.burrowSurfacePos);
         VanityRumbleManager.start(server, rumbleOrigin, rumble);
      }
   }

   private void handleTelegraphState() {
      if (this.burrowHiddenPos != null) {
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
      }

      this.burrowTicks--;
      if (this.burrowTicks <= 0) {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            Vec3 surfaceCenter = this.burrowSurfacePos.add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
            Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            if (surfaceCenter.distanceToSqr(targetCenter) <= 4.0) {
               this.pullTargetIntoGround(target);
            }
         }

         this.burrowState = MycofexEntity.BurrowState.ASCENDING;
         this.burrowTicks = 0;
         this.setInvisible(false);
         this.playBurrowEmergeEffects();
      }
   }

   private void playBurrowEmergeEffects() {
      BlockPos origin = this.burrowGroundBlock != null
         ? this.burrowGroundBlock
         : (this.burrowSurfacePos != null ? BlockPos.containing(this.burrowSurfacePos) : this.blockPosition().below());
      SoundEvent emergeSound = this.getBurrowSound();
      if (emergeSound != null) {
         this.level()
            .playSound(
               null, origin, emergeSound, this.getSoundSource(), 1.0F, (EnragementManager.isEnraged(this) ? 0.82F : 1.0F) + this.random.nextFloat() * 0.08F
            );
      }

      if (this.level() instanceof ServerLevel server) {
         VanityWaveManager.Settings var5 = new VanityWaveManager.Settings()
            .maxRing(2)
            .stepTicks(2)
            .poleToDiagonalDelayTicks(1)
            .findSolidRange(2, 2)
            .sphericalTerrainFollow(true)
            .includeOrigin(true)
            .heightFalloffPerBlock(0.08F)
            .transform(0.01F, 1.02F, 0.035F)
            .viewRange(40.0F)
            .requireSturdyBelow(true)
            .requireClearAbove(true)
            .anim(0, 3, 1, 6)
            .maxPopsPerTick(96);
         VanityWaveManager.start(server, origin, var5);
      }
   }

   private void handleAscendingState() {
      this.burrowTicks++;
      double t = Math.min(1.0, (double)this.burrowTicks / 10.0);
      Vec3 pos = lerpVec(this.burrowHiddenPos, this.burrowSurfacePos, t);
      this.setPos(pos.x, pos.y, pos.z);
      this.spawnBurrowDebris();
      if (this.burrowTicks >= 10) {
         this.burrowState = MycofexEntity.BurrowState.NONE;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.setInvisible(false);
         this.noPhysics = false;
         this.burrowCooldown = this.randomBurrowCooldown();
         this.burrowSourceGroundBlock = null;
      }
   }

   private void pullTargetIntoGround(LivingEntity target) {
      double newX = target.getX();
      double newY = target.getY() - 2.0;
      double newZ = target.getZ();
      if (target instanceof ServerPlayer serverPlayer) {
         serverPlayer.connection.teleport(newX, newY, newZ, serverPlayer.getYRot(), serverPlayer.getXRot());
      } else {
         target.moveTo(newX, newY, newZ, target.getYRot(), target.getXRot());
      }

      target.setDeltaMovement(target.getDeltaMovement().x, -0.35, target.getDeltaMovement().z);
      target.hurtMarked = true;
   }

   private void spawnBurrowDebris() {
      if (this.level() instanceof ServerLevel server) {
         BlockPos particlePos = this.burrowGroundBlock != null ? this.burrowGroundBlock : this.blockPosition().below();
         if (server.hasChunkAt(particlePos)) {
            BlockState state = server.getBlockState(particlePos);
            if (!state.isAir()) {
               server.sendParticles(
                  new BlockParticleOption(ParticleTypes.BLOCK, state), this.getX(), this.getY() + 0.15, this.getZ(), 10, 0.25, 0.1, 0.25, 0.04
               );
            }
         }
      }
   }

   private boolean isUsingSpitAttack() {
      return this.spitWindupTicks > 0 || this.spitActiveTicks > 0;
   }

   private boolean isBurrowHidden() {
      return this.burrowState == MycofexEntity.BurrowState.HIDDEN || this.burrowState == MycofexEntity.BurrowState.TELEGRAPHING;
   }

   private static void pruneReservations(long now) {
      BURROW_RESERVATIONS.entrySet().removeIf(entry -> entry.getValue() == null || entry.getValue().emergeTick + 20L < now);
   }

   private static int randomInclusive(int min, int max) {
      return min + (int)Math.floor(Math.random() * (double)(max - min + 1));
   }

   private static Vec3 lerpVec(Vec3 a, Vec3 b, double t) {
      return new Vec3(Mth.lerp(t, a.x, b.x), Mth.lerp(t, a.y, b.y), Mth.lerp(t, a.z, b.z));
   }

   private BlockPos findGroundBelow(double x, double startY, double z) {
      if (this.level() instanceof ServerLevel server) {
         int var15 = Mth.floor(x);
         int iz = Mth.floor(z);
         int maxY = Mth.floor(startY);
         int minY = server.getMinBuildHeight();
         MutableBlockPos cursor = new MutableBlockPos(var15, maxY, iz);

         for (int y = maxY; y >= minY; y--) {
            cursor.set(var15, y, iz);
            BlockState state = server.getBlockState(cursor);
            if (!state.isAir() && state.getFluidState().isEmpty() && state.blocksMotion() && state.isFaceSturdy(server, cursor, Direction.UP)) {
               return cursor.immutable();
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static double distanceSqToSegment(Vec3 point, Vec3 segA, Vec3 segB) {
      Vec3 ab = segB.subtract(segA);
      double lenSq = ab.lengthSqr();
      if (lenSq < 1.0E-7) {
         return point.distanceToSqr(segA);
      } else {
         double t = point.subtract(segA).dot(ab) / lenSq;
         t = Mth.clamp(t, 0.0, 1.0);
         Vec3 closest = segA.add(ab.scale(t));
         return point.distanceToSqr(closest);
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
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 15.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 10.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 1.0);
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

      if (this.swinging && this.lastSwing + 15L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class BurrowReservation {
      final UUID ownerUuid;
      final long emergeTick;

      BurrowReservation(UUID ownerUuid, long emergeTick) {
         this.ownerUuid = ownerUuid;
         this.emergeTick = emergeTick;
      }
   }

   private static enum BurrowState {
      NONE,
      DESCENDING,
      HIDDEN,
      TELEGRAPHING,
      ASCENDING;
   }
}
