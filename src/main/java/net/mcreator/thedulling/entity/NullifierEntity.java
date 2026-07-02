package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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

public class NullifierEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(NullifierEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(NullifierEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(NullifierEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> SHADOW_FORM = SynchedEntityData.defineId(NullifierEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Optional<UUID>> LINKED_HEART_UUID = SynchedEntityData.defineId(
      NullifierEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean shadowForcedDeath = false;
   private boolean castingCollapseAttack = false;
   private static final ResourceKey<DamageType> NULL_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "null_damage"));
   String prevAnim = "empty";

   public NullifierEntity(SpawnEntity packet, Level world) {
      this((EntityType<NullifierEntity>)ThedullingModEntities.NULLIFIER.get(), world);
   }

   public NullifierEntity(EntityType<NullifierEntity> type, Level world) {
      super(type, world);
      this.xpReward = 40;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "nullifier1");
      this.entityData.define(SHADOW_FORM, false);
      this.entityData.define(LINKED_HEART_UUID, Optional.empty());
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
      this.goalSelector.addGoal(0, new NullifierEntity.NullifierShadowRangedGoal(this));
      this.goalSelector.addGoal(1, new NullifierEntity.NullifierCollapseAttackGoal(this));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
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
      this.targetSelector
         .addGoal(
            3,
            new HurtByTargetGoal(this) {
               private boolean isDullAlly(LivingEntity e) {
                  if (e == null) {
                     return false;
                  } else {
                     if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
                        return true;
                     }

                     return e.getAttributes() != null
                           && ThedullingModAttributes.DULL != null
                           && ThedullingModAttributes.DULL.get() != null
                           && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
                        : false;
                  }
               }

               public boolean canUse() {
                  if (!super.canUse()) {
                     return false;
                  } else {
                     LivingEntity attacker = this.mob.getLastHurtByMob();
                     if (attacker != null && this.isDullAlly(attacker)) {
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
                  if (attacker != null && this.isDullAlly(attacker)) {
                     this.mob.setLastHurtByMob(null);
                     this.mob.setTarget(null);
                  } else {
                     super.start();
                     this.alertOthers();
                  }
               }
            }
         );
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrumble"));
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
      if (this.shadowForcedDeath) {
         return super.hurt(source, amount);
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else if (this.isShadowForm()) {
         return false;
      } else {
         if (this.castingCollapseAttack) {
            amount *= 0.1F;
         }

         if (!this.level().isClientSide && this.getHealth() - amount <= 10.0F) {
            this.setHealth(10.0F);
            this.enterShadowForm();
            return true;
         } else {
            return super.hurt(source, amount);
         }
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("ShadowForm", this.isShadowForm());
      this.getLinkedHeartUUID().ifPresent(uuid -> compound.putUUID("LinkedHeartUUID", uuid));
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      boolean shadow = compound.getBoolean("ShadowForm");
      this.entityData.set(SHADOW_FORM, shadow);
      this.setInvulnerable(shadow);
      if (compound.hasUUID("LinkedHeartUUID")) {
         this.entityData.set(LINKED_HEART_UUID, Optional.of(compound.getUUID("LinkedHeartUUID")));
      } else {
         this.entityData.set(LINKED_HEART_UUID, Optional.empty());
      }

      if (shadow) {
         this.setTexture("nullifierglow");
      } else if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      } else {
         this.setTexture("nullifier1");
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide && this.isAlive()) {
         if (this.isShadowForm()) {
            this.tickShadowFormServer();
         } else if (this.getHealth() <= 10.0F) {
            this.setHealth(10.0F);
            this.enterShadowForm();
         }
      }
   }

   public boolean isCastingCollapseAttack() {
      return this.castingCollapseAttack;
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   public boolean isShadowForm() {
      return (Boolean)this.entityData.get(SHADOW_FORM);
   }

   public Optional<UUID> getLinkedHeartUUID() {
      return (Optional<UUID>)this.entityData.get(LINKED_HEART_UUID);
   }

   private void setLinkedHeartUUID(UUID uuid) {
      this.entityData.set(LINKED_HEART_UUID, uuid == null ? Optional.empty() : Optional.of(uuid));
   }

   private void enterShadowForm() {
      if (!this.level().isClientSide && !this.isShadowForm()) {
         if (this.level() instanceof ServerLevel serverLevel) {
            this.entityData.set(SHADOW_FORM, true);
            this.setTexture("nullifierglow");
            this.setInvulnerable(true);
            this.setHealth(Math.max(10.0F, this.getHealth()));
            this.getNavigation().stop();
            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowform"));
            if (sound != null) {
               serverLevel.playSound(null, this.blockPosition(), sound, SoundSource.HOSTILE, 1.5F, 0.9F + this.getRandom().nextFloat() * 0.2F);
            }

            BlockPos heartPos = this.findHeartSpawnPosition(serverLevel);
            if (heartPos == null) {
               heartPos = this.blockPosition();
            }

            NullifierHeartEntity heart = new NullifierHeartEntity((EntityType<NullifierHeartEntity>)ThedullingModEntities.NULLIFIER_HEART.get(), serverLevel);
            heart.moveTo((double)heartPos.getX() + 0.5, (double)heartPos.getY(), (double)heartPos.getZ() + 0.5, this.getRandom().nextFloat() * 360.0F, 0.0F);
            heart.setLinkedNullifierUUID(this.getUUID());
            serverLevel.addFreshEntity(heart);
            this.setLinkedHeartUUID(heart.getUUID());
            this.spawnShadowTether(serverLevel, heart.getUUID());
         }
      }
   }

   private void exitShadowForm() {
      if (!this.level().isClientSide && this.isShadowForm()) {
         if (this.level() instanceof ServerLevel serverLevel) {
            NullifierHeartEntity heart = this.getLinkedHeart(serverLevel);
            if (heart != null && heart.isAlive()) {
               heart.discardFromNullifierExit();
            }
         }

         this.entityData.set(SHADOW_FORM, false);
         this.setLinkedHeartUUID(null);
         this.setTexture("nullifier1");
         this.setInvulnerable(false);
      }
   }

   private void tickShadowFormServer() {
      if (this.level() instanceof ServerLevel serverLevel) {
         if (this.getHealth() >= this.getMaxHealth() - 0.01F) {
            this.exitShadowForm();
         } else {
            NullifierHeartEntity heart = this.getLinkedHeart(serverLevel);
            if (heart != null && heart.isAlive()) {
               if (heart.getLinkedNullifierUUID().isPresent() && heart.getLinkedNullifierUUID().get().equals(this.getUUID())) {
                  this.enforceHeartDistance(heart);
                  if (this.tickCount % 5 == 0 && this.getDeltaMovement().horizontalDistanceSqr() > 0.001) {
                     serverLevel.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 0.12, this.getZ(), 1, 0.14, 0.04, 0.14, 0.01);
                  }

                  if (this.tickCount % 20 == 0) {
                     this.ensureShadowTether(serverLevel, heart.getUUID());
                  }
               } else {
                  this.dieBecauseHeartWasDestroyed();
               }
            } else {
               this.dieBecauseHeartWasDestroyed();
            }
         }
      }
   }

   private void enforceHeartDistance(NullifierHeartEntity heart) {
      double maxDistance = 16.0;
      double distSqr = this.distanceToSqr(heart);
      if (!(distSqr <= maxDistance * maxDistance)) {
         Vec3 heartPos = heart.position();
         Vec3 fromHeart = this.position().subtract(heartPos);
         if (fromHeart.lengthSqr() < 1.0E-4) {
            fromHeart = new Vec3(1.0, 0.0, 0.0);
         }

         Vec3 clamped = heartPos.add(fromHeart.normalize().scale(15.75));
         this.teleportTo(clamped.x, clamped.y, clamped.z);
         this.setDeltaMovement(Vec3.ZERO);
         this.getNavigation().stop();
      }
   }

   private NullifierHeartEntity getLinkedHeart(ServerLevel serverLevel) {
      Optional<UUID> uuid = this.getLinkedHeartUUID();
      if (!uuid.isPresent()) {
         return null;
      } else {
         return serverLevel.getEntity(uuid.get()) instanceof NullifierHeartEntity heart ? heart : null;
      }
   }

   public void dieBecauseHeartWasDestroyed() {
      if (!this.level().isClientSide && !this.isRemoved()) {
         this.shadowForcedDeath = true;
         this.setInvulnerable(false);
         this.entityData.set(SHADOW_FORM, false);
         this.hurt(this.damageSources().generic(), Float.MAX_VALUE);
      }
   }

   private BlockPos findHeartSpawnPosition(ServerLevel serverLevel) {
      BlockPos origin = this.blockPosition();

      for (int attempt = 0; attempt < 96; attempt++) {
         double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
         double distance = 8.0 + this.getRandom().nextDouble() * 8.0;
         int x = origin.getX() + Mth.floor(Math.cos(angle) * distance);
         int z = origin.getZ() + Mth.floor(Math.sin(angle) * distance);

         for (int dy = -7; dy <= 7; dy++) {
            BlockPos feet = new BlockPos(x, origin.getY() + dy, z);
            if (this.isStandableHeartPosition(serverLevel, feet)) {
               double actualDistSqr = feet.distSqr(origin);
               if (actualDistSqr >= 64.0 && actualDistSqr <= 256.0) {
                  return feet;
               }
            }
         }
      }

      return null;
   }

   private boolean isStandableHeartPosition(ServerLevel serverLevel, BlockPos feet) {
      BlockPos below = feet.below();
      return serverLevel.getBlockState(below).isFaceSturdy(serverLevel, below, Direction.UP)
         && serverLevel.getBlockState(feet).isAir()
         && serverLevel.getBlockState(feet.above()).isAir();
   }

   private void spawnShadowTether(ServerLevel serverLevel, UUID heartUUID) {
      NullifierTetherVfxEntity tether = new NullifierTetherVfxEntity(
         (EntityType<NullifierTetherVfxEntity>)ThedullingModEntities.NULLIFIER_TETHER_VFX.get(), serverLevel
      );
      tether.setLinks(this.getUUID(), heartUUID);
      tether.moveTo(this.getX(), this.getY() + (double)this.getBbHeight() * 0.5, this.getZ(), this.getYRot(), this.getXRot());
      serverLevel.addFreshEntity(tether);
   }

   private void ensureShadowTether(ServerLevel serverLevel, UUID heartUUID) {
      List<NullifierTetherVfxEntity> existing = serverLevel.getEntitiesOfClass(
         NullifierTetherVfxEntity.class,
         this.getBoundingBox().inflate(40.0),
         tether -> tether.getNullifierUUID().isPresent() && tether.getNullifierUUID().get().equals(this.getUUID())
      );
      if (existing.isEmpty()) {
         this.spawnShadowTether(serverLevel, heartUUID);
      }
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

      if (this.swinging && this.lastSwing + 45L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 0, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class NullifierCollapseAttackGoal extends Goal {
      private static final double ATTACK_RANGE = 2.0;
      private static final double ATTACK_RANGE_SQR = 4.0;
      private static final double EFFECT_RADIUS = 3.0;
      private static final int EXPAND_TICKS = 30;
      private static final int IMPLODE_TICKS = 3;
      private static final int EXPLOSION_TRIGGER_TICK = 33;
      private static final int ATTACK_TOTAL_TICKS = 50;
      private static final int COOLDOWN_TICKS = 40;
      private final NullifierEntity mob;
      private int attackTick = 0;
      private int cooldown = 0;
      private boolean attacking = false;
      private boolean didExplosion = false;

      private NullifierCollapseAttackGoal(NullifierEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         return !this.mob.isShadowForm() && (this.attacking || this.mob.getTarget() != null);
      }

      public boolean canContinueToUse() {
         if (this.mob.isShadowForm()) {
            return false;
         } else {
            LivingEntity target = this.mob.getTarget();
            return this.attacking || target != null && target.isAlive();
         }
      }

      public void stop() {
         this.mob.getNavigation().stop();
         if (this.attacking) {
            this.finishAttack();
         }
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         if (this.mob.isShadowForm()) {
            if (this.attacking) {
               this.finishAttack();
            }

            this.mob.getNavigation().stop();
         } else {
            if (this.cooldown > 0) {
               this.cooldown--;
            }

            if (this.attacking) {
               this.tickAttack();
            } else {
               LivingEntity target = this.mob.getTarget();
               if (target != null && target.isAlive()) {
                  this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
                  double distSqr = this.mob.distanceToSqr(target);
                  if (distSqr > 4.0) {
                     this.mob.getNavigation().moveTo(target, 1.15);
                  } else {
                     this.mob.getNavigation().stop();
                     if (this.cooldown <= 0) {
                        this.startAttack();
                     }
                  }
               } else {
                  this.mob.getNavigation().stop();
               }
            }
         }
      }

      private void startAttack() {
         this.attacking = true;
         this.mob.castingCollapseAttack = true;
         this.didExplosion = false;
         this.attackTick = 0;
         this.mob.getNavigation().stop();
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
         this.mob.swing(InteractionHand.MAIN_HAND, true);
         if (!this.mob.level().isClientSide) {
            SoundEvent charge = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowcharge"));
            if (charge != null) {
               this.mob.level().playSound(null, this.mob.blockPosition(), charge, SoundSource.HOSTILE, 1.5F, 0.92F + this.mob.getRandom().nextFloat() * 0.16F);
            }

            if (this.mob.level() instanceof ServerLevel serverLevel) {
               NullifierCollapseVfxEntity fx = new NullifierCollapseVfxEntity(
                  (EntityType<NullifierCollapseVfxEntity>)ThedullingModEntities.NULLIFIER_COLLAPSE_VFX.get(), serverLevel
               );
               fx.moveTo(this.mob.getX(), this.mob.getY() + (double)this.mob.getBbHeight() * 0.5, this.mob.getZ(), this.mob.getYRot(), this.mob.getXRot());
               serverLevel.addFreshEntity(fx);
            }
         }
      }

      private void tickAttack() {
         this.mob.getNavigation().stop();
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         }

         this.attackTick++;
         if (!this.didExplosion && this.attackTick >= 33) {
            this.didExplosion = true;
            this.doExplosionEffect();
         }

         if (this.attackTick >= 50) {
            this.finishAttack();
         }
      }

      private void finishAttack() {
         this.attacking = false;
         this.mob.castingCollapseAttack = false;
         this.didExplosion = false;
         this.attackTick = 0;
         this.cooldown = 40;
      }

      private void doExplosionEffect() {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            SoundEvent explosion = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowexplosion"));
            if (explosion != null) {
               serverLevel.playSound(null, this.mob.blockPosition(), explosion, SoundSource.HOSTILE, 1.5F, 0.9F + this.mob.getRandom().nextFloat() * 0.2F);
            }

            AABB area = this.mob.getBoundingBox().inflate(3.0);

            for (LivingEntity victim : serverLevel.getEntitiesOfClass(
               LivingEntity.class, area, entity -> this.isValidNullifierVictim(entity) && entity.distanceToSqr(this.mob) <= 9.0
            )) {
               if (victim.isAlive()) {
                  boolean shouldErase = !(victim instanceof Player) && victim.getMaxHealth() <= 40.0F;
                  if (shouldErase) {
                     serverLevel.sendParticles(
                        ParticleTypes.SQUID_INK,
                        victim.getX(),
                        victim.getY() + (double)victim.getBbHeight() * 0.5,
                        victim.getZ(),
                        45,
                        Math.max(0.35, (double)victim.getBbWidth() * 0.45),
                        Math.max(0.35, (double)victim.getBbHeight() * 0.35),
                        Math.max(0.35, (double)victim.getBbWidth() * 0.45),
                        0.08
                     );
                     victim.discard();
                  } else {
                     victim.hurt(this.makeNullDamage(serverLevel), 20.0F);
                     MobEffect curse = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "tenebrous_curse"));
                     if (curse != null) {
                        victim.addEffect(new MobEffectInstance(curse, 200, 0));
                     }
                  }
               }
            }
         }
      }

      private boolean isValidNullifierVictim(LivingEntity entity) {
         if (entity == null || entity == this.mob) {
            return false;
         } else if (!entity.isAlive()) {
            return false;
         } else if (entity instanceof ArmorStand) {
            return false;
         } else if (entity.getType() == this.mob.getType()) {
            return false;
         } else if (NoTargetNamespaceData.isEntityBlocked(this.mob.level(), entity)) {
            return false;
         } else {
            if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
               return false;
            }

            return entity.getAttributes() != null
                  && ThedullingModAttributes.DULL != null
                  && ThedullingModAttributes.DULL.get() != null
                  && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
               : true;
         }
      }

      private DamageSource makeNullDamage(ServerLevel serverLevel) {
         return new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(NullifierEntity.NULL_DAMAGE), this.mob);
      }
   }

   private static class NullifierShadowRangedGoal extends Goal {
      private final NullifierEntity mob;
      private int attackCooldown = 20;
      private int strafeTime = 0;
      private boolean strafeClockwise = false;

      private NullifierShadowRangedGoal(NullifierEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return this.mob.isShadowForm() && target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return this.mob.isShadowForm() && target != null && target.isAlive();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void start() {
         this.attackCooldown = 10 + this.mob.getRandom().nextInt(15);
         this.strafeTime = 0;
         this.strafeClockwise = this.mob.getRandom().nextBoolean();
      }

      public void stop() {
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distSqr = this.mob.distanceToSqr(target);
            this.strafeTime++;
            if (this.strafeTime >= 40) {
               this.strafeTime = 0;
               if (this.mob.getRandom().nextFloat() < 0.35F) {
                  this.strafeClockwise = !this.strafeClockwise;
               }
            }

            if (distSqr > 144.0) {
               this.mob.getNavigation().moveTo(target, 1.05);
            } else {
               this.mob.getNavigation().stop();
               float forward = 0.0F;
               if (distSqr < 36.0) {
                  forward = -0.55F;
               } else if (distSqr > 81.0) {
                  forward = 0.35F;
               }

               float sideways = this.strafeClockwise ? 0.65F : -0.65F;
               this.mob.getMoveControl().strafe(forward, sideways);
            }

            if (this.attackCooldown > 0) {
               this.attackCooldown--;
            }

            if (this.attackCooldown <= 0) {
               this.shootTorturedSoul(target);
               this.attackCooldown = 25 + this.mob.getRandom().nextInt(11);
            }
         }
      }

      private void shootTorturedSoul(LivingEntity target) {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            Vec3 var7 = this.mob.position().add(0.0, (double)this.mob.getBbHeight() * 0.62, 0.0);
            Vec3 end = target.getEyePosition();
            Vec3 direction = end.subtract(var7);
            if (!(direction.lengthSqr() < 1.0E-4)) {
               direction = direction.normalize();
               TorturedSoulEntity projectile = new TorturedSoulEntity(
                  (EntityType<? extends TorturedSoulEntity>)ThedullingModEntities.TORTURED_SOUL.get(), serverLevel
               );
               projectile.setOwner(this.mob);
               projectile.moveTo(var7.x, var7.y, var7.z, this.mob.getYRot(), this.mob.getXRot());
               projectile.shoot(direction.x, direction.y, direction.z, 0.75F, 1.0F);
               serverLevel.addFreshEntity(projectile);
            }
         }
      }
   }
}
