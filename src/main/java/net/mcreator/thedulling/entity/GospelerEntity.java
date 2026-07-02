package net.mcreator.thedulling.entity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.procedures.ExplodingPillarOnInitialEntitySpawnProcedure;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class GospelerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(GospelerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(GospelerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(GospelerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(GospelerEntity.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private static final int NORMAL_ACQUIRE_RADIUS = 16;
   private static final int ENRAGED_ACQUIRE_RADIUS = 26;
   private static final int NORMAL_CAST_COOLDOWN = 80;
   private static final int ENRAGED_CAST_COOLDOWN = 60;
   private static final int TELEGRAPH_TICKS = 20;
   private static final int MAX_PILLARS_PER_CAST = 4;
   private static final double NORMAL_IDEAL_MIN = 10.0;
   private static final double NORMAL_IDEAL_MAX = 14.0;
   private static final double ENRAGED_IDEAL_MIN = 16.0;
   private static final double ENRAGED_IDEAL_MAX = 22.0;
   private static final double HARD_BACKOFF = 8.0;
   private static final double MOVE_SPEED = 1.15;
   public double shieldHideSearchRadius = 18.0;
   public double shieldHideTargetMaxDistance = 20.0;
   public double shieldHideDistanceBehindAlly = 2.4;
   public double shieldHideArrivalDistance = 1.25;
   public double shieldHideMoveSpeed = 1.05;
   private static final double BISHOP_RIDE_SEARCH_RADIUS = 18.0;
   private static final double BISHOP_RIDE_PICKUP_RADIUS = 3.0;
   private static final double BISHOP_RIDE_MOVE_SPEED = 1.05;
   private static final int BISHOP_RIDE_REPATH_TICKS = 8;
   private int bishopRideRepathCooldown = 0;

   public GospelerEntity(SpawnEntity packet, Level world) {
      this((EntityType<GospelerEntity>)ThedullingModEntities.GOSPELER.get(), world);
   }

   public GospelerEntity(EntityType<GospelerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 12;
      this.setNoAi(false);
      this.setMaxUpStep(1.0F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "gospelerfinal");
      this.entityData.define(CASTING, false);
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
      this.targetSelector.addGoal(1, new NearestAttackableTargetGoal(this, Player.class, true));
      this.targetSelector
         .addGoal(
            2,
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
      this.goalSelector.addGoal(0, new GospelerEntity.PillarCasterGoal(this));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullmoan"));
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
      if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag nbt) {
      super.addAdditionalSaveData(nbt);
      nbt.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag nbt) {
      super.readAdditionalSaveData(nbt);
      if (nbt.contains("Texture")) {
         this.setTexture(nbt.getString("Texture"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (this.level().isClientSide && (Boolean)this.entityData.get(CASTING) && "empty".equals(this.animationprocedure)) {
         this.animationprocedure = "attack";
      }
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

   private PlayState movementPredicate(AnimationState<?> event) {
      if (this.isRidingBishopBack()) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      } else if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState procedurePredicate(AnimationState<?> event) {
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

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.2F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.GOSPELER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.2)
         .add(Attributes.MAX_HEALTH, 40.0)
         .add(Attributes.ARMOR, 6.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 32.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
   }

   private int currentAcquireRadius() {
      return EnragementManager.isEnraged(this) ? 26 : 16;
   }

   private int currentCastCooldown() {
      return EnragementManager.isEnraged(this) ? 60 : 80;
   }

   private double currentIdealMin() {
      return EnragementManager.isEnraged(this) ? 16.0 : 10.0;
   }

   private double currentIdealMax() {
      return EnragementManager.isEnraged(this) ? 22.0 : 14.0;
   }

   private boolean isValidShieldAlly(LivingEntity entity) {
      return entity != null && entity.isAlive() && entity != this
         ? entity instanceof HulkingAbbotEntity || entity instanceof DullwarkEntity || entity instanceof PraetorianEntity
         : false;
   }

   private LivingEntity findBestShieldAlly(LivingEntity target) {
      if (target != null && target.isAlive()) {
         double searchRadius = Math.max(1.0, this.shieldHideSearchRadius);
         double searchRadiusSqr = searchRadius * searchRadius;
         double targetMax = Math.max(1.0, this.shieldHideTargetMaxDistance);
         double targetMaxSqr = targetMax * targetMax;
         List<LivingEntity> shields = this.level()
            .getEntitiesOfClass(
               LivingEntity.class,
               this.getBoundingBox().inflate(searchRadius),
               entity -> this.isValidShieldAlly(entity) && this.distanceToSqr(entity) <= searchRadiusSqr && target.distanceToSqr(entity) <= targetMaxSqr
            );
         LivingEntity best = null;
         double bestScore = Double.MAX_VALUE;

         for (LivingEntity shield : shields) {
            Vec3 hide = this.getShieldHidePosition(shield, target);
            double distanceToHide = this.position().distanceToSqr(hide);
            double shieldToTarget = shield.distanceToSqr(target);
            double score = distanceToHide + shieldToTarget * 0.35;
            if (score < bestScore) {
               bestScore = score;
               best = shield;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private Vec3 getShieldHidePosition(LivingEntity shield, LivingEntity target) {
      Vec3 awayFromTarget = shield.position().subtract(target.position());
      awayFromTarget = new Vec3(awayFromTarget.x, 0.0, awayFromTarget.z);
      if (awayFromTarget.lengthSqr() < 1.0E-6) {
         awayFromTarget = this.position().subtract(target.position());
         awayFromTarget = new Vec3(awayFromTarget.x, 0.0, awayFromTarget.z);
      }

      if (awayFromTarget.lengthSqr() < 1.0E-6) {
         Vec3 look = this.getLookAngle();
         awayFromTarget = new Vec3(-look.x, 0.0, -look.z);
      }

      if (awayFromTarget.lengthSqr() < 1.0E-6) {
         awayFromTarget = new Vec3(0.0, 0.0, 1.0);
      }

      awayFromTarget = awayFromTarget.normalize();
      return new Vec3(
         shield.getX() + awayFromTarget.x * this.shieldHideDistanceBehindAlly,
         shield.getY(),
         shield.getZ() + awayFromTarget.z * this.shieldHideDistanceBehindAlly
      );
   }

   private boolean tryMoveBehindShieldAlly(LivingEntity target) {
      LivingEntity shield = this.findBestShieldAlly(target);
      if (shield == null) {
         return false;
      } else {
         Vec3 hide = this.getShieldHidePosition(shield, target);
         double arrivalSqr = this.shieldHideArrivalDistance * this.shieldHideArrivalDistance;
         if (this.position().distanceToSqr(hide) > arrivalSqr) {
            this.getNavigation().moveTo(hide.x, hide.y, hide.z, this.shieldHideMoveSpeed);
         } else {
            this.getNavigation().stop();
         }

         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         return true;
      }
   }

   private void spawnPillarCastEffectParticle() {
      if (this.level() instanceof ServerLevel serverLevel) {
         Vec3 look = this.getLookAngle();
         if (look.lengthSqr() < 1.0E-4) {
            look = new Vec3(0.0, 0.0, 1.0);
         }

         look = look.normalize();
         double px = this.getX() + look.x * 0.9;
         double py = this.getY() + (double)this.getBbHeight() * 0.55;
         double pz = this.getZ() + look.z * 0.9;
         serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(), px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   private boolean isRidingBishopBack() {
      return this.getPersistentData().getBoolean("BishopGospelerRider");
   }

   private BishopEntity findBestRideableBishop() {
      if (this.level().isClientSide) {
         return null;
      } else {
         double radius = Math.max(1.0, 18.0);
         double radiusSqr = radius * radius;
         List<BishopEntity> bishops = this.level()
            .getEntitiesOfClass(
               BishopEntity.class,
               this.getBoundingBox().inflate(radius),
               bishopx -> bishopx != null
                     && bishopx.isAlive()
                     && !bishopx.isRemoved()
                     && this.distanceToSqr(bishopx) <= radiusSqr
                     && bishopx.canAcceptGospelerRider(this)
            );
         BishopEntity best = null;
         double bestDist = radiusSqr;

         for (BishopEntity bishop : bishops) {
            double dist = this.distanceToSqr(bishop);
            if (dist <= bestDist) {
               best = bishop;
               bestDist = dist;
            }
         }

         return best;
      }
   }

   private boolean tryMoveToBishopForRide() {
      if (this.level().isClientSide) {
         return false;
      } else if (this.isRidingBishopBack()) {
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.fallDistance = 0.0F;
         return true;
      } else {
         BishopEntity bishop = this.findBestRideableBishop();
         if (bishop == null) {
            return false;
         } else {
            this.getLookControl().setLookAt(bishop, 20.0F, 20.0F);
            double pickup = Math.max(0.5, 3.0);
            if (this.distanceToSqr(bishop) <= pickup * pickup) {
               this.getNavigation().stop();
               bishop.tryStartCarryingGospeler(this);
               return true;
            } else if (this.bishopRideRepathCooldown > 0) {
               this.bishopRideRepathCooldown--;
               return true;
            } else {
               this.bishopRideRepathCooldown = Math.max(1, 8);
               this.getNavigation().moveTo(bishop, 1.05);
               return true;
            }
         }
      }
   }

   private static class PillarCasterGoal extends Goal {
      private final GospelerEntity mob;
      private int cooldown = 0;
      private int windup = 0;

      PillarCasterGoal(GospelerEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         return true;
      }

      public boolean canContinueToUse() {
         return true;
      }

      public boolean isInterruptable() {
         return false;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         if (!this.mob.level().isClientSide) {
            LivingEntity target = this.pickOrRefreshTarget();
            this.handleSpacing(target);
            if (this.cooldown > 0) {
               this.cooldown--;
               this.windup = 0;
               this.mob.getEntityData().set(GospelerEntity.CASTING, false);
            } else {
               int acquireRadius = this.mob.currentAcquireRadius();
               List<LivingEntity> victims = this.mob
                  .level()
                  .getEntitiesOfClass(LivingEntity.class, new AABB(this.mob.blockPosition()).inflate((double)acquireRadius), this::isValidVictim);
               if (victims.isEmpty()) {
                  this.windup = 0;
                  this.mob.getEntityData().set(GospelerEntity.CASTING, false);
               } else {
                  if (this.windup == 0) {
                     this.windup = 20;
                     this.mob.animationprocedure = "attack";
                     this.mob.getEntityData().set(GospelerEntity.CASTING, true);
                  } else {
                     this.windup--;
                     if (this.windup == 0) {
                        this.doCast(victims);
                        this.cooldown = this.mob.currentCastCooldown();
                        this.mob.getEntityData().set(GospelerEntity.CASTING, false);
                     }
                  }
               }
            }
         }
      }

      private LivingEntity pickOrRefreshTarget() {
         int acquireRadius = this.mob.currentAcquireRadius();
         LivingEntity cur = this.mob.getTarget();
         if (cur != null && cur.isAlive() && this.mob.distanceToSqr(cur) <= (double)(acquireRadius * acquireRadius) && this.canAggro(cur)) {
            return cur;
         } else {
            List<LivingEntity> near = this.mob
               .level()
               .getEntitiesOfClass(LivingEntity.class, new AABB(this.mob.blockPosition()).inflate((double)acquireRadius), this::canAggro);
            double best = Double.MAX_VALUE;
            LivingEntity bestE = null;

            for (LivingEntity e : near) {
               double d = this.mob.distanceToSqr(e);
               if (d < best) {
                  best = d;
                  bestE = e;
               }
            }

            if (bestE != null) {
               this.mob.setTarget(bestE);
            }

            return bestE;
         }
      }

      private boolean canAggro(LivingEntity e) {
         if (e != null && e != this.mob && e.isAlive()) {
            if (e instanceof Player player && (player.isCreative() || player.isSpectator())) {
               return false;
            }

            if (NoTargetNamespaceData.isEntityBlocked(this.mob.level(), e)) {
               return false;
            } else {
               if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
                  return false;
               }

               return !e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                  || !(e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0);
            }
         } else {
            return false;
         }
      }

      private boolean isValidVictim(LivingEntity e) {
         return this.canAggro(e) && this.mob.hasLineOfSight(e);
      }

      private void handleSpacing(LivingEntity target) {
         if (this.mob.isRidingBishopBack()) {
            this.mob.getNavigation().stop();
            this.mob.setDeltaMovement(Vec3.ZERO);
            this.mob.fallDistance = 0.0F;
            if (target != null && target.isAlive()) {
               this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
         } else if (!this.mob.tryMoveToBishopForRide()) {
            if (target == null) {
               this.mob.getNavigation().stop();
            } else if (!this.mob.tryMoveBehindShieldAlly(target)) {
               double dist = (double)this.mob.distanceTo(target);
               Vec3 toTarget = target.position().subtract(this.mob.position());
               if (dist < 8.0) {
                  Vec3 away = this.mob.position().subtract(target.position());
                  away = new Vec3(away.x, 0.0, away.z);
                  if (away.lengthSqr() < 1.0E-6) {
                     away = new Vec3(0.0, 0.0, 1.0);
                  }

                  Vec3 dest = this.mob.position().add(away.normalize().scale(6.0));
                  this.mob.getNavigation().moveTo(dest.x, dest.y, dest.z, 1.15);
                  this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
               } else {
                  double idealMin = this.mob.currentIdealMin();
                  double idealMax = this.mob.currentIdealMax();
                  if (!(dist > idealMax) && !(dist < idealMin)) {
                     this.mob.getNavigation().stop();
                  } else {
                     double clamp = Mth.clamp(dist, idealMin, idealMax);
                     Vec3 dir = toTarget.normalize();
                     Vec3 ring = target.position().subtract(dir.scale(clamp));
                     this.mob.getNavigation().moveTo(ring.x, ring.y, ring.z, 1.15);
                  }

                  this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
               }
            }
         }
      }

      private void doCast(List<LivingEntity> victims) {
         Collections.shuffle(victims);
         int count = Math.min(4, victims.size());
         Set<BlockPos> used = new HashSet<>();
         boolean emittedEffect = false;

         for (int i = 0; i < count; i++) {
            LivingEntity victim = victims.get(i);
            BlockPos pos = this.choosePillarPosition(victim, used);
            if (pos != null) {
               Entity pillar = ((EntityType)ThedullingModEntities.EXPLODING_PILLAR.get()).create(this.mob.level());
               if (pillar != null) {
                  pillar.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, 0.0F, 0.0F);
                  this.mob.level().addFreshEntity(pillar);
                  ExplodingPillarOnInitialEntitySpawnProcedure.execute(this.mob.level(), pillar.getX(), pillar.getY(), pillar.getZ(), pillar);
                  if (!emittedEffect) {
                     this.mob.spawnPillarCastEffectParticle();
                     emittedEffect = true;
                  }
               }
            }
         }
      }

      private BlockPos choosePillarPosition(LivingEntity victim, Set<BlockPos> used) {
         RandomSource random = this.mob.getRandom();
         Vec3 baseCenter = victim.position();
         if (victim instanceof Player player) {
            Vec3 velocity = player.getDeltaMovement();
            Vec3 dir = velocity.lengthSqr() > 1.0E-4 ? velocity.normalize() : player.getLookAngle().normalize();
            baseCenter = baseCenter.add(dir.scale(2.0));
         }

         BlockPos victimBlock = victim.blockPosition();
         int baseY = victimBlock.getY();

         for (int tries = 0; tries < 12; tries++) {
            int x = Mth.floor(baseCenter.x) + random.nextInt(3) - 1;
            int z = Mth.floor(baseCenter.z) + random.nextInt(3) - 1;
            BlockPos start = new BlockPos(x, baseY, z);
            BlockPos feet = this.findClosestSupportFeet(start, victimBlock);
            if (feet != null && used.add(feet)) {
               return feet;
            }
         }

         return null;
      }

      private BlockPos findClosestSupportFeet(BlockPos start, BlockPos victimBlock) {
         Level level = this.mob.level();
         int minY = level.getMinBuildHeight();
         int maxY = level.getMaxBuildHeight();
         int startY = start.getY();
         BlockPos bestFeet = null;
         double bestDistSq = Double.MAX_VALUE;

         for (int y = startY; y >= minY + 1 && startY - y <= 16; y--) {
            BlockPos below = new BlockPos(start.getX(), y - 1, start.getZ());
            BlockPos feet = new BlockPos(start.getX(), y, start.getZ());
            if (!feet.equals(victimBlock)) {
               BlockState belowState = level.getBlockState(below);
               if (!belowState.getCollisionShape(level, below).isEmpty() && this.isSpaceClear(feet)) {
                  double dy = (double)feet.getY() + 0.5 - ((double)victimBlock.getY() + 0.5);
                  double distSq = dy * dy;
                  if (distSq < bestDistSq) {
                     bestFeet = feet;
                  }
                  break;
               }
            }
         }

         if (bestFeet != null) {
            return bestFeet;
         } else {
            for (int yx = startY + 1; yx <= maxY - 1 && yx - startY <= 8; yx++) {
               BlockPos below = new BlockPos(start.getX(), yx - 1, start.getZ());
               BlockPos feet = new BlockPos(start.getX(), yx, start.getZ());
               if (!feet.equals(victimBlock)) {
                  BlockState belowState = level.getBlockState(below);
                  if (!belowState.getCollisionShape(level, below).isEmpty() && this.isSpaceClear(feet)) {
                     return feet;
                  }
               }
            }

            return null;
         }
      }

      private boolean isSpaceClear(BlockPos feet) {
         Level level = this.mob.level();

         for (int i = 0; i < 2; i++) {
            BlockPos pos = feet.above(i);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
               return false;
            }
         }

         return true;
      }
   }
}
