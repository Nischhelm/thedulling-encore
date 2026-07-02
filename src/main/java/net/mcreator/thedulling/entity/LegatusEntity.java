package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.List;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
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

public class LegatusEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(LegatusEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(LegatusEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(LegatusEntity.class, EntityDataSerializers.STRING);
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final double TETHER_RANGE = 16.0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int supportTetherCooldown = 20;
   private int enemyTetherCooldown = 20;
   String prevAnim = "empty";

   public LegatusEntity(SpawnEntity packet, Level world) {
      this((EntityType<LegatusEntity>)ThedullingModEntities.LEGATUS.get(), world);
   }

   public LegatusEntity(EntityType<LegatusEntity> type, Level world) {
      super(type, world);
      this.xpReward = 75;
      this.setNoAi(false);
      this.setMaxUpStep(0.0F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "legatus1");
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
      this.targetSelector
         .addGoal(
            1,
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
                  } else {
                     if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
                        return false;
                     }

                     if (entity.getType().is(DULL_TAG)) {
                        return false;
                     } else {
                        return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                           ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                           : true;
                     }
                  }
               }
            )
         );
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
   }

   public boolean isPushable() {
      return false;
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dull_growl_guttural"));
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
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("SupportTetherCooldown", this.supportTetherCooldown);
      compound.putInt("EnemyTetherCooldown", this.enemyTetherCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("SupportTetherCooldown")) {
         this.supportTetherCooldown = compound.getInt("SupportTetherCooldown");
      }

      if (compound.contains("EnemyTetherCooldown")) {
         this.enemyTetherCooldown = compound.getInt("EnemyTetherCooldown");
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         this.getNavigation().stop();
         Vec3 motion = this.getDeltaMovement();
         this.setDeltaMovement(0.0, motion.y, 0.0);
         this.tickTetherLogic();
      }
   }

   private void tickTetherLogic() {
      if (this.supportTetherCooldown > 0) {
         this.supportTetherCooldown--;
      }

      if (this.enemyTetherCooldown > 0) {
         this.enemyTetherCooldown--;
      }

      if (this.supportTetherCooldown <= 0 && this.tryFireSupportTether()) {
         this.supportTetherCooldown = this.nextTetherCooldown();
      }

      if (this.enemyTetherCooldown <= 0 && this.tryFireEnemyTether()) {
         this.enemyTetherCooldown = this.nextTetherCooldown();
      }
   }

   private int nextTetherCooldown() {
      return 30 + this.random.nextInt(21);
   }

   private boolean tryFireSupportTether() {
      LivingEntity veiled = this.findNearestVeiledTarget();
      if (veiled != null) {
         return this.fireTetherAt(veiled, true);
      } else if (this.countLatchedTethers(1) >= 3) {
         return false;
      } else {
         LivingEntity ally = this.findNearestAllyTarget();
         return ally != null ? this.fireTetherAt(ally, true) : false;
      }
   }

   private boolean tryFireEnemyTether() {
      if (this.hasAnyEnemyTether()) {
         return false;
      } else {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            if (target.distanceToSqr(this) > 256.0) {
               return false;
            } else if (this.isOtherLegatus(target)) {
               return false;
            } else if (this.isAllyTarget(target)) {
               return false;
            } else {
               return this.isVeiledTarget(target) ? false : this.fireTetherAt(target, false);
            }
         } else {
            return false;
         }
      }
   }

   private boolean fireTetherAt(LivingEntity target, boolean supportShot) {
      if (target == null || !target.isAlive()) {
         return false;
      } else if (this.isOtherLegatus(target)) {
         return false;
      } else if (this.hasTetherOn(target)) {
         return false;
      } else {
         LegatusTetherEntity tether = LegatusTetherEntity.create(this, target, supportShot);
         if (tether == null) {
            return false;
         } else {
            this.level().addFreshEntity(tether);
            this.swing(InteractionHand.MAIN_HAND);
            return true;
         }
      }
   }

   private List<LegatusTetherEntity> getOwnedTethers() {
      return this.level()
         .getEntitiesOfClass(LegatusTetherEntity.class, this.getBoundingBox().inflate(20.0), t -> t.isAlive() && t.isOwnedBy(this) && !t.isRetracting());
   }

   private int countLatchedTethers(int kind) {
      int count = 0;

      for (LegatusTetherEntity tether : this.getOwnedTethers()) {
         if (tether.isLatched() && tether.getLinkKind() == kind) {
            count++;
         }
      }

      return count;
   }

   private boolean hasAnyEnemyTether() {
      for (LegatusTetherEntity tether : this.getOwnedTethers()) {
         if (!tether.isSupportShot()) {
            return true;
         }
      }

      return false;
   }

   private boolean hasTetherOn(LivingEntity target) {
      if (target == null) {
         return false;
      } else {
         for (LegatusTetherEntity tether : this.getOwnedTethers()) {
            if (tether.referencesTarget(target)) {
               return true;
            }
         }

         return false;
      }
   }

   private LivingEntity findNearestVeiledTarget() {
      if (this.countLatchedTethers(2) >= 1) {
         return null;
      } else {
         List<LivingEntity> list = this.level()
            .getEntitiesOfClass(
               LivingEntity.class,
               this.getBoundingBox().inflate(16.0),
               e -> e != this && e.isAlive() && !this.isOtherLegatus(e) && this.isVeiledTarget(e) && !this.hasTetherOn(e)
            );
         list.sort(Comparator.comparingDouble(this::distanceToSqr));
         return list.isEmpty() ? null : list.get(0);
      }
   }

   private LivingEntity findNearestAllyTarget() {
      List<LivingEntity> list = this.level()
         .getEntitiesOfClass(
            LivingEntity.class,
            this.getBoundingBox().inflate(16.0),
            e -> e != this && e.isAlive() && !this.isOtherLegatus(e) && this.isAllyTarget(e) && !this.isVeiledTarget(e) && !this.hasTetherOn(e)
         );
      list.sort(Comparator.comparingDouble(this::distanceToSqr));
      return list.isEmpty() ? null : list.get(0);
   }

   private boolean isVeiledTarget(LivingEntity entity) {
      if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
         return true;
      }

      return false;
   }

   private boolean isAllyTarget(LivingEntity entity) {
      return entity != null && !this.isOtherLegatus(entity) && entity.getType().is(DULL_TAG);
   }

   private boolean isOtherLegatus(LivingEntity entity) {
      return entity instanceof LegatusEntity || entity.getType() == this.getType();
   }

   public void notifyPlayerSnappedTether() {
      this.enemyTetherCooldown = Math.max(this.enemyTetherCooldown, 100 + this.nextTetherCooldown());
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 75.0);
      builder = builder.add(Attributes.ARMOR, 16.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState attackingPredicate(AnimationState event) {
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 10L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 5, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
