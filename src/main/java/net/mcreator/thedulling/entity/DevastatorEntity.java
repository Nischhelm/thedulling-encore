package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DevastatorAttackManager;
import net.mcreator.thedulling.DevastatorMeleeGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.DevastatorSpawnProcedure;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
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

public class DevastatorEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DevastatorEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DevastatorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DevastatorEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private final ServerBossEvent bossInfo = new ServerBossEvent(this.getDisplayName(), BossBarColor.RED, BossBarOverlay.NOTCHED_10);
   private static final String INTRO_DONE_TAG = "thedulling_devastator_intro_done";
   private static final String INTRO_AGE_TAG = "thedulling_devastator_intro_age";
   private static final String INTRO_SPAWN_PROC_FIRED_TAG = "thedulling_devastator_intro_spawn_proc_fired";
   private static final String INTRO_ROAR_FIRED_TAG = "thedulling_devastator_intro_roar_fired";
   private static final String DEV_REGEN_REASON = "thedulling_dev_regen_reason";
   private static final String DEV_NO_TARGET_SINCE = "thedulling_dev_no_target_since";
   private static final String DEV_NO_DAMAGE_SINCE = "thedulling_dev_no_damage_since";
   private static final String DEV_TRACK_TARGET_UUID = "thedulling_dev_track_target_uuid";
   private static final int DEV_REGEN_TRIGGER_TICKS = 100;
   private static final int DEV_REGEN_DURATION_TICKS = 200;
   private static final int DEV_REGEN_REFRESH_THRESHOLD = 40;
   private static final int DEV_REGEN_AMP = 2;
   private static final int INTRO_TOTAL_TICKS = 90;
   private static final int INTRO_SPAWN_PROC_TICK = 1;
   private static final int INTRO_ROAR_TICK = 70;
   String prevAnim = "empty";

   public void onAddedToWorld() {
      super.onAddedToWorld();
      if (!this.level().isClientSide) {
         this.startSpawnIntroIfNeeded();
      }
   }

   private boolean isSpawnIntroActive() {
      if (this.level().isClientSide) {
         return false;
      } else if (this.getPersistentData().getBoolean("thedulling_devastator_intro_done")) {
         return false;
      } else {
         int age = this.getPersistentData().getInt("thedulling_devastator_intro_age");
         return age >= 0 && age < 90;
      }
   }

   private void startSpawnIntroIfNeeded() {
      CompoundTag nbt = this.getPersistentData();
      if (!nbt.getBoolean("thedulling_devastator_intro_done")) {
         nbt.putInt("thedulling_devastator_intro_age", 0);
         nbt.putBoolean("thedulling_devastator_intro_spawn_proc_fired", false);
         nbt.putBoolean("thedulling_devastator_intro_roar_fired", false);
         nbt.putBoolean("thedulling_attack_active", true);
         nbt.putLong("thedulling_next_attack_tick", -1L);
         nbt.putBoolean("thedulling_melee_active", false);
         nbt.putLong("thedulling_melee_lock_until", this.level().getGameTime() + 90L);
         this.getNavigation().stop();
         Vec3 dm = this.getDeltaMovement();
         this.setDeltaMovement(0.0, dm.y, 0.0);
      }
   }

   private void tickSpawnIntro() {
      CompoundTag nbt = this.getPersistentData();
      int age = nbt.getInt("thedulling_devastator_intro_age");
      long now = this.level().getGameTime();
      nbt.putBoolean("thedulling_attack_active", true);
      long lockUntil = now + (long)(90 - age);
      long curLock = nbt.getLong("thedulling_melee_lock_until");
      if (curLock < lockUntil) {
         nbt.putLong("thedulling_melee_lock_until", lockUntil);
      }

      this.getNavigation().stop();
      this.zza = 0.0F;
      this.xxa = 0.0F;
      this.yya = 0.0F;
      Vec3 dm = this.getDeltaMovement();
      this.setDeltaMovement(0.0, dm.y, 0.0);
      nbt.putInt("thedulling_devastator_intro_age", ++age);
      if (age == 1 && !nbt.getBoolean("thedulling_devastator_intro_spawn_proc_fired")) {
         nbt.putBoolean("thedulling_devastator_intro_spawn_proc_fired", true);
         DevastatorSpawnProcedure.execute(this);
      }

      if (age == 70 && !nbt.getBoolean("thedulling_devastator_intro_roar_fired")) {
         nbt.putBoolean("thedulling_devastator_intro_roar_fired", true);
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "gospel"));
         if (sound != null) {
            this.level().playSound(null, this.blockPosition(), sound, SoundSource.HOSTILE, 2.0F, 1.0F);
         }
      }

      if (age >= 90) {
         nbt.putBoolean("thedulling_devastator_intro_done", true);
         nbt.putBoolean("thedulling_attack_active", false);
         nbt.putLong("thedulling_next_attack_tick", -1L);
         nbt.putInt("thedulling_devastator_intro_age", 90);
      }
   }

   public DevastatorEntity(SpawnEntity packet, Level world) {
      this((EntityType<DevastatorEntity>)ThedullingModEntities.DEVASTATOR.get(), world);
   }

   public DevastatorEntity(EntityType<DevastatorEntity> type, Level world) {
      super(type, world);
      this.xpReward = 900;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "devastator2");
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

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new DevastatorMeleeGoal(this, 0.8, false));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            5,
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dull_growl_guttural"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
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
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         boolean result = super.hurt(source, amount);
         if (result && !this.level().isClientSide) {
            Entity attacker = source.getEntity();
            LivingEntity t = this.getTarget();
            if (attacker != null && t != null && t.isAlive() && attacker.getUUID().equals(t.getUUID())) {
               CompoundTag nbt = this.getPersistentData();
               long now = this.level().getGameTime();
               nbt.putLong("thedulling_dev_no_damage_since", now);
               if (nbt.getInt("thedulling_dev_regen_reason") == 2) {
                  this.clearAntiChipRegen();
                  nbt.putInt("thedulling_dev_regen_reason", 0);
               }
            }
         }

         return result;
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
      if (this.isSpawnIntroActive()) {
         this.tickSpawnIntro();
         this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
      } else {
         super.customServerAiStep();
         this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
      }
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         if (!this.isSpawnIntroActive()) {
            if (this.getPersistentData().getBoolean("thedulling_devastator_intro_done")) {
               DevastatorAttackManager.tick(this);
               this.tickAntiChipRegen();
            }
         }
      }
   }

   private void tickAntiChipRegen() {
      if (!this.level().isClientSide) {
         CompoundTag nbt = this.getPersistentData();
         long now = this.level().getGameTime();
         if (!nbt.contains("thedulling_dev_no_target_since")) {
            nbt.putLong("thedulling_dev_no_target_since", -1L);
         }

         if (!nbt.contains("thedulling_dev_no_damage_since")) {
            nbt.putLong("thedulling_dev_no_damage_since", now);
         }

         if (!nbt.contains("thedulling_dev_regen_reason")) {
            nbt.putInt("thedulling_dev_regen_reason", 0);
         }

         LivingEntity t = this.getTarget();
         if (t != null && t.isAlive()) {
            nbt.putLong("thedulling_dev_no_target_since", -1L);
            boolean changed = !nbt.hasUUID("thedulling_dev_track_target_uuid") || !nbt.getUUID("thedulling_dev_track_target_uuid").equals(t.getUUID());
            if (changed) {
               this.clearAntiChipRegen();
               nbt.putInt("thedulling_dev_regen_reason", 0);
               nbt.putUUID("thedulling_dev_track_target_uuid", t.getUUID());
               nbt.putLong("thedulling_dev_no_damage_since", now);
            }
         } else {
            long noTargetSince = nbt.getLong("thedulling_dev_no_target_since");
            if (noTargetSince < 0L) {
               nbt.putLong("thedulling_dev_no_target_since", now);
            }
         }

         long noTargetSincex = nbt.getLong("thedulling_dev_no_target_since");
         boolean condNoTarget = (t == null || !t.isAlive()) && noTargetSincex >= 0L && now - noTargetSincex >= 100L;
         boolean condNoDamageFromTarget = false;
         if (t != null && t.isAlive()) {
            long noDamageSince = nbt.getLong("thedulling_dev_no_damage_since");
            condNoDamageFromTarget = now - noDamageSince >= 100L;
         }

         int desiredReason = condNoTarget ? 1 : (condNoDamageFromTarget ? 2 : 0);
         if (desiredReason == 0) {
            this.clearAntiChipRegen();
            nbt.putInt("thedulling_dev_regen_reason", 0);
         } else if (desiredReason != 1 && nbt.getInt("thedulling_dev_regen_reason") == 1 && t != null && t.isAlive()) {
            this.clearAntiChipRegen();
            nbt.putInt("thedulling_dev_regen_reason", 0);
         } else {
            nbt.putInt("thedulling_dev_regen_reason", desiredReason);
            MobEffectInstance cur = this.getEffect(MobEffects.REGENERATION);
            if (cur == null || cur.getAmplifier() != 2 || cur.getDuration() <= 40) {
               this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2, false, true));
            }
         }
      }
   }

   private void clearAntiChipRegen() {
      this.removeEffect(MobEffects.REGENERATION);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 300.0);
      builder = builder.add(Attributes.ARMOR, 16.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 20.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 4.0);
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

      if (this.swinging && this.lastSwing + 31L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 5, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
