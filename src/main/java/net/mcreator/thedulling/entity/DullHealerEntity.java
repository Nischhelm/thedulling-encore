package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.DullHealerEntityDiesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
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

public class DullHealerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DullHealerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DullHealerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DullHealerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> HEALING_VISUAL = SynchedEntityData.defineId(DullHealerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Integer> HEAL_TARGET_ID = SynchedEntityData.defineId(DullHealerEntity.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private String prevAnim = "empty";
   public String animationprocedure = "empty";
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "dull"));
   private static final int HEAL_START_RANGE = 12;
   private static final int HEAL_CANCEL_RANGE = 14;
   private static final int HEAL_COOLDOWN_TICKS = 100;
   private static final float HEAL_CANCEL_DAMAGE = 20.0F;
   private static final int BUFF_REFRESH_EVERY = 20;
   private static final int BUFF_DURATION = 80;
   private static final double HEAL_START_RANGE_SQR = 144.0;
   private static final double HEAL_CANCEL_RANGE_SQR = 196.0;
   private static final int HEAL_TARGET_SCAN_MIN = 20;
   private static final int HEAL_TARGET_SCAN_RANDOM = 20;
   private static final int HEAL_REPATH_EVERY = 10;
   private static final int RANGED_FIRE_INTERVAL = 30;
   private static final Map<UUID, Integer> ACTIVE_HEALERS_BY_TARGET = new HashMap<>();
   private int healCooldownTicks = 0;
   private boolean healing = false;
   private LivingEntity healTarget = null;
   private int healTicker = 0;
   private int healTargetScanCooldown = 0;
   private int healRepathCooldown = 0;
   private LivingEntity cachedHealCandidate = null;
   private int rangedFireCooldown = 0;

   public DullHealerEntity(SpawnEntity packet, Level world) {
      this((EntityType<DullHealerEntity>)ThedullingModEntities.DULL_HEALER.get(), world);
   }

   public DullHealerEntity(EntityType<DullHealerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 50;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new FlyingMoveControl(this, 10, true);
      this.healTargetScanCooldown = this.random.nextInt(20);
      this.rangedFireCooldown = this.random.nextInt(30);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "healerfinal");
      this.entityData.define(HEALING_VISUAL, false);
      this.entityData.define(HEAL_TARGET_ID, -1);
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
      this.goalSelector.addGoal(0, new DullHealerEntity.HealAlliesGoal());
      this.goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8, 20) {
         protected Vec3 getPosition() {
            RandomSource random = DullHealerEntity.this.getRandom();
            double x = DullHealerEntity.this.getX() + (double)(random.nextFloat() * 2.0F - 1.0F) * 16.0;
            double y = DullHealerEntity.this.getY() + (double)(random.nextFloat() * 2.0F - 1.0F) * 16.0;
            double z = DullHealerEntity.this.getZ() + (double)(random.nextFloat() * 2.0F - 1.0F) * 16.0;
            return new Vec3(x, y, z);
         }
      });
      this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(9, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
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
      if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         boolean result = super.hurt(source, amount);
         if (result && this.healing && amount >= 20.0F) {
            this.cancelHealingAndCooldown();
         }

         return result;
      }
   }

   public void die(DamageSource source) {
      if (!this.level().isClientSide) {
         this.stopHealing();
      }

      super.die(source);
      DullHealerEntityDiesProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ());
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide) {
         this.stopHealing();
      }

      super.remove(reason);
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("HealCooldown", this.healCooldownTicks);
      compound.putInt("RangedCooldown", this.rangedFireCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("HealCooldown")) {
         this.healCooldownTicks = compound.getInt("HealCooldown");
      }

      if (compound.contains("RangedCooldown")) {
         this.rangedFireCooldown = compound.getInt("RangedCooldown");
      }

      this.healing = false;
      this.healTarget = null;
      this.healTicker = 0;
      this.cachedHealCandidate = null;
      this.syncHealBeam(null);
   }

   public void baseTick() {
      super.baseTick();
      this.setNoGravity(true);
      if (!this.level().isClientSide) {
         if (this.healCooldownTicks > 0) {
            this.healCooldownTicks--;
         }

         if (this.rangedFireCooldown > 0) {
            this.rangedFireCooldown--;
         }

         if (this.healRepathCooldown > 0) {
            this.healRepathCooldown--;
         }

         if (this.healing) {
            this.tickHealingChannel();
         } else if (this.healCooldownTicks > 0 && this.rangedFireCooldown <= 0) {
            this.doRangedAttackWhileOnCooldown();
            this.rangedFireCooldown = 30;
         }
      }
   }

   private void tickHealingChannel() {
      if (this.healTarget == null || !this.healTarget.isAlive()) {
         this.cancelHealingAndCooldown();
      } else if (isFullHealth(this.healTarget)) {
         this.stopHealing();
      } else if (this.distanceToSqr(this.healTarget) > 196.0) {
         this.cancelHealingAndCooldown();
      } else {
         this.healTicker++;
         if (this.healTicker >= 20) {
            this.healTicker = 0;
            this.applyHealingEffectsStacked(this, this.healTarget);
         }

         this.getLookControl().setLookAt(this.healTarget, 30.0F, 30.0F);
         if ((this.tickCount & 3) == 0) {
            this.getNavigation().stop();
         }
      }
   }

   public boolean isVisuallyHealing() {
      return (Boolean)this.entityData.get(HEALING_VISUAL);
   }

   @Nullable
   public LivingEntity getHealBeamTarget() {
      int id = (Integer)this.entityData.get(HEAL_TARGET_ID);
      if (id < 0) {
         return null;
      } else {
         if (this.level().getEntity(id) instanceof LivingEntity living && living.isAlive()) {
            return living;
         }

         return null;
      }
   }

   private void syncHealBeam(@Nullable LivingEntity target) {
      if (!this.level().isClientSide) {
         boolean visual = target != null;
         int id = target != null ? target.getId() : -1;
         if ((Boolean)this.entityData.get(HEALING_VISUAL) != visual) {
            this.entityData.set(HEALING_VISUAL, visual);
         }

         if ((Integer)this.entityData.get(HEAL_TARGET_ID) != id) {
            this.entityData.set(HEAL_TARGET_ID, id);
         }
      }
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.0F);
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
         (EntityType)ThedullingModEntities.DULL_HEALER.get(),
         Type.NO_RESTRICTIONS,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.5)
         .add(Attributes.MAX_HEALTH, 20.0)
         .add(Attributes.ARMOR, 12.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 32.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.2)
         .add(Attributes.FLYING_SPEED, 0.5);
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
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

   private void startHealing(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (!this.healing || this.healTarget != target) {
            this.stopHealing();
            this.healing = true;
            this.healTarget = target;
            this.cachedHealCandidate = target;
            this.healTicker = 0;
            registerHealingTarget(target);
            this.syncHealBeam(target);
            this.applyHealingEffectsStacked(this, target);
         }
      }
   }

   private void stopHealing() {
      LivingEntity oldTarget = this.healTarget;
      boolean wasHealing = this.healing;
      this.healing = false;
      this.healTarget = null;
      this.healTicker = 0;
      this.cachedHealCandidate = null;
      if (wasHealing && oldTarget != null && !this.level().isClientSide) {
         unregisterHealingTarget(oldTarget.getUUID());
      }

      this.syncHealBeam(null);
   }

   private void cancelHealingAndCooldown() {
      this.stopHealing();
      this.healCooldownTicks = 100;
   }

   private static void registerHealingTarget(LivingEntity target) {
      UUID id = target.getUUID();
      ACTIVE_HEALERS_BY_TARGET.put(id, ACTIVE_HEALERS_BY_TARGET.getOrDefault(id, 0) + 1);
   }

   private static void unregisterHealingTarget(UUID id) {
      Integer count = ACTIVE_HEALERS_BY_TARGET.get(id);
      if (count != null) {
         if (count <= 1) {
            ACTIVE_HEALERS_BY_TARGET.remove(id);
         } else {
            ACTIVE_HEALERS_BY_TARGET.put(id, count - 1);
         }
      }
   }

   private static int getActiveHealerCountFor(LivingEntity target) {
      return target == null ? 1 : Math.max(1, ACTIVE_HEALERS_BY_TARGET.getOrDefault(target.getUUID(), 1));
   }

   private static boolean isFullHealth(LivingEntity le) {
      return le != null && le.getHealth() >= le.getMaxHealth() - 0.001F;
   }

   private static boolean isDull(Entity e) {
      if (e instanceof LivingEntity le) {
         if (le.getType().is(DULL_TAG)) {
            return true;
         } else {
            return le.getAttributes() != null && ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null
               ? le.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                  && le.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
               : false;
         }
      } else {
         return false;
      }
   }

   private static boolean isHealer(Entity e) {
      return e instanceof DullHealerEntity;
   }

   private double healSearchRange() {
      return Math.max(32.0, this.getAttributeValue(Attributes.FOLLOW_RANGE));
   }

   private boolean isValidHealCandidate(LivingEntity le, double range) {
      if (le == null || !le.isAlive()) {
         return false;
      } else if (!isDull(le)) {
         return false;
      } else if (isHealer(le)) {
         return false;
      } else {
         return isFullHealth(le) ? false : this.distanceToSqr(le) <= range * range;
      }
   }

   @Nullable
   private LivingEntity getCachedBestHealTarget(boolean forceScan) {
      double range = this.healSearchRange();
      if (this.isValidHealCandidate(this.cachedHealCandidate, range)) {
         return this.cachedHealCandidate;
      } else {
         this.cachedHealCandidate = null;
         if (!forceScan && this.healTargetScanCooldown > 0) {
            this.healTargetScanCooldown--;
            return null;
         } else {
            this.healTargetScanCooldown = 20 + this.random.nextInt(21);
            this.cachedHealCandidate = this.findBestHealTarget();
            return this.cachedHealCandidate;
         }
      }
   }

   @Nullable
   private LivingEntity findBestHealTarget() {
      double range = this.healSearchRange();
      List<LivingEntity> candidates = this.level()
         .getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(range), lex -> this.isValidHealCandidate(lex, range));
      if (candidates.isEmpty()) {
         return null;
      } else {
         LivingEntity best = null;
         double bestPct = 1.01;

         for (LivingEntity le : candidates) {
            double pct = (double)(le.getHealth() / le.getMaxHealth());
            if (pct < bestPct) {
               bestPct = pct;
               best = le;
            }
         }

         return best;
      }
   }

   private void applyHealingEffectsStacked(DullHealerEntity healer, LivingEntity recipient) {
      if (recipient != null && recipient.isAlive()) {
         int activeHealerCount = getActiveHealerCountFor(recipient);
         int regenAmpRecipient = 1 + (activeHealerCount - 1);
         int resistAmpRecipient = activeHealerCount - 1;
         recipient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, regenAmpRecipient, true, true, true));
         recipient.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, resistAmpRecipient, true, true, true));
         healer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, true, true, true));
         healer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0, true, true, true));
      }
   }

   private void doRangedAttackWhileOnCooldown() {
      LivingEntity target = this.findNearestNonDullTarget(24.0);
      if (target != null) {
         this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         this.shootDullshotAt(target);
      }
   }

   @Nullable
   private LivingEntity findNearestNonDullTarget(double radius) {
      double radiusSqr = radius * radius;
      List<LivingEntity> list = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius), lex -> {
         if (lex == null || !lex.isAlive()) {
            return false;
         } else if (isDull(lex)) {
            return false;
         } else {
            if (lex instanceof Player p && (p.isCreative() || p.isSpectator())) {
               return false;
            }

            return this.distanceToSqr(lex) <= radiusSqr;
         }
      });
      LivingEntity best = null;
      double bestDist = Double.MAX_VALUE;

      for (LivingEntity le : list) {
         double d = this.distanceToSqr(le);
         if (d < bestDist) {
            bestDist = d;
            best = le;
         }
      }

      return best;
   }

   private void shootDullshotAt(LivingEntity target) {
      EntityType<? extends Projectile> type = (EntityType<? extends Projectile>)ThedullingModEntities.DULLSHOT.get();
      Projectile proj = (Projectile)type.create(this.level());
      if (proj != null) {
         Vec3 eye = this.getEyePosition();
         proj.moveTo(eye.x, eye.y - 0.1, eye.z, this.getYRot(), this.getXRot());
         double dx = target.getX() - eye.x;
         double dy = target.getEyeY() - eye.y;
         double dz = target.getZ() - eye.z;
         Vec3 vel = new Vec3(dx, dy, dz).normalize().scale(0.35);
         proj.setDeltaMovement(vel);
         this.level().addFreshEntity(proj);
         this.entityData.set(SHOOT, true);
      }
   }

   private class HealAlliesGoal extends Goal {
      HealAlliesGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET, Flag.JUMP));
      }

      public boolean canUse() {
         if (DullHealerEntity.this.healCooldownTicks > 0) {
            return false;
         } else {
            return DullHealerEntity.this.healing ? false : DullHealerEntity.this.getCachedBestHealTarget(false) != null;
         }
      }

      public boolean canContinueToUse() {
         if (DullHealerEntity.this.healCooldownTicks > 0) {
            return false;
         } else {
            return DullHealerEntity.this.healing ? true : DullHealerEntity.this.getCachedBestHealTarget(false) != null;
         }
      }

      public boolean isInterruptable() {
         return !DullHealerEntity.this.healing;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         LivingEntity target = DullHealerEntity.this.getCachedBestHealTarget(false);
         if (target != null) {
            this.approachOrHeal(target);
         }
      }

      public void tick() {
         if (DullHealerEntity.this.healing) {
            DullHealerEntity.this.getNavigation().stop();
            DullHealerEntity.this.setDeltaMovement(DullHealerEntity.this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
         } else {
            LivingEntity target = DullHealerEntity.this.getCachedBestHealTarget(false);
            if (target != null) {
               this.approachOrHeal(target);
            }
         }
      }

      private void approachOrHeal(LivingEntity target) {
         DullHealerEntity.this.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (DullHealerEntity.this.distanceToSqr(target) > 144.0) {
            if (DullHealerEntity.this.healRepathCooldown <= 0) {
               DullHealerEntity.this.healRepathCooldown = 10;
               Vec3 to = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
               DullHealerEntity.this.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            }
         } else {
            DullHealerEntity.this.startHealing(target);
            DullHealerEntity.this.getNavigation().stop();
         }
      }

      public void stop() {
      }
   }
}
