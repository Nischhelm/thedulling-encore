package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.TimeReverseManager;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.network.ChronomancerVfxS2CPacket;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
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

public class ChronomancerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ChronomancerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ChronomancerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ChronomancerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> CAST_AGE = SynchedEntityData.defineId(ChronomancerEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> BUBBLE_REMAINING = SynchedEntityData.defineId(ChronomancerEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> DEATH_REWIND_TICKS = SynchedEntityData.defineId(ChronomancerEntity.class, EntityDataSerializers.INT);
   private static final int BUBBLE_CAST_TICKS = 60;
   private static final int BUBBLE_ACTIVE_TICKS = 160;
   private static final int BUBBLE_COOLDOWN_MIN = 80;
   private static final int BUBBLE_COOLDOWN_RANDOM = 40;
   private static final float BUBBLE_RADIUS = 6.0F;
   private static final int BEAM_TELEGRAPH_TICKS = 10;
   private static final int BEAM_DURATION_TICKS = 20;
   private static final float BEAM_RADIUS = 0.2F;
   private static final double BEAM_RANGE = 16.0;
   private static final int NORMAL_BEAM_COOLDOWN_MIN = 30;
   private static final int NORMAL_BEAM_COOLDOWN_RANDOM = 10;
   private static final int BUBBLE_BEAM_COOLDOWN_MIN = 60;
   private static final int BUBBLE_BEAM_COOLDOWN_RANDOM = 20;
   private static final ResourceKey<DamageType> PLASMA_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "plasma_damage"));
   private static final TagKey<EntityType<?>> DULL_ENTITY_TYPE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private int bubbleCastTicks = 0;
   private int bubbleActiveTicks = 0;
   private int bubbleCooldownTicks = 80;
   private int beamCooldownTicks = 30;
   private int pendingBeamTicks = 0;
   private Vec3 pendingBeamOrigin = null;
   private Vec3 pendingBeamTarget = null;
   private int activeBeamTicks = 0;
   private Vec3 activeBeamTip = null;
   private Vec3 activeBeamStart = null;
   private Vec3 activeBeamEnd = null;
   private static final double BUBBLE_MERGE_DISTANCE = 12.0;
   private static final double BUBBLE_MERGE_DISTANCE_SQR = 144.0;
   private static final double BUBBLE_CLUSTER_SCAN_RADIUS = 16.0;
   private static final int DEATH_REWIND_TICKS_TOTAL = 12;
   private final Map<UUID, ChronomancerEntity.TrappedProjectileState> trappedProjectileStates = new HashMap<>();
   String prevAnim = "empty";

   public ChronomancerEntity(SpawnEntity packet, Level world) {
      this((EntityType<ChronomancerEntity>)ThedullingModEntities.CHRONOMANCER.get(), world);
   }

   public ChronomancerEntity(EntityType<ChronomancerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 50;
      this.setNoAi(false);
      this.setMaxUpStep(0.0F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "rotworm2");
      this.entityData.define(CAST_AGE, 0);
      this.entityData.define(BUBBLE_REMAINING, 0);
      this.entityData.define(DEATH_REWIND_TICKS, 0);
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
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector
         .addGoal(
            2,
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
                     if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
                        return false;
                     }

                     return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                        : true;
                  }
               }
            )
         );
      this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public void push(Entity entity) {
   }

   public void knockback(double strength, double xRatio, double zRatio) {
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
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

   public boolean hurt(DamageSource source, float amount) {
      if (this.isBubbleActiveServer() && amount >= this.getHealth()) {
         this.reviveFromTimeBubble();
         return false;
      } else if (source.is(DamageTypes.IN_FIRE)) {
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
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("BubbleCooldown", this.bubbleCooldownTicks);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("BubbleCooldown")) {
         this.bubbleCooldownTicks = compound.getInt("BubbleCooldown");
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      this.tickDeathAnimationReversal();
      if (!this.level().isClientSide) {
         if (this.tickCount % 20 == 0 && this.isAlive()) {
            this.playSound("clocktick", 1.0F, 1.0F, false);
         }

         this.serverChronomancerTick();
      }
   }

   private void tickBeamAttack(LivingEntity target, boolean reducedFireRate) {
      if (this.pendingBeamTicks > 0) {
         this.pendingBeamTicks--;
         if (this.pendingBeamTicks <= 0) {
            this.firePendingBeam();
         }
      } else if (this.beamCooldownTicks > 0) {
         this.beamCooldownTicks--;
      } else {
         this.scheduleBeam(target, reducedFireRate);
      }
   }

   private void serverChronomancerTick() {
      this.setDeltaMovement(Vec3.ZERO);
      if (this.isBubbleActiveServer() && (this.getHealth() <= 0.0F || this.deathTime > 0)) {
         this.reviveFromTimeBubble();
      }

      if (this.activeBeamTicks > 0) {
         this.activeBeamTicks--;
         if (this.activeBeamTicks % 2 == 0) {
            if (this.activeBeamTip != null) {
               this.level().explode(this, this.activeBeamTip.x, this.activeBeamTip.y, this.activeBeamTip.z, 1.0F, ExplosionInteraction.MOB);
            }

            this.damageEntitiesAlongActiveBeam();
         }

         if (this.activeBeamTicks <= 0) {
            this.activeBeamStart = null;
            this.activeBeamEnd = null;
            this.activeBeamTip = null;
         }
      }

      if (this.bubbleCastTicks > 0) {
         this.spawnBubbleClockParticles();
         this.bubbleCastTicks--;
         this.entityData.set(CAST_AGE, 60 - this.bubbleCastTicks);
         if (this.bubbleCastTicks <= 0) {
            this.entityData.set(CAST_AGE, 0);
            this.bubbleActiveTicks = 160;
            this.entityData.set(BUBBLE_REMAINING, this.bubbleActiveTicks);
         }
      } else {
         boolean bubbleActive = this.bubbleActiveTicks > 0;
         if (bubbleActive) {
            this.spawnBubbleClockParticles();
            this.applyMergedBubbleEffects();
            this.bubbleActiveTicks--;
            this.entityData.set(BUBBLE_REMAINING, this.bubbleActiveTicks);
            if (this.bubbleActiveTicks <= 0) {
               this.releaseTrappedProjectiles();
               this.bubbleCooldownTicks = 80 + this.random.nextInt(41);
               this.entityData.set(BUBBLE_REMAINING, 0);
            }
         } else if (this.bubbleCooldownTicks > 0) {
            this.bubbleCooldownTicks--;
         }

         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            if (!bubbleActive && this.bubbleCooldownTicks <= 0) {
               this.startBubbleCast();
            } else {
               this.tickBeamAttack(target, bubbleActive);
            }
         }
      }
   }

   private void startBubbleCast() {
      this.bubbleCastTicks = 60;
      this.entityData.set(CAST_AGE, 1);
      this.playSound("chronomancerlaugh", 1.0F, 1.0F, true);
      this.startBubbleScreenshake();
   }

   private void startBubbleScreenshake() {
      if (this.level() instanceof ServerLevel serverLevel) {
         if (DullingNetwork.CHANNEL != null) {
            double range = 16.0;
            double rangeSqr = range * range;

            for (ServerPlayer player : serverLevel.players()) {
               if (!(player.distanceToSqr(this) > rangeSqr)) {
                  DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(50, 1.85F));
               }
            }
         }
      }
   }

   private void applyMergedBubbleEffects() {
      if (this.level() instanceof ServerLevel serverLevel) {
         List var8 = this.collectMergedBubbleCluster(serverLevel);
         if (this.isBubbleClusterLeader(var8)) {
            AABB box = this.getMergedBubbleAabb(var8).inflate(2.0);

            for (Projectile projectile : serverLevel.getEntitiesOfClass(Projectile.class, box, projectilex -> projectilex.isAlive())) {
               if (!projectile.getType().is(DULL_ENTITY_TYPE_TAG)) {
                  Vec3 projectilePos = projectile.position();
                  if (this.isPointInsideAnyBubble(projectilePos, var8)) {
                     Vec3 nearestCenter = this.nearestBubbleCenter(projectilePos, var8);
                     this.trapProjectile(projectile, nearestCenter, 6.0);
                  }
               }
            }

            for (LivingEntity living : serverLevel.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
               if (living != this) {
                  Vec3 checkPoint = living.position().add(0.0, (double)living.getBbHeight() * 0.5, 0.0);
                  if (this.isPointInsideAnyBubble(checkPoint, var8)) {
                     if (living instanceof ServerPlayer) {
                        ServerPlayer player = (ServerPlayer)living;
                        if (!player.isCreative() && !player.isSpectator() && !TimeReverseManager.isActive(player)) {
                           TimeReverseManager.startTimer(player);
                        }
                     } else if (!this.isDullAlly(living)) {
                        Vec3 nearestCenter = this.nearestBubbleCenter(checkPoint, var8);
                        this.pushOutOfBubble(living, nearestCenter, 6.0);
                     }
                  }
               }
            }
         }
      }
   }

   private List<ChronomancerEntity> collectMergedBubbleCluster(ServerLevel serverLevel) {
      List<ChronomancerEntity> candidates = serverLevel.getEntitiesOfClass(
         ChronomancerEntity.class,
         new AABB(this.getBubbleCenter(), this.getBubbleCenter()).inflate(16.0),
         chrono -> chrono.isAlive() && chrono.isBubbleActiveServer()
      );
      List<ChronomancerEntity> cluster = new ArrayList<>();
      cluster.add(this);

      boolean changed;
      do {
         changed = false;

         for (ChronomancerEntity candidate : candidates) {
            if (!cluster.contains(candidate)) {
               for (ChronomancerEntity member : cluster) {
                  if (bubblesOverlap(candidate, member)) {
                     cluster.add(candidate);
                     changed = true;
                     break;
                  }
               }
            }
         }
      } while (changed);

      return cluster;
   }

   private static boolean bubblesOverlap(ChronomancerEntity a, ChronomancerEntity b) {
      return a != null && b != null ? a.getBubbleCenter().distanceToSqr(b.getBubbleCenter()) <= 144.0 : false;
   }

   private boolean isBubbleClusterLeader(List<ChronomancerEntity> cluster) {
      UUID own = this.getUUID();

      for (ChronomancerEntity other : cluster) {
         if (other != null && other.getUUID().compareTo(own) < 0) {
            return false;
         }
      }

      return true;
   }

   private AABB getMergedBubbleAabb(List<ChronomancerEntity> cluster) {
      double minX = Double.MAX_VALUE;
      double minY = Double.MAX_VALUE;
      double minZ = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double maxY = -Double.MAX_VALUE;
      double maxZ = -Double.MAX_VALUE;

      for (ChronomancerEntity chrono : cluster) {
         Vec3 center = chrono.getBubbleCenter();
         minX = Math.min(minX, center.x - 6.0);
         minY = Math.min(minY, center.y - 6.0);
         minZ = Math.min(minZ, center.z - 6.0);
         maxX = Math.max(maxX, center.x + 6.0);
         maxY = Math.max(maxY, center.y + 6.0);
         maxZ = Math.max(maxZ, center.z + 6.0);
      }

      if (minX == Double.MAX_VALUE) {
         Vec3 center = this.getBubbleCenter();
         return new AABB(center, center).inflate(6.0);
      } else {
         return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
      }
   }

   private boolean isPointInsideAnyBubble(Vec3 point, List<ChronomancerEntity> cluster) {
      double radiusSqr = 36.0;

      for (ChronomancerEntity chrono : cluster) {
         if (point.distanceToSqr(chrono.getBubbleCenter()) <= radiusSqr) {
            return true;
         }
      }

      return false;
   }

   private Vec3 nearestBubbleCenter(Vec3 point, List<ChronomancerEntity> cluster) {
      Vec3 best = this.getBubbleCenter();
      double bestSqr = point.distanceToSqr(best);

      for (ChronomancerEntity chrono : cluster) {
         Vec3 center = chrono.getBubbleCenter();
         double distSqr = point.distanceToSqr(center);
         if (distSqr < bestSqr) {
            bestSqr = distSqr;
            best = center;
         }
      }

      return best;
   }

   private void reviveFromTimeBubble() {
      if (!this.level().isClientSide) {
         this.setHealth(this.getMaxHealth());
         this.deathTime = 0;
         this.hurtTime = 0;
         this.hurtDuration = 0;
         this.invulnerableTime = 0;
         this.fallDistance = 0.0F;
         this.setPose(Pose.STANDING);
         this.setDeltaMovement(Vec3.ZERO);
         this.hasImpulse = true;
         this.animationprocedure = "empty";
         this.entityData.set(ANIMATION, "undefined");
         this.entityData.set(DEATH_REWIND_TICKS, 12);
      }
   }

   private void tickDeathAnimationReversal() {
      int rewindTicks = (Integer)this.entityData.get(DEATH_REWIND_TICKS);
      if (rewindTicks > 0) {
         if (this.deathTime > 0) {
            int step = Math.max(1, (int)Math.ceil((double)this.deathTime / (double)rewindTicks));
            this.deathTime = Math.max(0, this.deathTime - step);
         } else {
            this.deathTime = 0;
         }

         if (this.getHealth() > 0.0F) {
            this.animationprocedure = "empty";
         }

         if (!this.level().isClientSide) {
            this.entityData.set(DEATH_REWIND_TICKS, rewindTicks - 1);
         }
      }
   }

   private void trapProjectile(Projectile projectile, Vec3 center, double radius) {
      this.trappedProjectileStates.putIfAbsent(projectile.getUUID(), ChronomancerEntity.TrappedProjectileState.capture(projectile));
      float yRot = projectile.getYRot();
      float xRot = projectile.getXRot();
      float yRotO = projectile.yRotO;
      float xRotO = projectile.xRotO;
      Vec3 offset = projectile.position().subtract(center);
      if (offset.lengthSqr() < 1.0E-6) {
         offset = new Vec3(1.0, 0.0, 0.0);
      }

      Vec3 edge = center.add(offset.normalize().scale(radius + 0.05));
      projectile.teleportTo(edge.x, edge.y, edge.z);
      projectile.setYRot(yRot);
      projectile.setXRot(xRot);
      projectile.yRotO = yRotO;
      projectile.xRotO = xRotO;
      projectile.setDeltaMovement(Vec3.ZERO);
      projectile.setNoGravity(true);
      projectile.hasImpulse = true;
   }

   private void releaseTrappedProjectiles() {
      if (this.level() instanceof ServerLevel serverLevel) {
         for (Entry<UUID, ChronomancerEntity.TrappedProjectileState> entry : this.trappedProjectileStates.entrySet()) {
            if (serverLevel.getEntity(entry.getKey()) instanceof Projectile projectile) {
               ChronomancerEntity.TrappedProjectileState state = entry.getValue();
               projectile.setDeltaMovement(Vec3.ZERO);
               projectile.setNoGravity(state.noGravity);
               projectile.setYRot(state.yRot);
               projectile.setXRot(state.xRot);
               projectile.yRotO = state.yRotO;
               projectile.xRotO = state.xRotO;
               projectile.hasImpulse = true;
            }
         }

         this.trappedProjectileStates.clear();
      } else {
         this.trappedProjectileStates.clear();
      }
   }

   private void pushOutOfBubble(LivingEntity entity, Vec3 center, double radius) {
      Vec3 offset = entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0).subtract(center);
      if (offset.lengthSqr() < 1.0E-6) {
         offset = new Vec3(1.0, 0.0, 0.0);
      }

      Vec3 dir = offset.normalize();
      Vec3 corrected = center.add(dir.scale(radius + (double)entity.getBbWidth() + 0.15));
      entity.teleportTo(corrected.x, corrected.y - (double)entity.getBbHeight() * 0.5, corrected.z);
      entity.setDeltaMovement(dir.scale(0.65).add(0.0, 0.08, 0.0));
      entity.hasImpulse = true;
   }

   private boolean isDullAlly(Entity entity) {
      if (entity == this) {
         return true;
      } else if (entity.getType() == this.getType()) {
         return true;
      } else {
         if (entity instanceof LivingEntity living && living.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())) {
            return living.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
         }

         return false;
      }
   }

   private void spawnBubbleClockParticles() {
      if (this.level() instanceof ServerLevel serverLevel) {
         if (this.tickCount % 3 == 0) {
            Vec3 center = this.position().add(0.0, (double)this.getBbHeight() * 0.55, 0.0);

            for (int i = 0; i < 4; i++) {
               double ox;
               double oy;
               double oz;
               do {
                  ox = (this.random.nextDouble() * 2.0 - 1.0) * 3.0;
                  oy = (this.random.nextDouble() * 2.0 - 1.0) * 3.0;
                  oz = (this.random.nextDouble() * 2.0 - 1.0) * 3.0;
               } while (ox * ox + oy * oy + oz * oz > 9.0);

               serverLevel.sendParticles(
                  (SimpleParticleType)ThedullingModParticleTypes.CLOCK_PARTICLE.get(), center.x + ox, center.y + oy, center.z + oz, 1, 0.0, 0.0, 0.0, 0.0
               );
            }
         }
      }
   }

   private void scheduleBeam(LivingEntity target, boolean reducedFireRate) {
      Vec3 origin = this.findBeamOrigin(target);
      Vec3 targetPos = this.getEntityAimPoint(target);
      if (origin != null) {
         if (this.hasClearBlockLine(origin, targetPos)) {
            if (!this.lineIntersectsOwnHitbox(origin, targetPos)) {
               this.pendingBeamOrigin = origin;
               this.pendingBeamTarget = targetPos;
               this.pendingBeamTicks = 10;
               if (reducedFireRate) {
                  this.beamCooldownTicks = 60 + this.random.nextInt(21);
               } else {
                  this.beamCooldownTicks = 30 + this.random.nextInt(11);
               }

               if (this.level() instanceof ServerLevel serverLevel) {
                  serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(), origin.x, origin.y, origin.z, 1, 0.0, 0.0, 0.0, 0.0);
               }

               this.playSoundAt(origin, "telegraph", 1.0F, 1.0F, true);
            }
         }
      }
   }

   private Vec3 findBeamOrigin(LivingEntity target) {
      Vec3 base = this.position().add(0.0, (double)this.getBbHeight() * 0.85, 0.0);
      Vec3 targetPos = this.getEntityAimPoint(target);

      for (int i = 0; i < 32; i++) {
         double x = (this.random.nextDouble() * 2.0 - 1.0) * 3.0;
         double y = this.random.nextDouble() * 3.0;
         double z = (this.random.nextDouble() * 2.0 - 1.0) * 3.0;
         Vec3 candidate = base.add(x, y, z);
         if (!(candidate.distanceToSqr(base) > 9.0)
            && this.isBeamOriginValid(candidate)
            && !this.lineIntersectsOwnHitbox(candidate, targetPos)
            && this.hasClearBlockLine(candidate, targetPos)) {
            return candidate;
         }
      }

      Vec3 fallback = base.add(0.0, (double)this.getBbHeight() + 1.0, 0.0);
      if (!this.isBeamOriginValid(fallback)) {
         return null;
      } else if (this.lineIntersectsOwnHitbox(fallback, targetPos)) {
         return null;
      } else {
         return this.hasClearBlockLine(fallback, targetPos) ? fallback : null;
      }
   }

   private void firePendingBeam() {
      if (this.pendingBeamOrigin != null && this.pendingBeamTarget != null) {
         Vec3 origin = this.pendingBeamOrigin;
         Vec3 direction = this.pendingBeamTarget.subtract(origin);
         if (!(direction.lengthSqr() < 1.0E-6)) {
            direction = direction.normalize();
            Vec3 end = origin.add(direction.scale(16.0));
            this.activeBeamStart = origin;
            this.activeBeamEnd = end;
            this.activeBeamTip = end;
            this.activeBeamTicks = 20;
            this.playSoundAt(origin, "chronolaser", 1.0F, 1.0F, true);
            if (DullingNetwork.CHANNEL != null) {
               DullingNetwork.CHANNEL
                  .send(
                     PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this), ChronomancerVfxS2CPacket.beam(origin, end, 20, 0.2F, this.random.nextLong())
                  );
            }

            this.pendingBeamOrigin = null;
            this.pendingBeamTarget = null;
         }
      }
   }

   private void damageEntitiesAlongActiveBeam() {
      if (this.level() instanceof ServerLevel serverLevel) {
         if (this.activeBeamStart != null && this.activeBeamEnd != null) {
            AABB scanBox = new AABB(this.activeBeamStart, this.activeBeamEnd).inflate(0.7500000029802323);

            for (LivingEntity living : serverLevel.getEntitiesOfClass(LivingEntity.class, scanBox, entity -> entity.isAlive() && entity != this)) {
               if (this.canChronoBeamDamage(living) && this.entityIntersectsBeam(living, this.activeBeamStart, this.activeBeamEnd, 0.5500000029802322)) {
                  living.hurt(this.makePlasmaDamageSource(serverLevel), 2.0F);
               }
            }
         }
      }
   }

   private DamageSource makePlasmaDamageSource(ServerLevel serverLevel) {
      return new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PLASMA_DAMAGE), this);
   }

   private boolean canChronoBeamDamage(LivingEntity living) {
      if (living == null || !living.isAlive()) {
         return false;
      } else if (living == this) {
         return false;
      } else {
         if (living instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (this.isDullAlly(living)) {
            return false;
         } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), living)) {
            return false;
         } else {
            if (living instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
               return false;
            }

            return true;
         }
      }
   }

   private boolean entityIntersectsBeam(LivingEntity entity, Vec3 start, Vec3 end, double radius) {
      return entity.getBoundingBox().inflate(radius).clip(start, end).isPresent();
   }

   private boolean hasClearBlockLine(Vec3 start, Vec3 end) {
      HitResult hit = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
      return hit.getType() == Type.MISS || hit.getLocation().distanceToSqr(end) < 0.25;
   }

   private boolean isBeamOriginValid(Vec3 candidate) {
      if (this.getBoundingBox().inflate(0.35).contains(candidate)) {
         return false;
      } else {
         AABB originBox = new AABB(candidate, candidate).inflate(0.22);
         return this.level().getEntities(this, originBox, entity -> {
            if (!entity.isAlive()) {
               return false;
            } else if (!entity.isPickable()) {
               return false;
            } else {
               return entity == this ? false : entity.getBoundingBox().inflate(0.08).contains(candidate);
            }
         }).isEmpty();
      }
   }

   private boolean lineIntersectsOwnHitbox(Vec3 start, Vec3 end) {
      return this.getBoundingBox().inflate(0.28).clip(start, end).isPresent();
   }

   private Vec3 getBlockCollisionEnd(Vec3 start, Vec3 maxEnd) {
      BlockHitResult hit = this.level().clip(new ClipContext(start, maxEnd, Block.COLLIDER, Fluid.NONE, this));
      return hit.getType() == Type.BLOCK ? hit.getLocation() : maxEnd;
   }

   private ChronomancerEntity.EntityHit getFirstEntityHit(Vec3 start, Vec3 end) {
      AABB box = new AABB(start, end).inflate(0.35);
      Entity closest = null;
      Vec3 closestPos = null;
      double closestDist = Double.MAX_VALUE;

      for (Entity entity : this.level().getEntities(this, box, entityx -> entityx.isAlive() && entityx.isPickable() && entityx != this)) {
         if (!this.isDullAlly(entity)) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(0.25).clip(start, end);
            if (!hit.isEmpty()) {
               double dist = start.distanceToSqr(hit.get());
               if (dist < closestDist) {
                  closestDist = dist;
                  closest = entity;
                  closestPos = hit.get();
               }
            }
         }
      }

      return closest == null ? null : new ChronomancerEntity.EntityHit(closest, closestPos);
   }

   private Vec3 getEntityAimPoint(LivingEntity entity) {
      return entity.position().add(0.0, (double)entity.getBbHeight() * 0.55, 0.0);
   }

   private Vec3 getBubbleCenter() {
      return this.position().add(0.0, (double)this.getBbHeight() * 0.55, 0.0);
   }

   private boolean isBubbleActiveServer() {
      return this.bubbleActiveTicks > 0;
   }

   public boolean hasTimeBubbleVisual() {
      return (Integer)this.entityData.get(CAST_AGE) > 0 || (Integer)this.entityData.get(BUBBLE_REMAINING) > 0;
   }

   public float getTimeBubbleVisualRadius(float partialTick) {
      int castAge = (Integer)this.entityData.get(CAST_AGE);
      int active = (Integer)this.entityData.get(BUBBLE_REMAINING);
      if (castAge > 0) {
         float t = Mth.clamp(((float)castAge + partialTick) / 60.0F, 0.0F, 1.0F);
         t = t * t * (3.0F - 2.0F * t);
         return 6.0F * t;
      } else {
         return active > 0 ? 6.0F : 0.0F;
      }
   }

   public float getTimeBubbleAlpha(float partialTick) {
      int active = (Integer)this.entityData.get(BUBBLE_REMAINING);
      int castAge = (Integer)this.entityData.get(CAST_AGE);
      if (castAge > 0) {
         float t = Mth.clamp(((float)castAge + partialTick) / 60.0F, 0.0F, 1.0F);
         return Mth.clamp(t, 0.0F, 1.0F);
      } else {
         return active > 0 ? Mth.clamp((float)active / 10.0F, 0.0F, 1.0F) : 0.0F;
      }
   }

   public Vec3 getClockGlyphCenter(float partialTick) {
      double x = Mth.lerp((double)partialTick, this.xOld, this.getX());
      double y = Mth.lerp((double)partialTick, this.yOld, this.getY());
      double z = Mth.lerp((double)partialTick, this.zOld, this.getZ());
      return new Vec3(x, y + (double)this.getBbHeight() + 0.95, z);
   }

   public float getClockGlyphYaw(float partialTick) {
      return Mth.lerp(partialTick, this.yBodyRotO, this.yBodyRot);
   }

   public float getClockGlyphAlpha(float partialTick) {
      return this.deathTime <= 0 ? 1.0F : 1.0F - Mth.clamp(((float)this.deathTime + partialTick) / 10.0F, 0.0F, 1.0F);
   }

   private void playSound(String name, float volume, float pitch, boolean varyPitch) {
      this.playSoundAt(this.position(), name, volume, pitch, varyPitch);
   }

   private void playSoundAt(Vec3 pos, String name, float volume, float pitch, boolean varyPitch) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", name));
      if (sound != null) {
         float finalPitch = varyPitch ? pitch * (0.92F + this.random.nextFloat() * 0.16F) : pitch;
         this.level().playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, volume, finalPitch);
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
      builder = builder.add(Attributes.MAX_HEALTH, 80.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if ((Integer)this.entityData.get(CAST_AGE) > 0) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("casting"));
      } else {
         return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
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
      if (this.isBubbleActiveServer()) {
         this.reviveFromTimeBubble();
      } else {
         this.deathTime++;
         if (this.deathTime == 20) {
            this.remove(RemovalReason.KILLED);
            this.dropExperience();
         }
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
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static final class EntityHit {
      private final Entity entity;
      private final Vec3 hitPos;

      private EntityHit(Entity entity, Vec3 hitPos) {
         this.entity = entity;
         this.hitPos = hitPos;
      }
   }

   private static final class TrappedProjectileState {
      private final boolean noGravity;
      private final float yRot;
      private final float xRot;
      private final float yRotO;
      private final float xRotO;

      private TrappedProjectileState(boolean noGravity, float yRot, float xRot, float yRotO, float xRotO) {
         this.noGravity = noGravity;
         this.yRot = yRot;
         this.xRot = xRot;
         this.yRotO = yRotO;
         this.xRotO = xRotO;
      }

      private static ChronomancerEntity.TrappedProjectileState capture(Projectile projectile) {
         return new ChronomancerEntity.TrappedProjectileState(
            projectile.isNoGravity(), projectile.getYRot(), projectile.getXRot(), projectile.yRotO, projectile.xRotO
         );
      }
   }
}
