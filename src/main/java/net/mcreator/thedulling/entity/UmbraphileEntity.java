package net.mcreator.thedulling.entity;

import java.util.List;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.UmbraphileBossLogic;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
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
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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

public class UmbraphileEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(UmbraphileEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(UmbraphileEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(UmbraphileEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private int blackHoleCooldown = 0;
   private int teleportCooldown = 0;
   private int blackHoleTelegraphTicks = 0;
   private int lastTelegraphTicks = 0;
   private boolean spawnedHoleThisTelegraph = false;
   private int spawnedHoleId = -1;
   private boolean blackHoleSpawnedThisCast = false;
   private int activeBlackHoleId = -1;
   String prevAnim = "empty";

   public boolean isBlackHoleSpawnedThisCast() {
      return this.blackHoleSpawnedThisCast;
   }

   public void setBlackHoleSpawnedThisCast(boolean v) {
      this.blackHoleSpawnedThisCast = v;
   }

   public int getActiveBlackHoleId() {
      return this.activeBlackHoleId;
   }

   public void setActiveBlackHoleId(int id) {
      this.activeBlackHoleId = id;
   }

   public void resetBlackHoleCastState() {
      this.blackHoleSpawnedThisCast = false;
      this.activeBlackHoleId = -1;
   }

   public void resetTelegraphSpawnState() {
      this.spawnedHoleThisTelegraph = false;
      this.spawnedHoleId = -1;
   }

   public int getBlackHoleCooldown() {
      return this.blackHoleCooldown;
   }

   public void setBlackHoleCooldown(int v) {
      this.blackHoleCooldown = v;
   }

   public int getTeleportCooldown() {
      return this.teleportCooldown;
   }

   public void setTeleportCooldown(int v) {
      this.teleportCooldown = v;
   }

   public int getBlackHoleTelegraphTicks() {
      return this.blackHoleTelegraphTicks;
   }

   public void setBlackHoleTelegraphTicks(int v) {
      this.blackHoleTelegraphTicks = v;
   }

   public UmbraphileEntity(SpawnEntity packet, Level world) {
      this((EntityType<UmbraphileEntity>)ThedullingModEntities.UMBRAPHILE.get(), world);
   }

   public UmbraphileEntity(EntityType<UmbraphileEntity> type, Level world) {
      super(type, world);
      this.xpReward = 450;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "umbraphile2");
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
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true) {
         protected double getAttackReachSqr(LivingEntity entity) {
            double reach = 5.5;
            return reach * reach;
         }

         protected int getAttackInterval() {
            return this.adjustedTickDelay(20);
         }
      });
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

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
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
      } else if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud) {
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

   public boolean doHurtTarget(Entity rawTarget) {
      if (this.level().isClientSide) {
         return false;
      } else if (this.level() instanceof ServerLevel serverLevel) {
         LivingEntity primaryTarget = rawTarget instanceof LivingEntity le ? le : this.getTarget();
         if (primaryTarget != null && primaryTarget.isAlive()) {
            this.swing(InteractionHand.MAIN_HAND);
            double centerX = primaryTarget.getX();
            double centerZ = primaryTarget.getZ();
            double centerY = primaryTarget.getY();
            double halfSize = 2.5;
            AABB slamBox = new AABB(centerX - halfSize, centerY - 1.0, centerZ - halfSize, centerX + halfSize, centerY + 2.0, centerZ + halfSize);
            BlockPos baseCenter = BlockPos.containing(centerX, primaryTarget.getY() - 1.0, centerZ);

            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  BlockPos pos = baseCenter.offset(dx, 0, dz);
                  BlockState state = serverLevel.getBlockState(pos);
                  if (!state.isAir()) {
                     serverLevel.levelEvent(2001, pos, Block.getId(state));
                  }
               }
            }

            serverLevel.playSound(
               null, centerX, centerY, centerZ, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 0.8F + this.random.nextFloat() * 0.4F
            );
            List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, slamBox, e -> e.isAlive() && e != this && this.canAttack(e));
            if (!victims.isEmpty()) {
               if (this.random.nextBoolean()) {
                  LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(serverLevel);
                  if (bolt != null) {
                     bolt.moveTo(centerX, centerY, centerZ);
                     serverLevel.addFreshEntity(bolt);
                  }
               }

               float damage = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE);

               for (LivingEntity target : victims) {
                  if (!target.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                     || !(target.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0)) {
                     boolean hurt = target.hurt(this.damageSources().mobAttack(this), damage);
                     if (hurt) {
                        this.doEnchantDamageEffects(this, target);
                        this.setLastHurtMob(target);
                        target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 200, 0));
                     }
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("BlackHoleCooldown", this.blackHoleCooldown);
      compound.putInt("TeleportCooldown", this.teleportCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("BlackHoleCooldown")) {
         this.blackHoleCooldown = compound.getInt("BlackHoleCooldown");
      }

      if (compound.contains("TeleportCooldown")) {
         this.teleportCooldown = compound.getInt("TeleportCooldown");
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public void customServerAiStep() {
      super.customServerAiStep();
      if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
         UmbraphileBossLogic.tick(this, serverLevel);
         int now = this.getBlackHoleTelegraphTicks();
         if (now > 0 && this.lastTelegraphTicks <= 0) {
            this.triggerAnim("procedure", "judgement");
         }

         this.lastTelegraphTicks = now;
      }
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 350.0);
      builder = builder.add(Attributes.ARMOR, 12.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 12.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 5.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.getBlackHoleTelegraphTicks() > 0) {
         return PlayState.STOP;
      } else if (this.getProcedureAnim().equals("empty")) {
         if (this.isAggressive() && event.isMoving()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("run"));
         } else {
            return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
               ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         }
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      if (this.getBlackHoleTelegraphTicks() > 0) {
         return PlayState.STOP;
      } else if (!this.getProcedureAnim().equals("empty")) {
         return PlayState.STOP;
      } else {
         double d1 = this.getX() - this.xOld;
         double d0 = this.getZ() - this.zOld;
         float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
         if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
            this.swinging = true;
            this.lastSwing = this.level().getGameTime();
         }

         if (this.swinging && this.lastSwing + 7L <= this.level().getGameTime()) {
            this.swinging = false;
         }

         if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
            event.getController().forceAnimationReset();
            return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
         } else {
            return PlayState.CONTINUE;
         }
      }
   }

   private PlayState procedurePredicate(AnimationState event) {
      String proc = this.getProcedureAnim();
      if (proc.equals("empty")) {
         this.prevAnim = "empty";
         return PlayState.STOP;
      } else {
         if (!proc.equals(this.prevAnim) || event.getController().getAnimationState() == State.STOPPED) {
            event.getController().forceAnimationReset();
            event.getController().setAnimation(RawAnimation.begin().thenPlay(proc));
         }

         this.prevAnim = proc;
         return PlayState.CONTINUE;
      }
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   private String getProcedureAnim() {
      String a = this.getSyncedAnimation();
      return a != null && !"undefined".equals(a) && !"empty".equals(a) ? a : "empty";
   }

   private void playProcedureAnim(String anim) {
      this.setAnimation(anim);
      this.swinging = false;
      this.lastSwing = 0L;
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
      AnimationController<UmbraphileEntity> proc = new AnimationController(this, "procedure", 0, state -> PlayState.CONTINUE);
      proc.triggerableAnim("judgement", RawAnimation.begin().thenPlay("judgement"));
      data.add(new AnimationController[]{proc});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
