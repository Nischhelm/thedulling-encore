package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.EnchantedLivingHandler;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.HealingPylonNetworkManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.event.CatalyzerForcedXpDropEvents;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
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
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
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

public class CatalyzerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(CatalyzerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(CatalyzerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(CatalyzerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final String TAG_ENCHANTED = "thedulling_enchanted";
   private static final String NBT_STORED_XP = "thedulling_catalyzer_xp";
   private static final String NBT_ENCHANT_CD = "thedulling_catalyzer_enchant_cd";
   private static final int MAGNET_RANGE = 16;
   private static final int PICKUP_RANGE = 1;
   private static final int NORMAL_ENCHANT_RANGE = 8;
   private static final int ENRAGED_ENCHANT_RANGE = 14;
   private static final int NORMAL_ENCHANT_COST_XP = 35;
   private static final int ENRAGED_ENCHANT_COST_XP = 20;
   private static final int ENCHANT_COOLDOWN_TICKS = 40;
   private static final int ENCHANTED_PYLON_SEARCH_MIN_TICKS = 100;
   private static final int ENCHANTED_PYLON_SEARCH_RANDOM_TICKS = 100;
   private static final double ENCHANTED_PYLON_SEARCH_RADIUS = 32.0;
   private static final double ENCHANTED_PYLON_WITHDRAW_DISTANCE = 3.0;
   private static final int ENCHANTED_PYLON_WITHDRAW_AMOUNT = 60;
   private static final double RANGED_MIN_DISTANCE = 4.0;
   private static final double RANGED_MAX_DISTANCE = 6.0;
   private static final double RANGED_ATTACK_DISTANCE = 14.0;
   private static final int NORMAL_RANGED_MIN_COOLDOWN_TICKS = 60;
   private static final int NORMAL_RANGED_MAX_COOLDOWN_TICKS = 80;
   private static final int ENRAGED_RANGED_MIN_COOLDOWN_TICKS = 35;
   private static final int ENRAGED_RANGED_MAX_COOLDOWN_TICKS = 50;
   private static final float NEBULA_SPEED = 0.45F;
   private static final float NEBULA_INACCURACY = 1.0F;
   private static final float NEBULA_SIZE = 0.75F;
   private static final int NEBULA_PURPLE_R = 150;
   private static final int NEBULA_PURPLE_G = 45;
   private static final int NEBULA_PURPLE_B = 255;
   private static final int CATALYZING_CURSE_DURATION_TICKS = 600;
   private static final int CATALYZING_CURSE_REFRESH_BELOW_TICKS = 560;
   private int enchantedPylonSearchCooldown = 100;
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "stony"));
   String prevAnim = "empty";

   public CatalyzerEntity(SpawnEntity packet, Level world) {
      this((EntityType<CatalyzerEntity>)ThedullingModEntities.CATALYZER.get(), world);
   }

   public CatalyzerEntity(EntityType<CatalyzerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 85;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   private int getStoredXp() {
      return this.getPersistentData().getInt("thedulling_catalyzer_xp");
   }

   private void setStoredXp(int value) {
      this.getPersistentData().putInt("thedulling_catalyzer_xp", Math.max(0, value));
   }

   private int getEnchantCooldown() {
      return this.getPersistentData().getInt("thedulling_catalyzer_enchant_cd");
   }

   private void setEnchantCooldown(int ticks) {
      this.getPersistentData().putInt("thedulling_catalyzer_enchant_cd", Math.max(0, ticks));
   }

   private int currentEnchantCostXp() {
      return EnragementManager.isEnraged(this) ? 20 : 35;
   }

   private int currentEnchantRange() {
      return EnragementManager.isEnraged(this) ? 14 : 8;
   }

   private int currentRangedMinCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 35 : 60;
   }

   private int currentRangedMaxCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 50 : 80;
   }

   private int rollRangedAttackCooldown() {
      int min = this.currentRangedMinCooldownTicks();
      int max = this.currentRangedMaxCooldownTicks();
      return min + this.getRandom().nextInt(Math.max(1, max - min + 1));
   }

   private static boolean isEnchantedEntity(LivingEntity entity) {
      return EnchantedLivingHandler.isEnchanted(entity);
   }

   private boolean isValidEnchantTarget(LivingEntity entity) {
      if (entity == null || !entity.isAlive()) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (!entity.getType().is(DULL_ENTITY_TAG)) {
         return false;
      } else if (entity instanceof CatalyzerEntity) {
         return false;
      } else if (isEnchantedEntity(entity)) {
         return false;
      } else {
         int range = this.currentEnchantRange();
         return !(entity.distanceToSqr(this) > (double)range * (double)range);
      }
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "catalyzer1");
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
      this.goalSelector.addGoal(1, new CatalyzerEntity.CatalyzerNebulaRangedGoal(this, 1.0));
      this.goalSelector.addGoal(2, new CatalyzerEntity.CatalyzerWithdrawXpFromPylonGoal());
      this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8));
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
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
      this.targetSelector
         .addGoal(
            3,
            new HurtByTargetGoal(this) {
               private boolean isDullAlly(LivingEntity entity) {
                  if (entity == null) {
                     return false;
                  } else {
                     if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
                        return true;
                     }

                     return entity.getAttributes() != null
                           && ThedullingModAttributes.DULL != null
                           && ThedullingModAttributes.DULL.get() != null
                           && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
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

   public SoundEvent getHurtSound(DamageSource damageSource) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FALL)) {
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
      compound.putInt("thedulling_catalyzer_xp", this.getStoredXp());
      compound.putInt("thedulling_catalyzer_enchant_cd", this.getEnchantCooldown());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("thedulling_catalyzer_xp")) {
         this.setStoredXp(compound.getInt("thedulling_catalyzer_xp"));
      }

      if (compound.contains("thedulling_catalyzer_enchant_cd")) {
         this.setEnchantCooldown(compound.getInt("thedulling_catalyzer_enchant_cd"));
      }
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         if (this.isAlive()) {
            ServerLevel serverLevel = (ServerLevel)this.level();
            LivingEntity currentTarget = this.getTarget();
            if (currentTarget != null && currentTarget.isAlive()) {
               CatalyzerForcedXpDropEvents.markTargetForForcedXpDrop(currentTarget);
               this.loopCatalyzingCurseOnTarget(currentTarget);
            }

            int cooldown = this.getEnchantCooldown();
            if (cooldown > 0) {
               this.setEnchantCooldown(cooldown - 1);
            }

            this.tickXpMagnet(serverLevel);
            this.tryEnchantBestAlly(serverLevel);
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.CATALYZER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 30.0);
      builder = builder.add(Attributes.ARMOR, 9.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 4.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.5);
   }

   private void tickXpMagnet(ServerLevel serverLevel) {
      if (!HealingPylonNetworkManager.isInsideVacuumPylonCollectionRange(serverLevel, this)) {
         AABB box = this.getBoundingBox().inflate(16.0);
         List<ExperienceOrb> orbs = serverLevel.getEntitiesOfClass(ExperienceOrb.class, box, orbx -> orbx != null && orbx.isAlive());
         if (!orbs.isEmpty()) {
            Vec3 myPos = this.position().add(0.0, (double)this.getBbHeight() * 0.6, 0.0);
            double pickupRangeSqr = 1.0;

            for (ExperienceOrb orb : orbs) {
               if (!orb.isRemoved()) {
                  double distanceSqr = orb.distanceToSqr(this);
                  if (distanceSqr <= pickupRangeSqr) {
                     int value = orb.getValue();
                     this.setStoredXp(this.getStoredXp() + Math.max(0, value));
                     orb.discard();
                  } else {
                     Vec3 orbPos = orb.position().add(0.0, 0.1, 0.0);
                     Vec3 direction = myPos.subtract(orbPos);
                     double length = direction.length();
                     if (!(length < 1.0E-4)) {
                        Vec3 accel = direction.scale(0.07 / length);
                        Vec3 velocity = orb.getDeltaMovement().add(accel);
                        double max = 0.45;
                        if (velocity.lengthSqr() > max * max) {
                           velocity = velocity.normalize().scale(max);
                        }

                        orb.setDeltaMovement(velocity);
                        orb.hasImpulse = true;
                     }
                  }
               }
            }
         }
      }
   }

   private void tryEnchantBestAlly(ServerLevel serverLevel) {
      if (this.getEnchantCooldown() <= 0) {
         int cost = this.currentEnchantCostXp();
         int stored = this.getStoredXp();
         if (stored >= cost) {
            int range = this.currentEnchantRange();
            AABB box = this.getBoundingBox().inflate((double)range);
            List<LivingEntity> allies = serverLevel.getEntitiesOfClass(LivingEntity.class, box, this::isValidEnchantTarget);
            if (!allies.isEmpty()) {
               LivingEntity best = null;
               float bestMaxHp = -1.0F;

               for (LivingEntity entity : allies) {
                  float maxHealth = entity.getMaxHealth();
                  if (maxHealth > bestMaxHp) {
                     bestMaxHp = maxHealth;
                     best = entity;
                  }
               }

               if (best != null) {
                  this.setStoredXp(stored - cost);
                  this.setEnchantCooldown(40);
                  spawnEnchantBeam(serverLevel, this, best);
                  serverLevel.playSound(
                     null,
                     best.getX(),
                     best.getY(),
                     best.getZ(),
                     SoundEvents.PLAYER_LEVELUP,
                     SoundSource.HOSTILE,
                     1.0F,
                     0.8F + serverLevel.getRandom().nextFloat() * 0.3F
                  );
                  EnchantedLivingHandler.setEnchanted(best, true);
               }
            }
         }
      }
   }

   private void loopCatalyzingCurseOnTarget(LivingEntity target) {
      if (target != null && target.isAlive()) {
         MobEffectInstance existing = target.getEffect((MobEffect)ThedullingModMobEffects.CATALYZING_CURSE.get());
         if (existing == null || existing.getDuration() <= 560) {
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.CATALYZING_CURSE.get(), 600, 0, false, false, false), this);
         }
      }
   }

   private void shootPurpleNebulaCharge(ServerLevel serverLevel, LivingEntity target) {
      if (target != null && target.isAlive()) {
         Vec3 from = this.getEyePosition().add(this.getViewVector(1.0F).scale(0.35));
         Vec3 to = target.getEyePosition().subtract(0.0, 0.05, 0.0);
         NebulaChargeEntity.shootAt(serverLevel, this, from, to, 0.45F, 0.75F, 150, 45, 255);
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew"));
         if (sound != null) {
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, 1.0F, 0.6F + this.getRandom().nextFloat() * 0.1F);
         }

         this.swing(InteractionHand.MAIN_HAND);
         this.spawnRippleBurst(serverLevel);
      }
   }

   private void spawnRippleBurst(ServerLevel serverLevel) {
      SimpleParticleType ripple = null;

      try {
         ripple = (SimpleParticleType)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "ripple"));
      } catch (Exception var4) {
      }

      if (ripple != null) {
         serverLevel.sendParticles(ripple, this.getX(), this.getY() + (double)this.getBbHeight() * 0.65, this.getZ(), 18, 0.35, 0.3, 0.35, 0.035);
      }
   }

   private static void spawnEnchantBeam(ServerLevel serverLevel, LivingEntity from, LivingEntity to) {
      RandomSource random = serverLevel.getRandom();
      Vec3 a = from.position().add(0.0, (double)from.getBbHeight() * 0.65, 0.0);
      Vec3 b = to.position().add(0.0, (double)to.getBbHeight() * 0.65, 0.0);
      Vec3 ab = b.subtract(a);
      int points = 10 + random.nextInt(7);

      for (int i = 0; i < points; i++) {
         double t = (double)(i + 1) / (double)(points + 1);
         Vec3 point = a.add(ab.scale(t));
         double jx = (random.nextDouble() - 0.5) * 0.15;
         double jy = (random.nextDouble() - 0.5) * 0.15;
         double jz = (random.nextDouble() - 0.5) * 0.15;
         serverLevel.sendParticles(ParticleTypes.ENCHANT, point.x + jx, point.y + jy, point.z + jz, 1, 0.0, 0.0, 0.0, 0.0);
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
      double dx = this.getX() - this.xOld;
      double dz = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(dx * dx + dz * dz);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 5L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 10, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 10, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 10, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static final class CatalyzerNebulaRangedGoal extends Goal {
      private final CatalyzerEntity mob;
      private final double speedModifier;
      private int attackCooldown = 40;
      private int strafeCooldown = 0;
      private int strafeDirection = 1;

      private CatalyzerNebulaRangedGoal(CatalyzerEntity mob, double speedModifier) {
         this.mob = mob;
         this.speedModifier = speedModifier;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public void start() {
         this.attackCooldown = EnragementManager.isEnraged(this.mob) ? 10 + this.mob.getRandom().nextInt(16) : 20 + this.mob.getRandom().nextInt(30);
         this.strafeCooldown = 0;
         this.strafeDirection = this.mob.getRandom().nextBoolean() ? 1 : -1;
      }

      public void stop() {
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distSqr = this.mob.distanceToSqr(target);
            double minSqr = 16.0;
            double maxSqr = 36.0;
            Vec3 toTarget = target.position().subtract(this.mob.position());
            Vec3 flat = new Vec3(toTarget.x, 0.0, toTarget.z);
            if (flat.lengthSqr() < 1.0E-6) {
               flat = this.mob.getLookAngle();
               flat = new Vec3(flat.x, 0.0, flat.z);
            }

            if (flat.lengthSqr() < 1.0E-6) {
               flat = new Vec3(0.0, 0.0, 1.0);
            }

            flat = flat.normalize();
            Vec3 destination;
            if (distSqr > maxSqr) {
               destination = target.position().subtract(flat.scale(5.5));
            } else if (distSqr < minSqr) {
               destination = this.mob.position().subtract(flat.scale(3.0));
            } else {
               if (this.strafeCooldown-- <= 0) {
                  this.strafeCooldown = 25 + this.mob.getRandom().nextInt(25);
                  if (this.mob.getRandom().nextBoolean()) {
                     this.strafeDirection *= -1;
                  }
               }

               Vec3 side = new Vec3(-flat.z, 0.0, flat.x).scale((double)this.strafeDirection * 1.6);
               destination = this.mob.position().add(side);
            }

            this.mob.getNavigation().moveTo(destination.x, destination.y, destination.z, this.speedModifier);
            if (this.attackCooldown > 0) {
               this.attackCooldown--;
               if (EnragementManager.isEnraged(this.mob) && this.attackCooldown > this.mob.currentRangedMaxCooldownTicks()) {
                  this.attackCooldown = this.mob.currentRangedMaxCooldownTicks();
               }
            }

            if (this.attackCooldown <= 0 && distSqr <= 196.0 && this.mob.hasLineOfSight(target) && this.mob.level() instanceof ServerLevel serverLevel) {
               this.mob.shootPurpleNebulaCharge(serverLevel, target);
               this.attackCooldown = this.mob.rollRangedAttackCooldown();
            }
         }
      }
   }

   private final class CatalyzerWithdrawXpFromPylonGoal extends Goal {
      private HealingPylonEntity targetPylon;

      private CatalyzerWithdrawXpFromPylonGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (CatalyzerEntity.this.level() instanceof ServerLevel serverLevel) {
            if (CatalyzerEntity.this.getTarget() != null) {
               return false;
            } else {
               int cost = CatalyzerEntity.this.currentEnchantCostXp();
               if (CatalyzerEntity.this.getStoredXp() >= cost * 3) {
                  return false;
               } else if (CatalyzerEntity.this.enchantedPylonSearchCooldown > 0) {
                  CatalyzerEntity.this.enchantedPylonSearchCooldown--;
                  return false;
               } else {
                  CatalyzerEntity.this.enchantedPylonSearchCooldown = 100 + CatalyzerEntity.this.getRandom().nextInt(100);
                  this.targetPylon = HealingPylonNetworkManager.findNearestEnchantedPylonWithStoredXp(serverLevel, CatalyzerEntity.this, 32.0);
                  return this.targetPylon != null;
               }
            }
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         return this.targetPylon != null
            && this.targetPylon.isAlive()
            && !this.targetPylon.isRemoved()
            && this.targetPylon.getPylonType() == HealingPylonNetworkManager.PylonType.ENCHANTED
            && this.targetPylon.getStoredExperience() > 0
            && CatalyzerEntity.this.getTarget() == null
            && CatalyzerEntity.this.distanceToSqr(this.targetPylon) <= 1024.0;
      }

      public void stop() {
         this.targetPylon = null;
         CatalyzerEntity.this.getNavigation().stop();
      }

      public void tick() {
         if (this.targetPylon != null) {
            CatalyzerEntity.this.getLookControl().setLookAt(this.targetPylon, 20.0F, 20.0F);
            double withdrawDistanceSqr = 9.0;
            if (CatalyzerEntity.this.distanceToSqr(this.targetPylon) > withdrawDistanceSqr) {
               CatalyzerEntity.this.getNavigation().moveTo(this.targetPylon, 1.0);
            } else {
               int cost = CatalyzerEntity.this.currentEnchantCostXp();
               int desired = Math.max(cost, cost * 3 - CatalyzerEntity.this.getStoredXp());
               int removed = this.targetPylon.subtractStoredExperience(Math.min(60, desired));
               if (removed > 0) {
                  CatalyzerEntity.this.setStoredXp(CatalyzerEntity.this.getStoredXp() + removed);
                  if (CatalyzerEntity.this.level() instanceof ServerLevel serverLevel) {
                     CatalyzerEntity.spawnEnchantBeam(serverLevel, this.targetPylon, CatalyzerEntity.this);
                     serverLevel.playSound(
                        null,
                        CatalyzerEntity.this.getX(),
                        CatalyzerEntity.this.getY(),
                        CatalyzerEntity.this.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP,
                        SoundSource.HOSTILE,
                        0.8F,
                        0.85F + CatalyzerEntity.this.getRandom().nextFloat() * 0.25F
                     );
                  }
               }

               this.stop();
            }
         }
      }
   }
}
