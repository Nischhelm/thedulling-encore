package net.mcreator.thedulling.entity;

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
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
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

public class ColossusEyeEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ColossusEyeEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ColossusEyeEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ColossusEyeEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int ACQUIRE_GRACE_TICKS = 20;
   private static final int BEAM_WINDUP_TICKS = 10;
   private static final int BEAM_DURATION_TICKS = 80;
   private static final int POST_DETONATE_TICKS = 10;
   private static final float BEAM_RANGE = 64.0F;
   private static final float BEAM_EXPLOSION_POWER = 5.0F;
   private static final float MAX_YAW_PER_TICK = 6.0F;
   private static final float MAX_PITCH_PER_TICK = 4.0F;
   private LivingEntity target;
   private boolean acquiredOnSpawn = false;
   private boolean beamStarted = false;
   private int despawnAtTick = -1;
   String prevAnim = "empty";

   public ColossusEyeEntity(SpawnEntity packet, Level world) {
      this((EntityType<ColossusEyeEntity>)ThedullingModEntities.COLOSSUS_EYE.get(), world);
   }

   public ColossusEyeEntity(EntityType<ColossusEyeEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(true);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
      this.moveControl = new FlyingMoveControl(this, 10, true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "colossuseye");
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

   protected PathNavigation createNavigation(Level world) {
      return new FlyingPathNavigation(this, world);
   }

   protected void registerGoals() {
      super.registerGoals();
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean isInvulnerableTo(DamageSource source) {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   protected void doPush(Entity entityIn) {
   }

   public void push(double x, double y, double z) {
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.amethyst_cluster.break"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.amethyst_cluster.break"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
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
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   private static boolean hasDullAttribute(LivingEntity e) {
      Attribute dull = (Attribute)ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dull"));
      return dull == null ? false : e.getAttributes().hasAttribute(dull);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      this.setDeltaMovement(0.0, 0.0, 0.0);
      if (!this.level().isClientSide) {
         if (this.tickCount == 1) {
            this.target = this.findInitialTarget();
            this.acquiredOnSpawn = this.target != null;
            if (!this.acquiredOnSpawn) {
               this.despawnAtTick = this.tickCount + 20;
            }
         }

         if (!this.acquiredOnSpawn) {
            if (this.despawnAtTick > 0 && this.tickCount >= this.despawnAtTick) {
               this.discard();
            }
         } else if (this.target != null && this.target.isAlive() && this.target.level() == this.level()) {
            this.rotateTowardsTargetSmooth(this.target);
            if (!this.beamStarted && this.tickCount >= 11) {
               this.startBeam();
               this.beamStarted = true;
               this.despawnAtTick = this.tickCount + 80 + 10;
            }

            if (this.beamStarted && this.despawnAtTick > 0 && this.tickCount >= this.despawnAtTick) {
               this.discard();
            }
         } else {
            this.discard();
         }
      }
   }

   public static void init() {
   }

   private LivingEntity findInitialTarget() {
      double r = this.getAttributeValue(Attributes.FOLLOW_RANGE);
      if (r <= 0.0) {
         r = 16.0;
      }

      AABB box = this.getBoundingBox().inflate(r);
      LivingEntity best = null;
      double bestD2 = Double.MAX_VALUE;

      for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box, ent -> ent.isAlive() && ent != this)) {
         if (!hasDullAttribute(e)) {
            if (e instanceof Player) {
               Player p = (Player)e;
               if (p.isSpectator() || p.getAbilities().invulnerable) {
                  continue;
               }
            }

            double d2 = this.distanceToSqr(e);
            if (d2 < bestD2) {
               bestD2 = d2;
               best = e;
            }
         }
      }

      return best;
   }

   private void rotateTowardsTargetSmooth(LivingEntity t) {
      Vec3 from = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
      Vec3 to = t.getBoundingBox().getCenter();
      Vec3 d = to.subtract(from);
      double dx = d.x;
      double dy = d.y;
      double dz = d.z;
      float desiredYaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
      float desiredPitch = (float)(-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0 / Math.PI)));
      float newYaw = approachAngle(this.getYRot(), desiredYaw, 6.0F);
      float newPitch = approachAngle(this.getXRot(), desiredPitch, 4.0F);
      this.setYRot(newYaw);
      this.yRotO = newYaw;
      this.yBodyRot = newYaw;
      this.yBodyRotO = newYaw;
      this.yHeadRot = newYaw;
      this.yHeadRotO = newYaw;
      this.setXRot(Mth.clamp(newPitch, -80.0F, 80.0F));
      this.xRotO = this.getXRot();
   }

   private static float approachAngle(float current, float target, float maxStep) {
      float delta = Mth.wrapDegrees(target - current);
      float step = Mth.clamp(delta, -maxStep, maxStep);
      return current + step;
   }

   private void startBeam() {
      if (this.level() instanceof ServerLevel sl) {
         TestBeamEntity beam = new TestBeamEntity((EntityType<?>)ThedullingModEntities.TEST_BEAM.get(), sl);
         beam.init(this, 4, 64.0F);
         beam.setOriginOffset(0.0, 0.1125, 0.0);
         beam.setExplosionPower(5.0F);
         sl.addFreshEntity(beam);
      }
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 10.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      return builder.add(Attributes.FLYING_SPEED, 0.0);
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
      if (this.deathTime == 10) {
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
