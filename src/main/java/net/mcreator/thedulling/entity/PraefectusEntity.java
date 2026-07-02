package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DelayedMeleeState;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.PraefectusSpecialController;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.ThedullingMod;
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
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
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
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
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

public class PraefectusEntity extends Monster implements GeoEntity, DelayedMeleeState {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(PraefectusEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(PraefectusEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(PraefectusEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> PRAEFECTUS_ATTACKING = SynchedEntityData.defineId(PraefectusEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Integer> PRAEFECTUS_ATTACK_TICK = SynchedEntityData.defineId(PraefectusEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Boolean> HOSTILE_INVIS = SynchedEntityData.defineId(PraefectusEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Integer> SPECIAL_ATTACK_TYPE = SynchedEntityData.defineId(PraefectusEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> SPECIAL_ATTACK_REMAIN = SynchedEntityData.defineId(PraefectusEntity.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   private float fadeAlpha = 1.0F;
   private float fadeAlphaO = 1.0F;
   private static final int SPAWN_INTRO_TICKS = 20;
   private static final double AURA_RADIUS = 16.0;
   private static final int AURA_PERIOD_TICKS = 300;
   private static final int SCREENSHAKE_TICKS = 50;
   private static final float SCREENSHAKE_INTENSITY = 2.35F;
   private int spawnIntroTicks = 0;
   private boolean spawnIntroActive = false;
   private int auraCooldown = 300;
   private final PraefectusSpecialController specials = new PraefectusSpecialController(this);
   public String animationprocedure = "empty";
   private final ServerBossEvent bossInfo = new ServerBossEvent(this.getDisplayName(), BossBarColor.WHITE, BossBarOverlay.NOTCHED_20);
   String prevAnim = "empty";

   public PraefectusEntity(SpawnEntity packet, Level world) {
      this((EntityType<PraefectusEntity>)ThedullingModEntities.PRAEFECTUS.get(), world);
   }

   public PraefectusEntity(EntityType<PraefectusEntity> type, Level world) {
      super(type, world);
      this.xpReward = 185;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "praefectus1");
      this.entityData.define(PRAEFECTUS_ATTACKING, false);
      this.entityData.define(PRAEFECTUS_ATTACK_TICK, 0);
      this.entityData.define(HOSTILE_INVIS, false);
      this.entityData.define(SPECIAL_ATTACK_TYPE, 0);
      this.entityData.define(SPECIAL_ATTACK_REMAIN, 0);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isPraefectusAttacking() {
      return (Boolean)this.entityData.get(PRAEFECTUS_ATTACKING);
   }

   public int getPraefectusAttackTick() {
      return (Integer)this.entityData.get(PRAEFECTUS_ATTACK_TICK);
   }

   public void startPraefectusAttack() {
      this.entityData.set(PRAEFECTUS_ATTACKING, true);
      this.entityData.set(PRAEFECTUS_ATTACK_TICK, 0);
      this.updateHostileInvisServer();
   }

   public void stopPraefectusAttack() {
      this.entityData.set(PRAEFECTUS_ATTACKING, false);
      this.entityData.set(PRAEFECTUS_ATTACK_TICK, 0);
      this.updateHostileInvisServer();
   }

   public void setPraefectusAttackTick(int tick) {
      this.entityData.set(PRAEFECTUS_ATTACK_TICK, tick);
   }

   public int getSpecialType() {
      return (Integer)this.entityData.get(SPECIAL_ATTACK_TYPE);
   }

   public int getSpecialRemain() {
      return (Integer)this.entityData.get(SPECIAL_ATTACK_REMAIN);
   }

   public boolean isSpecialActive() {
      return this.getSpecialType() != 0 && this.getSpecialRemain() > 0;
   }

   public void setSpecialRemain(int remain) {
      this.entityData.set(SPECIAL_ATTACK_REMAIN, remain);
   }

   public void beginSpecial(int type, int durationTicks) {
      this.entityData.set(SPECIAL_ATTACK_TYPE, type);
      this.entityData.set(SPECIAL_ATTACK_REMAIN, Math.max(1, durationTicks));
      this.updateHostileInvisServer();
   }

   public void endSpecial(int typeJustEnded) {
      this.entityData.set(SPECIAL_ATTACK_TYPE, 0);
      this.entityData.set(SPECIAL_ATTACK_REMAIN, 0);
      this.updateHostileInvisServer();
   }

   @Override
   public void startDelayedMelee() {
      this.startPraefectusAttack();
   }

   @Override
   public void stopDelayedMelee() {
      this.stopPraefectusAttack();
   }

   @Override
   public void setDelayedMeleeTick(int tick) {
      this.setPraefectusAttackTick(tick);
   }

   @Override
   public boolean isDelayedMeleeAttacking() {
      return this.isPraefectusAttacking();
   }

   public boolean isHostileInvisible() {
      return (Boolean)this.entityData.get(HOSTILE_INVIS);
   }

   public float getFadeAlpha(float partialTick) {
      float a = this.fadeAlphaO + (this.fadeAlpha - this.fadeAlphaO) * partialTick;
      if (a < 0.0F) {
         return 0.0F;
      } else {
         return a > 1.0F ? 1.0F : a;
      }
   }

   private void tickFadeClient() {
      boolean shouldInvis = this.isHostileInvisible();
      float target = shouldInvis ? 0.0F : 1.0F;
      if (this.tickCount <= 1) {
         this.fadeAlphaO = this.fadeAlpha = target;
      } else {
         this.fadeAlphaO = this.fadeAlpha;
         float step = 0.05F;
         if (this.fadeAlpha < target) {
            this.fadeAlpha = Math.min(target, this.fadeAlpha + step);
         } else if (this.fadeAlpha > target) {
            this.fadeAlpha = Math.max(target, this.fadeAlpha - step);
         }
      }
   }

   private void updateHostileInvisServer() {
      if (!this.level().isClientSide) {
         boolean hostile = this.getTarget() != null && this.getTarget().isAlive();
         boolean attackingNow = this.isPraefectusAttacking() || this.isSpecialActive();
         boolean shouldInvis = hostile && !attackingNow;
         if (shouldInvis != (Boolean)this.entityData.get(HOSTILE_INVIS)) {
            this.entityData.set(HOSTILE_INVIS, shouldInvis);
         }
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      int ANIM_TICKS = 40;
      int HIT_TICK = 20;
      int COOLDOWN_TICKS = 44;
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.6, false, 40, 20, 44));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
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
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("PraefectusIntroActive", this.spawnIntroActive);
      compound.putInt("PraefectusIntroTicks", this.spawnIntroTicks);
      compound.putInt("PraefectusAuraCD", this.auraCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("PraefectusIntroActive")) {
         this.spawnIntroActive = compound.getBoolean("PraefectusIntroActive");
      }

      if (compound.contains("PraefectusIntroTicks")) {
         this.spawnIntroTicks = compound.getInt("PraefectusIntroTicks");
      }

      if (compound.contains("PraefectusAuraCD")) {
         this.auraCooldown = compound.getInt("PraefectusAuraCD");
      }
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         this.tickFadeClient();
      } else {
         ServerLevel level = (ServerLevel)this.level();
         if (this.spawnIntroActive) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            if (!(Boolean)this.entityData.get(HOSTILE_INVIS)) {
               this.entityData.set(HOSTILE_INVIS, true);
            }

            this.spawnIntroTicks--;
            if (this.spawnIntroTicks <= 0) {
               this.finishSpawnIntro(level);
            }
         } else {
            this.auraCooldown--;
            if (this.auraCooldown <= 0) {
               this.applyShadowcreepAura(level);
               this.auraCooldown = 300;
            }

            this.specials.tickServer();
            this.updateHostileInvisServer();
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   private void applyShadowcreepAura(ServerLevel level) {
      MobEffect effect = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowcreep"));
      if (effect != null) {
         AABB box = this.getBoundingBox().inflate(16.0);
         int amplifier = 5;
         int duration = 305;

         for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (!sp.isSpectator() && sp.distanceToSqr(this) <= 256.0) {
               sp.addEffect(new MobEffectInstance(effect, duration, amplifier, true, true, true));
            }
         }
      }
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
      super.customServerAiStep();
      this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
   }

   public SpawnGroupData finalizeSpawn(
      ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData spawnData, CompoundTag dataTag
   ) {
      SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, spawnData, dataTag);
      if (!this.level().isClientSide) {
         this.startSpawnIntro();
      }

      return data;
   }

   private void startSpawnIntro() {
      this.spawnIntroActive = true;
      this.spawnIntroTicks = 20;
      this.setNoAi(true);
      this.getNavigation().stop();
      this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
      this.stopPraefectusAttack();
      if (this.isSpecialActive()) {
         this.endSpecial(this.getSpecialType());
      }

      this.entityData.set(HOSTILE_INVIS, true);
   }

   private void finishSpawnIntro(ServerLevel level) {
      this.spawnIntroActive = false;
      this.spawnIntroTicks = 0;
      this.setNoAi(false);
      this.entityData.set(HOSTILE_INVIS, false);
      SoundEvent screech = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "screech"));
      if (screech != null) {
         level.playSound(null, this.getX(), this.getY(), this.getZ(), screech, SoundSource.HOSTILE, 2.0F, 0.5F);
      }

      this.sendScreenShake(level, 16.0, 50, 2.35F);
      this.auraCooldown = 0;
   }

   private void sendScreenShake(ServerLevel level, double radius, int ticks, float intensity) {
      ThedullingMod.PACKET_HANDLER
         .send(
            PacketDistributor.NEAR.with(() -> new TargetPoint(this.getX(), this.getY(), this.getZ(), radius, level.dimension())),
            new ScreenShakeS2CPacket(ticks, intensity)
         );
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 260.0);
      builder = builder.add(Attributes.ARMOR, 13.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 18.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 3.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty")) {
         return PlayState.STOP;
      } else if ((event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) && !this.isAggressive()) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return this.isAggressive() && event.isMoving()
            ? event.setAndContinue(RawAnimation.begin().thenLoop("walk_aggressive"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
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

      if (this.swinging && this.lastSwing + 40L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("slice"));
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
}
