package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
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
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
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

public class SalacianEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SalacianEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SalacianEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SalacianEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Boolean> FLOATING_COMBAT = SynchedEntityData.defineId(SalacianEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> PERFORMING_ATTACK = SynchedEntityData.defineId(SalacianEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<String> FLOAT_ANIM = SynchedEntityData.defineId(SalacianEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> CURRENT_ATTACK = SynchedEntityData.defineId(SalacianEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ATTACK_TICK = SynchedEntityData.defineId(SalacianEntity.class, EntityDataSerializers.INT);
   public static final int SALACIAN_ATTACK_NONE = 0;
   public static final int SALACIAN_ATTACK_DASH = 1;
   public static final int SALACIAN_ATTACK_ORB_CAST = 2;
   private static final int DASH_ANIM_TICKS = 40;
   private static final int DASH_HIT_TICK = 25;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";
   private int lastCombatTargetId = -1;

   public SalacianEntity(SpawnEntity packet, Level world) {
      this((EntityType<SalacianEntity>)ThedullingModEntities.SALACIAN.get(), world);
   }

   public SalacianEntity(EntityType<SalacianEntity> type, Level world) {
      super(type, world);
      this.xpReward = 100;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
      this.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
      this.setPathfindingMalus(BlockPathTypes.WATER_BORDER, 0.0F);
      this.setPathfindingMalus(BlockPathTypes.LAVA, 0.0F);
      this.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
      this.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "abyssalsoldier3");
      this.entityData.define(FLOATING_COMBAT, false);
      this.entityData.define(PERFORMING_ATTACK, false);
      this.entityData.define(FLOAT_ANIM, "float");
      this.entityData.define(CURRENT_ATTACK, 0);
      this.entityData.define(ATTACK_TICK, 0);
   }

   private boolean isSalacianEnraged() {
      return EnragementManager.isEnraged(this);
   }

   private boolean isInNetherDimension() {
      return this.level().dimension().equals(Level.NETHER);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isFloatingCombat() {
      return (Boolean)this.entityData.get(FLOATING_COMBAT);
   }

   private void setFloatingCombat(boolean value) {
      this.entityData.set(FLOATING_COMBAT, value);
   }

   public boolean isPerformingAttack() {
      return (Boolean)this.entityData.get(PERFORMING_ATTACK);
   }

   private void setPerformingAttack(boolean value) {
      this.entityData.set(PERFORMING_ATTACK, value);
   }

   public String getFloatAnimName() {
      return (String)this.entityData.get(FLOAT_ANIM);
   }

   public void setFloatAnimName(String name) {
      if (name != null && !name.isBlank()) {
         this.entityData.set(FLOAT_ANIM, name);
      } else {
         this.entityData.set(FLOAT_ANIM, "float");
      }
   }

   public void useDefaultFloatAnim() {
      this.setFloatAnimName("float");
   }

   public void useCastingFloatAnim() {
      this.setFloatAnimName("castingfloat");
   }

   public int getCurrentSalacianAttack() {
      return (Integer)this.entityData.get(CURRENT_ATTACK);
   }

   private void setCurrentSalacianAttack(int attack) {
      this.entityData.set(CURRENT_ATTACK, attack);
   }

   public int getSalacianAttackTick() {
      return (Integer)this.entityData.get(ATTACK_TICK);
   }

   private void setSalacianAttackTick(int tick) {
      this.entityData.set(ATTACK_TICK, Math.max(0, tick));
   }

   private void beginManagedAttack(int attackId, String floatAnim) {
      this.setPerformingAttack(true);
      this.setCurrentSalacianAttack(attackId);
      this.setSalacianAttackTick(0);
      this.setFloatAnimName(floatAnim);
   }

   private void tickManagedAttack(int tick) {
      this.setSalacianAttackTick(tick);
   }

   private void endManagedAttack() {
      this.setPerformingAttack(false);
      this.setCurrentSalacianAttack(0);
      this.setSalacianAttackTick(0);
      this.entityData.set(SHOOT, false);
      this.useDefaultFloatAnim();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new SalacianEntity.SalacianCombatGoal(this));
      this.goalSelector
         .addGoal(
            3,
            new RandomStrollGoal(this, 1.0) {
               public boolean canUse() {
                  return SalacianEntity.this.getTarget() == null
                     && !SalacianEntity.this.isFloatingCombat()
                     && (!SalacianEntity.this.isTouchingAnyLiquid() || SalacianEntity.this.isStandingOnSolidBlock())
                     && super.canUse();
               }

               public boolean canContinueToUse() {
                  return SalacianEntity.this.getTarget() == null
                     && !SalacianEntity.this.isFloatingCombat()
                     && (!SalacianEntity.this.isTouchingAnyLiquid() || SalacianEntity.this.isStandingOnSolidBlock())
                     && super.canContinueToUse();
               }
            }
         );
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this) {
         public boolean canUse() {
            return SalacianEntity.this.getTarget() == null && !SalacianEntity.this.isFloatingCombat() && super.canUse();
         }
      });
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (!super.canUse()) {
               return false;
            } else {
               LivingEntity attacker = this.mob.getLastHurtByMob();
               if (!SalacianEntity.isValidSalacianTarget(SalacianEntity.this, attacker, true)) {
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
            if (!SalacianEntity.isValidSalacianTarget(SalacianEntity.this, attacker, true)) {
               this.mob.setLastHurtByMob(null);
               this.mob.setTarget(null);
            } else {
               super.start();
               this.alertOthers();
            }
         }
      });
      this.targetSelector
         .addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, entity -> isValidSalacianTarget(this, entity, false)));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "seagrowl"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean fireImmune() {
      return true;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.ON_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.LAVA)) {
         return false;
      } else if (source.is(DamageTypes.HOT_FLOOR)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else if (source.is(DamageTypes.IN_WALL)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putString("FloatAnim", this.getFloatAnimName());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("FloatAnim")) {
         this.setFloatAnimName(compound.getString("FloatAnim"));
      } else {
         this.useDefaultFloatAnim();
      }

      this.setFloatingCombat(false);
      this.setPerformingAttack(false);
      this.setCurrentSalacianAttack(0);
      this.setSalacianAttackTick(0);
      this.entityData.set(SHOOT, false);
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         LivingEntity target = this.getTarget();
         int targetId = target != null && target.isAlive() ? target.getId() : -1;
         if (targetId != -1 && this.lastCombatTargetId != targetId && this.onGround()) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * 0.35, Math.max(motion.y, 0.48), motion.z * 0.35);
            this.hasImpulse = true;
         }

         this.lastCombatTargetId = targetId;
         boolean floating = targetId != -1 || this.isFloatingCombat();
         this.setFloatingCombat(floating);
         this.setNoGravity(floating);
         if (!floating) {
            this.useDefaultFloatAnim();
            this.setPerformingAttack(false);
            this.setCurrentSalacianAttack(0);
            this.setSalacianAttackTick(0);
            this.entityData.set(SHOOT, false);
         }
      }
   }

   public void travel(Vec3 travelVector) {
      if (this.isEffectiveAi() && this.isFloatingCombat()) {
         this.move(MoverType.SELF, this.getDeltaMovement());
         Vec3 motion = this.getDeltaMovement().scale(0.91);
         double max = this.getCurrentSalacianAttack() == 1 ? (this.isSalacianEnraged() ? 0.82 : 0.58) : 0.48;
         if (motion.lengthSqr() > max * max) {
            motion = motion.normalize().scale(max);
         }

         this.setDeltaMovement(motion);
      } else if (this.isEffectiveAi() && this.isTouchingAnyLiquid() && this.isStandingOnSolidBlock()) {
         this.moveRelative(this.getSpeed(), travelVector);
         this.move(MoverType.SELF, this.getDeltaMovement());
         Vec3 motion = this.getDeltaMovement();
         this.setDeltaMovement(motion.x * 0.91, motion.y, motion.z * 0.91);
      } else {
         super.travel(travelVector);
      }
   }

   protected PathNavigation createNavigation(Level level) {
      WaterBoundPathNavigation nav = new WaterBoundPathNavigation(this, level);
      nav.setCanFloat(false);
      return nav;
   }

   protected float getWaterSlowDown() {
      return this.isStandingOnSolidBlock() ? 1.0F : 0.25F;
   }

   protected void jumpInLiquid(TagKey<Fluid> fluidTag) {
   }

   public boolean canBreatheUnderwater() {
      return true;
   }

   public boolean checkSpawnObstruction(LevelReader world) {
      return world.isUnobstructed(this);
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public void aiStep() {
      super.aiStep();
      if (!this.isFloatingCombat() && this.isTouchingAnyLiquid() && !this.isStandingOnSolidBlock()) {
         Vec3 dm = this.getDeltaMovement();
         dm = new Vec3(dm.x * 0.05, dm.y, dm.z * 0.05);
         double extraDown = this.isInLava() ? -0.08 : -0.14;
         dm = new Vec3(dm.x, dm.y + extraDown, dm.z);
         double maxSink = this.isInLava() ? -0.6 : -1.1;
         if (dm.y < maxSink) {
            dm = new Vec3(dm.x, maxSink, dm.z);
         }

         this.setDeltaMovement(dm);
      }
   }

   private boolean isStandingOnSolidBlock() {
      if (!this.onGround() && this.level().noCollision(this, this.getBoundingBox().move(0.0, -0.12, 0.0))) {
         return false;
      } else {
         BlockPos below = this.blockPosition().below();
         BlockState st = this.level().getBlockState(below);
         return st.isCollisionShapeFullBlock(this.level(), below);
      }
   }

   private boolean isTouchingAnyLiquid() {
      AABB box = this.getBoundingBox().deflate(0.001);
      int minX = Mth.floor(box.minX);
      int minY = Mth.floor(box.minY);
      int minZ = Mth.floor(box.minZ);
      int maxX = Mth.floor(box.maxX);
      int maxY = Mth.floor(box.maxY);
      int maxZ = Mth.floor(box.maxZ);

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               if (!this.level().getFluidState(new BlockPos(x, y, z)).isEmpty()) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.SALACIAN.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.MAX_HEALTH, 50.0)
         .add(Attributes.ARMOR, 20.0)
         .add(Attributes.ATTACK_DAMAGE, 20.0)
         .add(Attributes.FOLLOW_RANGE, 32.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private void playSalacianSound(ResourceLocation id, float volume, float minPitch, float randomPitchAdd) {
      if (!this.level().isClientSide) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(id);
         if (sound != null) {
            float pitch = minPitch + this.getRandom().nextFloat() * randomPitchAdd;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, this.getSoundSource(), volume, pitch);
         }
      }
   }

   private static Vec3 rotateY(Vec3 vec, double radians) {
      double c = Math.cos(radians);
      double s = Math.sin(radians);
      return new Vec3(vec.x * c - vec.z * s, vec.y, vec.x * s + vec.z * c);
   }

   private static Vec3 rotateToward(Vec3 from, Vec3 to, double maxRadians) {
      Vec3 a = from.lengthSqr() > 1.0E-6 ? from.normalize() : to.normalize();
      Vec3 b = to.lengthSqr() > 1.0E-6 ? to.normalize() : a;
      double dot = Mth.clamp(a.dot(b), -1.0, 1.0);
      double angle = Math.acos(dot);
      if (!(angle <= maxRadians) && !(angle < 1.0E-5)) {
         Vec3 relative = b.subtract(a.scale(dot));
         if (relative.lengthSqr() < 1.0E-6) {
            return b;
         } else {
            Vec3 orth = relative.normalize();
            double c = Math.cos(maxRadians);
            double s = Math.sin(maxRadians);
            return a.scale(c).add(orth.scale(s)).normalize();
         }
      } else {
         return b;
      }
   }

   private static boolean isValidSalacianTarget(SalacianEntity self, LivingEntity entity, boolean retaliation) {
      if (self == null || entity == null || !entity.isAlive()) {
         return false;
      } else if (entity == self) {
         return false;
      } else {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (isDullAlly(entity)) {
            return false;
         } else if (NoTargetNamespaceData.isEntityBlocked(self.level(), entity)) {
            return false;
         } else {
            if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
               return false;
            }

            if (!retaliation && isVanillaPassiveAquaticCategory(entity)) {
               return false;
            } else {
               return entity.getAttributes() != null
                     && ThedullingModAttributes.DULL != null
                     && ThedullingModAttributes.DULL.get() != null
                     && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                  ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                  : true;
            }
         }
      }
   }

   private static boolean isVanillaPassiveAquaticCategory(LivingEntity entity) {
      if (entity != null && entity.getType() != null) {
         MobCategory category = entity.getType().getCategory();
         return category == MobCategory.WATER_AMBIENT
            || category == MobCategory.WATER_CREATURE
            || category == MobCategory.UNDERGROUND_WATER_CREATURE
            || category == MobCategory.AXOLOTLS;
      } else {
         return false;
      }
   }

   private static boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (entity instanceof SalacianEntity) {
         return true;
      } else {
         if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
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

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (this.isFloatingCombat()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop(this.getFloatAnimName()));
         } else {
            return (event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) && this.onGround()
               ? event.setAndContinue(RawAnimation.begin().thenLoop("walk"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
         }
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 40L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("floatattack"));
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

   private static class SalacianCombatGoal extends Goal {
      private final SalacianEntity mob;
      private Vec3 orbitHeading = Vec3.ZERO;
      private int orbitDirection = 1;
      private int attackCooldown = 30;
      private int nextAttack = 1;
      private int dashTick = 0;
      private boolean dashHitDone = false;
      private Vec3 dashDirection = Vec3.ZERO;
      private int castTick = 0;
      private int activeOrbCount = 3;
      private static final double ORBIT_RADIUS = 7.5;
      private static final double ORBIT_RADIUS_CASTING = 10.0;
      private static final double ORBIT_RADIUS_CASTING_ENRAGED = 12.5;
      private static final double ORBIT_Y_OFFSET = 0.25;
      private static final double MIN_SPEED = 0.1;
      private static final double MAX_SPEED = 0.4;
      private static final double VELOCITY_BLEND = 0.145;
      private static final double DASH_SPEED = 0.36;
      private static final double DASH_SPEED_ENRAGED = 0.54;
      private static final double DASH_HIT_REACH_SQR = 9.0;

      private SalacianCombatGoal(SalacianEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.mob.getNavigation().stop();
         this.mob.setFloatingCombat(true);
         this.mob.setNoGravity(true);
         this.mob.useDefaultFloatAnim();
         this.orbitDirection = this.mob.getRandom().nextBoolean() ? 1 : -1;
         this.attackCooldown = this.getAttackCooldownTicks();
         Vec3 motion = this.mob.getDeltaMovement();
         if (motion.lengthSqr() > 1.0E-5) {
            this.orbitHeading = motion.normalize();
         } else {
            this.orbitHeading = Vec3.directionFromRotation(0.0F, this.mob.getYRot()).normalize();
         }
      }

      public void stop() {
         this.mob.setFloatingCombat(false);
         this.mob.setNoGravity(false);
         this.mob.endManagedAttack();
         this.mob.useDefaultFloatAnim();
         this.mob.getNavigation().stop();
         this.dashTick = 0;
         this.castTick = 0;
         this.activeOrbCount = 3;
         this.dashHitDone = false;
         this.dashDirection = Vec3.ZERO;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.setFloatingCombat(true);
            this.mob.setNoGravity(true);
            this.mob.getNavigation().stop();
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.mob.getCurrentSalacianAttack() == 1) {
               this.tickDashAttack(target);
            } else if (this.mob.getCurrentSalacianAttack() == 2) {
               this.tickOrbCastAttack(target);
            } else {
               this.mob.useDefaultFloatAnim();
               int desiredCooldown = this.getAttackCooldownTicks();
               if (this.attackCooldown > desiredCooldown) {
                  this.attackCooldown = desiredCooldown;
               }

               if (this.attackCooldown > 0) {
                  this.attackCooldown--;
               }

               this.driveOrbit(target, 7.5);
               if (this.attackCooldown <= 0) {
                  if (this.nextAttack == 1) {
                     this.startDashAttack(target);
                     this.nextAttack = 2;
                  } else {
                     this.startOrbCastAttack();
                     this.nextAttack = 1;
                  }
               }
            }
         }
      }

      private int getAttackCooldownTicks() {
         return this.mob.isSalacianEnraged() ? 15 : 30;
      }

      private double getDashSpeed() {
         return this.mob.isSalacianEnraged() ? 0.54 : 0.36;
      }

      private double getCastingOrbitRadius() {
         return this.mob.isSalacianEnraged() ? 12.5 : 10.0;
      }

      private int getOrbCastEndTick() {
         return 40 + this.activeOrbCount * 4;
      }

      private void startDashAttack(LivingEntity target) {
         this.dashTick = 0;
         this.dashHitDone = false;
         Vec3 mobCenter = this.mob.position().add(0.0, (double)this.mob.getBbHeight() * 0.5, 0.0);
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 dir = targetCenter.subtract(mobCenter);
         if (dir.lengthSqr() < 1.0E-6) {
            dir = Vec3.directionFromRotation(0.0F, this.mob.getYRot());
         }

         this.dashDirection = dir.normalize();
         this.mob.beginManagedAttack(1, "float");
         this.mob.swing(InteractionHand.MAIN_HAND);
         this.mob.playSalacianSound(ResourceLocation.fromNamespaceAndPath("thedulling", "rage_growl"), 1.25F, 0.9F, 0.2F);
      }

      private void tickDashAttack(LivingEntity target) {
         this.dashTick++;
         this.mob.tickManagedAttack(this.dashTick);
         if (this.dashDirection.lengthSqr() < 1.0E-6) {
            Vec3 dir = target.position().subtract(this.mob.position());
            this.dashDirection = dir.lengthSqr() > 1.0E-6 ? dir.normalize() : Vec3.directionFromRotation(0.0F, this.mob.getYRot());
         }

         this.mob.setDeltaMovement(this.dashDirection.scale(this.getDashSpeed()));
         this.mob.hasImpulse = true;
         this.faceMovement(this.mob.getDeltaMovement());
         if (!this.dashHitDone && this.dashTick >= 25) {
            boolean hitConnected = false;
            if (target.isAlive() && this.mob.distanceToSqr(target) <= 9.0) {
               hitConnected = this.mob.doHurtTarget(target);
            }

            if (hitConnected) {
               this.applyBleeding(target);
            }

            this.dashHitDone = true;
         }

         if (this.dashTick >= 40) {
            if (target.isAlive() && this.mob.isInNetherDimension()) {
               this.fireMagmaBoulderAt(target);
            }

            this.mob.endManagedAttack();
            this.dashTick = 0;
            this.dashHitDone = false;
            this.dashDirection = Vec3.ZERO;
            this.attackCooldown = this.getAttackCooldownTicks();
         }
      }

      private void startOrbCastAttack() {
         this.castTick = 0;
         this.activeOrbCount = this.mob.isSalacianEnraged() ? 5 : 3;
         this.mob.beginManagedAttack(2, "castingfloat");
         this.mob.entityData.set(SalacianEntity.SHOOT, false);
      }

      private void tickOrbCastAttack(LivingEntity target) {
         this.castTick++;
         this.mob.tickManagedAttack(this.castTick);
         if (this.castTick <= 40) {
            this.mob.useCastingFloatAnim();
            this.driveOrbit(target, this.getCastingOrbitRadius());
            this.emitCastingParticles();
         } else {
            this.mob.useCastingFloatAnim();
            this.driveOrbit(target, 7.5);
         }

         boolean shotTick = false;
         if (this.castTick >= 40 && (this.castTick - 40) % 4 == 0) {
            int shotIndex = (this.castTick - 40) / 4;
            if (shotIndex >= 0 && shotIndex < this.activeOrbCount) {
               if (shotIndex == 0) {
                  this.mob.playSalacianSound(ResourceLocation.fromNamespaceAndPath("thedulling", "electricity"), 1.65F, 1.2F, 0.2F);
               }

               this.fireLightningOrbFan(target, shotIndex);
               shotTick = true;
            }
         }

         this.mob.entityData.set(SalacianEntity.SHOOT, shotTick);
         if (this.castTick >= this.getOrbCastEndTick()) {
            this.mob.endManagedAttack();
            this.castTick = 0;
            this.activeOrbCount = 3;
            this.attackCooldown = this.getAttackCooldownTicks();
         }
      }

      private void driveOrbit(LivingEntity target, double desiredRadius) {
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5 + 0.25, 0.0);
         Vec3 fromTarget = this.mob.position().subtract(targetCenter);
         Vec3 flatFromTarget = new Vec3(fromTarget.x, 0.0, fromTarget.z);
         if (flatFromTarget.lengthSqr() < 1.0E-6) {
            flatFromTarget = new Vec3(1.0, 0.0, 0.0);
         } else {
            flatFromTarget = flatFromTarget.normalize();
         }

         Vec3 tangent = new Vec3(-flatFromTarget.z * (double)this.orbitDirection, 0.0, flatFromTarget.x * (double)this.orbitDirection);
         double currentRadius = Math.sqrt(fromTarget.x * fromTarget.x + fromTarget.z * fromTarget.z);
         double radiusError = currentRadius - desiredRadius;
         Vec3 radiusCorrection = flatFromTarget.scale(-Mth.clamp(radiusError / desiredRadius, -1.0, 1.0));
         double yError = targetCenter.y - this.mob.getY();
         Vec3 verticalCorrection = new Vec3(0.0, Mth.clamp(yError, -1.0, 1.0), 0.0);
         Vec3 desired = tangent.scale(1.0).add(radiusCorrection.scale(0.78)).add(verticalCorrection.scale(0.34));
         if (desired.lengthSqr() < 1.0E-6) {
            desired = tangent;
         }

         desired = desired.normalize();
         if (this.orbitHeading.lengthSqr() < 1.0E-6) {
            this.orbitHeading = desired;
         }

         this.orbitHeading = SalacianEntity.rotateToward(this.orbitHeading, desired, Math.toRadians(6.0)).normalize();
         double desiredSpeed = Mth.clamp(0.3 + Math.abs(radiusError) * 0.015, 0.1, 0.4);
         Vec3 desiredVelocity = this.orbitHeading.scale(desiredSpeed);
         Vec3 current = this.mob.getDeltaMovement();
         Vec3 blended = current.scale(0.855).add(desiredVelocity.scale(0.145));
         if (blended.lengthSqr() > 0.16000000000000003) {
            blended = blended.normalize().scale(0.4);
         }

         this.mob.setDeltaMovement(blended);
         this.mob.hasImpulse = true;
         this.faceMovement(blended);
      }

      private void faceMovement(Vec3 velocity) {
         if (!(velocity.lengthSqr() < 1.0E-5)) {
            double horizontal = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
            float yaw = (float)(Mth.atan2(velocity.z, velocity.x) * (180.0 / Math.PI)) - 90.0F;
            float pitch = -((float)(Mth.atan2(velocity.y, horizontal) * (180.0 / Math.PI)));
            pitch = Mth.clamp(pitch, -45.0F, 45.0F);
            this.mob.setYRot(yaw);
            this.mob.setYHeadRot(yaw);
            this.mob.yBodyRot = yaw;
            this.mob.setXRot(pitch);
         }
      }

      private void applyBleeding(LivingEntity target) {
         MobEffect bleeding = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "bleeding"));
         if (bleeding != null) {
            target.addEffect(new MobEffectInstance(bleeding, 400, 0, false, false, false));
         }
      }

      private void emitCastingParticles() {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            if (this.castTick % 5 == 0) {
               if (!(this.mob.getRandom().nextFloat() > 0.75F)) {
                  ParticleType<?> particle = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "effect"));
                  if (particle instanceof SimpleParticleType simple) {
                     serverLevel.sendParticles(
                        simple,
                        this.mob.getX(),
                        this.mob.getY() + (double)this.mob.getBbHeight() * 0.55,
                        this.mob.getZ(),
                        2,
                        (double)this.mob.getBbWidth() * 0.45,
                        (double)this.mob.getBbHeight() * 0.25,
                        (double)this.mob.getBbWidth() * 0.45,
                        0.015
                     );
                  }
               }
            }
         }
      }

      private void fireLightningOrbFan(LivingEntity target, int index) {
         if (!this.mob.level().isClientSide) {
            int count = Math.max(1, this.activeOrbCount);
            int safeIndex = Mth.clamp(index, 0, count - 1);
            double coneDegrees = count >= 5 ? 90.0 : 60.0;
            double angleDegrees = count == 1 ? 0.0 : -coneDegrees * 0.5 + coneDegrees / (double)(count - 1) * (double)safeIndex;
            Vec3 origin = this.mob.getEyePosition();
            Vec3 targetCenter = target.getEyePosition();
            Vec3 toTarget = targetCenter.subtract(origin);
            if (!(toTarget.lengthSqr() < 1.0E-6)) {
               Vec3 flat = new Vec3(toTarget.x, 0.0, toTarget.z);
               if (flat.lengthSqr() < 1.0E-6) {
                  flat = Vec3.directionFromRotation(0.0F, this.mob.getYRot());
               }

               flat = flat.normalize();
               Vec3 rotatedFlat = SalacianEntity.rotateY(flat, Math.toRadians(angleDegrees));
               double vertical = Mth.clamp(toTarget.y / Math.max(1.0, Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z)), -0.45, 0.45);
               Vec3 dir = new Vec3(rotatedFlat.x, vertical, rotatedFlat.z).normalize();
               Vec3 start = origin.add(dir.scale(1.15));
               LightningOrbEntity.shoot(this.mob.level(), this.mob, start, dir);
            }
         }
      }

      private void fireMagmaBoulderAt(LivingEntity target) {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            Entity ent = ((EntityType)ThedullingModEntities.MAGMA_BOULDER.get()).create(serverLevel);
            if (ent != null) {
               Vec3 origin = this.mob.getEyePosition();
               Vec3 aim = target.getEyePosition();
               Vec3 dir = aim.subtract(origin);
               if (!(dir.lengthSqr() < 1.0E-6)) {
                  dir = dir.normalize();
                  Vec3 start = origin.add(dir.scale(1.25));
                  ent.setPos(start.x, start.y, start.z);
                  ent.setYRot((float)(Mth.atan2(dir.x, dir.z) * (180.0 / Math.PI)));
                  if (ent instanceof Projectile projectile) {
                     projectile.setOwner(this.mob);
                     projectile.shoot(dir.x, dir.y, dir.z, 1.35F, 0.35F);
                  } else {
                     ent.setDeltaMovement(dir.scale(1.25));
                  }

                  serverLevel.addFreshEntity(ent);
               }
            }
         }
      }
   }
}
