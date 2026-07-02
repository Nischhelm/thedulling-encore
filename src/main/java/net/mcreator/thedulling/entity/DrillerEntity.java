package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DrillerTunnelGoal;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.FollowYourLeaderGoal;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ThroughWallsNearestTargetGoal;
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
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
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

public class DrillerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DrillerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DrillerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DrillerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean pylonNetworkTunnelDuty = false;
   private BlockPos pylonNetworkTunnelFrom = null;
   private BlockPos pylonNetworkTunnelTo = null;
   private String pylonNetworkTunnelBeamKey = "";
   String prevAnim = "empty";

   public DrillerEntity(SpawnEntity packet, Level world) {
      this((EntityType<DrillerEntity>)ThedullingModEntities.DRILLER.get(), world);
   }

   public boolean hasPylonNetworkTunnelDuty() {
      return this.pylonNetworkTunnelDuty && this.pylonNetworkTunnelFrom != null && this.pylonNetworkTunnelTo != null;
   }

   public void assignPylonNetworkTunnelDuty(BlockPos from, BlockPos to, String beamKey) {
      if (from != null && to != null) {
         this.pylonNetworkTunnelDuty = true;
         this.pylonNetworkTunnelFrom = from.immutable();
         this.pylonNetworkTunnelTo = to.immutable();
         this.pylonNetworkTunnelBeamKey = beamKey == null ? "" : beamKey;
         this.setTarget(null);
         this.setLastHurtByMob(null);
         this.setAggressive(false);
         this.getNavigation().stop();
      } else {
         this.clearPylonNetworkTunnelDuty();
      }
   }

   public void clearPylonNetworkTunnelDuty() {
      this.pylonNetworkTunnelDuty = false;
      this.pylonNetworkTunnelFrom = null;
      this.pylonNetworkTunnelTo = null;
      this.pylonNetworkTunnelBeamKey = "";
      this.setTarget(null);
      this.setLastHurtByMob(null);
      this.setAggressive(false);
      this.getNavigation().stop();
   }

   public BlockPos getPylonNetworkTunnelFrom() {
      return this.pylonNetworkTunnelFrom;
   }

   public BlockPos getPylonNetworkTunnelTo() {
      return this.pylonNetworkTunnelTo;
   }

   public String getPylonNetworkTunnelBeamKey() {
      return this.pylonNetworkTunnelBeamKey;
   }

   public Vec3 getPylonNetworkTunnelTargetCenter() {
      return this.pylonNetworkTunnelTo == null ? this.position() : Vec3.atBottomCenterOf(this.pylonNetworkTunnelTo).add(0.0, 1.0, 0.0);
   }

   public DrillerEntity(EntityType<DrillerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "drillerfinal");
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
      this.goalSelector.addGoal(1, new DrillerTunnelGoal(this, 1.0));
      this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false) {
         public boolean canUse() {
            return !DrillerEntity.this.hasPylonNetworkTunnelDuty() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !DrillerEntity.this.hasPylonNetworkTunnelDuty() && super.canContinueToUse();
         }

         protected double getAttackReachSqr(LivingEntity entity) {
            return 2.0;
         }
      });
      this.goalSelector.addGoal(3, new FollowYourLeaderGoal(this, 1.0) {
         @Override
         public boolean canUse() {
            return !DrillerEntity.this.hasPylonNetworkTunnelDuty() && super.canUse();
         }

         @Override
         public boolean canContinueToUse() {
            return !DrillerEntity.this.hasPylonNetworkTunnelDuty() && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0) {
         public boolean canUse() {
            return !DrillerEntity.this.hasPylonNetworkTunnelDuty() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !DrillerEntity.this.hasPylonNetworkTunnelDuty() && super.canContinueToUse();
         }
      });
      this.targetSelector
         .addGoal(
            5,
            new ThroughWallsNearestTargetGoal<LivingEntity>(
               this,
               LivingEntity.class,
               10,
               false,
               false,
               entity -> {
                  if (this.hasPylonNetworkTunnelDuty()) {
                     return false;
                  } else if (entity == null) {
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
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this) {
         public boolean canUse() {
            return !DrillerEntity.this.hasPylonNetworkTunnelDuty() && super.canUse();
         }
      });
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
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
      if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("PylonNetworkTunnelDuty", this.pylonNetworkTunnelDuty);
      if (this.pylonNetworkTunnelFrom != null) {
         compound.putLong("PylonNetworkTunnelFrom", this.pylonNetworkTunnelFrom.asLong());
      }

      if (this.pylonNetworkTunnelTo != null) {
         compound.putLong("PylonNetworkTunnelTo", this.pylonNetworkTunnelTo.asLong());
      }

      if (this.pylonNetworkTunnelBeamKey != null && !this.pylonNetworkTunnelBeamKey.isEmpty()) {
         compound.putString("PylonNetworkTunnelBeamKey", this.pylonNetworkTunnelBeamKey);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.pylonNetworkTunnelDuty = compound.getBoolean("PylonNetworkTunnelDuty");
      this.pylonNetworkTunnelFrom = compound.contains("PylonNetworkTunnelFrom") ? BlockPos.of(compound.getLong("PylonNetworkTunnelFrom")) : null;
      this.pylonNetworkTunnelTo = compound.contains("PylonNetworkTunnelTo") ? BlockPos.of(compound.getLong("PylonNetworkTunnelTo")) : null;
      this.pylonNetworkTunnelBeamKey = compound.contains("PylonNetworkTunnelBeamKey") ? compound.getString("PylonNetworkTunnelBeamKey") : "";
      if (!this.hasPylonNetworkTunnelDuty()) {
         this.clearPylonNetworkTunnelDuty();
      }
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
      if (!this.level().isClientSide && this.hasPylonNetworkTunnelDuty()) {
         this.setTarget(null);
         this.setLastHurtByMob(null);
         this.setAggressive(false);
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 30.0);
      builder = builder.add(Attributes.ARMOR, 2.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 5.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.5);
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
}
