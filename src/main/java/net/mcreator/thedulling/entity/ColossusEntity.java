package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.ColossusDelayedMeleeGoal;
import net.mcreator.thedulling.ColossusSpecialController;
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
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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

public class ColossusEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> SPECIAL_ATTACK_TYPE = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> SPECIAL_ATTACK_REMAIN = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Boolean> COLOSSUS_ATTACKING = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Integer> COLOSSUS_ATTACK_TICK = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Boolean> HOSTILE_INVIS = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.BOOLEAN);
   public static final int ATTACK_ANIM_TICKS = 35;
   public static final int HIT_TICK = 23;
   private float fadeAlpha = 1.0F;
   private float fadeAlphaO = 1.0F;
   private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(), BossBarColor.RED, BossBarOverlay.PROGRESS);
   private static final int IDLE_TP_MIN_DELAY = 120;
   private static final int IDLE_TP_MAX_DELAY = 280;
   private static final float IDLE_TP_CHANCE = 0.55F;
   private static final int COMBAT_TP_COOLDOWN = 60;
   private static final double COMBAT_TP_TRIGGER_DIST_SQ = 576.0;
   private static final int COMBAT_STUCK_TICKS = 40;
   private int idleTeleportCooldownTicks = 120;
   private int combatTeleportCooldownTicks = 0;
   private double lastTargetDistSq = -1.0;
   private int targetStuckTicks = 0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean wasColossusAttacking = false;
   private RandomStrollGoal colossusStrollGoal;
   private RandomLookAroundGoal colossusLookGoal;
   private boolean idleGoalsDisabled = false;
   private final ColossusSpecialController specials = new ColossusSpecialController(this);
   String prevAnim = "empty";

   public ColossusEntity(SpawnEntity packet, Level world) {
      this((EntityType<ColossusEntity>)ThedullingModEntities.COLOSSUS.get(), world);
   }

   public ColossusEntity(EntityType<ColossusEntity> type, Level world) {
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
      this.entityData.define(TEXTURE, "obliterator1");
      this.entityData.define(COLOSSUS_ATTACKING, false);
      this.entityData.define(COLOSSUS_ATTACK_TICK, 0);
      this.entityData.define(SPECIAL_ATTACK_TYPE, 0);
      this.entityData.define(SPECIAL_ATTACK_REMAIN, 0);
      this.entityData.define(HOSTILE_INVIS, false);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isColossusAttacking() {
      return (Boolean)this.entityData.get(COLOSSUS_ATTACKING);
   }

   public int getColossusAttackTick() {
      return (Integer)this.entityData.get(COLOSSUS_ATTACK_TICK);
   }

   public void startColossusAttack() {
      this.entityData.set(COLOSSUS_ATTACKING, true);
      this.entityData.set(COLOSSUS_ATTACK_TICK, 0);
      this.updateHostileInvisServer();
   }

   public void stopColossusAttack() {
      this.entityData.set(COLOSSUS_ATTACKING, false);
      this.entityData.set(COLOSSUS_ATTACK_TICK, 0);
      this.updateHostileInvisServer();
   }

   public void setColossusAttackTick(int tick) {
      this.entityData.set(COLOSSUS_ATTACK_TICK, tick);
   }

   public int getSpecialType() {
      return (Integer)this.entityData.get(SPECIAL_ATTACK_TYPE);
   }

   public int getSpecialRemain() {
      return (Integer)this.entityData.get(SPECIAL_ATTACK_REMAIN);
   }

   public int getSpecialAttackType() {
      return this.getSpecialType();
   }

   public int getSpecialAttackRemain() {
      return this.getSpecialRemain();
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
      this.enableIdleGoals();
      this.updateHostileInvisServer();
   }

   public void disableIdleGoals() {
      if (!this.idleGoalsDisabled) {
         if (this.colossusStrollGoal != null) {
            this.goalSelector.removeGoal(this.colossusStrollGoal);
         }

         if (this.colossusLookGoal != null) {
            this.goalSelector.removeGoal(this.colossusLookGoal);
         }

         this.idleGoalsDisabled = true;
      }
   }

   public void enableIdleGoals() {
      if (this.idleGoalsDisabled) {
         if (this.colossusStrollGoal != null) {
            this.goalSelector.addGoal(2, this.colossusStrollGoal);
         }

         if (this.colossusLookGoal != null) {
            this.goalSelector.addGoal(4, this.colossusLookGoal);
         }

         this.idleGoalsDisabled = false;
      }
   }

   public void hardStop() {
      this.getNavigation().stop();
      this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
      this.hasImpulse = true;
   }

   public void forceLook(float yaw, float pitch, Vec3 lookPos) {
      this.setYRot(yaw);
      this.yBodyRot = yaw;
      this.setYHeadRot(yaw);
      this.yHeadRot = yaw;
      this.setXRot(pitch);
      if (lookPos != null) {
         this.getLookControl().setLookAt(lookPos.x, lookPos.y, lookPos.z);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      int ANIM_TICKS = 35;
      int HIT_TICK = 23;
      int COOLDOWN_TICKS = 35;
      this.goalSelector.addGoal(1, new ColossusDelayedMeleeGoal(this, 1.0, false, 35, 23, 35));
      this.colossusStrollGoal = new RandomStrollGoal(this, 1.0);
      this.colossusLookGoal = new RandomLookAroundGoal(this);
      this.goalSelector.addGoal(2, this.colossusStrollGoal);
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
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(4, this.colossusLookGoal);
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "prosecutormoan"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "colossustep")), 1.0F, 1.0F);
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
      } else if (source.is(DamageTypes.CACTUS)) {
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

   public boolean doHurtTarget(Entity target) {
      boolean hit = super.doHurtTarget(target);
      if (hit && target instanceof Player) {
         this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "smack")), 1.0F, 1.0F);
      }

      return hit;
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

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossEvent.addPlayer(player);
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      super.stopSeenByPlayer(player);
      this.bossEvent.removePlayer(player);
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         this.tickFadeClient();
      } else {
         this.specials.tickServer();
         this.tickTeleportServer();
         boolean hostile = this.getTarget() != null && this.getTarget().isAlive();
         boolean attackingNow = this.isColossusAttacking() || this.isSpecialActive();
         boolean shouldInvis = hostile && !attackingNow;
         if (shouldInvis != (Boolean)this.entityData.get(HOSTILE_INVIS)) {
            this.entityData.set(HOSTILE_INVIS, shouldInvis);
         }

         this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
         this.bossEvent.setName(this.getDisplayName());
      }
   }

   private void updateHostileInvisServer() {
      if (!this.level().isClientSide) {
         boolean hostile = this.getTarget() != null && this.getTarget().isAlive();
         boolean attackingNow = this.isColossusAttacking() || this.isSpecialActive();
         boolean shouldInvis = hostile && !attackingNow;
         if (shouldInvis != (Boolean)this.entityData.get(HOSTILE_INVIS)) {
            this.entityData.set(HOSTILE_INVIS, shouldInvis);
         }
      }
   }

   private void tickTeleportServer() {
      if (!this.level().isClientSide) {
         if (!this.isColossusAttacking() && !this.isSpecialActive()) {
            if (this.idleTeleportCooldownTicks > 0) {
               this.idleTeleportCooldownTicks--;
            }

            if (this.combatTeleportCooldownTicks > 0) {
               this.combatTeleportCooldownTicks--;
            }

            LivingEntity target = this.getTarget();
            boolean hasTarget = target != null && target.isAlive();
            if (!hasTarget) {
               if (this.idleTeleportCooldownTicks <= 0) {
                  this.idleTeleportCooldownTicks = 120 + this.random.nextInt(Math.max(1, 161));
                  if (this.random.nextFloat() < 0.55F) {
                     for (int i = 0; i < 8; i++) {
                        double dx = (this.random.nextDouble() - 0.5) * 32.0;
                        double dy = (double)(this.random.nextInt(9) - 4);
                        double dz = (this.random.nextDouble() - 0.5) * 32.0;
                        double x = this.getX() + dx;
                        double y = this.getY() + dy;
                        double z = this.getZ() + dz;
                        if (this.trySilentTeleport(x, y, z)) {
                           this.getNavigation().stop();
                           break;
                        }
                     }
                  }
               }

               this.lastTargetDistSq = -1.0;
               this.targetStuckTicks = 0;
            } else {
               double distSq = this.distanceToSqr(target);
               if (this.tickCount % 10 == 0) {
                  if (this.lastTargetDistSq >= 0.0) {
                     if (distSq > this.lastTargetDistSq - 1.0) {
                        this.targetStuckTicks += 10;
                     } else {
                        this.targetStuckTicks = 0;
                     }
                  }

                  this.lastTargetDistSq = distSq;
               }

               boolean tooFar = distSq >= 576.0;
               boolean stuck = this.targetStuckTicks >= 40;
               if ((tooFar || stuck) && this.combatTeleportCooldownTicks <= 0) {
                  if (this.tryTeleportNearTarget(target)) {
                     this.getNavigation().stop();
                     this.combatTeleportCooldownTicks = 60;
                     this.lastTargetDistSq = -1.0;
                     this.targetStuckTicks = 0;
                  } else {
                     this.combatTeleportCooldownTicks = 20;
                  }
               }
            }
         } else {
            this.lastTargetDistSq = -1.0;
            this.targetStuckTicks = 0;
         }
      }
   }

   private boolean tryTeleportNearTarget(LivingEntity target) {
      for (int attempt = 0; attempt < 16; attempt++) {
         double radius = 5.0 + this.random.nextDouble() * 7.0;
         double angle = this.random.nextDouble() * (Math.PI * 2);
         double x = target.getX() + Math.cos(angle) * radius;
         double z = target.getZ() + Math.sin(angle) * radius;
         double baseY = target.getY();

         for (int yOff = 3; yOff >= -3; yOff--) {
            double y = baseY + (double)yOff;
            if (!(y <= (double)(this.level().getMinBuildHeight() + 1)) && this.trySilentTeleport(x, y, z)) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean trySilentTeleport(double x, double y, double z) {
      return this.randomTeleport(x, y, z, true);
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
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

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.24);
      builder = builder.add(Attributes.MAX_HEALTH, 400.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 20.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 10.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.isColossusAttacking()) {
         return PlayState.STOP;
      } else if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      if (!this.isColossusAttacking()) {
         this.wasColossusAttacking = false;
         return PlayState.STOP;
      } else if (!this.wasColossusAttacking) {
         this.wasColossusAttacking = true;
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("slap"));
      } else {
         return event.setAndContinue(RawAnimation.begin().thenPlay("slap"));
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
}
