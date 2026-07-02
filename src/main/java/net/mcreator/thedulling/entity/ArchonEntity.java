package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DrillerTunnelGoal;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.LaserWallManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ThroughWallsNearestTargetGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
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

public class ArchonEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ArchonEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ArchonEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ArchonEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Boolean> DATA_PARTICIPATING_KAISER_DANCE = SynchedEntityData.defineId(
      ArchonEntity.class, EntityDataSerializers.BOOLEAN
   );
   private static final double DANCE_SEARCH_RADIUS = 64.0;
   private static final double DANCE_ARRIVE_DISTANCE = 2.75;
   private static final double DANCE_ARRIVE_DISTANCE_SQR = 7.5625;
   private static final double DANCE_COUNT_RADIUS = 6.0;
   private static final double DANCE_COUNT_RADIUS_SQR = 36.0;
   private static final double LASER_WALL_START_FORWARD_OFFSET = 1.5;
   private static final double LASER_MELEE_SWITCH_DISTANCE = 4.0;
   private static final double LASER_MELEE_SWITCH_DISTANCE_SQR = 16.0;
   private static final double DANCE_LASER_TARGET_RADIUS = 24.0;
   private static final double DANCE_LASER_TARGET_RADIUS_SQR = 576.0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";

   public ArchonEntity(SpawnEntity packet, Level world) {
      this((EntityType<ArchonEntity>)ThedullingModEntities.ARCHON.get(), world);
   }

   public ArchonEntity(EntityType<ArchonEntity> type, Level world) {
      super(type, world);
      this.xpReward = 15;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "trespasser1");
      this.entityData.define(DATA_PARTICIPATING_KAISER_DANCE, false);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isParticipatingInKaiserDance() {
      return this.isAlive() && (Boolean)this.entityData.get(DATA_PARTICIPATING_KAISER_DANCE);
   }

   private void setParticipatingInKaiserDance(boolean participating) {
      if ((Boolean)this.entityData.get(DATA_PARTICIPATING_KAISER_DANCE) != participating) {
         this.entityData.set(DATA_PARTICIPATING_KAISER_DANCE, participating);
      }
   }

   public static int countParticipatingArchonsForKaiser(ServerLevel server, KaiserEntity kaiser) {
      if (server != null && kaiser != null && kaiser.isAlive()) {
         AABB box = kaiser.getBoundingBox().inflate(6.0);
         List<ArchonEntity> archons = server.getEntitiesOfClass(
            ArchonEntity.class,
            box,
            archon -> archon.isAlive() && !archon.isRemoved() && archon.isParticipatingInKaiserDance() && archon.distanceToSqr(kaiser) <= 36.0
         );
         return archons.size();
      } else {
         return 0;
      }
   }

   public static double getKaiserDanceAuraRadius(ServerLevel server, KaiserEntity kaiser, double baseRadius) {
      int archonCount = countParticipatingArchonsForKaiser(server, kaiser);
      double radius = Math.max(0.0, baseRadius);

      for (int i = 0; i < archonCount; i++) {
         radius *= 1.5;
      }

      return radius;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      int ANIM_TICKS = 30;
      int HIT_TICK = 25;
      int COOLDOWN_TICKS = 35;
      this.goalSelector.addGoal(0, new ArchonEntity.ArchonJoinKaiserDanceGoal(this));
      this.goalSelector.addGoal(1, new ArchonEntity.ArchonLaserWallGoal(this));
      this.goalSelector.addGoal(2, new DrillerTunnelGoal(this, 0.6));
      this.goalSelector.addGoal(3, new DestroyerDelayedMeleeGoal(this, 0.6, false, 30, 25, 35));
      this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            5,
            new ThroughWallsNearestTargetGoal<LivingEntity>(
               this,
               LivingEntity.class,
               10,
               false,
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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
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

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 16.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 4.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (this.isParticipatingInKaiserDance()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("dance"));
         } else {
            return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
               ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         }
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      if (this.isParticipatingInKaiserDance()) {
         this.swinging = false;
         return PlayState.STOP;
      } else {
         double d1 = this.getX() - this.xOld;
         double d0 = this.getZ() - this.zOld;
         float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
         if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
            this.swinging = true;
            this.lastSwing = this.level().getGameTime();
         }

         if (this.swinging && this.lastSwing + 30L <= this.level().getGameTime()) {
            this.swinging = false;
         }

         if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
            event.getController().forceAnimationReset();
            return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
         } else {
            return PlayState.CONTINUE;
         }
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
      this.setParticipatingInKaiserDance(false);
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

   private static boolean isValidLaserTarget(ArchonEntity archon, LivingEntity target) {
      if (archon != null && target != null && target.isAlive()) {
         if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (target.getType() == archon.getType()) {
            return false;
         } else if (NoTargetNamespaceData.isEntityBlocked(archon.level(), target)) {
            return false;
         } else {
            if (target instanceof Mob m && VeilMindControl.isVeiled(m)) {
               return false;
            }

            return target.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? target.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
               : true;
         }
      } else {
         return false;
      }
   }

   private static boolean isTooCloseForNormalLaser(ArchonEntity archon, LivingEntity target) {
      if (archon != null && target != null) {
         double dx = target.getX() - archon.getX();
         double dz = target.getZ() - archon.getZ();
         return dx * dx + dz * dz < 16.0;
      } else {
         return true;
      }
   }

   private static class ArchonJoinKaiserDanceGoal extends Goal {
      private final ArchonEntity archon;
      private KaiserEntity danceKaiser;
      private long nextScanGameTime = 0L;

      ArchonJoinKaiserDanceGoal(ArchonEntity archon) {
         this.archon = archon;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.TARGET));
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public boolean canUse() {
         if (this.archon.level() instanceof ServerLevel server) {
            if (this.archon.isAlive() && !this.archon.isRemoved()) {
               long now = server.getGameTime();
               if (this.danceKaiser != null && isValidDanceKaiser(this.danceKaiser)) {
                  return true;
               } else if (now < this.nextScanGameTime) {
                  return false;
               } else {
                  this.nextScanGameTime = now + 5L;
                  this.danceKaiser = findNearestDancingKaiser(server, this.archon);
                  return this.danceKaiser != null;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         return this.danceKaiser != null && isValidDanceKaiser(this.danceKaiser);
      }

      public void start() {
         this.archon.setTarget(null);
         this.archon.setParticipatingInKaiserDance(false);
      }

      public void tick() {
         if (this.danceKaiser != null && isValidDanceKaiser(this.danceKaiser)) {
            this.archon.setTarget(null);
            this.archon.getLookControl().setLookAt(this.danceKaiser, 30.0F, 30.0F);
            double distSqr = this.archon.distanceToSqr(this.danceKaiser);
            if (distSqr <= 7.5625) {
               this.archon.getNavigation().stop();
               this.archon.setDeltaMovement(0.0, this.archon.getDeltaMovement().y, 0.0);
               this.archon.zza = 0.0F;
               this.archon.xxa = 0.0F;
               this.archon.setParticipatingInKaiserDance(true);
            } else {
               this.archon.setParticipatingInKaiserDance(false);
               this.archon.getNavigation().moveTo(this.danceKaiser, 1.15);
            }
         } else {
            this.stop();
         }
      }

      public void stop() {
         this.archon.setParticipatingInKaiserDance(false);
         this.archon.getNavigation().stop();
         this.danceKaiser = null;
      }

      private static KaiserEntity findNearestDancingKaiser(ServerLevel server, ArchonEntity archon) {
         AABB box = archon.getBoundingBox().inflate(64.0);
         List<KaiserEntity> kaisers = server.getEntitiesOfClass(
            KaiserEntity.class, box, kaiserx -> kaiserx.isAlive() && !kaiserx.isRemoved() && kaiserx.isDancing()
         );
         KaiserEntity best = null;
         double bestDist = Double.MAX_VALUE;

         for (KaiserEntity kaiser : kaisers) {
            double dist = archon.distanceToSqr(kaiser);
            if (dist < bestDist) {
               bestDist = dist;
               best = kaiser;
            }
         }

         return best;
      }

      private static boolean isValidDanceKaiser(KaiserEntity kaiser) {
         return kaiser != null && kaiser.isAlive() && !kaiser.isRemoved() && kaiser.isDancing();
      }
   }

   private static class ArchonLaserWallGoal extends Goal {
      private final ArchonEntity archon;
      private int cooldownTicks = 20;

      ArchonLaserWallGoal(ArchonEntity archon) {
         this.archon = archon;
         this.setFlags(EnumSet.of(Flag.LOOK));
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public boolean canUse() {
         if (this.archon.level() instanceof ServerLevel server) {
            LivingEntity var3 = this.getLaserTarget(server);
            return !ArchonEntity.isValidLaserTarget(this.archon, var3)
               ? false
               : this.archon.isParticipatingInKaiserDance() || !ArchonEntity.isTooCloseForNormalLaser(this.archon, var3);
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         if (this.archon.level() instanceof ServerLevel server) {
            LivingEntity var3 = this.getLaserTarget(server);
            return !ArchonEntity.isValidLaserTarget(this.archon, var3)
               ? false
               : this.archon.isParticipatingInKaiserDance() || !ArchonEntity.isTooCloseForNormalLaser(this.archon, var3);
         } else {
            return false;
         }
      }

      public void tick() {
         if (this.archon.level() instanceof ServerLevel server) {
            boolean var8 = this.archon.isParticipatingInKaiserDance();
            LivingEntity target = this.getLaserTarget(server);
            if (ArchonEntity.isValidLaserTarget(this.archon, target)) {
               if (var8 || !ArchonEntity.isTooCloseForNormalLaser(this.archon, target)) {
                  this.archon.getLookControl().setLookAt(target, 30.0F, 30.0F);
                  if (this.cooldownTicks > 0) {
                     this.cooldownTicks--;
                  } else {
                     Vec3 from = this.archon.position();
                     Vec3 to = target.position();
                     Vec3 flatDir = new Vec3(to.x - from.x, 0.0, to.z - from.z);
                     if (flatDir.lengthSqr() < 1.0E-6) {
                        flatDir = this.archon.getLookAngle();
                        flatDir = new Vec3(flatDir.x, 0.0, flatDir.z);
                     }

                     if (flatDir.lengthSqr() < 1.0E-6) {
                        flatDir = new Vec3(0.0, 0.0, 1.0);
                     }

                     flatDir = flatDir.normalize();
                     Vec3 origin = new Vec3(this.archon.getX(), this.archon.getY() + 0.05, this.archon.getZ()).add(flatDir.scale(1.5));
                     LaserWallManager.start(server, origin, new LaserWallManager.Settings().forward(flatDir).count(1).spacing(0.0).owner(this.archon));
                     if (var8) {
                        this.cooldownTicks = 40 + this.archon.getRandom().nextInt(11);
                     } else {
                        this.cooldownTicks = 20 + this.archon.getRandom().nextInt(11);
                     }
                  }
               }
            }
         }
      }

      private LivingEntity getLaserTarget(ServerLevel server) {
         return this.archon.isParticipatingInKaiserDance() ? this.findNearestDanceLaserTarget(server) : this.archon.getTarget();
      }

      private LivingEntity findNearestDanceLaserTarget(ServerLevel server) {
         AABB box = this.archon.getBoundingBox().inflate(24.0);
         List<LivingEntity> enemies = server.getEntitiesOfClass(
            LivingEntity.class,
            box,
            entity -> entity.isAlive()
                  && !entity.isRemoved()
                  && entity != this.archon
                  && this.archon.distanceToSqr(entity) <= 576.0
                  && ArchonEntity.isValidLaserTarget(this.archon, entity)
         );
         LivingEntity best = null;
         double bestDist = Double.MAX_VALUE;

         for (LivingEntity enemy : enemies) {
            double dist = this.archon.distanceToSqr(enemy);
            if (dist < bestDist) {
               bestDist = dist;
               best = enemy;
            }
         }

         return best;
      }
   }
}
