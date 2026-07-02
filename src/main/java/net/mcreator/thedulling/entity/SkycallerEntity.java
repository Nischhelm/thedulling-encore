package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.SkycallerAttackManager;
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
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class SkycallerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SkycallerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SkycallerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SkycallerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> IDLE_ANIM = SynchedEntityData.defineId(SkycallerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private final ServerBossEvent bossInfo = new ServerBossEvent(this.getDisplayName(), BossBarColor.PINK, BossBarOverlay.NOTCHED_12);
   private final SkycallerAttackManager attackManager = new SkycallerAttackManager(this);
   String prevAnim = "empty";

   public SkycallerEntity(SpawnEntity packet, Level world) {
      this((EntityType<SkycallerEntity>)ThedullingModEntities.SKYCALLER.get(), world);
   }

   public SkycallerEntity(EntityType<SkycallerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 250;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
      this.moveControl = new FlyingMoveControl(this, 10, true);
      this.noPhysics = true;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "skycallerfinal2");
      this.entityData.define(IDLE_ANIM, "idle");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public void setIdleAnimationName(String animation) {
      if (animation == null || animation.isEmpty()) {
         animation = "idle";
      }

      this.entityData.set(IDLE_ANIM, animation);
   }

   public String getIdleAnimationName() {
      String animation = (String)this.entityData.get(IDLE_ANIM);
      return animation != null && !animation.isEmpty() ? animation : "idle";
   }

   public void resetIdleAnimationName() {
      this.setIdleAnimationName("idle");
   }

   public boolean isInsideSolidSpace() {
      return !this.level().noCollision(this, this.getBoundingBox());
   }

   public Vec3 preferOpenAirPosition(Vec3 desired, LivingEntity relativeTo) {
      Vec3 current = this.position();
      if (this.level().noCollision(this, this.getBoundingBox().move(desired.subtract(current)))) {
         return desired;
      } else {
         Vec3 outward = desired.subtract(relativeTo != null ? relativeTo.position() : current);
         if (outward.lengthSqr() < 1.0E-6) {
            outward = new Vec3(0.0, 0.0, 1.0);
         }

         outward = new Vec3(outward.x, 0.0, outward.z).normalize();
         Vec3[] offsets = new Vec3[]{
            new Vec3(0.0, 2.5, 0.0),
            new Vec3(0.0, -1.5, 0.0),
            outward.scale(2.5),
            outward.scale(2.5).add(0.0, 1.5, 0.0),
            outward.scale(2.5).add(0.0, -1.5, 0.0),
            outward.scale(-1.8),
            new Vec3(2.5, 0.0, 0.0),
            new Vec3(-2.5, 0.0, 0.0),
            new Vec3(0.0, 0.0, 2.5),
            new Vec3(0.0, 0.0, -2.5)
         };

         for (Vec3 offset : offsets) {
            Vec3 candidate = desired.add(offset);
            if (this.level().noCollision(this, this.getBoundingBox().move(candidate.subtract(current)))) {
               return candidate;
            }
         }

         return desired;
      }
   }

   public Vec3 escapeSolidSpace(LivingEntity relativeTo, Vec3 fallback) {
      Vec3 current = this.position();
      Vec3 away = relativeTo != null ? current.subtract(relativeTo.position()) : new Vec3(0.0, 0.0, 1.0);
      if (away.lengthSqr() < 1.0E-6) {
         away = new Vec3(0.0, 0.0, 1.0);
      }

      away = new Vec3(away.x, 0.0, away.z).normalize();
      Vec3[] candidates = new Vec3[]{current.add(0.0, 3.0, 0.0), current.add(away.scale(3.5)).add(0.0, 1.5, 0.0), current.add(away.scale(5.0)), fallback};

      for (Vec3 candidate : candidates) {
         if (this.level().noCollision(this, this.getBoundingBox().move(candidate.subtract(current)))) {
            return candidate;
         }
      }

      return current.add(0.0, 3.0, 0.0);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected PathNavigation createNavigation(Level world) {
      return new FlyingPathNavigation(this, world);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new SkycallerEntity.SkycallerOrbitGoal(this));
      this.goalSelector.addGoal(3, new SkycallerEntity.SkycallerAirWanderGoal(this, 1.0));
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "skycaller"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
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
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putString("IdleAnim", this.getIdleAnimationName());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("IdleAnim")) {
         this.setIdleAnimationName(compound.getString("IdleAnim"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossInfo.addPlayer(player);
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      super.stopSeenByPlayer(player);
      this.bossInfo.removePlayer(player);
   }

   public void customServerAiStep() {
      super.customServerAiStep();
      this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
      this.attackManager.tick();
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public boolean isPushable() {
      return false;
   }

   protected void doPush(Entity entity) {
   }

   public void push(Entity entity) {
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.5);
      builder = builder.add(Attributes.MAX_HEALTH, 450.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.FLYING_SPEED, 0.5);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop(this.getIdleAnimationName())) : PlayState.STOP;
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 10, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 10, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static final class SkycallerAirWanderGoal extends Goal {
      private final SkycallerEntity mob;
      private final double speed;
      private int cooldown = 0;

      SkycallerAirWanderGoal(SkycallerEntity mob, double speed) {
         this.mob = mob;
         this.speed = speed;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         return this.mob.getTarget() == null;
      }

      public boolean canContinueToUse() {
         return this.mob.getTarget() == null;
      }

      public void tick() {
         if (--this.cooldown <= 0) {
            this.cooldown = 20 + this.mob.getRandom().nextInt(35);
            double x = this.mob.getX() + (this.mob.getRandom().nextDouble() * 2.0 - 1.0) * 18.0;
            double z = this.mob.getZ() + (this.mob.getRandom().nextDouble() * 2.0 - 1.0) * 18.0;
            double y = this.mob.getY() + (double)(this.mob.getRandom().nextInt(16) - 10);
            int hx = Mth.floor(x);
            int hz = Mth.floor(z);
            int ground = this.mob.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, hx, hz);
            y = Math.max(y, (double)ground + 4.0);
            y = Mth.clamp(y, (double)(this.mob.level().getMinBuildHeight() + 3), (double)(this.mob.level().getMaxBuildHeight() - 3));
            Vec3 desired = new Vec3(x, y, z);
            desired = this.mob.preferOpenAirPosition(desired, null);
            if (this.mob.isInsideSolidSpace()) {
               desired = this.mob.escapeSolidSpace(null, desired);
            }

            this.mob.moveControl.setWantedPosition(desired.x, desired.y, desired.z, this.speed);
         }
      }
   }

   private static final class SkycallerOrbitGoal extends Goal {
      private final SkycallerEntity mob;
      private static final double ORBIT_RADIUS = 11.5;
      private static final double ORBIT_ANGULAR_SPEED = 0.095;
      private static final double PREFERRED_HEIGHT = 5.25;
      private static final double HEIGHT_STEP = 1.6;
      private double angle;
      private int orbitDir = 1;
      private int verticalDir = 1;
      private double orbitRadiusOffset = 0.0;
      private float bobPhase = 0.0F;
      private int retuneTicks = 0;

      SkycallerOrbitGoal(SkycallerEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity t = this.mob.getTarget();
         return t != null && t.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity t = this.mob.getTarget();
         return t != null && t.isAlive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.angle = this.mob.getRandom().nextDouble() * (Math.PI * 2);
         this.orbitDir = this.mob.getRandom().nextBoolean() ? 1 : -1;
         this.verticalDir = this.mob.getRandom().nextBoolean() ? 1 : -1;
         this.orbitRadiusOffset = 0.0;
         this.bobPhase = this.mob.getRandom().nextFloat() * (float) (Math.PI * 2);
         this.retuneTicks = 0;
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (--this.retuneTicks <= 0) {
               this.retuneTicks = 18 + this.mob.getRandom().nextInt(20);
               if (this.mob.getRandom().nextFloat() < 0.16F) {
                  this.orbitDir *= -1;
               }

               if (this.mob.getRandom().nextFloat() < 0.2F) {
                  this.verticalDir *= -1;
               }

               this.orbitRadiusOffset = (this.mob.getRandom().nextDouble() * 2.0 - 1.0) * 1.35;
            }

            this.angle = this.angle + 0.095 * (double)this.orbitDir;
            double bob = Math.sin((double)this.mob.tickCount * 0.13 + (double)this.bobPhase) * 0.85 * (double)this.verticalDir;
            double radius = 11.5 + this.orbitRadiusOffset;
            double desiredX = target.getX() + Math.cos(this.angle) * radius;
            double desiredZ = target.getZ() + Math.sin(this.angle) * radius;
            double desiredY = target.getY() + 5.25 + Math.min(4.0, (double)target.getBbHeight() * 0.45) + bob;
            desiredY = Mth.clamp(desiredY, (double)(this.mob.level().getMinBuildHeight() + 3), (double)(this.mob.level().getMaxBuildHeight() - 3));
            Vec3 desired = new Vec3(desiredX, desiredY, desiredZ);
            desired = this.mob.preferOpenAirPosition(desired, target);
            if (this.mob.isInsideSolidSpace()) {
               desired = this.mob.escapeSolidSpace(target, desired);
            }

            this.mob.moveControl.setWantedPosition(desired.x, desired.y, desired.z, 1.0);
         }
      }
   }
}
