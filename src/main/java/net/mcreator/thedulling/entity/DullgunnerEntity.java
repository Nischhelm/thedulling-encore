package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.FollowYourLeaderGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.procedures.DullgunnerOnInitialEntitySpawnProcedure;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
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

public class DullgunnerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DullgunnerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DullgunnerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DullgunnerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> GUNNER_VARIANT = SynchedEntityData.defineId(DullgunnerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> PROC_TRIGGER = SynchedEntityData.defineId(DullgunnerEntity.class, EntityDataSerializers.INT);
   private static final String NBT_GUNNER_VARIANT = "DullgunnerVariant";
   private static final UUID ENRAGED_ARMOR_UUID = UUID.fromString("b9cece4c-3f9d-4078-a813-402141f1a53b");
   private static final double ENRAGED_ARMOR_BONUS = 6.0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public boolean CanUsePortals = true;
   public boolean PortalEscapist = false;
   public boolean PortalCrowd = true;
   public boolean PortalBum = false;
   private int shootCooldownTicks = 0;
   private int preShotTicks = 0;
   private int reloadLockTicks = 0;
   private int lastProcTriggerSeen = 0;
   public double gunnerFormationCoordinationRadius = 16.0;
   public double gunnerFormationPreferredRadius = 7.0;
   public double gunnerFormationPadding = 0.65;
   public double gunnerFormationArrivalDistance = 2.75;
   public double gunnerFormationPathRefreshDistance = 3.0;
   public double gunnerFormationSlotTolerance = 3.25;
   public double gunnerFormationBowDegrees = 150.0;
   public int gunnerFormationRepathTicks = 12;
   private UUID gunnerFormationTargetUuid = null;
   private long gunnerFormationJoinTick = Long.MAX_VALUE;
   private int gunnerFormationOffset = Integer.MIN_VALUE;
   String prevAnim = "empty";

   public DullgunnerEntity(SpawnEntity packet, Level world) {
      this((EntityType<DullgunnerEntity>)ThedullingModEntities.DULLGUNNER.get(), world);
   }

   public DullgunnerEntity(EntityType<DullgunnerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 24;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "perspicacian1");
      this.entityData.define(PROC_TRIGGER, 0);
      this.entityData.define(GUNNER_VARIANT, DullgunnerEntity.DullgunnerVariant.DEFAULT.id());
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public DullgunnerEntity.DullgunnerVariant getGunnerVariant() {
      return DullgunnerEntity.DullgunnerVariant.byId((String)this.entityData.get(GUNNER_VARIANT));
   }

   public void setGunnerVariant(DullgunnerEntity.DullgunnerVariant variant) {
      if (variant == null) {
         variant = DullgunnerEntity.DullgunnerVariant.DEFAULT;
      }

      this.entityData.set(GUNNER_VARIANT, variant.id());
      this.setTexture(variant.texture());
   }

   public DullshotEntity.DullshotVariant getDullshotVariantToFire() {
      return this.getGunnerVariant().dullshotVariant();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new DullgunnerEntity.DullgunnerRangedGoal(this, 1.15, 6.0, 18.0));
      this.goalSelector.addGoal(2, new FollowYourLeaderGoal(this, 1.05));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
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
      this.targetSelector
         .addGoal(
            2,
            new HurtByTargetGoal(this) {
               private boolean isDullAlly(LivingEntity entity) {
                  if (entity == null) {
                     return false;
                  } else {
                     if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
                        return true;
                     }

                     return entity.getAttributes() != null
                           && ThedullingModAttributes.DULL != null
                           && ThedullingModAttributes.DULL.get() != null
                           && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
                        : false;
                  }
               }

               public boolean canUse() {
                  if (!super.canUse()) {
                     return false;
                  } else {
                     LivingEntity attacker = this.mob.getLastHurtByMob();
                     if (attacker != null && this.isDullAlly(attacker)) {
                        this.mob.setLastHurtByMob(null);
                        this.mob.setTarget(null);
                        return false;
                     } else {
                        return true;
                     }
                  }
               }

               public void start() {
                  LivingEntity attacker = this.mob.getLastHurtByMob();
                  if (attacker != null && this.isDullAlly(attacker)) {
                     this.mob.setLastHurtByMob(null);
                     this.mob.setTarget(null);
                  } else {
                     super.start();
                     this.alertOthers();
                  }
               }
            }
         );
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrowl"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource damageSource) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public SpawnGroupData finalizeSpawn(
      ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData livingdata, @Nullable CompoundTag tag
   ) {
      SpawnGroupData retval = super.finalizeSpawn(world, difficulty, reason, livingdata, tag);
      this.setGunnerVariant(DullgunnerEntity.DullgunnerVariant.pickSpawnVariant(world.getRandom()));
      return retval;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putString("DullgunnerVariant", this.getGunnerVariant().id());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("DullgunnerVariant")) {
         this.setGunnerVariant(DullgunnerEntity.DullgunnerVariant.byId(compound.getString("DullgunnerVariant")));
      } else if (compound.contains("Texture")) {
         this.setGunnerVariant(DullgunnerEntity.DullgunnerVariant.byTexture(compound.getString("Texture")));
      } else {
         this.setGunnerVariant(DullgunnerEntity.DullgunnerVariant.DEFAULT);
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (this.level().isClientSide) {
         int trigger = (Integer)this.entityData.get(PROC_TRIGGER);
         if (trigger != this.lastProcTriggerSeen) {
            this.lastProcTriggerSeen = trigger;
            DullgunnerOnInitialEntitySpawnProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this);
         }
      } else {
         this.tickEnragedArmor();
      }
   }

   private void tickEnragedArmor() {
      AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
      if (armor != null) {
         boolean enraged = EnragementManager.isEnraged(this);
         boolean hasModifier = armor.getModifier(ENRAGED_ARMOR_UUID) != null;
         if (enraged && !hasModifier) {
            armor.addTransientModifier(new AttributeModifier(ENRAGED_ARMOR_UUID, "Dullgunner enraged armor", 6.0, Operation.ADDITION));
         } else if (!enraged && hasModifier) {
            armor.removeModifier(ENRAGED_ARMOR_UUID);
         }
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.DULLGUNNER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 3.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      double dx = this.getX() - this.xOld;
      double dz = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(dx * dx + dz * dz);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 20L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("shoot"));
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

   private boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
            return true;
         }

         if (entity.getTags().contains("dull")) {
            return true;
         } else {
            return entity.getAttributes() != null
                  && ThedullingModAttributes.DULL != null
                  && ThedullingModAttributes.DULL.get() != null
                  && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
               : false;
         }
      }
   }

   private boolean hasClearDullgunnerLineOfFire(LivingEntity target) {
      if (target != null && target.isAlive()) {
         Vec3 start = new Vec3(this.getX(), this.getEyeY() - 0.1, this.getZ());
         Vec3 end = new Vec3(target.getX(), target.getEyeY() - 0.1, target.getZ());
         if (start.distanceToSqr(end) < 1.0E-6) {
            return true;
         } else {
            double corridorRadius = Math.max(0.35, (double)this.getBbWidth() * 0.55);
            double corridorRadiusSqr = corridorRadius * corridorRadius;
            AABB box = new AABB(start, end).inflate(corridorRadius);
            List<LivingEntity> possibleBlockers = this.level()
               .getEntitiesOfClass(
                  LivingEntity.class,
                  box,
                  entity -> entity != this
                        && entity != target
                        && entity.isAlive()
                        && this.isDullAlly(entity)
                        && distanceToSegmentSqr(entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0), start, end) <= corridorRadiusSqr
                        && start.distanceToSqr(entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0)) < start.distanceToSqr(end)
               );
            return possibleBlockers.isEmpty();
         }
      } else {
         return false;
      }
   }

   private static double distanceToSegmentSqr(Vec3 point, Vec3 a, Vec3 b) {
      Vec3 ab = b.subtract(a);
      double abLenSqr = ab.lengthSqr();
      if (abLenSqr < 1.0E-6) {
         return point.distanceToSqr(a);
      } else {
         double t = point.subtract(a).dot(ab) / abLenSqr;
         t = Math.max(0.0, Math.min(1.0, t));
         Vec3 closest = a.add(ab.scale(t));
         return point.distanceToSqr(closest);
      }
   }

   private void updateDullgunnerFormationJoin(LivingEntity target, double joinDistance) {
      if (target != null && target.isAlive()) {
         UUID targetId = target.getUUID();
         if (!targetId.equals(this.gunnerFormationTargetUuid)) {
            this.gunnerFormationTargetUuid = targetId;
            this.gunnerFormationJoinTick = Long.MAX_VALUE;
            this.gunnerFormationOffset = Integer.MIN_VALUE;
         }

         double joinDistanceSqr = joinDistance * joinDistance;
         if (this.gunnerFormationJoinTick == Long.MAX_VALUE && this.distanceToSqr(target) <= joinDistanceSqr) {
            this.gunnerFormationJoinTick = this.level().getGameTime();
         }
      }
   }

   private long getDullgunnerFormationJoinTick(LivingEntity target) {
      if (target != null && target.isAlive()) {
         return !target.getUUID().equals(this.gunnerFormationTargetUuid) ? Long.MAX_VALUE : this.gunnerFormationJoinTick;
      } else {
         return Long.MAX_VALUE;
      }
   }

   private void clearDullgunnerFormationMemory() {
      this.gunnerFormationTargetUuid = null;
      this.gunnerFormationJoinTick = Long.MAX_VALUE;
      this.gunnerFormationOffset = Integer.MIN_VALUE;
   }

   private void startPreShot() {
      this.preShotTicks = 10;
      this.swing(InteractionHand.MAIN_HAND, true);
   }

   private void spawnDullshotMuzzleParticles(double dx, double dy, double dz) {
      if (this.level() instanceof ServerLevel serverLevel) {
         double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
         if (!(len < 1.0E-4)) {
            double nx = dx / len;
            double ny = dy / len;
            double nz = dz / len;
            double px = this.getX() + nx * 0.85;
            double py = this.getEyeY() - 0.1 + ny * 0.25;
            double pz = this.getZ() + nz * 0.85;
            serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(), px, py, pz, 1, 0.12, 0.12, 0.12, 0.015);
         }
      }
   }

   private void fireDullshotSpread(LivingEntity target) {
      if (!this.level().isClientSide) {
         double sx = this.getX();
         double sy = this.getEyeY() - 0.1;
         double sz = this.getZ();
         double tx = target.getX();
         double ty = target.getEyeY() - 0.1;
         double tz = target.getZ();
         double dx = tx - sx;
         double dy = ty - sy;
         double dz = tz - sz;
         this.spawnDullshotMuzzleParticles(dx, dy, dz);
         float velocity = 1.6F;
         float inaccuracy = 2.0F;
         boolean enraged = EnragementManager.isEnraged(this);
         double[] spreadDeg = enraged ? new double[]{-20.0, -10.0, 0.0, 10.0, 20.0} : new double[]{-6.0, 0.0, 6.0};
         DullshotEntity.DullshotVariant shotVariant = this.getDullshotVariantToFire();

         for (double deg : spreadDeg) {
            Entity entity = ((EntityType)ThedullingModEntities.DULLSHOT.get()).create(this.level());
            if (entity instanceof DullshotEntity) {
               DullshotEntity dullshot = (DullshotEntity)entity;
               dullshot.setVariant(shotVariant);
               dullshot.setOwner(this);
               dullshot.setPos(sx, sy, sz);
               if (shotVariant == DullshotEntity.DullshotVariant.ROCK) {
                  dullshot.setBaseDamage(dullshot.getBaseDamage() * 1.5);
               }

               double rad = Math.toRadians(deg);
               double cos = Math.cos(rad);
               double sin = Math.sin(rad);
               double rdx = dx * cos - dz * sin;
               double rdz = dx * sin + dz * cos;
               dullshot.shoot(rdx, dy, rdz, velocity, inaccuracy);
               this.level().addFreshEntity(dullshot);
            }
         }

         this.level().playSound(null, this.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, enraged ? 2.4F : 2.0F, enraged ? 0.88F : 1.0F);
         this.entityData.set(PROC_TRIGGER, (Integer)this.entityData.get(PROC_TRIGGER) + 1);
         this.reloadLockTicks = 12;
         this.shootCooldownTicks = 40 + this.getRandom().nextInt(21);
      }
   }

   private static class DullgunnerRangedGoal extends Goal {
      private final DullgunnerEntity mob;
      private final double speed;
      private final double minDist;
      private final double maxDist;
      private final double minDistSq;
      private final double maxDistSq;
      private int recalcPathDelay = 0;
      private int blockedPreShotTicks = 0;
      private Vec3 lastFormationMovePos = null;

      DullgunnerRangedGoal(DullgunnerEntity mob, double speed, double minDist, double maxDist) {
         this.mob = mob;
         this.speed = speed;
         this.minDist = minDist;
         this.maxDist = maxDist;
         this.minDistSq = minDist * minDist;
         this.maxDistSq = maxDist * maxDist;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         return this.canUse();
      }

      public void start() {
         this.recalcPathDelay = 0;
         this.blockedPreShotTicks = 0;
         this.lastFormationMovePos = null;
      }

      public void stop() {
         this.mob.getNavigation().stop();
         this.mob.preShotTicks = 0;
         this.blockedPreShotTicks = 0;
         this.lastFormationMovePos = null;
         this.mob.clearDullgunnerFormationMemory();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.mob.shootCooldownTicks > 0) {
               this.mob.shootCooldownTicks--;
            }

            if (this.mob.reloadLockTicks > 0) {
               this.mob.reloadLockTicks--;
            }

            this.mob.updateDullgunnerFormationJoin(target, this.maxDist + 4.0);
            double distSq = this.mob.distanceToSqr(target);
            boolean usableShot = this.hasUsableShot(target, distSq);
            if (this.tickShooting(target, usableShot)) {
               this.mob.getNavigation().stop();
            } else if (usableShot) {
               this.mob.getNavigation().stop();
               this.recalcPathDelay = 0;
            } else if (distSq > this.maxDistSq) {
               this.mob.preShotTicks = 0;
               DullgunnerEntity.DullgunnerRangedGoal.FormationSlot slot = this.computeFormationSlot(target);
               if (slot != null) {
                  this.moveToward(slot.position);
               } else if (this.recalcPathDelay-- <= 0) {
                  this.recalcPathDelay = 10;
                  this.mob.getNavigation().moveTo(target, this.speed);
               }
            } else if (distSq < this.minDistSq) {
               this.mob.preShotTicks = 0;
               if (this.recalcPathDelay-- <= 0) {
                  this.recalcPathDelay = 10;
                  Vec3 away = DefaultRandomPos.getPosAway(this.mob, 16, 7, target.position());
                  if (away != null) {
                     this.mob.getNavigation().moveTo(away.x, away.y, away.z, this.speed);
                  } else {
                     double ax = this.mob.getX() - (target.getX() - this.mob.getX());
                     double az = this.mob.getZ() - (target.getZ() - this.mob.getZ());
                     this.mob.getNavigation().moveTo(ax, this.mob.getY(), az, this.speed);
                  }
               }
            } else {
               DullgunnerEntity.DullgunnerRangedGoal.FormationSlot slot = this.computeFormationSlot(target);
               if (slot == null) {
                  this.fallbackSpacing(target);
               } else {
                  double tolerance = Math.max(0.5, this.mob.gunnerFormationSlotTolerance);
                  double toleranceSqr = tolerance * tolerance;
                  if (this.mob.position().distanceToSqr(slot.position) > toleranceSqr) {
                     this.moveToward(slot.position);
                  } else {
                     this.mob.getNavigation().stop();
                     this.recalcPathDelay = 0;
                  }
               }
            }
         }
      }

      private boolean hasUsableShot(LivingEntity target, double distSq) {
         double looseMin = Math.max(1.0, this.minDist - 2.0);
         double looseMax = this.maxDist + 4.0;
         if (distSq < looseMin * looseMin) {
            return false;
         } else {
            return distSq > looseMax * looseMax ? false : this.mob.hasLineOfSight(target) && this.mob.hasClearDullgunnerLineOfFire(target);
         }
      }

      private boolean tickShooting(LivingEntity target, boolean usableShot) {
         if (this.mob.preShotTicks > 0) {
            if (usableShot) {
               this.blockedPreShotTicks = 0;
               this.mob.preShotTicks--;
               if (this.mob.preShotTicks == 0) {
                  this.mob.fireDullshotSpread(target);
               }

               return true;
            } else {
               this.blockedPreShotTicks++;
               if (this.blockedPreShotTicks > 6) {
                  this.mob.preShotTicks = 0;
                  this.blockedPreShotTicks = 0;
               }

               return false;
            }
         } else {
            this.blockedPreShotTicks = 0;
            if (usableShot && this.mob.shootCooldownTicks == 0 && this.mob.reloadLockTicks == 0) {
               this.mob.startPreShot();
               return true;
            } else {
               return false;
            }
         }
      }

      private void fallbackSpacing(LivingEntity target) {
         double distSq = this.mob.distanceToSqr(target);
         if (distSq > this.maxDistSq) {
            this.mob.preShotTicks = 0;
            if (this.recalcPathDelay-- <= 0) {
               this.recalcPathDelay = 10;
               this.mob.getNavigation().moveTo(target, this.speed);
            }
         } else if (distSq < this.minDistSq) {
            this.mob.preShotTicks = 0;
            if (this.recalcPathDelay-- <= 0) {
               this.recalcPathDelay = 10;
               Vec3 away = DefaultRandomPos.getPosAway(this.mob, 16, 7, target.position());
               if (away != null) {
                  this.mob.getNavigation().moveTo(away.x, away.y, away.z, this.speed);
               }
            }
         } else {
            this.mob.getNavigation().stop();
            this.recalcPathDelay = 0;
         }
      }

      private void moveToward(Vec3 wanted) {
         if (wanted != null) {
            if (this.shouldRefreshPath(wanted)) {
               this.recalcPathDelay = Math.max(1, this.mob.gunnerFormationRepathTicks);
               this.lastFormationMovePos = wanted;
               this.mob.getNavigation().moveTo(wanted.x, wanted.y, wanted.z, this.speed);
            } else if (this.recalcPathDelay > 0) {
               this.recalcPathDelay--;
            }
         }
      }

      private boolean shouldRefreshPath(Vec3 wanted) {
         if (this.recalcPathDelay <= 0) {
            return true;
         } else if (this.lastFormationMovePos == null) {
            return true;
         } else {
            double refreshDist = Math.max(1.0, this.mob.gunnerFormationPathRefreshDistance);
            return this.lastFormationMovePos.distanceToSqr(wanted) > refreshDist * refreshDist;
         }
      }

      private DullgunnerEntity.DullgunnerRangedGoal.FormationSlot computeFormationSlot(LivingEntity target) {
         if (target != null && target.isAlive()) {
            double searchRadius = Math.max(this.mob.gunnerFormationCoordinationRadius, (double)this.mob.distanceTo(target) + 8.0);
            double searchRadiusSqr = searchRadius * searchRadius;
            AABB box = target.getBoundingBox().inflate(searchRadius);
            List<DullgunnerEntity> group = new ArrayList<>(
               this.mob
                  .level()
                  .getEntitiesOfClass(
                     DullgunnerEntity.class,
                     box,
                     gunnerx -> gunnerx != null
                           && gunnerx.isAlive()
                           && !gunnerx.isRemoved()
                           && gunnerx.getTarget() == target
                           && gunnerx.distanceToSqr(target) <= searchRadiusSqr
                  )
            );
            if (!group.contains(this.mob)) {
               group.add(this.mob);
            }

            if (group.isEmpty()) {
               return null;
            } else {
               for (DullgunnerEntity gunner : group) {
                  gunner.updateDullgunnerFormationJoin(target, this.maxDist + 4.0);
               }

               group.sort(
                  Comparator.<DullgunnerEntity>comparingLong(gunnerx -> gunnerx.getDullgunnerFormationJoinTick(target))
                     .thenComparingDouble(gunnerx -> gunnerx.distanceToSqr(target))
                     .thenComparing(gunnerx -> gunnerx.getUUID().toString())
               );
               DullgunnerEntity anchor = group.get(0);
               Vec3 anchorFlat = anchor.position().subtract(target.position());
               anchorFlat = new Vec3(anchorFlat.x, 0.0, anchorFlat.z);
               if (anchorFlat.lengthSqr() < 1.0E-6) {
                  anchorFlat = this.mob.position().subtract(target.position());
                  anchorFlat = new Vec3(anchorFlat.x, 0.0, anchorFlat.z);
               }

               if (anchorFlat.lengthSqr() < 1.0E-6) {
                  anchorFlat = new Vec3(1.0, 0.0, 0.0);
               }

               anchorFlat = anchorFlat.normalize();
               double centerAngle = Math.atan2(anchorFlat.z, anchorFlat.x);
               double padding = Math.max(0.0, this.mob.gunnerFormationPadding);
               double slotSpacing = Math.max(1.1, (double)this.mob.getBbWidth() + padding);
               double maxHalfBow = Math.toRadians(Math.max(30.0, Math.min(240.0, this.mob.gunnerFormationBowDegrees)) * 0.5);
               int maxAbsOffset = Math.max(1, group.size());
               double ringRadius = Math.max(this.mob.gunnerFormationPreferredRadius, this.minDist + 0.5);
               ringRadius = Math.max(ringRadius, slotSpacing * (double)maxAbsOffset / Math.max(0.25, maxHalfBow));
               double angleStep = slotSpacing / Math.max(1.0, ringRadius);
               angleStep = Math.max(Math.toRadians(8.0), Math.min(Math.toRadians(18.0), angleStep));
               HashSet<Integer> usedOffsets = new HashSet<>();

               for (DullgunnerEntity gunner : group) {
                  int chosenOffset;
                  if (gunner == anchor) {
                     chosenOffset = 0;
                  } else if (gunner.gunnerFormationOffset != Integer.MIN_VALUE
                     && !usedOffsets.contains(gunner.gunnerFormationOffset)
                     && Math.abs(gunner.gunnerFormationOffset) <= maxAbsOffset) {
                     chosenOffset = gunner.gunnerFormationOffset;
                  } else {
                     chosenOffset = chooseNearestOpenOffset(gunner, target, centerAngle, angleStep, ringRadius, maxAbsOffset, usedOffsets);
                  }

                  gunner.gunnerFormationOffset = chosenOffset;
                  usedOffsets.add(chosenOffset);
                  if (gunner == this.mob) {
                     return new DullgunnerEntity.DullgunnerRangedGoal.FormationSlot(
                        slotPosition(target, centerAngle, angleStep, ringRadius, chosenOffset), ringRadius, chosenOffset, group.size()
                     );
                  }
               }

               return null;
            }
         } else {
            return null;
         }
      }

      private static int chooseNearestOpenOffset(
         DullgunnerEntity gunner, LivingEntity target, double centerAngle, double angleStep, double ringRadius, int maxAbsOffset, HashSet<Integer> usedOffsets
      ) {
         int bestOffset = 0;
         double bestDist = Double.MAX_VALUE;

         for (int abs = 1; abs <= maxAbsOffset; abs++) {
            int[] candidates = new int[]{-abs, abs};

            for (int offset : candidates) {
               if (!usedOffsets.contains(offset)) {
                  Vec3 pos = slotPosition(target, centerAngle, angleStep, ringRadius, offset);
                  double dist = gunner.position().distanceToSqr(pos);
                  if (dist < bestDist) {
                     bestDist = dist;
                     bestOffset = offset;
                  }
               }
            }
         }

         if (bestOffset == 0 && usedOffsets.contains(0)) {
            for (int abs = 1; abs <= maxAbsOffset + 4; abs++) {
               if (!usedOffsets.contains(-abs)) {
                  return -abs;
               }

               if (!usedOffsets.contains(abs)) {
                  return abs;
               }
            }
         }

         return bestOffset;
      }

      private static Vec3 slotPosition(LivingEntity target, double centerAngle, double angleStep, double ringRadius, int offset) {
         double angle = centerAngle + (double)offset * angleStep;
         double x = target.getX() + Math.cos(angle) * ringRadius;
         double z = target.getZ() + Math.sin(angle) * ringRadius;
         double y = target.getY();
         return new Vec3(x, y, z);
      }

      private static class FormationSlot {
         final Vec3 position;
         final double radius;
         final int offset;
         final int count;

         FormationSlot(Vec3 position, double radius, int offset, int count) {
            this.position = position;
            this.radius = radius;
            this.offset = offset;
            this.count = count;
         }
      }
   }

   public static enum DullgunnerVariant {
      DEFAULT("default", "perspicacian1", DullshotEntity.DullshotVariant.NORMAL),
      ICE("ice", "ice_shooter", DullshotEntity.DullshotVariant.ICE),
      FIRE("fire", "fire_shooter", DullshotEntity.DullshotVariant.FIRE),
      PLAGUE("plague", "plague_shooter", DullshotEntity.DullshotVariant.PLAGUE),
      SHADOW("shadow", "shadow_shooter", DullshotEntity.DullshotVariant.SHADOW),
      ROCK("rock", "rock_shooter", DullshotEntity.DullshotVariant.ROCK),
      BLOOD("blood", "blood_shooter", DullshotEntity.DullshotVariant.BLOOD),
      CURSE("curse", "curse_shooter", DullshotEntity.DullshotVariant.CURSE),
      EXOTIC("exotic", "exotic_shooter", DullshotEntity.DullshotVariant.EXOTIC);

      private static final DullgunnerEntity.DullgunnerVariant[] SPECIAL_VARIANTS = new DullgunnerEntity.DullgunnerVariant[]{
         ICE, FIRE, PLAGUE, SHADOW, ROCK, BLOOD, CURSE, EXOTIC
      };
      private final String id;
      private final String texture;
      private final DullshotEntity.DullshotVariant dullshotVariant;

      private DullgunnerVariant(String id, String texture, DullshotEntity.DullshotVariant dullshotVariant) {
         this.id = id;
         this.texture = texture;
         this.dullshotVariant = dullshotVariant;
      }

      public String id() {
         return this.id;
      }

      public String texture() {
         return this.texture;
      }

      public DullshotEntity.DullshotVariant dullshotVariant() {
         return this.dullshotVariant;
      }

      public static DullgunnerEntity.DullgunnerVariant byId(String id) {
         if (id != null && !id.isEmpty()) {
            for (DullgunnerEntity.DullgunnerVariant variant : values()) {
               if (variant.id.equalsIgnoreCase(id) || variant.name().equalsIgnoreCase(id)) {
                  return variant;
               }
            }

            return DEFAULT;
         } else {
            return DEFAULT;
         }
      }

      public static DullgunnerEntity.DullgunnerVariant byTexture(String texture) {
         if (texture != null && !texture.isEmpty()) {
            for (DullgunnerEntity.DullgunnerVariant variant : values()) {
               if (variant.texture.equalsIgnoreCase(texture)) {
                  return variant;
               }
            }

            return DEFAULT;
         } else {
            return DEFAULT;
         }
      }

      public static DullgunnerEntity.DullgunnerVariant pickSpawnVariant(RandomSource random) {
         if (random == null) {
            return DEFAULT;
         } else {
            return random.nextFloat() < 0.6F ? DEFAULT : SPECIAL_VARIANTS[random.nextInt(SPECIAL_VARIANTS.length)];
         }
      }
   }
}
