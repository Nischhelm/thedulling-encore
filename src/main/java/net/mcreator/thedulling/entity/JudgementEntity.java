package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.VfxWaveManager;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.JudgementEntityDiesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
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

public class JudgementEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(JudgementEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(JudgementEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(JudgementEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private static final int NORMAL_NEBULA_CHARGE_COOLDOWN_TICKS = 80;
   private static final int ENRAGED_NEBULA_CHARGE_COOLDOWN_TICKS = 40;
   private static final int DULLSHOT_COOLDOWN_TICKS = 10;
   private static final double SHOT_MAX_RANGE = 32.0;
   private static final double NEBULA_MAX_RANGE = 40.0;
   private static final double COMBAT_RANGE_MIN = 10.0;
   private static final double COMBAT_RANGE_MAX = 14.0;
   private static final double COMBAT_ALT_MIN = 3.0;
   private static final double COMBAT_ALT_MAX = 6.0;
   private static final double ORBIT_SWAY = 4.0;
   private static final double HOVER_ALT_MIN = 4.0;
   private static final double HOVER_ALT_MAX = 6.0;
   private static final double IDLE_WANDER_RADIUS = 12.0;
   int nebulaCd = 0;
   int shotCd = 0;

   public JudgementEntity(SpawnEntity packet, Level world) {
      this((EntityType<JudgementEntity>)ThedullingModEntities.JUDGEMENT.get(), world);
   }

   public JudgementEntity(EntityType<JudgementEntity> type, Level world) {
      super(type, world);
      this.xpReward = 50;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new FlyingMoveControl(this, 10, true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "judgementfinal");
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
      this.goalSelector.addGoal(0, new JudgementEntity.JudgementAttackGoal());
      this.targetSelector
         .addGoal(
            1,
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
      this.goalSelector.addGoal(2, new JudgementEntity.HoverWanderGoal());
      this.targetSelector.addGoal(8, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(10, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullmoan"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullcrumble"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void die(DamageSource source) {
      super.die(source);
      JudgementEntityDiesProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ());
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      this.setNoGravity(true);
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.5F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.JUDGEMENT.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.4);
      builder = builder.add(Attributes.MAX_HEALTH, 60.0);
      builder = builder.add(Attributes.ARMOR, 7.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
      return builder.add(Attributes.FLYING_SPEED, 0.4);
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

   private int currentNebulaCooldown() {
      return EnragementManager.isEnraged(this) ? 40 : 80;
   }

   private DullshotEntity.DullshotVariant currentDullshotVariant() {
      return EnragementManager.isEnraged(this) ? DullshotEntity.DullshotVariant.FIRE : DullshotEntity.DullshotVariant.NORMAL;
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

   private void shootNebulaChargeAt(LivingEntity target) {
      if (this.level() instanceof ServerLevel serverLevel) {
         EntityType<? extends Projectile> type = (EntityType<? extends Projectile>)ThedullingModEntities.NEBULA_CHARGE.get();
         Projectile projectile = (Projectile)type.create(serverLevel);
         if (projectile != null) {
            Vec3 eye = this.getEyePosition();
            Vec3 muzzle = eye.add(this.getLookAngle().scale(0.8));
            projectile.moveTo(muzzle.x, muzzle.y - 0.1, muzzle.z, this.getYRot(), this.getXRot());
            projectile.setOwner(this);
            double dx = target.getX() - muzzle.x;
            double dy = target.getEyeY() - muzzle.y;
            double dz = target.getZ() - muzzle.z;
            double speed = 0.55;
            Vec3 velocity = new Vec3(dx, dy, dz).normalize().scale(speed);
            projectile.setDeltaMovement(velocity);
            serverLevel.addFreshEntity(projectile);
            VfxWaveManager.startAirWave(serverLevel, muzzle, 16.0, 45);
            serverLevel.playSound(
               null,
               muzzle.x,
               muzzle.y,
               muzzle.z,
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:laserpew")),
               SoundSource.HOSTILE,
               1.0F,
               0.7F
            );
            this.entityData.set(SHOOT, true);
         }
      }
   }

   private void shootDullshotAt(LivingEntity target) {
      if (!this.level().isClientSide) {
         EntityType<? extends Projectile> type = (EntityType<? extends Projectile>)ThedullingModEntities.DULLSHOT.get();
         Projectile projectile = (Projectile)type.create(this.level());
         if (projectile != null) {
            if (projectile instanceof DullshotEntity dullshot) {
               dullshot.setVariant(this.currentDullshotVariant());
            }

            Vec3 eye = this.getEyePosition();
            projectile.moveTo(eye.x, eye.y - 0.1, eye.z, this.getYRot(), this.getXRot());
            double dx = target.getX() - eye.x;
            double dy = target.getEyeY() - eye.y;
            double dz = target.getZ() - eye.z;
            double speed = 0.45;
            Vec3 velocity = new Vec3(dx, dy, dz).normalize().scale(speed);
            projectile.setOwner(this);
            projectile.setDeltaMovement(velocity);
            this.level().addFreshEntity(projectile);
            this.entityData.set(SHOOT, true);
         }
      }
   }

   private int sampleFloorY(int x, int startY, int z) {
      int minY = this.level().getMinBuildHeight();
      MutableBlockPos pos = new MutableBlockPos(x, Math.max(startY, minY + 1), z);

      while (pos.getY() > minY) {
         if (!this.level().getBlockState(pos).isAir()) {
            return pos.getY();
         }

         pos.move(0, -1, 0);
      }

      return minY;
   }

   private int sampleCeilingY(int x, int startY, int z) {
      int maxY = this.level().getMaxBuildHeight() - 1;
      MutableBlockPos pos = new MutableBlockPos(x, Math.min(startY, maxY - 1), z);

      while (pos.getY() < maxY) {
         if (!this.level().getBlockState(pos).isAir()) {
            return pos.getY();
         }

         pos.move(0, 1, 0);
      }

      return maxY;
   }

   private double clampIntoAirBand(double desiredY, int x, int z, int aroundY, double floorClear, double ceilClear) {
      int floor = this.sampleFloorY(x, aroundY, z);
      int ceil = this.sampleCeilingY(x, aroundY, z);
      double minY = Math.max((double)(this.level().getMinBuildHeight() + 2), (double)floor + floorClear);
      double maxY = Math.min((double)(this.level().getMaxBuildHeight() - 2), (double)ceil - ceilClear);
      return maxY <= minY ? minY : Mth.clamp(desiredY, minY, maxY);
   }

   private void softenLookAt(Entity entity) {
      this.getLookControl().setLookAt(entity, 20.0F, 20.0F);
   }

   private class HoverWanderGoal extends Goal {
      private BlockPos targetPos;

      HoverWanderGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         return JudgementEntity.this.getTarget() == null;
      }

      public boolean canContinueToUse() {
         return JudgementEntity.this.getTarget() == null;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.pickNewHoverPos();
      }

      public void tick() {
         if (this.targetPos == null || JudgementEntity.this.getNavigation().isDone() || JudgementEntity.this.random.nextInt(40) == 0) {
            this.pickNewHoverPos();
         }

         if (this.targetPos != null) {
            JudgementEntity.this.getNavigation()
               .moveTo((double)this.targetPos.getX() + 0.5, (double)this.targetPos.getY() + 0.2, (double)this.targetPos.getZ() + 0.5, 1.0);
         }
      }

      private void pickNewHoverPos() {
         RandomSource rng = JudgementEntity.this.getRandom();
         double angle = rng.nextDouble() * Math.PI * 2.0;
         double radius = 4.0 + rng.nextDouble() * 12.0;
         int targetX = (int)Math.round(JudgementEntity.this.getX() + Math.cos(angle) * radius);
         int targetZ = (int)Math.round(JudgementEntity.this.getZ() + Math.sin(angle) * radius);
         int aroundY = Mth.floor(JudgementEntity.this.getY());
         double desiredY = (double)JudgementEntity.this.sampleFloorY(targetX, aroundY, targetZ) + 4.0 + rng.nextDouble() * 2.0;
         double clampedY = JudgementEntity.this.clampIntoAirBand(desiredY, targetX, targetZ, aroundY, 2.0, 2.0);
         int minY = JudgementEntity.this.level().getMinBuildHeight();
         int maxY = JudgementEntity.this.level().getMaxBuildHeight() - 1;
         int targetY = Mth.clamp((int)Math.round(clampedY), minY + 2, maxY - 2);
         this.targetPos = new BlockPos(targetX, targetY, targetZ);
      }
   }

   private class JudgementAttackGoal extends Goal {
      JudgementAttackGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET, Flag.JUMP));
      }

      public boolean canUse() {
         LivingEntity target = JudgementEntity.this.getTarget();
         return target != null && target.isAlive() && JudgementEntity.isNonDull(target);
      }

      public boolean canContinueToUse() {
         LivingEntity target = JudgementEntity.this.getTarget();
         return target != null && target.isAlive() && JudgementEntity.isNonDull(target);
      }

      public boolean isInterruptable() {
         return false;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         int currentNebulaCooldown = JudgementEntity.this.currentNebulaCooldown();
         if (EnragementManager.isEnraged(JudgementEntity.this) && JudgementEntity.this.nebulaCd > currentNebulaCooldown) {
            JudgementEntity.this.nebulaCd = currentNebulaCooldown;
         }

         if (JudgementEntity.this.nebulaCd > 0) {
            JudgementEntity.this.nebulaCd--;
         }

         if (JudgementEntity.this.shotCd > 0) {
            JudgementEntity.this.shotCd--;
         }

         LivingEntity target = JudgementEntity.this.getTarget();
         if (target != null && target.isAlive()) {
            JudgementEntity.this.softenLookAt(target);
            double dist = (double)JudgementEntity.this.distanceTo(target);
            Vec3 selfPos = JudgementEntity.this.position();
            Vec3 targetPos = target.position();
            Vec3 horizontalFromTarget = new Vec3(selfPos.x - targetPos.x, 0.0, selfPos.z - targetPos.z);
            if (horizontalFromTarget.lengthSqr() < 1.0E-4) {
               double angle = (double)(JudgementEntity.this.tickCount + JudgementEntity.this.getId() * 31) * 0.23;
               horizontalFromTarget = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            }

            Vec3 radialDir = horizontalFromTarget.normalize();
            Vec3 tangentDir = new Vec3(-radialDir.z, 0.0, radialDir.x);
            double desiredRange = 12.0;
            double orbitPhase = (double)(JudgementEntity.this.tickCount + JudgementEntity.this.getId() * 13) * 0.08;
            double tangentOffset = Math.sin(orbitPhase) * 4.0;
            Vec3 desiredOffset = radialDir.scale(desiredRange).add(tangentDir.scale(tangentOffset));
            double desiredY = target.getY() + 3.0 + JudgementEntity.this.getRandom().nextDouble() * 3.0;
            int targetX = Mth.floor(targetPos.x + desiredOffset.x);
            int targetZ = Mth.floor(targetPos.z + desiredOffset.z);
            int aroundY = Mth.floor(JudgementEntity.this.getY());
            double clampedY = JudgementEntity.this.clampIntoAirBand(desiredY, targetX, targetZ, aroundY, 2.5, 1.8);
            Vec3 moveTo = new Vec3(targetPos.x + desiredOffset.x, clampedY, targetPos.z + desiredOffset.z);
            double moveSpeed = dist < 10.0 ? 1.25 : (dist > 14.0 ? 1.15 : 0.95);
            JudgementEntity.this.getNavigation().moveTo(moveTo.x, moveTo.y, moveTo.z, moveSpeed);
            if (dist <= 40.0 && JudgementEntity.this.nebulaCd == 0) {
               JudgementEntity.this.shootNebulaChargeAt(target);
               JudgementEntity.this.nebulaCd = JudgementEntity.this.currentNebulaCooldown();
            }

            if (dist <= 32.0 && JudgementEntity.this.hasLineOfSight(target) && JudgementEntity.this.shotCd == 0) {
               JudgementEntity.this.shootDullshotAt(target);
               JudgementEntity.this.shotCd = 10;
            }
         }
      }

      public void stop() {
         JudgementEntity.this.getNavigation().stop();
      }
   }
}
