package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DullingLeaderFollowerManager;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.GeneticCodeWorldData;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class InjectorEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(InjectorEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(InjectorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(InjectorEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int PROCESS_DURATION_TICKS = 1800;
   private static final int GENETIC_STRENGTH_RADIUS = 64;
   private static final int FLEE_THREAT_RADIUS = 12;
   private static final int GENETIC_STRENGTH_DURATION_TICKS = 10800;
   private boolean processingGenetics = false;
   private int processingTicks = 0;
   private UUID storedCodeUuid = null;
   private String storedCodeName = "";
   private UUID processingThreatUuid = null;
   private int processingThreatMemoryTicks = 0;
   public double processingLeaderAnchorSearchRadius = 36.0;
   public double processingLeaderAnchorDistance = 5.0;
   public double processingThreatAvoidDistance = 14.0;
   public int processingFleeRepathTicks = 10;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   String prevAnim = "empty";

   public InjectorEntity(SpawnEntity packet, Level world) {
      this((EntityType<InjectorEntity>)ThedullingModEntities.INJECTOR.get(), world);
   }

   public InjectorEntity(EntityType<InjectorEntity> type, Level world) {
      super(type, world);
      this.xpReward = 26;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "injector1");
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
      int ANIM_TICKS = 32;
      int HIT_TICK = 20;
      int COOLDOWN_TICKS = 36;
      this.goalSelector.addGoal(0, new InjectorEntity.InjectorProcessingFleeGoal(this, 1.0));
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 0.6, false, 32, 20, 36));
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
                  } else if (this.isProcessingGenetics()) {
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
                  } else if (((InjectorEntity)this.mob).isProcessingGenetics()) {
                     this.mob.setLastHurtByMob(null);
                     this.mob.setTarget(null);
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
                  if (((InjectorEntity)this.mob).isProcessingGenetics()) {
                     this.mob.setLastHurtByMob(null);
                     this.mob.setTarget(null);
                  } else if (attacker != null && this.isDullAlly(attacker)) {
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
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrowl"));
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

   public boolean doHurtTarget(Entity target) {
      boolean did = super.doHurtTarget(target);
      if (did && !this.level().isClientSide && !this.isProcessingGenetics() && target instanceof LivingEntity le) {
         this.startGeneticProcessing(le);
      }

      return did;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         if (!this.level().isClientSide && this.isProcessingGenetics() && source.getEntity() instanceof LivingEntity attacker) {
            this.rememberProcessingThreat(attacker);
         }

         return super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("ProcessingGenetics", this.processingGenetics);
      compound.putInt("ProcessingTicks", this.processingTicks);
      compound.putString("StoredCodeName", this.storedCodeName == null ? "" : this.storedCodeName);
      if (this.storedCodeUuid != null) {
         compound.putUUID("StoredCodeUuid", this.storedCodeUuid);
      }

      if (this.processingThreatUuid != null) {
         compound.putUUID("ProcessingThreatUuid", this.processingThreatUuid);
      }

      compound.putInt("ProcessingThreatMemoryTicks", this.processingThreatMemoryTicks);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.processingGenetics = compound.getBoolean("ProcessingGenetics");
      this.processingTicks = compound.getInt("ProcessingTicks");
      this.storedCodeName = compound.getString("StoredCodeName");
      if (compound.hasUUID("StoredCodeUuid")) {
         this.storedCodeUuid = compound.getUUID("StoredCodeUuid");
      } else {
         this.storedCodeUuid = null;
      }

      if (compound.hasUUID("ProcessingThreatUuid")) {
         this.processingThreatUuid = compound.getUUID("ProcessingThreatUuid");
      } else {
         this.processingThreatUuid = null;
      }

      this.processingThreatMemoryTicks = compound.getInt("ProcessingThreatMemoryTicks");
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
      if (!this.level().isClientSide && this.isProcessingGenetics()) {
         this.setTarget(null);
         this.setAggressive(false);
         if (this.processingThreatMemoryTicks > 0) {
            this.processingThreatMemoryTicks--;
            if (this.processingThreatMemoryTicks <= 0) {
               this.processingThreatUuid = null;
            }
         }

         this.processingTicks--;
         if (this.processingTicks <= 0) {
            this.finishGeneticProcessing();
         }
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.INJECTOR.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   private boolean isDullAlly(LivingEntity e) {
      if (e == null) {
         return false;
      } else {
         if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return true;
         }

         if (e.getType() != null && e.getType().is(DULL_TAG)) {
            return true;
         } else {
            return e.getAttributes() != null
                  && ThedullingModAttributes.DULL != null
                  && ThedullingModAttributes.DULL.get() != null
                  && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
               : false;
         }
      }
   }

   public boolean isProcessingGenetics() {
      return this.processingGenetics && this.processingTicks > 0;
   }

   public LivingEntity getProcessingProtectorTarget() {
      if (!this.isProcessingGenetics() || this.processingThreatUuid == null || !(this.level() instanceof ServerLevel serverLevel)) {
         return null;
      } else {
         if (serverLevel.getEntity(this.processingThreatUuid) instanceof LivingEntity living && living.isAlive()) {
            return living;
         }

         return null;
      }
   }

   private void rememberProcessingThreat(LivingEntity threat) {
      if (threat != null && threat.isAlive() && !this.isDullAlly(threat)) {
         if (threat instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
         }

         this.processingThreatUuid = threat.getUUID();
         this.processingThreatMemoryTicks = 160;
      }
   }

   private void broadcastInjectorMessage(Component msg, double radius) {
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel serverLevel) {
            double var9 = radius * radius;

            for (ServerPlayer p : serverLevel.players()) {
               if (p.distanceToSqr(this) <= var9) {
                  p.displayClientMessage(msg, false);
               }
            }
         }
      }
   }

   private void startGeneticProcessing(LivingEntity victim) {
      if (victim != null && victim.isAlive()) {
         if (!this.level().isClientSide) {
            if (!this.isProcessingGenetics()) {
               this.processingGenetics = true;
               this.processingTicks = 1800;
               this.processingThreatUuid = null;
               this.processingThreatMemoryTicks = 0;
               this.storedCodeUuid = victim.getUUID();
               this.storedCodeName = victim.getDisplayName().getString();
               this.setTarget(null);
               this.setLastHurtByMob(null);
               this.setAggressive(false);
               this.broadcastInjectorMessage(Component.literal("<Injector> PROCESSING GENETIC CODE.").withStyle(ChatFormatting.WHITE), 64.0);
            }
         }
      }
   }

   private void finishGeneticProcessing() {
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel serverLevel) {
            this.processingGenetics = false;
            this.processingTicks = 0;
            this.processingThreatUuid = null;
            this.processingThreatMemoryTicks = 0;
            String name = this.storedCodeName != null && !this.storedCodeName.isEmpty() ? this.storedCodeName : "UNKNOWN";
            Component msg = Component.literal("<Injector> GENETIC CODE SUCCESSFULLY PROCESSED. PRIORITY TARGET CONSOLIDATED: ")
               .withStyle(ChatFormatting.WHITE)
               .append(Component.literal(name).withStyle(ChatFormatting.RED));
            this.broadcastInjectorMessage(msg, 64.0);
            if (this.level() instanceof ServerLevel level) {
               GeneticCodeWorldData data = GeneticCodeWorldData.getGlobal(level);
               if (data != null && this.storedCodeUuid != null) {
                  data.addCodeForNineMinutes(level.getServer().getLevel(Level.OVERWORLD), this.storedCodeUuid, this.storedCodeName);
               }
            }

            AABB box = this.getBoundingBox().inflate(64.0);
            List<LivingEntity> allies = serverLevel.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && this.isDullAlly(e));
            MobEffectInstance buff = new MobEffectInstance((MobEffect)ThedullingModMobEffects.GENETIC_STRENGTH.get(), 10800, 0, false, true, true);

            for (LivingEntity ally : allies) {
               ally.addEffect(new MobEffectInstance(buff));
            }

            this.storedCodeUuid = null;
            this.storedCodeName = "";
         }
      }
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 6.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 7.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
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

      if (this.swinging && this.lastSwing + 32L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("animation"));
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

   static class InjectorProcessingFleeGoal extends Goal {
      private final InjectorEntity mob;
      private final double speed;
      private LivingEntity threat;
      private LivingEntity anchorLeader;
      private int repathCooldown = 0;

      InjectorProcessingFleeGoal(InjectorEntity mob, double speed) {
         this.mob = mob;
         this.speed = speed;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (!this.mob.isProcessingGenetics()) {
            return false;
         } else {
            this.threat = this.findNearestThreat();
            this.anchorLeader = this.findBestLeaderAnchor();
            return this.threat != null || this.anchorLeader != null;
         }
      }

      public boolean canContinueToUse() {
         if (!this.mob.isProcessingGenetics()) {
            return false;
         } else {
            if (this.threat != null && (!this.threat.isAlive() || this.threat.distanceToSqr(this.mob) > 576.0)) {
               this.threat = null;
            }

            if (this.anchorLeader != null
               && (
                  !DullingLeaderFollowerManager.isViableLeader(this.anchorLeader)
                     || this.anchorLeader.distanceToSqr(this.mob) > this.mob.processingLeaderAnchorSearchRadius * this.mob.processingLeaderAnchorSearchRadius
               )) {
               this.anchorLeader = null;
            }

            return this.threat != null || this.anchorLeader != null || this.findNearestThreat() != null || this.findBestLeaderAnchor() != null;
         }
      }

      public void start() {
         this.repathCooldown = 0;
         this.mob.setTarget(null);
         this.mob.setAggressive(false);
      }

      public void stop() {
         this.threat = null;
         this.anchorLeader = null;
         this.mob.getNavigation().stop();
      }

      public void tick() {
         this.mob.setTarget(null);
         this.mob.setAggressive(false);
         LivingEntity freshThreat = this.findNearestThreat();
         if (freshThreat != null) {
            this.threat = freshThreat;
            this.mob.rememberProcessingThreat(freshThreat);
         }

         LivingEntity freshAnchor = this.findBestLeaderAnchor();
         if (freshAnchor != null) {
            this.anchorLeader = freshAnchor;
         }

         if (this.anchorLeader != null) {
            this.mob.getLookControl().setLookAt(this.anchorLeader, 20.0F, 20.0F);
         } else if (this.threat != null) {
            this.mob.getLookControl().setLookAt(this.threat, 20.0F, 20.0F);
         }

         if (this.repathCooldown > 0) {
            this.repathCooldown--;
         } else {
            this.repathCooldown = Math.max(1, this.mob.processingFleeRepathTicks);
            Vec3 destination = this.chooseShelterDestination();
            if (destination != null) {
               this.mob.getNavigation().moveTo(destination.x, destination.y, destination.z, this.speed);
            }
         }
      }

      private Vec3 chooseShelterDestination() {
         if (this.anchorLeader != null && this.anchorLeader.isAlive()) {
            Vec3 awayFromThreat;
            if (this.threat != null && this.threat.isAlive()) {
               awayFromThreat = this.anchorLeader.position().subtract(this.threat.position());
            } else {
               awayFromThreat = this.mob.position().subtract(this.anchorLeader.position());
            }

            awayFromThreat = new Vec3(awayFromThreat.x, 0.0, awayFromThreat.z);
            if (awayFromThreat.lengthSqr() < 1.0E-6) {
               awayFromThreat = Vec3.directionFromRotation(0.0F, this.mob.getYRot());
               awayFromThreat = new Vec3(awayFromThreat.x, 0.0, awayFromThreat.z);
            }

            if (awayFromThreat.lengthSqr() < 1.0E-6) {
               awayFromThreat = new Vec3(1.0, 0.0, 0.0);
            }

            awayFromThreat = awayFromThreat.normalize();
            Vec3 tangent = new Vec3(-awayFromThreat.z, 0.0, awayFromThreat.x);
            if (this.mob.getRandom().nextBoolean()) {
               tangent = tangent.scale(-1.0);
            }

            double anchorDistance = Math.max(2.0, this.mob.processingLeaderAnchorDistance);
            Vec3 desired = this.anchorLeader
               .position()
               .add(awayFromThreat.scale(anchorDistance))
               .add(tangent.scale(1.5 + this.mob.getRandom().nextDouble() * 2.0));
            return this.groundAt(desired.x, desired.z);
         } else if (this.threat != null && this.threat.isAlive()) {
            Vec3 away = this.mob.position().subtract(this.threat.position());
            away = new Vec3(away.x, 0.0, away.z);
            if (away.lengthSqr() < 1.0E-6) {
               away = new Vec3(this.mob.getRandom().nextDouble() - 0.5, 0.0, this.mob.getRandom().nextDouble() - 0.5);
            }

            if (away.lengthSqr() < 1.0E-6) {
               return null;
            } else {
               away = away.normalize();
               Vec3 desired = this.mob.position().add(away.scale(Math.max(8.0, this.mob.processingThreatAvoidDistance)));
               return this.groundAt(desired.x, desired.z);
            }
         } else {
            return null;
         }
      }

      private Vec3 groundAt(double x, double z) {
         BlockPos ground = this.mob.level().getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, this.mob.getY(), z));
         return new Vec3((double)ground.getX() + 0.5, (double)ground.getY(), (double)ground.getZ() + 0.5);
      }

      private LivingEntity findBestLeaderAnchor() {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            double var5 = Math.max(1.0, this.mob.processingLeaderAnchorSearchRadius);
            List<LivingEntity> leaders = DullingLeaderFollowerManager.getKnownViableLeaders(serverLevel);
            return leaders.stream().filter(leader -> leader != this.mob && leader.isAlive() && this.mob.distanceToSqr(leader) <= var5 * var5).min((a, b) -> {
               double scoreA = this.leaderSafetyScore(a);
               double scoreB = this.leaderSafetyScore(b);
               return Double.compare(scoreA, scoreB);
            }).orElse(null);
         } else {
            return null;
         }
      }

      private double leaderSafetyScore(LivingEntity leader) {
         double distToMob = this.mob.distanceToSqr(leader) * 0.02;
         return this.threat != null && this.threat.isAlive() ? distToMob - this.threat.distanceToSqr(leader) * 0.01 : distToMob;
      }

      private LivingEntity findNearestThreat() {
         AABB box = this.mob.getBoundingBox().inflate(12.0);
         List<LivingEntity> threats = this.mob
            .level()
            .getEntitiesOfClass(
               LivingEntity.class,
               box,
               e -> e.isAlive() && e != this.mob && !this.mob.isDullAlly(e) && (!(e instanceof Player p) || !p.isCreative() && !p.isSpectator())
            );
         return threats.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this.mob))).orElse(null);
      }
   }
}
