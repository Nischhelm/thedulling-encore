package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.NoTargetNamespaceData;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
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

public class ObsidianVerdictEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ObsidianVerdictEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ObsidianVerdictEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ObsidianVerdictEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";

   public ObsidianVerdictEntity(SpawnEntity packet, Level world) {
      this((EntityType<ObsidianVerdictEntity>)ThedullingModEntities.OBSIDIAN_VERDICT.get(), world);
   }

   public ObsidianVerdictEntity(EntityType<ObsidianVerdictEntity> type, Level world) {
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
      this.entityData.define(TEXTURE, "obsidianverdict1");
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
      this.goalSelector.addGoal(1, new ObsidianVerdictEntity.ObsidianBlastAttackGoal(this));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0, 20) {
         protected Vec3 getPosition() {
            RandomSource random = ObsidianVerdictEntity.this.getRandom();
            double dir_x = ObsidianVerdictEntity.this.getX() + (double)((random.nextFloat() * 2.0F - 1.0F) * 16.0F);
            double dir_y = ObsidianVerdictEntity.this.getY() + (double)((random.nextFloat() * 2.0F - 1.0F) * 16.0F);
            double dir_z = ObsidianVerdictEntity.this.getZ() + (double)((random.nextFloat() * 2.0F - 1.0F) * 16.0F);
            return new Vec3(dir_x, dir_y, dir_z);
         }
      });
      this.targetSelector
         .addGoal(
            4,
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
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "prosecutormoan"));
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

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.OBSIDIAN_VERDICT.get(),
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
      builder = builder.add(Attributes.MAX_HEALTH, 30.0);
      builder = builder.add(Attributes.ARMOR, 4.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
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

   private static class ObsidianBlastAttackGoal extends Goal {
      private final ObsidianVerdictEntity mob;
      private int cooldownTicks = 0;
      private static final int MIN_COOLDOWN = 50;
      private static final int MAX_COOLDOWN = 70;
      private static final float DIRECT_HIT_CHANCE = 0.2F;
      private static final float MIN_MISS = 0.8F;
      private static final float MAX_MISS = 2.0F;
      private static final float SHOT_SPEED = 1.8F;
      private static final float SHOT_INACCURACY = 0.5F;
      private static final double MAX_RANGE = 32.0;
      private static final double MAX_RANGE_SQ = 1024.0;

      public ObsidianBlastAttackGoal(ObsidianVerdictEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return this.isValidAttackTarget(target);
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return this.isValidAttackTarget(target);
      }

      public void start() {
         this.cooldownTicks = this.nextCooldown(this.mob.getRandom());
      }

      public void stop() {
         this.cooldownTicks = 0;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (this.isValidAttackTarget(target)) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.cooldownTicks > 0) {
               this.cooldownTicks--;
            } else {
               if (!this.mob.level().isClientSide) {
                  this.shootObsidianBlastAtNearMiss(target);
               }

               this.cooldownTicks = this.nextCooldown(this.mob.getRandom());
            }
         }
      }

      private boolean isValidAttackTarget(LivingEntity target) {
         if (target == null) {
            return false;
         } else if (!target.isAlive()) {
            return false;
         } else if (target.isRemoved()) {
            return false;
         } else if (target.getType() == this.mob.getType()) {
            return false;
         } else if (isDull(target)) {
            return false;
         } else {
            return this.mob.distanceToSqr(target) > 1024.0 ? false : this.mob.getSensing().hasLineOfSight(target);
         }
      }

      private int nextCooldown(RandomSource r) {
         return r.nextInt(21) + 50;
      }

      private void shootObsidianBlastAtNearMiss(LivingEntity target) {
         RandomSource r = this.mob.getRandom();
         Vec3 from = new Vec3(this.mob.getX(), this.mob.getEyeY(), this.mob.getZ());
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.55, 0.0);
         Vec3 toTarget = targetCenter.subtract(from);
         if (!(toTarget.lengthSqr() < 1.0E-4)) {
            Vec3 dir = toTarget.normalize();
            Vec3 sideways = dir.cross(new Vec3(0.0, 1.0, 0.0));
            if (sideways.lengthSqr() < 1.0E-4) {
               sideways = new Vec3(1.0, 0.0, 0.0);
            } else {
               sideways = sideways.normalize();
            }

            boolean direct = r.nextFloat() < 0.2F;
            Vec3 aimPoint;
            if (!direct) {
               float missDist = Mth.lerp(r.nextFloat(), 0.8F, 2.0F);
               float sign = r.nextBoolean() ? 1.0F : -1.0F;
               float vert = r.nextFloat() * 0.6F - 0.3F;
               aimPoint = targetCenter.add(sideways.x * (double)missDist * (double)sign, (double)vert, sideways.z * (double)missDist * (double)sign);
            } else {
               aimPoint = targetCenter.add(
                  (double)((r.nextFloat() - 0.5F) * 0.3F), (double)((r.nextFloat() - 0.5F) * 0.2F), (double)((r.nextFloat() - 0.5F) * 0.3F)
               );
            }

            Vec3 delta = aimPoint.subtract(from);
            ObsidianBlastEntity proj = new ObsidianBlastEntity(
               (EntityType<? extends ObsidianBlastEntity>)ThedullingModEntities.OBSIDIAN_BLAST.get(), this.mob, this.mob.level()
            );
            proj.setPos(from.x, from.y - 0.1, from.z);
            proj.shoot(delta.x, delta.y, delta.z, 1.8F, 0.5F);
            proj.setSilent(true);
            this.mob.level().addFreshEntity(proj);
         }
      }

      private static boolean isDull(LivingEntity e) {
         if (ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null) {
            return e.getAttributes() != null && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
               : false;
         } else {
            return false;
         }
      }
   }
}
