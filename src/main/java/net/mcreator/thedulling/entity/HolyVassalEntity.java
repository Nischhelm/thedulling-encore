package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.AngelicBeamManager;
import net.mcreator.thedulling.DullingLeaderFollowerManager;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.HolyVassalGlyphS2CPacket;
import net.mcreator.thedulling.IMergeSizeEntity;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ThroughWallsNearestTargetGoal;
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
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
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
import net.minecraft.world.phys.Vec3;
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

public class HolyVassalEntity extends Monster implements GeoEntity, IMergeSizeEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(HolyVassalEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(HolyVassalEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(HolyVassalEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> MERGE_SIZE_POINTS = SynchedEntityData.defineId(HolyVassalEntity.class, EntityDataSerializers.INT);
   private static final int TELEGRAPH_TICKS = 80;
   private static final int BEAM_DURATION_TICKS = 100;
   private static final float BEAM_RADIUS = 2.0F;
   public static final float BEAM_RADIUS_PER_MERGE_POINT = 0.1F;
   private static final int ATTACK_COOLDOWN_TICKS = 100;
   private static final double GLYPH_TRACK_SPEED_PER_TICK = 0.15;
   private static final int GLYPH_PACKET_INTERVAL_TICKS = 4;
   private static final double IDEAL_TARGET_DISTANCE = 9.0;
   private static final double MIN_TARGET_DISTANCE = 5.5;
   private static final double MAX_TARGET_DISTANCE = 13.0;
   private static final double HOVER_ABOVE_TARGET = 5.0;
   private static final double MAX_MOVE_SPEED = 0.065;
   private static final UUID MERGE_HEALTH_MOD_UUID = UUID.fromString("c6d7cf22-8ab1-4658-97c0-52a1e7361c6d");
   public double leaderHoverSearchRadius = 48.0;
   public double leaderHoverAboveTarget = 5.0;
   public double leaderHoverOrbitRadius = 1.25;
   public double leaderHoverMaxMoveSpeed = 0.065;
   public double leaderHoverVerticalSpeed = 0.08;
   public int leaderHoverRecheckTicks = 20;
   public double holyVassalMergeSeekRadius = 32.0;
   public double holyVassalMergeMaxMoveSpeed = 0.24;
   public double holyVassalMergeVerticalSpeed = 0.2;
   public double holyVassalMergeContactDistance = 1.35;
   public double holyVassalMergeVelocityBlend = 0.45;
   public int holyVassalMergeRecheckTicks = 8;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";

   public HolyVassalEntity(SpawnEntity packet, Level world) {
      this((EntityType<HolyVassalEntity>)ThedullingModEntities.HOLY_VASSAL.get(), world);
   }

   public HolyVassalEntity(EntityType<HolyVassalEntity> type, Level world) {
      super(type, world);
      this.xpReward = 20;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new FlyingMoveControl(this, 10, true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "holyvassal1");
      this.entityData.define(MERGE_SIZE_POINTS, 0);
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
      this.goalSelector.addGoal(0, new HolyVassalEntity.HolyVassalFastMergeGoal(this));
      this.goalSelector.addGoal(1, new HolyVassalEntity.HolyVassalBehaviorGoal(this));
      this.goalSelector.addGoal(3, new HolyVassalEntity.HolyVassalHoverOverLeaderGoal(this));
      this.targetSelector
         .addGoal(
            1,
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
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class[0]));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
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
      compound.putInt("MergeSizePoints", this.getMergeSizePoints());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("MergeSizePoints")) {
         this.setMergeSizePoints(compound.getInt("MergeSizePoints"));
      } else {
         this.setMergeSizePoints(0);
      }

      this.onMergeSizeChanged();
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(this.getMergeScale());
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      if (!this.level().isClientSide && this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()) {
         this.heal(1.0F);
      }
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.16);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.FLYING_SPEED, 0.08);
   }

   @Override
   public int getMergeSizePoints() {
      return (Integer)this.entityData.get(MERGE_SIZE_POINTS);
   }

   @Override
   public void setMergeSizePoints(int points) {
      if (points < 0) {
         points = 0;
      }

      int old = (Integer)this.entityData.get(MERGE_SIZE_POINTS);
      this.entityData.set(MERGE_SIZE_POINTS, points);
      if (old != points) {
         this.onMergeSizeChanged();
      }
   }

   public float getMergeScale() {
      return 1.0F + 0.2F * (float)this.getMergeSizePoints();
   }

   public float getAngelicBeamRadius() {
      return Math.max(0.1F, 2.0F + (float)this.getMergeSizePoints() * 0.1F);
   }

   @Override
   public void onMergeSizeChanged() {
      AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
      if (maxHealth != null) {
         maxHealth.removeModifier(MERGE_HEALTH_MOD_UUID);
         int points = this.getMergeSizePoints();
         if (points > 0) {
            maxHealth.addPermanentModifier(
               new AttributeModifier(MERGE_HEALTH_MOD_UUID, "Holy Vassal merge max health", 0.2 * (double)points, Operation.MULTIPLY_BASE)
            );
         }
      }

      if (this.getHealth() > this.getMaxHealth()) {
         this.setHealth(this.getMaxHealth());
      }

      this.refreshDimensions();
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

   private void sendGlyphUpdate(Vec3 pos, int age) {
      if (this.level() instanceof ServerLevel) {
         if (DullingNetwork.CHANNEL != null) {
            DullingNetwork.CHANNEL
               .send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this), HolyVassalGlyphS2CPacket.update(this.getId(), pos.x, pos.y, pos.z, age, 80));
         }
      }
   }

   private void sendGlyphRemove() {
      if (this.level() instanceof ServerLevel) {
         if (DullingNetwork.CHANNEL != null) {
            DullingNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this), HolyVassalGlyphS2CPacket.remove(this.getId()));
         }
      }
   }

   private void fireAngelicBeam(Vec3 pos) {
      if (this.level() instanceof ServerLevel serverLevel) {
         AngelicBeamManager.trigger(serverLevel, pos, 100, this.getAngelicBeamRadius());
      }
   }

   private void playVirtueTelegraphSound(LivingEntity target) {
      if (this.level() instanceof ServerLevel serverLevel) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "virtuesound"));
         if (sound != null) {
            float pitch = 0.92F + this.getRandom().nextFloat() * 0.16F;
            serverLevel.playSound(null, target.blockPosition(), sound, SoundSource.HOSTILE, 1.5F, pitch);
         }
      }
   }

   private void spawnSparseEffectParticle() {
      if (this.level() instanceof ServerLevel serverLevel) {
         ParticleType<?> raw = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "effect"));
         if (raw instanceof SimpleParticleType particle) {
            double x = this.getX();
            double y = this.getY() + (double)this.getBbHeight() * 0.5;
            double z = this.getZ();
            serverLevel.sendParticles(particle, x, y, z, 1, 2.0, 2.0, 2.0, 0.0);
         }
      }
   }

   private void spawnMergeParticles() {
      if (this.level() instanceof ServerLevel serverLevel) {
         ParticleType<?> raw = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "effect"));
         if (raw instanceof SimpleParticleType particle) {
            serverLevel.sendParticles(
               particle,
               this.getX(),
               this.getY() + (double)this.getBbHeight() * 0.5,
               this.getZ(),
               16,
               (double)this.getBbWidth() * 0.7,
               (double)this.getBbHeight() * 0.35,
               (double)this.getBbWidth() * 0.7,
               0.04
            );
         }
      }
   }

   private static final class HolyVassalBehaviorGoal extends Goal {
      private final HolyVassalEntity mob;
      private int attackCooldown = 20;
      private int attackTick = 0;
      private Vec3 glyphPos = null;
      private boolean attacking = false;

      private HolyVassalBehaviorGoal(HolyVassalEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return this.isValidTarget(target);
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return this.isValidTarget(target);
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void stop() {
         this.attacking = false;
         this.attackTick = 0;
         this.glyphPos = null;
         this.mob.sendGlyphRemove();
         this.mob.getNavigation().stop();
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.25));
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (!this.isValidTarget(target)) {
            this.stop();
         } else {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.tickHoverMovement(target);
            if (this.attacking) {
               this.tickAttack(target);
            } else if (this.attackCooldown > 0) {
               this.attackCooldown--;
            } else {
               this.startAttack(target);
            }
         }
      }

      private void startAttack(LivingEntity target) {
         this.attacking = true;
         this.attackTick = 0;
         this.glyphPos = this.targetGlyphPosition(target);
         this.mob.playVirtueTelegraphSound(target);
         this.mob.sendGlyphUpdate(this.glyphPos, this.attackTick);
      }

      private void tickAttack(LivingEntity target) {
         this.attackTick++;
         Vec3 desired = this.targetGlyphPosition(target);
         this.glyphPos = this.moveTowards(this.glyphPos, desired, 0.15);
         if (this.attackTick % 8 == 0) {
            this.mob.spawnSparseEffectParticle();
         }

         if (this.attackTick < 80) {
            if (this.attackTick % 4 == 0) {
               this.mob.sendGlyphUpdate(this.glyphPos, this.attackTick);
            }
         } else {
            this.mob.sendGlyphRemove();
            this.mob.fireAngelicBeam(this.glyphPos);
            this.attacking = false;
            this.glyphPos = null;
            this.attackTick = 0;
            this.attackCooldown = 100;
         }
      }

      private void tickHoverMovement(LivingEntity target) {
         Vec3 current = this.mob.position();
         Vec3 targetPos = target.position();
         double dx = this.mob.getX() - target.getX();
         double dz = this.mob.getZ() - target.getZ();
         double horizontalDist = Math.sqrt(dx * dx + dz * dz);
         Vec3 desired;
         if (horizontalDist > 13.0) {
            Vec3 fromTarget = new Vec3(dx, 0.0, dz);
            if (fromTarget.lengthSqr() < 1.0E-4) {
               fromTarget = new Vec3(1.0, 0.0, 0.0);
            }

            fromTarget = fromTarget.normalize();
            desired = new Vec3(target.getX() + fromTarget.x * 9.0, target.getY() + 5.0, target.getZ() + fromTarget.z * 9.0);
         } else if (horizontalDist < 5.5) {
            Vec3 away = new Vec3(dx, 0.0, dz);
            if (away.lengthSqr() < 1.0E-4) {
               away = new Vec3(1.0, 0.0, 0.0);
            }

            away = away.normalize();
            desired = new Vec3(target.getX() + away.x * 9.0, target.getY() + 5.0, target.getZ() + away.z * 9.0);
         } else {
            double orbit = (double)this.mob.tickCount * 0.03;
            double sideX = Math.cos(orbit) * 0.75;
            double sideZ = Math.sin(orbit) * 0.75;
            desired = new Vec3(this.mob.getX() + sideX, target.getY() + 5.0, this.mob.getZ() + sideZ);
         }

         Vec3 diff = desired.subtract(current);
         Vec3 wanted = new Vec3(diff.x, clamp(diff.y * 0.08, -0.08, 0.08), diff.z);
         double horizontal = Math.sqrt(wanted.x * wanted.x + wanted.z * wanted.z);
         if (horizontal > 0.065) {
            double scale = 0.065 / horizontal;
            wanted = new Vec3(wanted.x * scale, wanted.y, wanted.z * scale);
         }

         Vec3 old = this.mob.getDeltaMovement();
         Vec3 blended = old.scale(0.72).add(wanted.scale(0.28));
         this.mob.setDeltaMovement(blended);
         this.mob.hasImpulse = true;
      }

      private boolean isValidTarget(LivingEntity target) {
         return target != null && target.isAlive() && !target.isRemoved();
      }

      private Vec3 targetGlyphPosition(LivingEntity target) {
         return new Vec3(target.getX(), target.getY() + (double)target.getBbHeight() * 0.5, target.getZ());
      }

      private Vec3 moveTowards(Vec3 current, Vec3 target, double maxStep) {
         Vec3 diff = target.subtract(current);
         double dist = diff.length();
         return !(dist <= maxStep) && !(dist < 1.0E-4) ? current.add(diff.scale(maxStep / dist)) : target;
      }

      private static double clamp(double value, double min, double max) {
         return Math.max(min, Math.min(max, value));
      }
   }

   private static final class HolyVassalFastMergeGoal extends Goal {
      private final HolyVassalEntity mob;
      private HolyVassalEntity partner;
      private int recheckCooldown = 0;

      private HolyVassalFastMergeGoal(HolyVassalEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         this.partner = this.findBestMergePartner();
         return this.partner != null;
      }

      public boolean canContinueToUse() {
         if (!this.isValidPartner(this.partner)) {
            this.partner = this.findBestMergePartner();
         }

         return this.partner != null;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.recheckCooldown = 0;
      }

      public void stop() {
         this.partner = null;
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.35));
      }

      public void tick() {
         if (this.recheckCooldown > 0) {
            this.recheckCooldown--;
         }

         if (this.recheckCooldown <= 0) {
            this.recheckCooldown = Math.max(1, this.mob.holyVassalMergeRecheckTicks);
            HolyVassalEntity better = this.findBestMergePartner();
            if (better != null) {
               this.partner = better;
            }
         }

         if (!this.isValidPartner(this.partner)) {
            this.partner = this.findBestMergePartner();
            if (this.partner == null) {
               return;
            }
         }

         this.mob.getLookControl().setLookAt(this.partner, 30.0F, 30.0F);
         double contact = Math.max(this.mob.holyVassalMergeContactDistance, (double)(this.mob.getBbWidth() + this.partner.getBbWidth()) * 0.5 + 0.35);
         if (this.mob.distanceToSqr(this.partner) <= contact * contact) {
            this.tryMergeWithPartner();
         } else {
            this.flyTowardPartner();
         }
      }

      private HolyVassalEntity findBestMergePartner() {
         double radius = Math.max(1.0, this.mob.holyVassalMergeSeekRadius);
         double radiusSqr = radius * radius;
         List<HolyVassalEntity> candidates = this.mob
            .level()
            .getEntitiesOfClass(
               HolyVassalEntity.class,
               this.mob.getBoundingBox().inflate(radius),
               entity -> this.isValidPartner(entity) && this.mob.distanceToSqr(entity) <= radiusSqr
            );
         HolyVassalEntity best = null;
         double bestScore = Double.MAX_VALUE;

         for (HolyVassalEntity candidate : candidates) {
            double score = this.mob.distanceToSqr(candidate);
            score -= (double)candidate.getMergeSizePoints() * 2.0;
            if (best == null || score < bestScore) {
               best = candidate;
               bestScore = score;
            }
         }

         return best;
      }

      private boolean isValidPartner(HolyVassalEntity entity) {
         if (entity == null) {
            return false;
         } else if (entity == this.mob) {
            return false;
         } else if (entity.isAlive() && !entity.isRemoved()) {
            return entity.getType() != this.mob.getType() ? false : entity.level() == this.mob.level();
         } else {
            return false;
         }
      }

      private void flyTowardPartner() {
         Vec3 mobCenter = this.mob.position().add(0.0, (double)this.mob.getBbHeight() * 0.5, 0.0);
         Vec3 partnerCenter = this.partner.position().add(0.0, (double)this.partner.getBbHeight() * 0.5, 0.0);
         Vec3 diff = partnerCenter.subtract(mobCenter);
         if (!(diff.lengthSqr() < 1.0E-6)) {
            Vec3 dir = diff.normalize();
            Vec3 wanted = new Vec3(
               dir.x * this.mob.holyVassalMergeMaxMoveSpeed,
               HolyVassalEntity.HolyVassalBehaviorGoal.clamp(diff.y * 0.12, -this.mob.holyVassalMergeVerticalSpeed, this.mob.holyVassalMergeVerticalSpeed),
               dir.z * this.mob.holyVassalMergeMaxMoveSpeed
            );
            Vec3 old = this.mob.getDeltaMovement();
            double blend = HolyVassalEntity.HolyVassalBehaviorGoal.clamp(this.mob.holyVassalMergeVelocityBlend, 0.05, 1.0);
            Vec3 blended = old.scale(1.0 - blend).add(wanted.scale(blend));
            this.mob.setDeltaMovement(blended);
            this.mob.hasImpulse = true;
         }
      }

      private void tryMergeWithPartner() {
         if (this.mob.level() instanceof ServerLevel) {
            if (this.isValidPartner(this.partner)) {
               HolyVassalEntity absorber = this.chooseAbsorber(this.mob, this.partner);
               HolyVassalEntity absorbed = absorber == this.mob ? this.partner : this.mob;
               if (absorber != null && absorbed != null && absorber.isAlive() && absorbed.isAlive()) {
                  int gainedPoints = 1 + Math.max(0, absorbed.getMergeSizePoints());
                  absorber.setMergeSizePoints(absorber.getMergeSizePoints() + gainedPoints);
                  absorber.heal(Math.max(1.0F, absorbed.getHealth()));
                  absorbed.discard();
                  absorber.spawnMergeParticles();
               }
            }
         }
      }

      private HolyVassalEntity chooseAbsorber(HolyVassalEntity a, HolyVassalEntity b) {
         if (a.getMergeSizePoints() != b.getMergeSizePoints()) {
            return a.getMergeSizePoints() > b.getMergeSizePoints() ? a : b;
         } else if (a.getHealth() != b.getHealth()) {
            return a.getHealth() > b.getHealth() ? a : b;
         } else {
            return a.getUUID().compareTo(b.getUUID()) <= 0 ? a : b;
         }
      }
   }

   private static final class HolyVassalHoverOverLeaderGoal extends Goal {
      private final HolyVassalEntity mob;
      private LivingEntity anchor;
      private int recheckCooldown = 0;

      private HolyVassalHoverOverLeaderGoal(HolyVassalEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.getTarget() != null && this.mob.getTarget().isAlive()) {
            return false;
         } else {
            this.anchor = this.findBestAnchor();
            return this.anchor != null;
         }
      }

      public boolean canContinueToUse() {
         if (this.mob.getTarget() != null && this.mob.getTarget().isAlive()) {
            return false;
         } else {
            if (!this.isValidAnchor(this.anchor)) {
               this.anchor = this.findBestAnchor();
            }

            return this.anchor != null;
         }
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.recheckCooldown = 0;
      }

      public void stop() {
         this.anchor = null;
         this.mob.getNavigation().stop();
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.35));
      }

      public void tick() {
         if (this.recheckCooldown > 0) {
            this.recheckCooldown--;
         }

         if (this.recheckCooldown <= 0) {
            this.recheckCooldown = Math.max(1, this.mob.leaderHoverRecheckTicks);
            LivingEntity better = this.findBestAnchor();
            if (better != null) {
               this.anchor = better;
            }
         }

         if (!this.isValidAnchor(this.anchor)) {
            this.anchor = this.findBestAnchor();
            if (this.anchor == null) {
               return;
            }
         }

         this.mob.getLookControl().setLookAt(this.anchor, 20.0F, 20.0F);
         this.tickHoverAboveAnchor();
      }

      private LivingEntity findBestAnchor() {
         double radius = Math.max(1.0, this.mob.leaderHoverSearchRadius);
         double radiusSqr = radius * radius;
         List<LivingEntity> candidates = this.mob
            .level()
            .getEntitiesOfClass(
               LivingEntity.class,
               this.mob.getBoundingBox().inflate(radius),
               entity -> this.isValidAnchor(entity) && this.mob.distanceToSqr(entity) <= radiusSqr
            );
         LivingEntity best = null;
         double bestScore = Double.MAX_VALUE;

         for (LivingEntity candidate : candidates) {
            double score = this.mob.distanceToSqr(candidate);
            if (candidate.getType() == ThedullingModEntities.PROPHET.get()) {
               score *= 0.65;
            }

            if (best == null || score < bestScore) {
               best = candidate;
               bestScore = score;
            }
         }

         return best;
      }

      private boolean isValidAnchor(LivingEntity entity) {
         if (entity == null) {
            return false;
         } else if (!entity.isAlive() || entity.isRemoved()) {
            return false;
         } else if (entity == this.mob) {
            return false;
         } else if (entity.getType() == this.mob.getType()) {
            return false;
         } else {
            return entity.getType() == ThedullingModEntities.PROPHET.get() ? true : DullingLeaderFollowerManager.isViableLeader(entity);
         }
      }

      private void tickHoverAboveAnchor() {
         Vec3 current = this.mob.position();
         double orbit = (double)this.mob.tickCount * 0.025 + (double)this.mob.getId() * 0.37;
         double orbitX = Math.cos(orbit) * Math.max(0.0, this.mob.leaderHoverOrbitRadius);
         double orbitZ = Math.sin(orbit) * Math.max(0.0, this.mob.leaderHoverOrbitRadius);
         Vec3 desired = new Vec3(
            this.anchor.getX() + orbitX, this.anchor.getY() + (double)this.anchor.getBbHeight() + this.mob.leaderHoverAboveTarget, this.anchor.getZ() + orbitZ
         );
         Vec3 diff = desired.subtract(current);
         Vec3 wanted = new Vec3(
            diff.x, HolyVassalEntity.HolyVassalBehaviorGoal.clamp(diff.y * 0.08, -this.mob.leaderHoverVerticalSpeed, this.mob.leaderHoverVerticalSpeed), diff.z
         );
         double horizontal = Math.sqrt(wanted.x * wanted.x + wanted.z * wanted.z);
         double maxSpeed = Math.max(0.01, this.mob.leaderHoverMaxMoveSpeed);
         if (horizontal > maxSpeed) {
            double scale = maxSpeed / horizontal;
            wanted = new Vec3(wanted.x * scale, wanted.y, wanted.z * scale);
         }

         Vec3 old = this.mob.getDeltaMovement();
         Vec3 blended = old.scale(0.72).add(wanted.scale(0.28));
         this.mob.setDeltaMovement(blended);
         this.mob.hasImpulse = true;
      }
   }
}
