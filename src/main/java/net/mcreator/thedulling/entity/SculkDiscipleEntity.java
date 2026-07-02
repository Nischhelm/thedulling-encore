package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.SculkDiscipleDelayedMeleeGoal;
import net.mcreator.thedulling.SculkDiscipleSonicBeamGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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

public class SculkDiscipleEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SculkDiscipleEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SculkDiscipleEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SculkDiscipleEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int MUFFLED_AURA_INTERVAL = 100;
   private static final int MUFFLED_AURA_DURATION = 600;
   private static final double MUFFLED_AURA_RADIUS = 12.0;
   private int muffledAuraCooldown = 100;
   private static final int SONIC_MIN_COOLDOWN = 80;
   private static final int SONIC_MAX_COOLDOWN = 120;
   private static final int SONIC_TELEGRAPH_TICKS = 30;
   private int sonicCooldownTicks = -1;
   private boolean hadTargetLastTick = false;
   String prevAnim = "empty";

   private int nextSonicCooldown() {
      return 80 + this.random.nextInt(41);
   }

   public int getSonicCooldownTicks() {
      return this.sonicCooldownTicks;
   }

   public void resetSonicCooldown() {
      this.sonicCooldownTicks = this.nextSonicCooldown();
   }

   public SculkDiscipleEntity(SpawnEntity packet, Level world) {
      this((EntityType<SculkDiscipleEntity>)ThedullingModEntities.SCULK_DISCIPLE.get(), world);
   }

   public SculkDiscipleEntity(EntityType<SculkDiscipleEntity> type, Level world) {
      super(type, world);
      this.xpReward = 55;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "sculkshambler2");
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
      int ANIM_TICKS = 50;
      int HIT_TICK = 35;
      int COOLDOWN_TICKS = 50;
      this.goalSelector.addGoal(0, new SculkDiscipleSonicBeamGoal(this));
      this.goalSelector.addGoal(1, new SculkDiscipleDelayedMeleeGoal(this, 1.0, false, 50, 35, 50));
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
      if (source.is(DamageTypes.IN_FIRE)) {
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
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         LivingEntity target = this.getTarget();
         boolean hasTarget = target != null && target.isAlive();
         if (hasTarget && !this.hadTargetLastTick) {
            this.resetSonicCooldown();
         }

         if (hasTarget) {
            if (this.sonicCooldownTicks < 0) {
               this.resetSonicCooldown();
            }

            if (this.sonicCooldownTicks > 0) {
               this.sonicCooldownTicks--;
            }
         } else {
            this.sonicCooldownTicks = -1;
         }

         if (--this.muffledAuraCooldown <= 0) {
            this.muffledAuraCooldown = 100;
            AABB box = this.getBoundingBox().inflate(12.0);

            for (LivingEntity ally : this.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive() && this.isDullAlly(e))) {
               ally.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.MUFFLED.get(), 600, 0, true, true, false));
            }
         }

         this.hadTargetLastTick = hasTarget;
      }
   }

   public static int getSonicTelegraphTicks() {
      return 30;
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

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

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 15.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 5.0);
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

      if (this.swinging && this.lastSwing + 8L <= this.level().getGameTime()) {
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

   public boolean dampensVibrations() {
      return true;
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
