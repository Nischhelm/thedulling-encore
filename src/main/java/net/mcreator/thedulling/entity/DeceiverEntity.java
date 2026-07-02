package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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

public class DeceiverEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DeceiverEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DeceiverEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DeceiverEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> DISGUISED = SynchedEntityData.defineId(DeceiverEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> DISGUISE_ID = SynchedEntityData.defineId(DeceiverEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> REVEAL_TICKS = SynchedEntityData.defineId(DeceiverEntity.class, EntityDataSerializers.INT);
   private static final double DISGUISE_REVEAL_RANGE = 4.0;
   private static final int REVEAL_LOCK_TICKS = 14;
   private static final int REDISGUISE_DELAY_TICKS = 80;
   private static final double LOST_TARGET_FORGET_RANGE = 32.0;
   public double disguisedAllyAvoidRadius = 8.0;
   public double disguisedAllyAvoidSpeed = 1.15;
   public int disguisedAllyAvoidRepathTicks = 8;
   private static final String[] OVERWORLD_DISGUISE_POOL = new String[]{"cow", "pig", "sheep", "chicken", "villager", "cat", "wolf", "horse"};
   private static final String[] NETHER_DISGUISE_POOL = new String[]{"strider", "piglin", "zombified_piglin"};
   private static final String[] END_DISGUISE_POOL = new String[]{"enderman"};
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   private boolean disguiseInitialized = false;
   private int ticksWithoutValidTarget = 0;
   public String animationprocedure = "empty";
   String prevAnim = "empty";

   public DeceiverEntity(SpawnEntity packet, Level world) {
      this((EntityType<DeceiverEntity>)ThedullingModEntities.DECEIVER.get(), world);
   }

   public DeceiverEntity(EntityType<DeceiverEntity> type, Level world) {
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
      this.entityData.define(TEXTURE, "deceiver1");
      this.entityData.define(DISGUISED, true);
      this.entityData.define(DISGUISE_ID, "cow");
      this.entityData.define(REVEAL_TICKS, 0);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isDisguised() {
      return (Boolean)this.entityData.get(DISGUISED);
   }

   public String getDisguiseId() {
      return (String)this.entityData.get(DISGUISE_ID);
   }

   public int getRevealTicks() {
      return (Integer)this.entityData.get(REVEAL_TICKS);
   }

   public boolean isRevealLocked() {
      return this.getRevealTicks() > 0;
   }

   private void setRevealTicks(int ticks) {
      this.entityData.set(REVEAL_TICKS, Math.max(0, ticks));
   }

   public void enterRandomDisguise() {
      this.enterRandomDisguise(true);
   }

   private void enterRandomDisguise(boolean effects) {
      String[] pool = this.getDisguisePoolForCurrentDimension();
      String disguise = pool[this.random.nextInt(pool.length)];
      this.enterDisguise(disguise, effects);
   }

   private String[] getDisguisePoolForCurrentDimension() {
      if (this.level().dimension() == Level.NETHER) {
         return NETHER_DISGUISE_POOL;
      } else {
         return this.level().dimension() == Level.END ? END_DISGUISE_POOL : OVERWORLD_DISGUISE_POOL;
      }
   }

   public void enterDisguise(String disguiseId) {
      this.enterDisguise(disguiseId, true);
   }

   private void enterDisguise(String disguiseId, boolean effects) {
      if (!this.level().isClientSide) {
         String safeId = this.sanitizeDisguiseId(disguiseId);
         this.entityData.set(DISGUISE_ID, safeId);
         this.entityData.set(DISGUISED, true);
         this.setRevealTicks(0);
         this.setTarget(null);
         this.getNavigation().stop();
         this.swinging = false;
         this.animationprocedure = "empty";
         this.ticksWithoutValidTarget = 0;
         this.refreshDimensions();
         if (effects) {
            this.playDisguiseSwitchEffects();
         }
      }
   }

   public void revealFromDisguise() {
      if (!this.level().isClientSide && this.isDisguised()) {
         this.entityData.set(DISGUISED, false);
         this.setRevealTicks(14);
         this.getNavigation().stop();
         this.swinging = false;
         this.animationprocedure = "empty";
         this.ticksWithoutValidTarget = 0;
         this.refreshDimensions();
         this.playDisguiseSwitchEffects();
      }
   }

   private String sanitizeDisguiseId(String disguiseId) {
      if (disguiseId != null && !disguiseId.isBlank()) {
         String cleaned = disguiseId.toLowerCase(Locale.ROOT).trim();
         return this.isAllowedDisguiseId(cleaned) ? cleaned : this.fallbackDisguiseForCurrentDimension();
      } else {
         return this.fallbackDisguiseForCurrentDimension();
      }
   }

   private boolean isAllowedDisguiseId(String disguiseId) {
      for (String allowed : OVERWORLD_DISGUISE_POOL) {
         if (allowed.equals(disguiseId)) {
            return true;
         }
      }

      for (String allowedx : NETHER_DISGUISE_POOL) {
         if (allowedx.equals(disguiseId)) {
            return true;
         }
      }

      for (String allowedxx : END_DISGUISE_POOL) {
         if (allowedxx.equals(disguiseId)) {
            return true;
         }
      }

      return false;
   }

   private String fallbackDisguiseForCurrentDimension() {
      String[] pool = this.getDisguisePoolForCurrentDimension();
      return pool.length > 0 ? pool[0] : "enderman";
   }

   private void playDisguiseSwitchEffects() {
      if (this.level() instanceof ServerLevel server) {
         SoundEvent poof = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "poof"));
         if (poof != null) {
            server.playSound(null, this.blockPosition(), poof, SoundSource.HOSTILE, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
         }

         server.sendParticles(
            (SimpleParticleType)ThedullingModParticleTypes.RIPPLE.get(),
            this.getX(),
            this.getY() + (double)this.getBbHeight() * 0.5,
            this.getZ(),
            20,
            (double)this.getBbWidth() * 0.7,
            (double)this.getBbHeight() * 0.45,
            (double)this.getBbWidth() * 0.7,
            0.09
         );
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new DeceiverEntity.DeceiverAvoidDullAlliesWhileDisguisedGoal(this));
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
         public boolean canUse() {
            return !DeceiverEntity.this.isDisguised() && !DeceiverEntity.this.isRevealLocked() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !DeceiverEntity.this.isDisguised() && !DeceiverEntity.this.isRevealLocked() && super.canContinueToUse();
         }

         protected double getAttackReachSqr(LivingEntity entity) {
            return (double)(this.mob.getBbWidth() * this.mob.getBbWidth() + entity.getBbWidth());
         }
      });
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, entity -> {
         if (this.isDisguised()) {
            return false;
         } else {
            return this.isRevealLocked() ? false : this.isValidDeceiverTarget(entity);
         }
      }));
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this) {
         public boolean canUse() {
            return !DeceiverEntity.this.isDisguised() && !DeceiverEntity.this.isRevealLocked() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !DeceiverEntity.this.isDisguised() && !DeceiverEntity.this.isRevealLocked() && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   private boolean isValidDeceiverTarget(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (entity.getType() == this.getType()) {
         return false;
      } else {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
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
   }

   private boolean hasValidCombatTarget() {
      LivingEntity target = this.getTarget();
      if (target == null) {
         return false;
      } else if (!this.isValidDeceiverTarget(target)) {
         this.setTarget(null);
         return false;
      } else {
         double forgetRangeSqr = 1024.0;
         if (this.distanceToSqr(target) > forgetRangeSqr) {
            this.setTarget(null);
            return false;
         } else {
            return true;
         }
      }
   }

   private void ensureInitialDisguise() {
      if (!this.level().isClientSide && !this.disguiseInitialized) {
         this.disguiseInitialized = true;
         this.enterRandomDisguise(false);
      }
   }

   private void tickDisguiseLogic() {
      if (!this.level().isClientSide) {
         if (this.getRevealTicks() > 0) {
            this.setRevealTicks(this.getRevealTicks() - 1);
         }

         if (this.isDisguised()) {
            this.ticksWithoutValidTarget = 0;
            if (this.tickCount % 5 == 0) {
               List<LivingEntity> nearbyTargets = this.level()
                  .getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.0), this::isValidDeceiverTarget);
               if (!nearbyTargets.isEmpty()) {
                  LivingEntity closest = nearbyTargets.stream().min((a, b) -> Double.compare(this.distanceToSqr(a), this.distanceToSqr(b))).orElse(null);
                  if (closest != null) {
                     this.revealFromDisguise();
                     this.setTarget(closest);
                  }
               }
            }
         } else if (this.isRevealLocked()) {
            this.ticksWithoutValidTarget = 0;
         } else if (this.hasValidCombatTarget()) {
            this.ticksWithoutValidTarget = 0;
         } else {
            this.ticksWithoutValidTarget++;
            if (this.ticksWithoutValidTarget >= 80) {
               this.ticksWithoutValidTarget = 0;
               this.enterRandomDisguise(true);
            }
         }
      }
   }

   private boolean isDullAllyForDisguiseAvoidance(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (entity instanceof DeceiverEntity) {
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

   private LivingEntity findNearestDullAllyForDisguiseAvoidance() {
      double radius = Math.max(1.0, this.disguisedAllyAvoidRadius);
      double radiusSqr = radius * radius;
      return this.level()
         .getEntitiesOfClass(
            LivingEntity.class,
            this.getBoundingBox().inflate(radius),
            entity -> this.isDullAllyForDisguiseAvoidance(entity) && this.distanceToSqr(entity) <= radiusSqr
         )
         .stream()
         .min((a, b) -> Double.compare(this.distanceToSqr(a), this.distanceToSqr(b)))
         .orElse(null);
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return this.isDisguised()
         ? this.getDisguiseAmbientSound()
         : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrowl"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      if (this.isDisguised()) {
         super.playStepSound(pos, blockIn);
      } else {
         SoundEvent stomp = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp"));
         if (stomp != null) {
            this.playSound(stomp, 0.15F, 1.0F);
         }
      }
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return this.isDisguised() ? this.getDisguiseHurtSound() : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return this.isDisguised()
         ? this.getDisguiseDeathSound()
         : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   private SoundEvent getDisguiseAmbientSound() {
      String var1 = this.getDisguiseId();

      return switch (var1) {
         case "pig" -> SoundEvents.PIG_AMBIENT;
         case "sheep" -> SoundEvents.SHEEP_AMBIENT;
         case "chicken" -> SoundEvents.CHICKEN_AMBIENT;
         case "villager" -> SoundEvents.VILLAGER_AMBIENT;
         case "cat" -> SoundEvents.CAT_AMBIENT;
         case "wolf" -> SoundEvents.WOLF_AMBIENT;
         case "horse" -> SoundEvents.HORSE_AMBIENT;
         case "strider" -> SoundEvents.STRIDER_AMBIENT;
         case "piglin" -> SoundEvents.PIGLIN_AMBIENT;
         case "zombified_piglin" -> SoundEvents.ZOMBIFIED_PIGLIN_AMBIENT;
         case "enderman" -> SoundEvents.ENDERMAN_AMBIENT;
         case "cow" -> SoundEvents.COW_AMBIENT;
         default -> SoundEvents.COW_AMBIENT;
      };
   }

   private SoundEvent getDisguiseHurtSound() {
      String var1 = this.getDisguiseId();

      return switch (var1) {
         case "pig" -> SoundEvents.PIG_HURT;
         case "sheep" -> SoundEvents.SHEEP_HURT;
         case "chicken" -> SoundEvents.CHICKEN_HURT;
         case "villager" -> SoundEvents.VILLAGER_HURT;
         case "cat" -> SoundEvents.CAT_HURT;
         case "wolf" -> SoundEvents.WOLF_HURT;
         case "horse" -> SoundEvents.HORSE_HURT;
         case "strider" -> SoundEvents.STRIDER_HURT;
         case "piglin" -> SoundEvents.PIGLIN_HURT;
         case "zombified_piglin" -> SoundEvents.ZOMBIFIED_PIGLIN_HURT;
         case "enderman" -> SoundEvents.ENDERMAN_HURT;
         case "cow" -> SoundEvents.COW_HURT;
         default -> SoundEvents.COW_HURT;
      };
   }

   private SoundEvent getDisguiseDeathSound() {
      String var1 = this.getDisguiseId();

      return switch (var1) {
         case "pig" -> SoundEvents.PIG_DEATH;
         case "sheep" -> SoundEvents.SHEEP_DEATH;
         case "chicken" -> SoundEvents.CHICKEN_DEATH;
         case "villager" -> SoundEvents.VILLAGER_DEATH;
         case "cat" -> SoundEvents.CAT_DEATH;
         case "wolf" -> SoundEvents.WOLF_DEATH;
         case "horse" -> SoundEvents.HORSE_DEATH;
         case "strider" -> SoundEvents.STRIDER_DEATH;
         case "piglin" -> SoundEvents.PIGLIN_DEATH;
         case "zombified_piglin" -> SoundEvents.ZOMBIFIED_PIGLIN_DEATH;
         case "enderman" -> SoundEvents.ENDERMAN_DEATH;
         case "cow" -> SoundEvents.COW_DEATH;
         default -> SoundEvents.COW_DEATH;
      };
   }

   public boolean canBeSeenAsEnemy() {
      return this.isDisguised() ? false : super.canBeSeenAsEnemy();
   }

   public double getVisibilityPercent(Entity lookingEntity) {
      return this.isDisguised() && !(lookingEntity instanceof Player) ? 0.0 : super.getVisibilityPercent(lookingEntity);
   }

   public boolean doHurtTarget(Entity target) {
      boolean success = super.doHurtTarget(target);
      if (!this.level().isClientSide && success && target instanceof LivingEntity livingTarget && this.random.nextFloat() < 0.5F) {
         livingTarget.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0), this);
      }

      return success;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         if (source.getEntity() instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return super.hurt(source, amount);
         }

         if (!this.level().isClientSide && this.isDisguised()) {
            this.revealFromDisguise();
            if (source.getEntity() instanceof LivingEntity attacker && this.isValidDeceiverTarget(attacker)) {
               this.setTarget(attacker);
            }
         }

         return super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("Disguised", this.isDisguised());
      compound.putString("DisguiseId", this.getDisguiseId());
      compound.putInt("RevealTicks", this.getRevealTicks());
      compound.putBoolean("DisguiseInitialized", this.disguiseInitialized);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("Disguised")) {
         this.entityData.set(DISGUISED, compound.getBoolean("Disguised"));
      }

      if (compound.contains("DisguiseId")) {
         this.entityData.set(DISGUISE_ID, this.sanitizeDisguiseId(compound.getString("DisguiseId")));
      }

      if (compound.contains("RevealTicks")) {
         this.setRevealTicks(compound.getInt("RevealTicks"));
      }

      if (compound.contains("DisguiseInitialized")) {
         this.disguiseInitialized = compound.getBoolean("DisguiseInitialized");
      } else {
         this.disguiseInitialized = true;
      }
   }

   public void baseTick() {
      super.baseTick();
      this.ensureInitialDisguise();
      this.tickDisguiseLogic();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 6.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 6.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 1.0);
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
      if (!this.isDisguised() && !this.isRevealLocked()) {
         if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
            this.swinging = true;
            this.lastSwing = this.level().getGameTime();
         }

         if (this.swinging && this.lastSwing + 10L <= this.level().getGameTime()) {
            this.swinging = false;
         }

         if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
            event.getController().forceAnimationReset();
            return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
         } else {
            return PlayState.CONTINUE;
         }
      } else {
         return PlayState.STOP;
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

   private static class DeceiverAvoidDullAlliesWhileDisguisedGoal extends Goal {
      private final DeceiverEntity mob;
      private LivingEntity avoidTarget;
      private int repathCooldown = 0;

      private DeceiverAvoidDullAlliesWhileDisguisedGoal(DeceiverEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         if (!this.mob.isDisguised()) {
            return false;
         } else {
            this.avoidTarget = this.mob.findNearestDullAllyForDisguiseAvoidance();
            return this.avoidTarget != null;
         }
      }

      public boolean canContinueToUse() {
         if (!this.mob.isDisguised()) {
            return false;
         } else {
            if (this.avoidTarget == null || !this.avoidTarget.isAlive() || !this.mob.isDullAllyForDisguiseAvoidance(this.avoidTarget)) {
               this.avoidTarget = this.mob.findNearestDullAllyForDisguiseAvoidance();
            }

            if (this.avoidTarget == null) {
               return false;
            } else {
               double radius = Math.max(1.0, this.mob.disguisedAllyAvoidRadius);
               return this.mob.distanceToSqr(this.avoidTarget) <= radius * radius;
            }
         }
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.repathCooldown = 0;
      }

      public void stop() {
         this.avoidTarget = null;
         this.repathCooldown = 0;
      }

      public void tick() {
         if (this.avoidTarget != null) {
            if (this.repathCooldown > 0) {
               this.repathCooldown--;
            } else {
               this.repathCooldown = Math.max(1, this.mob.disguisedAllyAvoidRepathTicks);
               Vec3 awayPos = DefaultRandomPos.getPosAway(this.mob, 12, 7, this.avoidTarget.position());
               if (awayPos == null) {
                  Vec3 away = this.mob.position().subtract(this.avoidTarget.position());
                  away = new Vec3(away.x, 0.0, away.z);
                  if (away.lengthSqr() < 1.0E-6) {
                     away = Vec3.directionFromRotation(0.0F, this.mob.getYRot());
                     away = new Vec3(away.x, 0.0, away.z);
                  }

                  if (away.lengthSqr() < 1.0E-6) {
                     return;
                  }

                  away = away.normalize();
                  double fleeDistance = Math.max(4.0, this.mob.disguisedAllyAvoidRadius);
                  awayPos = this.mob.position().add(away.scale(fleeDistance));
               }

               this.mob.getNavigation().moveTo(awayPos.x, awayPos.y, awayPos.z, Math.max(0.1, this.mob.disguisedAllyAvoidSpeed));
            }
         }
      }
   }
}
