package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.BurgeoningSolarHandler;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DrillerTunnelGoal;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.world.BurgeoningPopulationData;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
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

public class BurgeoningEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(BurgeoningEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(BurgeoningEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(BurgeoningEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> SOLAR_MODE = SynchedEntityData.defineId(BurgeoningEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Float> SOLAR_BEAM_X = SynchedEntityData.defineId(BurgeoningEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> SOLAR_BEAM_Y = SynchedEntityData.defineId(BurgeoningEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> SOLAR_BEAM_Z = SynchedEntityData.defineId(BurgeoningEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Boolean> WEAKENED_SOLAR = SynchedEntityData.defineId(BurgeoningEntity.class, EntityDataSerializers.BOOLEAN);
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private long lastDamageTakenGameTime = -100000L;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";

   public BurgeoningEntity(SpawnEntity packet, Level world) {
      this((EntityType<BurgeoningEntity>)ThedullingModEntities.BURGEONING.get(), world);
   }

   public BurgeoningEntity(EntityType<BurgeoningEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "burgeoning_texture");
      this.entityData.define(SOLAR_MODE, 0);
      this.entityData.define(SOLAR_BEAM_X, 0.0F);
      this.entityData.define(SOLAR_BEAM_Y, 0.0F);
      this.entityData.define(SOLAR_BEAM_Z, 0.0F);
      this.entityData.define(WEAKENED_SOLAR, false);
   }

   public boolean isWeakenedSolar() {
      return (Boolean)this.entityData.get(WEAKENED_SOLAR);
   }

   public void setWeakenedSolar(boolean weakened) {
      this.entityData.set(WEAKENED_SOLAR, weakened);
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

   public boolean canUseSolarHealing(long gameTime) {
      return this.getTarget() != null && this.getTarget().isAlive() ? false : gameTime - this.lastDamageTakenGameTime >= 100L;
   }

   protected void registerGoals() {
      super.registerGoals();
      int ANIM_TICKS = 15;
      int HIT_TICK = 12;
      int COOLDOWN_TICKS = 17;
      this.goalSelector.addGoal(1, new DrillerTunnelGoal(this, 1.0));
      this.goalSelector.addGoal(2, new DestroyerDelayedMeleeGoal(this, 0.6, false, 15, 12, 17));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.targetSelector
         .addGoal(5, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, false, false, target -> target != null && target.getType().is(DULL_TAG)));
      this.targetSelector.addGoal(6, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, false, false, this::isSecondaryHostileTarget));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(7, new FloatGoal(this));
   }

   private boolean isSecondaryHostileTarget(LivingEntity target) {
      if (target == null) {
         return false;
      } else if (target.getType().is(DULL_TAG)) {
         return false;
      } else if (!(target instanceof Monster)) {
         return false;
      } else {
         ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
         if (key == null) {
            return false;
         } else {
            String namespace = key.getNamespace();
            return !"minecraft".equals(namespace) && !"thedulling".equals(namespace);
         }
      }
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "burgeoninghit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "burgeoningdeath"));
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

   protected void actuallyHurt(DamageSource source, float amount) {
      if (!source.is(DamageTypes.GENERIC_KILL) && !"genericKill".equals(source.getMsgId())) {
         if (amount > 0.0F && !this.level().isClientSide) {
            this.lastDamageTakenGameTime = this.level().getGameTime();
         }

         super.actuallyHurt(source, Math.min(amount, 4.0F));
      } else {
         super.actuallyHurt(source, amount);
      }
   }

   public boolean canBeAffected(MobEffectInstance effectInstance) {
      MobEffectCategory category = effectInstance.getEffect().getCategory();
      return category != MobEffectCategory.HARMFUL && category != MobEffectCategory.NEUTRAL ? super.canBeAffected(effectInstance) : false;
   }

   public boolean doHurtTarget(Entity entity) {
      boolean hit = super.doHurtTarget(entity);
      if (hit && entity instanceof LivingEntity living) {
         living.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.BIRCH_TOXIN.get(), 200, 0), this);
      }

      return hit;
   }

   public boolean killedEntity(ServerLevel level, LivingEntity entity) {
      boolean result = super.killedEntity(level, entity);
      this.heal(this.getMaxHealth() * 0.5F);
      this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1, false, true));
      return result;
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

   public int getSolarMode() {
      return (Integer)this.entityData.get(SOLAR_MODE);
   }

   public void setSolarMode(int mode) {
      this.entityData.set(SOLAR_MODE, mode);
   }

   public Vec3 getSolarBeamEnd() {
      return new Vec3(
         (double)((Float)this.entityData.get(SOLAR_BEAM_X)).floatValue(),
         (double)((Float)this.entityData.get(SOLAR_BEAM_Y)).floatValue(),
         (double)((Float)this.entityData.get(SOLAR_BEAM_Z)).floatValue()
      );
   }

   public void setSolarBeamEnd(Vec3 end) {
      this.entityData.set(SOLAR_BEAM_X, (float)end.x);
      this.entityData.set(SOLAR_BEAM_Y, (float)end.y);
      this.entityData.set(SOLAR_BEAM_Z, (float)end.z);
   }

   public Vec3 getSolarOrbWorldPos(float partialTick) {
      double x = Mth.lerp((double)partialTick, this.xOld, this.getX());
      double y = Mth.lerp((double)partialTick, this.yOld, this.getY());
      double z = Mth.lerp((double)partialTick, this.zOld, this.getZ());
      double hover = Math.sin((double)((float)this.tickCount + partialTick) * 0.11) * 0.06;
      return new Vec3(x, y + (double)this.getBbHeight() + 0.95 + hover, z);
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         BurgeoningSolarHandler.tick(this);
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
         BurgeoningPopulationData.get(serverLevel).registerBurgeoning(this);
         long timeOfDay = this.level().getDayTime() % 24000L;
         boolean trueDaytime = timeOfDay >= 0L && timeOfDay < 12000L;
         if (this.level().dimension().equals(Level.OVERWORLD) && !trueDaytime) {
            this.remove(RemovalReason.KILLED);
         }
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
         BurgeoningPopulationData.get(serverLevel).unregisterBurgeoning(this);
      }

      super.remove(reason);
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.BURGEONING.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 10.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 8.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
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
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 15L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("shankattack"));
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
      if (!this.level().isClientSide) {
         this.setSolarMode(0);
         this.setSolarBeamEnd(this.getSolarOrbWorldPos(1.0F));
      }

      if (this.deathTime == 40) {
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 0, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
