package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.PortalTacticsGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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

public class PlaguerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(PlaguerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(PlaguerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(PlaguerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public boolean CanUsePortals = true;
   public boolean PortalEscapist = false;
   public boolean PortalCrowd = true;
   public boolean PortalBum = false;
   private static final int PLAGUE_CONTACT_DURATION = 600;
   private static final double PLAGUE_CONTACT_RADIUS = 2.0;
   String prevAnim = "empty";

   public PlaguerEntity(SpawnEntity packet, Level world) {
      this((EntityType<PlaguerEntity>)ThedullingModEntities.PLAGUER.get(), world);
   }

   public PlaguerEntity(EntityType<PlaguerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 20;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "plaguer2");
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
      this.goalSelector.addGoal(0, new PortalTacticsGoal(this));
      this.goalSelector.addGoal(1, new PlaguerEntity.PlaguerContactGoal(this, 1.2));
      this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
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
                  } else if (entity == this) {
                     return false;
                  } else if (entity.getType() == this.getType()) {
                     return false;
                  } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
                     return false;
                  } else if (entity.hasEffect((MobEffect)ThedullingModMobEffects.VIRAL_PLAGUE.get())) {
                     return false;
                  } else {
                     if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
                        return false;
                     }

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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "grasper"));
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
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public boolean canBeAffected(MobEffectInstance effectInstance) {
      MobEffect effect = effectInstance.getEffect();
      return effect.getCategory() == MobEffectCategory.HARMFUL ? false : super.canBeAffected(effectInstance);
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

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         if (this.tickCount % 10 == 0) {
            for (MobEffectInstance inst : new ArrayList<>(this.getActiveEffects())) {
               MobEffect effect = inst.getEffect();
               if (effect.getCategory() == MobEffectCategory.HARMFUL) {
                  this.removeEffect(effect);
               }
            }
         }

         this.infectNearbyTargets();
         LivingEntity target = this.getTarget();
         if (target != null && (!target.isAlive() || target.hasEffect((MobEffect)ThedullingModMobEffects.VIRAL_PLAGUE.get()))) {
            this.setTarget(null);
            this.getNavigation().stop();
         }

         if (this.tickCount % 6 == 0 && this.level() instanceof ServerLevel sl) {
            for (int i = 0; i < 2; i++) {
               double angle = this.random.nextDouble() * (Math.PI * 2);
               double radius = Math.sqrt(this.random.nextDouble()) * 1.5;
               double px = this.getX() + Math.cos(angle) * radius;
               double py = this.getY() + 0.15 + this.random.nextDouble() * Math.max(0.2, (double)this.getBbHeight() - 0.1);
               double pz = this.getZ() + Math.sin(angle) * radius;
               sl.sendParticles((SimpleParticleType)ThedullingModParticleTypes.PLAGUE_SPORE.get(), px, py, pz, 1, 0.02, 0.02, 0.02, 0.0);
            }
         }
      }
   }

   private void infectNearbyTargets() {
      if (this.level() instanceof ServerLevel sl) {
         for (LivingEntity other : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.0), this::isValidPlagueVictim)) {
            other.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.VIRAL_PLAGUE.get(), 600, 0, false, true, true));
            this.spawnPlagueInfectionBurst(sl, other);
         }
      }
   }

   private boolean isValidPlagueVictim(LivingEntity entity) {
      if (entity == null || !entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (entity.getType() == this.getType()) {
         return false;
      } else if (entity.hasEffect((MobEffect)ThedullingModMobEffects.VIRAL_PLAGUE.get())) {
         return false;
      } else {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return false;
         }

         return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               && entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            ? false
            : this.distanceToSqr(entity) <= 4.0;
      }
   }

   private void spawnPlagueInfectionBurst(ServerLevel sl, LivingEntity target) {
      double x = (this.getX() + target.getX()) * 0.5;
      double y = (this.getY(0.5) + target.getY(0.5)) * 0.5;
      double z = (this.getZ() + target.getZ()) * 0.5;
      sl.sendParticles((SimpleParticleType)ThedullingModParticleTypes.PLAGUE_SPORE.get(), x, y, z, 6, 0.15, 0.15, 0.15, 0.01);
      sl.sendParticles(ParticleTypes.MYCELIUM, x, y, z, 6, 0.15, 0.15, 0.15, 0.01);
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.28);
      builder = builder.add(Attributes.MAX_HEALTH, 16.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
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

   private static class PlaguerContactGoal extends Goal {
      private final PlaguerEntity mob;
      private final double speedModifier;

      private PlaguerContactGoal(PlaguerEntity mob, double speedModifier) {
         this.mob = mob;
         this.speedModifier = speedModifier;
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
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (!this.isValidTarget(target)) {
            this.mob.setTarget(null);
            this.mob.getNavigation().stop();
         } else {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.mob.getNavigation().moveTo(target, this.speedModifier);
         }
      }

      private boolean isValidTarget(LivingEntity target) {
         return target != null && target.isAlive() && !target.hasEffect((MobEffect)ThedullingModMobEffects.VIRAL_PLAGUE.get());
      }
   }
}
