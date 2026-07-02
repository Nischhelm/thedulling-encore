package net.mcreator.thedulling.entity;

import java.util.List;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.DullChurchSolidBoundingBoxConditionProcedure;
import net.mcreator.thedulling.procedures.ProphetChantProcedure;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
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

public class ProphetEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ProphetEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ProphetEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ProphetEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int NORMAL_MINION_MAX_ALIVE = 4;
   private static final int ENRAGED_MINION_MAX_ALIVE = 7;
   private static final int MINION_COOLDOWN_TICKS = 180;
   private static final int MINION_RADIUS = 5;
   private static final String MINION_TAG = "thedulling_prophet_minion";
   private static final String MINION_OWNER_KEY = "thedulling_prophet_owner";
   private static final TagKey<EntityType<?>> DULL_TYPES = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("minecraft", "dull"));
   private int minionCooldown = 0;
   private static final int CAST_DURATION_TICKS = 80;
   private static final int NORMAL_COOLDOWN_MIN_TICKS = 50;
   private static final int NORMAL_COOLDOWN_MAX_TICKS = 70;
   private static final int ENRAGED_COOLDOWN_MIN_TICKS = 30;
   private static final int ENRAGED_COOLDOWN_MAX_TICKS = 45;
   private int castTicksLeft = 0;
   private int attackCooldown = 0;
   String prevAnim = "empty";

   public ProphetEntity(SpawnEntity packet, Level world) {
      this((EntityType<ProphetEntity>)ThedullingModEntities.PROPHET.get(), world);
   }

   public ProphetEntity(EntityType<ProphetEntity> type, Level world) {
      super(type, world);
      this.xpReward = 300;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "prophet1");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean canCollideWith(Entity entity) {
      return true;
   }

   public boolean canBeCollidedWith() {
      return DullChurchSolidBoundingBoxConditionProcedure.execute();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.targetSelector
         .addGoal(
            3,
            new NearestAttackableTargetGoal(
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
                     if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
                        return false;
                     }

                     return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                        : true;
                  }
               }
            )
         );
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dull_growl_guttural"));
   }

   public SoundEvent getHurtSound(DamageSource damageSource) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.DROWN)) {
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
      compound.putInt("ProphetMinionCooldown", this.minionCooldown);
      compound.putInt("ProphetCastTicksLeft", this.castTicksLeft);
      compound.putInt("ProphetAttackCooldown", this.attackCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.minionCooldown = compound.getInt("ProphetMinionCooldown");
      this.castTicksLeft = compound.getInt("ProphetCastTicksLeft");
      this.attackCooldown = compound.getInt("ProphetAttackCooldown");
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            this.tickMinionSummoning(target);
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.castTicksLeft > 0) {
               this.spawnCastingParticles();
               this.castTicksLeft--;
               if (this.castTicksLeft == 0) {
                  this.spawnArcaneEnergy(target);
                  this.attackCooldown = this.rollAttackCooldownTicks();
               }
            } else if (this.attackCooldown > 0) {
               if (EnragementManager.isEnraged(this) && this.attackCooldown > this.currentAttackCooldownMaxTicks()) {
                  this.attackCooldown = this.currentAttackCooldownMaxTicks();
               }

               this.attackCooldown--;
            } else {
               ProphetChantProcedure.execute(this);
               SoundEvent spawnSfx = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling", "prophetspawn"));
               if (spawnSfx != null) {
                  this.level().playSound(null, this.blockPosition(), spawnSfx, SoundSource.HOSTILE, 2.0F, 1.0F);
               }

               this.castTicksLeft = 80;
            }
         } else {
            this.castTicksLeft = 0;
            this.attackCooldown = 0;
         }
      }
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.0)
         .add(Attributes.MAX_HEALTH, 100.0)
         .add(Attributes.ARMOR, 10.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 24.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private int currentMinionMaxAlive() {
      return EnragementManager.isEnraged(this) ? 7 : 4;
   }

   private int currentAttackCooldownMinTicks() {
      return EnragementManager.isEnraged(this) ? 30 : 50;
   }

   private int currentAttackCooldownMaxTicks() {
      return EnragementManager.isEnraged(this) ? 45 : 70;
   }

   private void spawnCastingParticles() {
      if (this.level() instanceof ServerLevel serverLevel) {
         double var8 = this.getX();
         double y = this.getY() + (double)this.getBbHeight() + 0.35;
         double z = this.getZ();
         if (this.random.nextInt(3) == 0) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, var8, y, z, 1, 0.5, 0.5, 0.5, 0.0);
         }
      }
   }

   private void spawnArcaneEnergy(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (!this.level().isClientSide) {
            double sx = this.getX();
            double sy = this.getY() + (double)this.getBbHeight() + 0.35;
            double sz = this.getZ();
            this.level().playSound(null, sx, sy, sz, SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 2.0F, 0.6F);
            Vec3 aimAt = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            Vec3 dir = aimAt.subtract(new Vec3(sx, sy, sz)).normalize();
            ArcaneEnergyEntity projectile = new ArcaneEnergyEntity(
               (EntityType<? extends ArcaneEnergyEntity>)ThedullingModEntities.ARCANE_ENERGY.get(), this.level()
            );
            projectile.moveTo(sx, sy, sz, this.getYRot(), this.getXRot());
            projectile.initFromShooter(this, target, dir.scale(0.18));
            this.level().addFreshEntity(projectile);
         }
      }
   }

   private int rollAttackCooldownTicks() {
      int min = this.currentAttackCooldownMinTicks();
      int max = this.currentAttackCooldownMaxTicks();
      return min + this.random.nextInt(Math.max(1, max - min + 1));
   }

   private void tickMinionSummoning(LivingEntity combatTarget) {
      if (this.level() instanceof ServerLevel serverLevel) {
         if (this.minionCooldown > 0) {
            this.minionCooldown--;
         } else {
            int alive = this.countAliveMinions(serverLevel);
            if (alive >= this.currentMinionMaxAlive()) {
               this.minionCooldown = 180;
            } else {
               this.summonOneMinion(serverLevel, combatTarget);
               this.minionCooldown = 180;
            }
         }
      }
   }

   private int countAliveMinions(ServerLevel serverLevel) {
      AABB box = this.getBoundingBox().inflate(32.0);
      List<LivingEntity> list = serverLevel.getEntitiesOfClass(
         LivingEntity.class,
         box,
         entity -> {
            if (!entity.isAlive()) {
               return false;
            } else if (!entity.getType().is(DULL_TYPES)) {
               return false;
            } else if (!entity.getTags().contains("thedulling_prophet_minion")) {
               return false;
            } else {
               return !entity.getPersistentData().hasUUID("thedulling_prophet_owner")
                  ? false
                  : this.getUUID().equals(entity.getPersistentData().getUUID("thedulling_prophet_owner"));
            }
         }
      );
      return list.size();
   }

   private boolean summonOneMinion(ServerLevel serverLevel, LivingEntity combatTarget) {
      BlockPos spawnPos = this.findStandablePos(serverLevel, this.blockPosition(), 5);
      if (spawnPos == null) {
         return false;
      } else {
         Mob minion = this.pickMinionType(serverLevel);
         if (minion == null) {
            return false;
         } else {
            minion.moveTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5, this.random.nextFloat() * 360.0F, 0.0F);
            minion.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(spawnPos), MobSpawnType.MOB_SUMMONED, null, null);
            minion.addTag("thedulling_prophet_minion");
            minion.getPersistentData().putUUID("thedulling_prophet_owner", this.getUUID());
            minion.setTarget(combatTarget);
            minion.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 0, false, true, true));
            boolean added = serverLevel.addFreshEntity(minion);
            if (!added) {
               return false;
            } else {
               if (EnragementManager.isEnraged(this)) {
                  EnragementManager.start(minion);
               }

               serverLevel.playSound(
                  null,
                  (double)spawnPos.getX() + 0.5,
                  (double)spawnPos.getY() + 0.5,
                  (double)spawnPos.getZ() + 0.5,
                  SoundEvents.ENDERMAN_TELEPORT,
                  SoundSource.HOSTILE,
                  10.0F,
                  0.5F
               );
               serverLevel.sendParticles(
                  ParticleTypes.BUBBLE, minion.getX(), minion.getY() + (double)minion.getBbHeight() * 0.5, minion.getZ(), 18, 0.35, 0.5, 0.35, 0.02
               );
               return true;
            }
         }
      }
   }

   private Mob pickMinionType(ServerLevel serverLevel) {
      int roll = this.random.nextInt(3);
      if (roll == 0) {
         return (Mob)((EntityType)ThedullingModEntities.APOSTLE.get()).create(serverLevel);
      } else {
         return roll == 1
            ? (Mob)((EntityType)ThedullingModEntities.SHAMBLER.get()).create(serverLevel)
            : (Mob)((EntityType)ThedullingModEntities.WATCHFUL_SHAMBLER.get()).create(serverLevel);
      }
   }

   private BlockPos findStandablePos(ServerLevel serverLevel, BlockPos center, int radius) {
      for (int i = 0; i < 25; i++) {
         int dx = Mth.nextInt(this.random, -radius, radius);
         int dz = Mth.nextInt(this.random, -radius, radius);
         if (dx * dx + dz * dz <= radius * radius) {
            int x = center.getX() + dx;
            int z = center.getZ() + dz;
            int baseY = center.getY();

            for (int dy = 2; dy >= -6; dy--) {
               BlockPos pos = new BlockPos(x, baseY + dy, z);
               if (this.isStandable(serverLevel, pos)) {
                  return pos;
               }
            }
         }
      }

      return null;
   }

   private boolean isStandable(ServerLevel serverLevel, BlockPos pos) {
      BlockPos below = pos.below();
      BlockState state = serverLevel.getBlockState(pos);
      BlockState above = serverLevel.getBlockState(pos.above());
      BlockState floor = serverLevel.getBlockState(below);
      if (!floor.isFaceSturdy(serverLevel, below, Direction.UP)) {
         return false;
      } else {
         return !state.getCollisionShape(serverLevel, pos).isEmpty() ? false : above.getCollisionShape(serverLevel, pos.above()).isEmpty();
      }
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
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
