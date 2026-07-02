package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.AdapticonBossBarStateS2CPacket;
import net.mcreator.thedulling.AdapticonBossSequenceManager;
import net.mcreator.thedulling.AdapticonDeathAttackManager;
import net.mcreator.thedulling.AdapticonDeathAttackScheduler;
import net.mcreator.thedulling.DaySpeedHandler;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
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

public class TheAdapticonEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(TheAdapticonEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(TheAdapticonEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(TheAdapticonEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> FLIGHT_LOOP_ANIM = SynchedEntityData.defineId(TheAdapticonEntity.class, EntityDataSerializers.STRING);
   public static final String TEXTURE_DEFAULT = "theadapticonmain1";
   public static final String TEXTURE_FIRE = "theadapticonmainfire";
   public static final String TEXTURE_ICE = "theadapticonmainice";
   public static final String TEXTURE_PLAGUE = "theadapticonmainplague";
   public static final String LOOP_FLYING = "flying";
   public static final String LOOP_FLYING_BEAM = "flyingbeam";
   public static final String LOOP_FLYING_SHOOT = "flyingshoot";
   public static final String LOOP_FLYING_CHARGE = "flyingcharge";
   private static final double ORBIT_MIN_RADIUS = 12.0;
   private static final double ORBIT_MAX_RADIUS = 16.0;
   private static final double ORBIT_HEIGHT_ABOVE_TARGET = 9.0;
   private static final double ORBIT_TANGENTIAL_SPEED = 0.58;
   private static final double ORBIT_RADIAL_STRENGTH = 0.12;
   private static final double ORBIT_VERTICAL_STRENGTH = 0.1;
   private static final double MAX_VERTICAL_SPEED = 0.3;
   private static final double VELOCITY_BLEND = 0.18;
   private static final int TARGET_REFRESH_INTERVAL = 10;
   private static final int ORBIT_RADIUS_REROLL_INTERVAL = 80;
   private static final int NO_TARGET_DESPAWN_TICKS = 200;
   private static final float MAX_SINGLE_HIT_DAMAGE = 20.0F;
   private boolean bossSequenceTracked = false;
   private static final int COMBAT_SHRIEK_MIN_INTERVAL = 100;
   private static final int COMBAT_SHRIEK_MAX_INTERVAL = 140;
   private static final int SHRIEK_SHAKE_TICKS = 40;
   private static final float COMBAT_SHRIEK_SHAKE_INTENSITY = 0.85F;
   private static final float CINEMATIC_SHRIEK_SHAKE_INTENSITY = 1.55F;
   private static final float COMBAT_SHRIEK_VOLUME = 5.0F;
   private static final float CINEMATIC_SHRIEK_VOLUME = 10.0F;
   private static final float CINEMATIC_SHRIEK_PITCH = 0.6F;
   private static final int DEATH_CUTSCENE_TICKS = 600;
   private final ServerBossEvent bossInfo = new ServerBossEvent(Component.literal("The Adapticon"), BossBarColor.RED, BossBarOverlay.PROGRESS);
   private int lastBossBarPhaseSent = Integer.MIN_VALUE;
   private int lastBossBarModeSent = Integer.MIN_VALUE;
   private boolean deathCutsceneActive = false;
   private int deathCutsceneTicks = 0;
   private boolean deathAttackScheduled = false;
   private boolean deathRewardsDropped = false;
   private Vec3 deathCutsceneAnchor = null;
   private DamageSource deferredDeathSource = null;
   private int adapticonPhase = 1;
   private int currentElementMode = 0;
   private int elementalModeSwitchTicks = 320;
   private int elementalAttackCooldownTicks = 80;
   private int currentElementalAttack = 0;
   private int currentElementalAttackTicks = 0;
   private int lastElementalAttack = 0;
   private int combatShriekCooldownTicks = 0;
   private boolean spawnShriekPlayed = false;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int noTargetTicks = 0;
   private int orbitDirection = 1;
   private double orbitRadius = 14.0;
   private LivingEntity lastOrbitTarget = null;
   private int baseAttackCooldownTicks = 80;
   private int currentBaseAttack = 0;
   private int currentBaseAttackTicks = 0;
   private int lastBaseAttack = 0;
   private boolean hadValidCombatTargetLastTick = false;
   private boolean phaseThreeDaySpeedActive = false;
   String prevAnim = "empty";

   public TheAdapticonEntity(SpawnEntity packet, Level world) {
      this((EntityType<TheAdapticonEntity>)ThedullingModEntities.THE_ADAPTICON.get(), world);
   }

   public TheAdapticonEntity(EntityType<TheAdapticonEntity> type, Level world) {
      super(type, world);
      this.xpReward = 7750;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "theadapticonmain1");
      this.entityData.define(FLIGHT_LOOP_ANIM, "flying");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture != null && !texture.isBlank() ? texture : "theadapticonmain1");
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public void setFlightLoopAnimation(String animationName) {
      this.entityData.set(FLIGHT_LOOP_ANIM, animationName != null && !animationName.isBlank() ? animationName : "flying");
   }

   public String getFlightLoopAnimation() {
      String anim = (String)this.entityData.get(FLIGHT_LOOP_ANIM);
      return anim != null && !anim.isBlank() ? anim : "flying";
   }

   public void resetVisualState() {
      this.setTexture("theadapticonmain1");
      this.setFlightLoopAnimation("flying");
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

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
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

   private boolean isKillCommandDamage(DamageSource source) {
      return source == null ? false : source.is(DamageTypes.GENERIC_KILL) || "genericKill".equals(source.getMsgId()) || "kill".equals(source.getMsgId());
   }

   public boolean hurt(DamageSource source, float amount) {
      if (this.deathCutsceneActive) {
         return false;
      } else if (this.isKillCommandDamage(source)) {
         return super.hurt(source, amount);
      } else if (this.isInvulnerableTo(source)) {
         return false;
      } else if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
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
         float cappedAmount = Math.min(amount, 20.0F);
         float projectedDamage = this.getDamageAfterArmorAbsorb(source, cappedAmount);
         projectedDamage = this.getDamageAfterMagicAbsorb(source, projectedDamage);
         projectedDamage = Math.max(0.0F, projectedDamage - this.getAbsorptionAmount());
         if (!this.level().isClientSide && this.getHealth() > 0.0F && projectedDamage >= this.getHealth()) {
            this.startDeathCutscene(source);
            return false;
         } else {
            return super.hurt(source, cappedAmount);
         }
      }
   }

   private void tickBossBar() {
      this.bossInfo.setName(Component.literal("The Adapticon"));
      this.bossInfo.setProgress(this.getMaxHealth() <= 0.0F ? 0.0F : Mth.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F));
      if (this.lastBossBarPhaseSent != this.adapticonPhase || this.lastBossBarModeSent != this.currentElementMode) {
         this.lastBossBarPhaseSent = this.adapticonPhase;
         this.lastBossBarModeSent = this.currentElementMode;
         this.broadcastBossBarState();
      }
   }

   private void sendBossBarState(ServerPlayer player) {
      DullingNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> player),
            new AdapticonBossBarStateS2CPacket(this.bossInfo.getId(), this.adapticonPhase, this.currentElementMode, false)
         );
   }

   private void sendBossBarRemove(ServerPlayer player) {
      DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AdapticonBossBarStateS2CPacket(this.bossInfo.getId(), 0, 0, true));
   }

   private void broadcastBossBarState() {
      for (ServerPlayer player : new ArrayList(this.bossInfo.getPlayers())) {
         this.sendBossBarState(player);
      }
   }

   private void broadcastBossBarRemove() {
      for (ServerPlayer player : new ArrayList(this.bossInfo.getPlayers())) {
         this.sendBossBarRemove(player);
      }
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossInfo.addPlayer(player);
      this.sendBossBarState(player);
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      this.sendBossBarRemove(player);
      this.bossInfo.removePlayer(player);
      super.stopSeenByPlayer(player);
   }

   private void tickCombatShriek(ServerLevel serverLevel) {
      LivingEntity target = this.getTarget();
      if (!this.isValidAdapticonTarget(target)) {
         this.combatShriekCooldownTicks = 0;
      } else if (this.combatShriekCooldownTicks <= 0) {
         this.combatShriekCooldownTicks = Mth.nextInt(this.random, 100, 140);
      } else {
         this.combatShriekCooldownTicks--;
         if (this.combatShriekCooldownTicks <= 0) {
            float pitch = Mth.nextFloat(this.random, 0.94F, 1.06F);
            this.playAdapticonShriek(serverLevel, 5.0F, pitch, 0.85F);
            this.combatShriekCooldownTicks = Mth.nextInt(this.random, 100, 140);
         }
      }
   }

   private void tryPlaySpawnShriek(ServerLevel serverLevel) {
      if (!this.spawnShriekPlayed) {
         this.spawnShriekPlayed = true;
         this.playAdapticonShriek(serverLevel, 10.0F, 0.6F, 1.55F);
      }
   }

   private void playAdapticonShriek(ServerLevel serverLevel, float volume, float pitch, float shakeIntensity) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:adapticonshriek"));
      if (sound != null) {
         serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
      }

      this.sendShriekScreenShake(serverLevel, shakeIntensity);
   }

   private void sendShriekScreenShake(ServerLevel serverLevel, float intensity) {
      double range = Math.max(1.0, this.getAttributeValue(Attributes.FOLLOW_RANGE));
      double rangeSqr = range * range;

      for (ServerPlayer player : serverLevel.getEntitiesOfClass(
         ServerPlayer.class, this.getBoundingBox().inflate(range, range, range), playerx -> !playerx.isSpectator()
      )) {
         if (!(player.distanceToSqr(this) > rangeSqr)) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(40, intensity));
         }
      }
   }

   public boolean isDeathCutsceneActive() {
      return this.deathCutsceneActive;
   }

   public int getDeathCutsceneTicks() {
      return this.deathCutsceneTicks;
   }

   private void startDeathCutscene(DamageSource source) {
      if (!this.deathCutsceneActive && !this.isRemoved()) {
         this.deathCutsceneActive = true;
         this.deathCutsceneTicks = 0;
         this.deathAttackScheduled = false;
         this.deathRewardsDropped = false;
         this.deathCutsceneAnchor = this.position();
         this.deferredDeathSource = source;
         this.setHealth(1.0F);
         this.invulnerableTime = 0;
         this.setTarget(null);
         this.noTargetTicks = 0;
         this.lastOrbitTarget = null;
         this.currentBaseAttack = 0;
         this.currentBaseAttackTicks = 0;
         this.baseAttackCooldownTicks = 0;
         this.lastBaseAttack = 0;
         this.hadValidCombatTargetLastTick = false;
         this.currentElementalAttack = 0;
         this.currentElementalAttackTicks = 0;
         this.elementalAttackCooldownTicks = 0;
         this.lastElementalAttack = 0;
         this.currentElementMode = 0;
         this.animationprocedure = "empty";
         this.setAnimation("undefined");
         this.setTexture("theadapticonmain1");
         this.setFlightLoopAnimation("flyingcharge");
         this.setDeltaMovement(Vec3.ZERO);
         this.hasImpulse = true;
         this.setNoGravity(true);
         this.noPhysics = true;
         if (this.getNavigation() != null) {
            this.getNavigation().stop();
         }

         if (this.level() instanceof ServerLevel serverLevel) {
            this.playAdapticonShriek(serverLevel, 10.0F, 0.6F, 1.55F);
            Vec3 origin = this.deathCutsceneAnchor != null ? this.deathCutsceneAnchor : this.position();
            AdapticonDeathAttackScheduler.schedule(serverLevel, origin, this);
            this.deathAttackScheduled = true;
         }
      }
   }

   private void scheduleDeathAttack(ServerLevel serverLevel) {
      if (!this.deathAttackScheduled) {
         Vec3 origin = this.deathCutsceneAnchor != null ? this.deathCutsceneAnchor : this.position();
         AdapticonDeathAttackManager.start(serverLevel, origin, this);
         this.deathAttackScheduled = true;
      }
   }

   private void tickDeathCutscene(ServerLevel serverLevel) {
      if (this.deathCutsceneAnchor == null) {
         this.deathCutsceneAnchor = this.position();
      }

      this.setTarget(null);
      this.noTargetTicks = 0;
      this.lastOrbitTarget = null;
      if (this.getNavigation() != null) {
         this.getNavigation().stop();
      }

      this.setTexture("theadapticonmain1");
      this.setFlightLoopAnimation("flyingcharge");
      this.setDeltaMovement(Vec3.ZERO);
      this.hasImpulse = true;
      this.setNoGravity(true);
      this.noPhysics = true;
      this.setPos(this.deathCutsceneAnchor.x, this.deathCutsceneAnchor.y, this.deathCutsceneAnchor.z);
      this.xo = this.deathCutsceneAnchor.x;
      this.yo = this.deathCutsceneAnchor.y;
      this.zo = this.deathCutsceneAnchor.z;
      if (!this.deathAttackScheduled) {
         this.scheduleDeathAttack(serverLevel);
      }

      this.deathCutsceneTicks++;
      if (this.deathCutsceneTicks >= 600) {
         this.finishDeathCutscene();
      }
   }

   private void finishDeathCutscene() {
      if (!this.level().isClientSide && !this.isRemoved()) {
         DamageSource source = this.deferredDeathSource != null ? this.deferredDeathSource : this.damageSources().genericKill();
         this.setHealth(0.0F);
         if (!this.deathRewardsDropped) {
            this.deathRewardsDropped = true;
            this.dead = true;
            this.dropAllDeathLoot(source);
            this.dropExperience();
         }

         AdapticonBossSequenceManager.onAdapticonDeathCutsceneFinished(this);
         this.remove(RemovalReason.KILLED);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putString("FlightLoopAnim", this.getFlightLoopAnimation());
      compound.putInt("NoTargetTicks", this.noTargetTicks);
      compound.putInt("OrbitDirection", this.orbitDirection);
      compound.putDouble("OrbitRadius", this.orbitRadius);
      compound.putInt("BaseAttackCooldownTicks", this.baseAttackCooldownTicks);
      compound.putInt("CurrentBaseAttack", this.currentBaseAttack);
      compound.putInt("CurrentBaseAttackTicks", this.currentBaseAttackTicks);
      compound.putInt("LastBaseAttack", this.lastBaseAttack);
      compound.putBoolean("HadValidCombatTargetLastTick", this.hadValidCombatTargetLastTick);
      compound.putInt("AdapticonPhase", this.adapticonPhase);
      compound.putInt("CurrentElementMode", this.currentElementMode);
      compound.putInt("ElementalModeSwitchTicks", this.elementalModeSwitchTicks);
      compound.putInt("ElementalAttackCooldownTicks", this.elementalAttackCooldownTicks);
      compound.putInt("CurrentElementalAttack", this.currentElementalAttack);
      compound.putInt("CurrentElementalAttackTicks", this.currentElementalAttackTicks);
      compound.putInt("LastElementalAttack", this.lastElementalAttack);
      compound.putBoolean("PhaseThreeDaySpeedActive", this.phaseThreeDaySpeedActive);
      compound.putBoolean("DeathCutsceneActive", this.deathCutsceneActive);
      compound.putInt("DeathCutsceneTicks", this.deathCutsceneTicks);
      compound.putBoolean("DeathAttackScheduled", this.deathAttackScheduled);
      compound.putBoolean("DeathRewardsDropped", this.deathRewardsDropped);
      compound.putInt("CombatShriekCooldownTicks", this.combatShriekCooldownTicks);
      compound.putBoolean("SpawnShriekPlayed", this.spawnShriekPlayed);
      if (this.deathCutsceneAnchor != null) {
         compound.putDouble("DeathCutsceneAnchorX", this.deathCutsceneAnchor.x);
         compound.putDouble("DeathCutsceneAnchorY", this.deathCutsceneAnchor.y);
         compound.putDouble("DeathCutsceneAnchorZ", this.deathCutsceneAnchor.z);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      } else {
         this.setTexture("theadapticonmain1");
      }

      if (compound.contains("FlightLoopAnim")) {
         this.setFlightLoopAnimation(compound.getString("FlightLoopAnim"));
      } else {
         this.setFlightLoopAnimation("flying");
      }

      this.noTargetTicks = compound.getInt("NoTargetTicks");
      this.orbitDirection = compound.contains("OrbitDirection") ? compound.getInt("OrbitDirection") : 1;
      this.orbitRadius = compound.contains("OrbitRadius") ? compound.getDouble("OrbitRadius") : 14.0;
      if (this.orbitDirection == 0) {
         this.orbitDirection = 1;
      }

      this.orbitRadius = Mth.clamp(this.orbitRadius, 12.0, 16.0);
      this.baseAttackCooldownTicks = compound.contains("BaseAttackCooldownTicks") ? compound.getInt("BaseAttackCooldownTicks") : 80;
      this.currentBaseAttack = compound.contains("CurrentBaseAttack") ? compound.getInt("CurrentBaseAttack") : 0;
      this.currentBaseAttackTicks = compound.contains("CurrentBaseAttackTicks") ? compound.getInt("CurrentBaseAttackTicks") : 0;
      this.lastBaseAttack = compound.contains("LastBaseAttack") ? compound.getInt("LastBaseAttack") : 0;
      this.hadValidCombatTargetLastTick = compound.getBoolean("HadValidCombatTargetLastTick");
      this.adapticonPhase = compound.contains("AdapticonPhase") ? compound.getInt("AdapticonPhase") : 1;
      this.currentElementMode = compound.contains("CurrentElementMode") ? compound.getInt("CurrentElementMode") : 0;
      this.elementalModeSwitchTicks = compound.contains("ElementalModeSwitchTicks") ? compound.getInt("ElementalModeSwitchTicks") : 320;
      this.elementalAttackCooldownTicks = compound.contains("ElementalAttackCooldownTicks") ? compound.getInt("ElementalAttackCooldownTicks") : 80;
      this.currentElementalAttack = compound.contains("CurrentElementalAttack") ? compound.getInt("CurrentElementalAttack") : 0;
      this.currentElementalAttackTicks = compound.contains("CurrentElementalAttackTicks") ? compound.getInt("CurrentElementalAttackTicks") : 0;
      this.lastElementalAttack = compound.contains("LastElementalAttack") ? compound.getInt("LastElementalAttack") : 0;
      this.phaseThreeDaySpeedActive = compound.getBoolean("PhaseThreeDaySpeedActive");
      this.deathCutsceneActive = compound.getBoolean("DeathCutsceneActive");
      this.deathCutsceneTicks = compound.contains("DeathCutsceneTicks") ? compound.getInt("DeathCutsceneTicks") : 0;
      this.deathAttackScheduled = compound.getBoolean("DeathAttackScheduled");
      this.deathRewardsDropped = compound.getBoolean("DeathRewardsDropped");
      this.combatShriekCooldownTicks = compound.contains("CombatShriekCooldownTicks") ? compound.getInt("CombatShriekCooldownTicks") : 0;
      this.spawnShriekPlayed = compound.contains("SpawnShriekPlayed") ? compound.getBoolean("SpawnShriekPlayed") : true;
      if (compound.contains("DeathCutsceneAnchorX")) {
         this.deathCutsceneAnchor = new Vec3(
            compound.getDouble("DeathCutsceneAnchorX"), compound.getDouble("DeathCutsceneAnchorY"), compound.getDouble("DeathCutsceneAnchorZ")
         );
      } else if (this.deathCutsceneActive) {
         this.deathCutsceneAnchor = this.position();
      } else {
         this.deathCutsceneAnchor = null;
      }

      this.deferredDeathSource = null;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      this.setNoGravity(true);
      this.noPhysics = true;
      if (this.getNavigation() != null) {
         this.getNavigation().stop();
      }

      if (!this.level().isClientSide) {
         ServerLevel serverLevel = (ServerLevel)this.level();
         if (!this.bossSequenceTracked) {
            this.bossSequenceTracked = true;
            AdapticonBossSequenceManager.onAdapticonBecameActive(this);
         }

         this.tickBossBar();
         this.tryPlaySpawnShriek(serverLevel);
         if (this.deathCutsceneActive) {
            this.tickDeathCutscene(serverLevel);
            if (!this.isRemoved()) {
               super.aiStep();
            }
         } else {
            this.runAdapticonBaseMovement();
            this.tickCombatShriek(serverLevel);
            if (!this.isRemoved()) {
               AdapticonCombatController.tick(this, serverLevel);
               super.aiStep();
            }
         }
      } else {
         super.aiStep();
      }

      this.setNoGravity(true);
      this.noPhysics = true;
   }

   private void runAdapticonBaseMovement() {
      LivingEntity target = this.getTarget();
      if (target != null && !(target instanceof Player)) {
         Player priorityPlayer = this.findNearestValidPlayerTarget();
         if (priorityPlayer != null) {
            this.setTarget(priorityPlayer);
            target = priorityPlayer;
            this.onOrbitTargetChanged(priorityPlayer);
         }
      }

      if (this.tickCount % 10 == 0 || !this.isValidAdapticonTarget(target)) {
         LivingEntity nearest = this.findNearestValidTarget();
         if (nearest != target) {
            this.setTarget(nearest);
            target = nearest;
            this.onOrbitTargetChanged(nearest);
         } else {
            target = nearest;
         }
      }

      if (!this.isValidAdapticonTarget(target)) {
         this.setTarget(null);
         this.lastOrbitTarget = null;
         this.handleNoTargetBehavior();
      } else {
         this.noTargetTicks = 0;
         if (target != this.lastOrbitTarget) {
            this.onOrbitTargetChanged(target);
         } else if (this.tickCount % 80 == 0) {
            this.orbitRadius = Mth.nextDouble(this.random, 12.0, 16.0);
         }

         this.applyOrbitMovement(target);
         this.faceTarget(target);
      }
   }

   private void onOrbitTargetChanged(LivingEntity target) {
      this.lastOrbitTarget = target;
      if (target != null) {
         this.orbitDirection = this.random.nextBoolean() ? 1 : -1;
         this.orbitRadius = Mth.nextDouble(this.random, 12.0, 16.0);
      }
   }

   private void handleNoTargetBehavior() {
      this.noTargetTicks++;
      Vec3 slowed = this.getDeltaMovement().scale(0.82);
      if (slowed.lengthSqr() < 4.0E-4) {
         slowed = Vec3.ZERO;
      }

      this.setDeltaMovement(slowed);
      this.hasImpulse = true;
      if (this.noTargetTicks >= 200) {
         AdapticonBossSequenceManager.onAdapticonLostTargetAndDespawned(this);
         this.discard();
      }
   }

   private void applyOrbitMovement(LivingEntity target) {
      double anchorY = target.getY() + 9.0;
      Vec3 horizontalOffset = new Vec3(this.getX() - target.getX(), 0.0, this.getZ() - target.getZ());
      if (horizontalOffset.lengthSqr() < 1.0E-6) {
         double angle = this.random.nextDouble() * (Math.PI * 2);
         horizontalOffset = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
      }

      Vec3 radial = horizontalOffset.normalize();
      Vec3 tangent = this.orbitDirection >= 0 ? new Vec3(-radial.z, 0.0, radial.x) : new Vec3(radial.z, 0.0, -radial.x);
      double horizontalDistance = horizontalOffset.length();
      double radialCorrection = Mth.clamp((this.orbitRadius - horizontalDistance) * 0.12, -0.4, 0.4);
      double verticalCorrection = Mth.clamp((anchorY - this.getY()) * 0.1, -0.3, 0.3);
      Vec3 desiredVelocity = tangent.scale(0.58).add(radial.scale(radialCorrection)).add(0.0, verticalCorrection, 0.0);
      Vec3 newVelocity = this.getDeltaMovement().scale(0.8200000000000001).add(desiredVelocity.scale(0.18));
      this.setDeltaMovement(newVelocity);
      this.hasImpulse = true;
   }

   private void faceTarget(LivingEntity target) {
      Vec3 toTarget = target.position().subtract(this.position());
      double horizontal = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
      float targetYaw = (float)(Mth.atan2(toTarget.z, toTarget.x) * (180.0 / Math.PI)) - 90.0F;
      float targetPitch = (float)(-(Mth.atan2(toTarget.y, horizontal) * (180.0 / Math.PI)));
      float newYaw = this.approachRotation(this.getYRot(), targetYaw, 8.0F);
      float newPitch = this.approachRotation(this.getXRot(), targetPitch, 4.0F);
      this.setYRot(newYaw);
      this.setXRot(newPitch);
      this.setYHeadRot(newYaw);
      this.setYBodyRot(newYaw);
      this.yRotO = newYaw;
      this.xRotO = newPitch;
   }

   private float approachRotation(float current, float target, float maxStep) {
      return current + Mth.clamp(Mth.wrapDegrees(target - current), -maxStep, maxStep);
   }

   private LivingEntity findNearestValidTarget() {
      Player player = this.findNearestValidPlayerTarget();
      if (player != null) {
         return player;
      } else {
         return !this.isAdapticonViolenceEnabled() ? null : this.findNearestValidNonPlayerTarget();
      }
   }

   private Player findNearestValidPlayerTarget() {
      double followRange = this.getAttributeValue(Attributes.FOLLOW_RANGE);
      List<Player> players = this.level()
         .getEntitiesOfClass(
            Player.class, this.getBoundingBox().inflate(followRange, followRange, followRange), playerx -> this.isValidAdapticonPlayerTarget(playerx)
         );
      Player nearest = null;
      double bestDist = Double.MAX_VALUE;

      for (Player player : players) {
         double dist = this.distanceToSqr(player);
         if (dist < bestDist) {
            bestDist = dist;
            nearest = player;
         }
      }

      return nearest;
   }

   private LivingEntity findNearestValidNonPlayerTarget() {
      double followRange = this.getAttributeValue(Attributes.FOLLOW_RANGE);
      List<LivingEntity> entities = this.level()
         .getEntitiesOfClass(
            LivingEntity.class, this.getBoundingBox().inflate(followRange, followRange, followRange), entityx -> this.isValidAdapticonNonPlayerTarget(entityx)
         );
      LivingEntity nearest = null;
      double bestDist = Double.MAX_VALUE;

      for (LivingEntity entity : entities) {
         double dist = this.distanceToSqr(entity);
         if (dist < bestDist) {
            bestDist = dist;
            nearest = entity;
         }
      }

      return nearest;
   }

   private boolean isValidAdapticonTarget(LivingEntity entity) {
      return entity instanceof Player player
         ? this.isValidAdapticonPlayerTarget(player)
         : this.isAdapticonViolenceEnabled() && this.isValidAdapticonNonPlayerTarget(entity);
   }

   private boolean isValidAdapticonPlayerTarget(Player player) {
      if (player == null) {
         return false;
      } else if (!player.isAlive() || player.isRemoved()) {
         return false;
      } else if (!player.isSpectator() && !player.isCreative()) {
         double followRange = this.getAttributeValue(Attributes.FOLLOW_RANGE);
         return this.distanceToSqr(player) > followRange * followRange ? false : !NoTargetNamespaceData.isEntityBlocked(this.level(), player);
      } else {
         return false;
      }
   }

   private boolean isValidAdapticonNonPlayerTarget(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (!entity.isAlive() || entity.isRemoved()) {
         return false;
      } else if (entity instanceof Player) {
         return false;
      } else if (entity.getType() == this.getType()) {
         return false;
      } else {
         double followRange = this.getAttributeValue(Attributes.FOLLOW_RANGE);
         if (this.distanceToSqr(entity) > followRange * followRange) {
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
   }

   private boolean isAdapticonViolenceEnabled() {
      return !this.level().isClientSide && this.level().getGameRules().getBoolean(ThedullingModGameRules.ADAPTICONVIOLENCE);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.4);
      builder = builder.add(Attributes.MAX_HEALTH, 720.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.FLYING_SPEED, 0.4);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop(this.getFlightLoopAnimation())) : PlayState.STOP;
   }

   private PlayState attackingPredicate(AnimationState event) {
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 30L <= this.level().getGameTime()) {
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
      if (this.deathCutsceneActive) {
         this.deathTime = 0;
      } else {
         this.deathTime++;
         if (this.deathTime == 20) {
            this.remove(RemovalReason.KILLED);
            this.dropExperience();
         }
      }
   }

   public void die(DamageSource source) {
      if (!this.level().isClientSide) {
         if (this.deathCutsceneActive) {
            return;
         }

         if (!this.deathRewardsDropped) {
            this.startDeathCutscene(source);
            return;
         }

         this.stopPhaseThreeDaySpeedIfNeeded();
      }

      super.die(source);
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide) {
         if (this.bossSequenceTracked) {
            this.bossSequenceTracked = false;
            AdapticonBossSequenceManager.onAdapticonRemoved(this);
         }

         this.broadcastBossBarRemove();
         this.bossInfo.removeAllPlayers();
         this.stopPhaseThreeDaySpeedIfNeeded();
      }

      super.remove(reason);
   }

   public boolean hasPhaseThreeDaySpeedActive() {
      return this.phaseThreeDaySpeedActive;
   }

   public void setPhaseThreeDaySpeedActive(boolean active) {
      this.phaseThreeDaySpeedActive = active;
   }

   public void ensurePhaseThreeDaySpeed() {
      if (this.phaseThreeDaySpeedActive) {
         if (!this.level().isClientSide) {
            if (this.level() instanceof ServerLevel serverLevel) {
               ServerLevel overworld = serverLevel.getServer().getLevel(Level.OVERWORLD);
               if (overworld != null) {
                  DaySpeedHandler.start(overworld, 200.0);
               }
            }
         }
      }
   }

   public void stopPhaseThreeDaySpeedIfNeeded() {
      if (this.phaseThreeDaySpeedActive) {
         this.phaseThreeDaySpeedActive = false;
         if (!this.level().isClientSide) {
            if (this.level() instanceof ServerLevel serverLevel) {
               ServerLevel overworld = serverLevel.getServer().getLevel(Level.OVERWORLD);
               if (overworld != null) {
                  DaySpeedHandler.stop(overworld);
               }
            }
         }
      }
   }

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public int getBaseAttackCooldownTicks() {
      return this.baseAttackCooldownTicks;
   }

   public void setBaseAttackCooldownTicks(int ticks) {
      this.baseAttackCooldownTicks = Math.max(0, ticks);
   }

   public int getCurrentBaseAttack() {
      return this.currentBaseAttack;
   }

   public void setCurrentBaseAttack(int attack) {
      this.currentBaseAttack = attack;
   }

   public int getCurrentBaseAttackTicks() {
      return this.currentBaseAttackTicks;
   }

   public void setCurrentBaseAttackTicks(int ticks) {
      this.currentBaseAttackTicks = Math.max(0, ticks);
   }

   public int getLastBaseAttack() {
      return this.lastBaseAttack;
   }

   public void setLastBaseAttack(int attack) {
      this.lastBaseAttack = attack;
   }

   public boolean hadValidCombatTargetLastTick() {
      return this.hadValidCombatTargetLastTick;
   }

   public void setHadValidCombatTargetLastTick(boolean value) {
      this.hadValidCombatTargetLastTick = value;
   }

   public void triggerAttackSwing() {
      this.swing(InteractionHand.MAIN_HAND, true);
   }

   public int getAdapticonPhase() {
      return this.adapticonPhase;
   }

   public void setAdapticonPhase(int phase) {
      int newPhase = Math.max(1, phase);
      if (this.adapticonPhase != newPhase) {
         this.adapticonPhase = newPhase;
         if (!this.level().isClientSide) {
            this.lastBossBarPhaseSent = Integer.MIN_VALUE;
            this.tickBossBar();
         }
      }
   }

   public int getCurrentElementMode() {
      return this.currentElementMode;
   }

   public void setCurrentElementMode(int mode) {
      int newMode = Math.max(0, mode);
      if (this.currentElementMode != newMode) {
         this.currentElementMode = newMode;
         if (!this.level().isClientSide) {
            this.lastBossBarModeSent = Integer.MIN_VALUE;
            this.tickBossBar();
         }
      }
   }

   public int getElementalModeSwitchTicks() {
      return this.elementalModeSwitchTicks;
   }

   public void setElementalModeSwitchTicks(int ticks) {
      this.elementalModeSwitchTicks = Math.max(0, ticks);
   }

   public int getElementalAttackCooldownTicks() {
      return this.elementalAttackCooldownTicks;
   }

   public void setElementalAttackCooldownTicks(int ticks) {
      this.elementalAttackCooldownTicks = Math.max(0, ticks);
   }

   public int getCurrentElementalAttack() {
      return this.currentElementalAttack;
   }

   public void setCurrentElementalAttack(int attack) {
      this.currentElementalAttack = attack;
   }

   public int getCurrentElementalAttackTicks() {
      return this.currentElementalAttackTicks;
   }

   public void setCurrentElementalAttackTicks(int ticks) {
      this.currentElementalAttackTicks = Math.max(0, ticks);
   }

   public int getLastElementalAttack() {
      return this.lastElementalAttack;
   }

   public void setLastElementalAttack(int attack) {
      this.lastElementalAttack = attack;
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 10, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 10, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 10, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
