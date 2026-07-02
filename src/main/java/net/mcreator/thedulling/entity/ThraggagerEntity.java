package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.VfxWaveManager;
import net.mcreator.thedulling.event.ThraggagerVillagerDefenseEvents;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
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

public class ThraggagerEntity extends PathfinderMob implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ThraggagerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ThraggagerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ThraggagerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Integer> ATTACK_ANIM_TICKS = SynchedEntityData.defineId(ThraggagerEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Boolean> FLIGHT_MODE = SynchedEntityData.defineId(ThraggagerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Integer> SONIC_STUN_TICKS = SynchedEntityData.defineId(ThraggagerEntity.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public transient boolean thraggFlightRotInitialized = false;
   public transient float thraggFlightRotX = 0.0F;
   public transient float thraggFlightRotY = 0.0F;
   public transient float thraggFlightRotZ = 0.0F;
   String prevAnim = "empty";

   public ThraggagerEntity(SpawnEntity packet, Level world) {
      this((EntityType<ThraggagerEntity>)ThedullingModEntities.THRAGGAGER.get(), world);
   }

   public ThraggagerEntity(EntityType<ThraggagerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 3000;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "thraggcleric");
      this.entityData.define(ATTACK_ANIM_TICKS, 0);
      this.entityData.define(FLIGHT_MODE, false);
      this.entityData.define(SONIC_STUN_TICKS, 0);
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
      this.goalSelector.addGoal(1, new ThraggagerEntity.ThraggagerFlightAttackGoal(this));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector
         .addGoal(
            5,
            new NearestAttackableTargetGoal(
               this,
               LivingEntity.class,
               10,
               true,
               false,
               entity -> entity != this && (entity instanceof Enemy || ThraggagerVillagerDefenseEvents.isMarkedVillagerThreat(entity))
            )
         );
      this.goalSelector.addGoal(6, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.villager.ambient"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.villager.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.villager.death"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (isKillCommandDamage(source)) {
         return super.hurt(source, amount);
      } else {
         if (isSonicShriekDamage(source)) {
            this.beginSonicStun();
         }

         if (isTemperatureDamage(source)) {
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
         } else if (source.is(DamageTypes.DRAGON_BREATH)) {
            return false;
         } else if (source.is(DamageTypes.WITHER)) {
            return false;
         } else if ("inWall".equals(source.getMsgId())) {
            return false;
         } else {
            return amount < 20.0F ? false : super.hurt(source, amount);
         }
      }
   }

   protected void actuallyHurt(DamageSource source, float amount) {
      if (!isKillCommandDamage(source) && amount > 2.0F) {
         amount = 2.0F;
      }

      super.actuallyHurt(source, amount);
   }

   private static boolean isKillCommandDamage(DamageSource source) {
      return source != null && "genericKill".equals(source.getMsgId());
   }

   private static boolean isSonicShriekDamage(DamageSource source) {
      return source != null && (source.is(DamageTypes.SONIC_BOOM) || "sonic_boom".equals(source.getMsgId()));
   }

   private static boolean isTemperatureDamage(DamageSource source) {
      return source != null
         && (
            source.is(DamageTypes.IN_FIRE)
               || source.is(DamageTypes.ON_FIRE)
               || source.is(DamageTypes.LAVA)
               || source.is(DamageTypes.HOT_FLOOR)
               || source.is(DamageTypes.FREEZE)
         );
   }

   public int getSonicStunTicks() {
      return (Integer)this.entityData.get(SONIC_STUN_TICKS);
   }

   public void setSonicStunTicks(int ticks) {
      this.entityData.set(SONIC_STUN_TICKS, Math.max(0, ticks));
   }

   public boolean isSonicStunned() {
      return this.getSonicStunTicks() > 0;
   }

   private void beginSonicStun() {
      this.setSonicStunTicks(200);
      this.setFlightMode(false);
      this.getNavigation().stop();
      this.setDeltaMovement(0.0, Math.min(this.getDeltaMovement().y, 0.0), 0.0);
      this.fallDistance = 0.0F;
   }

   public boolean canBeAffected(MobEffectInstance effectInstance) {
      if (effectInstance != null && effectInstance.getEffect() != null) {
         return effectInstance.getEffect().getCategory() != MobEffectCategory.BENEFICIAL ? false : super.canBeAffected(effectInstance);
      } else {
         return false;
      }
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public boolean canFreeze() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean ignoreExplosion() {
      return true;
   }

   public void knockback(double strength, double x, double z) {
   }

   public void push(double x, double y, double z) {
   }

   public void push(Entity entity) {
      if (entity != null && entity != this && entity.isPushable()) {
         double dx = entity.getX() - this.getX();
         double dz = entity.getZ() - this.getZ();
         double distSqr = dx * dx + dz * dz;
         if (!(distSqr < 1.0E-4)) {
            double strength = 0.12 / Math.sqrt(distSqr);
            entity.push(dx * strength, 0.0, dz * strength);
         }
      }
   }

   public void makeStuckInBlock(BlockState state, Vec3 motionMultiplier) {
      if (state == null || !state.is(Blocks.POWDER_SNOW)) {
         super.makeStuckInBlock(state, motionMultiplier);
      }
   }

   public void move(MoverType type, Vec3 movement) {
      if (type == MoverType.PISTON) {
         this.breakNearbyPistonForTryingToMoveMe();
      } else {
         super.move(type, movement);
      }
   }

   private void breakNearbyPistonForTryingToMoveMe() {
      if (this.level() instanceof ServerLevel serverLevel) {
         BlockPos var8 = this.blockPosition();
         byte radius = 3;
         boolean brokeAny = false;

         for (BlockPos pos : BlockPos.betweenClosed(var8.offset(-radius, -radius, -radius), var8.offset(radius, radius, radius))) {
            BlockState state = serverLevel.getBlockState(pos);
            if (isPistonPart(state)) {
               serverLevel.destroyBlock(pos, false);
               brokeAny = true;
            }
         }

         if (brokeAny) {
            serverLevel.playSound(
               null,
               this.getX(),
               this.getY(),
               this.getZ(),
               SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR,
               SoundSource.BLOCKS,
               1.2F,
               0.85F + this.getRandom().nextFloat() * 0.2F
            );
         }
      }
   }

   private static boolean isPistonPart(BlockState state) {
      return state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON) || state.is(Blocks.PISTON_HEAD) || state.is(Blocks.MOVING_PISTON);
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

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 100.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 32.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 10.0);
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

   public boolean isFlightMode() {
      return (Boolean)this.entityData.get(FLIGHT_MODE);
   }

   public void setFlightMode(boolean flying) {
      if (flying && this.isSonicStunned()) {
         flying = false;
      }

      boolean wasFlying = (Boolean)this.entityData.get(FLIGHT_MODE);
      this.entityData.set(FLIGHT_MODE, flying);
      this.setNoGravity(flying);
      if (!this.level().isClientSide && flying && !wasFlying && this.level() instanceof ServerLevel serverLevel) {
         Vec3 origin = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
         VfxWaveManager.startAirWave(serverLevel, origin, 11.0, 12);
         sendNearbyScreenShake(serverLevel, origin, 28.0, 8, 0.55F);
         serverLevel.explode(this, this.getX(), this.getY(0.35), this.getZ(), 3.0F, false, ExplosionInteraction.MOB);
         SoundEvent takeoff = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling", "takeoff"));
         if (takeoff != null) {
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), takeoff, SoundSource.HOSTILE, 2.0F, 0.9F + this.getRandom().nextFloat() * 0.2F);
         }
      }
   }

   public int getAttackAnimTicks() {
      return (Integer)this.entityData.get(ATTACK_ANIM_TICKS);
   }

   public void setAttackAnimTicks(int ticks) {
      this.entityData.set(ATTACK_ANIM_TICKS, Math.max(0, Math.min(ticks, 10)));
   }

   public void triggerMeleeAttackAnimation() {
      this.setAttackAnimTicks(10);
   }

   public void aiStep() {
      super.aiStep();
      this.setTicksFrozen(0);
      if (!this.level().isClientSide) {
         if (this.getAttackAnimTicks() > 0) {
            this.setAttackAnimTicks(this.getAttackAnimTicks() - 1);
         }

         if (this.getSonicStunTicks() > 0) {
            this.setSonicStunTicks(this.getSonicStunTicks() - 1);
            this.setFlightMode(false);
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, Math.min(this.getDeltaMovement().y, 0.0), 0.0);
            this.fallDistance = 0.0F;
         }

         if (this.tickCount % 20 == 0 && this.isAlive() && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.0F);
         }
      }
   }

   public boolean doHurtTarget(Entity entity) {
      if (this.isSonicStunned()) {
         return false;
      } else {
         float targetMaxHealth = 0.0F;
         boolean targetWasAlive = false;
         if (entity instanceof LivingEntity living) {
            targetMaxHealth = living.getMaxHealth();
            targetWasAlive = living.isAlive();
         }

         this.triggerMeleeAttackAnimation();
         this.swing(InteractionHand.MAIN_HAND);
         boolean hurt = super.doHurtTarget(entity);
         if (hurt && !this.level().isClientSide && targetWasAlive && targetMaxHealth > 100.0F && entity instanceof LivingEntity living && !living.isAlive()) {
            this.playFahhSound();
         }

         return hurt;
      }
   }

   private void playFahhSound() {
      if (this.level() instanceof ServerLevel serverLevel) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling", "fahh"));
         if (sound != null) {
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, 2.0F, 0.92F + this.getRandom().nextFloat() * 0.16F);
         }
      }
   }

   private static void destroyBlocksAlongFlightPath(ServerLevel level, Vec3 fromCenter, Vec3 toCenter, double radius, ThraggagerEntity mob) {
      Vec3 travel = toCenter.subtract(fromCenter);
      double distance = travel.length();
      int samples = Math.max(1, Mth.ceil(distance / 0.75));
      Set<Long> visited = new HashSet<>();

      for (int i = 0; i <= samples; i++) {
         double t = samples <= 0 ? 0.0 : (double)i / (double)samples;
         Vec3 center = fromCenter.add(travel.scale(t));
         destroyBlocksAroundFlightPoint(level, center, radius, visited);
      }

      destroyBlocksTouchingHitbox(level, mob.getBoundingBox().inflate(0.12), visited);
      destroyBlocksTouchingHitbox(level, mob.getBoundingBox().expandTowards(travel).inflate(0.18), visited);
   }

   private static void destroyBlocksAroundFlightPoint(ServerLevel level, Vec3 center, double radius, Set<Long> visited) {
      int minX = Mth.floor(center.x - radius);
      int maxX = Mth.floor(center.x + radius);
      int minY = Mth.floor(center.y - radius);
      int maxY = Mth.floor(center.y + radius);
      int minZ = Mth.floor(center.z - radius);
      int maxZ = Mth.floor(center.z + radius);
      double radiusSqr = radius * radius;

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               double dx = (double)x + 0.5 - center.x;
               double dy = (double)y + 0.5 - center.y;
               double dz = (double)z + 0.5 - center.z;
               if (!(dx * dx + dy * dy + dz * dz > radiusSqr)) {
                  long key = BlockPos.asLong(x, y, z);
                  if (visited.add(key)) {
                     tryBreakFlightBlock(level, new BlockPos(x, y, z));
                  }
               }
            }
         }
      }
   }

   private static void destroyBlocksTouchingHitbox(ServerLevel level, AABB box, Set<Long> visited) {
      int minX = Mth.floor(box.minX);
      int maxX = Mth.floor(box.maxX);
      int minY = Mth.floor(box.minY);
      int maxY = Mth.floor(box.maxY);
      int minZ = Mth.floor(box.minZ);
      int maxZ = Mth.floor(box.maxZ);

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               long key = BlockPos.asLong(x, y, z);
               if (visited.add(key)) {
                  tryBreakFlightBlock(level, new BlockPos(x, y, z));
               }
            }
         }
      }
   }

   private static boolean tryBreakFlightBlock(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      } else if (state.getDestroySpeed(level, pos) < 0.0F) {
         return false;
      } else if (!state.hasBlockEntity() && level.getBlockEntity(pos) == null) {
         level.setBlock(pos, Blocks.AIR.defaultBlockState(), 35);
         return true;
      } else {
         return false;
      }
   }

   private static void applyFlightImpactEffects(LivingEntity target) {
      applyMobEffect(target, "armor_crush", 600, 0);
      applyMobEffect(target, "bleeding", 600, 0);
      if (target instanceof Player player && player.isFallFlying()) {
         applyMobEffect(player, "grounded", 600, 0);
      }
   }

   private static void applyMobEffect(LivingEntity target, String effectName, int durationTicks, int amplifier) {
      MobEffect effect = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("thedulling", effectName));
      if (effect != null) {
         target.addEffect(new MobEffectInstance(effect, durationTicks, amplifier, false, false, false));
      }
   }

   private static void sendNearbyScreenShake(ServerLevel level, Vec3 origin, double radius, int ticks, float intensity) {
      if (DullingNetwork.CHANNEL != null) {
         double radiusSqr = radius * radius;

         for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(origin) <= radiusSqr) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(ticks, intensity));
            }
         }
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

   private static class ThraggagerFlightAttackGoal extends Goal {
      private final ThraggagerEntity mob;
      private LivingEntity flightTarget;
      private int attackCooldown = 0;
      private int awayTicks = 0;
      private static final double MIN_SPEED = 0.75;
      private static final double MAX_SPEED = 6.0;
      private static final double STRAIGHT_ACCELERATION = 0.75;
      private static final double BASE_TURN_BLEND = 0.15;
      private static final double HARD_TURN_SPEED_LOSS = 0.38;
      private static final double TUNNEL_RADIUS = 2.5;
      private static final double FLIGHT_TARGET_MEMORY_RANGE = 160.0;

      public ThraggagerFlightAttackGoal(ThraggagerEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
      }

      public boolean canUse() {
         if (this.mob.isSonicStunned()) {
            return false;
         } else {
            LivingEntity target = this.mob.getTarget();
            if (this.isValidFlightTarget(target)) {
               this.flightTarget = target;
               return true;
            } else {
               return false;
            }
         }
      }

      public boolean canContinueToUse() {
         return this.mob.isSonicStunned() ? false : this.getActiveFlightTarget() != null;
      }

      public void start() {
         this.attackCooldown = 0;
         this.awayTicks = 0;
         LivingEntity target = this.mob.getTarget();
         if (this.isValidFlightTarget(target)) {
            this.flightTarget = target;
         }

         this.mob.setFlightMode(true);
         this.mob.getNavigation().stop();
      }

      public void stop() {
         this.mob.setFlightMode(false);
         this.mob.getNavigation().stop();
         Vec3 motion = this.mob.getDeltaMovement();
         this.mob.setDeltaMovement(motion.x * 0.35, Math.min(motion.y, 0.0), motion.z * 0.35);
         this.awayTicks = 0;
         this.flightTarget = null;
      }

      public void tick() {
         if (this.mob.isSonicStunned()) {
            this.mob.setFlightMode(false);
            this.mob.getNavigation().stop();
         } else {
            LivingEntity target = this.getActiveFlightTarget();
            if (target != null) {
               this.mob.setFlightMode(true);
               this.mob.getNavigation().stop();
               this.mob.fallDistance = 0.0F;
               if (this.attackCooldown > 0) {
                  this.attackCooldown--;
               }

               Vec3 selfCenter = this.mob.getBoundingBox().getCenter();
               Vec3 targetCenter = target.getBoundingBox().getCenter();
               Vec3 velocity = this.mob.getDeltaMovement();
               double speed = velocity.length();
               double rawDistance = selfCenter.distanceTo(targetCenter);
               double leadTicks = Mth.clamp(rawDistance / Math.max(speed, 1.0), 0.0, 8.0);
               Vec3 aimPoint = targetCenter.add(target.getDeltaMovement().scale(leadTicks));
               Vec3 toAim = aimPoint.subtract(selfCenter);
               if (toAim.lengthSqr() < 1.0E-4) {
                  toAim = targetCenter.subtract(selfCenter);
               }

               if (!(toAim.lengthSqr() < 1.0E-4)) {
                  Vec3 desiredDir = toAim.normalize();
                  Vec3 currentDir;
                  if (speed > 0.04) {
                     currentDir = velocity.normalize();
                  } else {
                     currentDir = desiredDir;
                     speed = 0.75;
                  }

                  double dot = currentDir.dot(desiredDir);
                  dot = Math.max(-1.0, Math.min(1.0, dot));
                  double turnSeverity = (1.0 - dot) * 0.5;
                  double closingSpeed = velocity.dot(desiredDir);
                  double distanceToAim = selfCenter.distanceTo(aimPoint);
                  if (closingSpeed < -0.05) {
                     this.awayTicks++;
                  } else {
                     this.awayTicks = Math.max(0, this.awayTicks - 2);
                  }

                  double verticalError = targetCenter.y - selfCenter.y;
                  boolean verticalWrongWay = Math.abs(verticalError) > 4.0
                     && Math.abs(velocity.y) > 0.12
                     && Math.signum(verticalError) != Math.signum(velocity.y);
                  double closingRatio = speed <= 0.001 ? 1.0 : closingSpeed / speed;
                  boolean likelyOrbiting = distanceToAim < 22.0 && closingRatio < 0.32 && speed > 1.2;
                  boolean badlyOrbiting = distanceToAim < 14.0 && closingRatio < 0.12 && speed > 1.2;
                  double recovery = 0.0;
                  if (this.awayTicks > 3) {
                     recovery = Math.max(recovery, Mth.clamp((double)(this.awayTicks - 3) / 10.0, 0.0, 1.0));
                  }

                  if (verticalWrongWay) {
                     recovery = Math.max(recovery, 0.55);
                  }

                  if (likelyOrbiting) {
                     recovery = Math.max(recovery, badlyOrbiting ? 1.0 : 0.72);
                  }

                  double baseTurnBlend = 0.15 * (1.0 - 0.45 * turnSeverity);
                  baseTurnBlend = Math.max(0.04, baseTurnBlend);
                  double emergencyTurn = 0.0;
                  if (closingSpeed < -0.05) {
                     emergencyTurn = Math.max(emergencyTurn, Mth.clamp(-closingSpeed / Math.max(speed, 0.001), 0.0, 1.0));
                  }

                  if (likelyOrbiting) {
                     emergencyTurn = Math.max(emergencyTurn, badlyOrbiting ? 1.0 : 0.72);
                  }

                  if (verticalWrongWay) {
                     emergencyTurn = Math.max(emergencyTurn, 0.65);
                  }

                  double turnBlend = baseTurnBlend + emergencyTurn * (0.92 - baseTurnBlend);
                  turnBlend *= 1.0 + 0.35 * recovery;
                  turnBlend = Mth.clamp(turnBlend, 0.04, 1.0);
                  Vec3 newDir = currentDir.scale(1.0 - turnBlend).add(desiredDir.scale(turnBlend));
                  if (newDir.lengthSqr() < 1.0E-4) {
                     newDir = desiredDir;
                  } else {
                     newDir = newDir.normalize();
                  }

                  double turnCost = turnBlend * turnSeverity;
                  double orbitCost = likelyOrbiting ? (badlyOrbiting ? 0.55 : 0.35) : 0.0;
                  double recoveryCost = recovery * 0.28;
                  double speedMultiplier = 1.0 - 0.72 * turnCost - orbitCost - recoveryCost;
                  speedMultiplier = Mth.clamp(speedMultiplier, 0.16, 1.0);
                  double acceleration = 0.75;
                  acceleration *= 1.0 - 0.75 * turnCost;
                  acceleration *= 1.0 - 0.55 * recovery;
                  if (likelyOrbiting) {
                     acceleration *= 0.35;
                  }

                  speed = speed * speedMultiplier + acceleration;
                  speed = Math.max(0.75, Math.min(6.0, speed));
                  Vec3 newVelocity = newDir.scale(speed);
                  if (verticalWrongWay || this.awayTicks > 6) {
                     Vec3 correctiveVelocity = desiredDir.scale(speed);
                     double correctionBlend = verticalWrongWay ? 0.38 : 0.24;
                     newVelocity = newVelocity.scale(1.0 - correctionBlend).add(correctiveVelocity.scale(correctionBlend));
                     if (newVelocity.length() > 6.0) {
                        newVelocity = newVelocity.normalize().scale(6.0);
                     }
                  }

                  Vec3 predictedEndCenter = selfCenter.add(newVelocity);
                  if (this.mob.level() instanceof ServerLevel serverLevel) {
                     ThraggagerEntity.destroyBlocksAlongFlightPath(serverLevel, selfCenter, predictedEndCenter, 2.5, this.mob);
                     if (this.mob.tickCount % 4 == 0) {
                        serverLevel.sendParticles(ParticleTypes.EXPLOSION, selfCenter.x, selfCenter.y, selfCenter.z, 1, 0.45, 0.45, 0.45, 0.0);
                     }
                  }

                  this.mob.setDeltaMovement(newVelocity);
                  this.mob.hasImpulse = true;
                  this.mob.fallDistance = 0.0F;
                  if (this.canSweepHit(target, newVelocity) && this.attackCooldown <= 0) {
                     this.flightImpact(target);
                     this.attackCooldown = 12;
                  }
               }
            }
         }
      }

      private LivingEntity getActiveFlightTarget() {
         LivingEntity current = this.mob.getTarget();
         if (this.isValidFlightTarget(current)) {
            this.flightTarget = current;
            return current;
         } else if (this.isValidFlightTarget(this.flightTarget)) {
            this.mob.setTarget(this.flightTarget);
            return this.flightTarget;
         } else {
            this.flightTarget = null;
            return null;
         }
      }

      private boolean isValidFlightTarget(LivingEntity target) {
         if (target == null) {
            return false;
         } else if (target.isAlive() && !target.isRemoved()) {
            if (target.level() != this.mob.level()) {
               return false;
            } else {
               double memoryRange = Math.max(160.0, this.mob.getAttributeValue(Attributes.FOLLOW_RANGE) * 4.0);
               return this.mob.distanceToSqr(target) <= memoryRange * memoryRange;
            }
         } else {
            return false;
         }
      }

      private boolean canSweepHit(LivingEntity target, Vec3 motion) {
         AABB sweptBox = this.mob.getBoundingBox().expandTowards(motion).inflate(0.75);
         return sweptBox.intersects(target.getBoundingBox().inflate(0.35));
      }

      private void flightImpact(LivingEntity target) {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            Vec3 var6 = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            Vec3 preImpactMotion = this.mob.getDeltaMovement();
            this.mob.doHurtTarget(target);
            ThraggagerEntity.applyFlightImpactEffects(target);
            SoundEvent grandPunch = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling", "grandpunch"));
            if (grandPunch != null) {
               serverLevel.playSound(null, var6.x, var6.y, var6.z, grandPunch, SoundSource.HOSTILE, 2.0F, 0.9F + this.mob.getRandom().nextFloat() * 0.2F);
            }

            VfxWaveManager.startAirWave(serverLevel, var6, 16.0, 14);
            ThraggagerEntity.sendNearbyScreenShake(serverLevel, var6, 40.0, 10, 1.25F);
            serverLevel.explode(this.mob, var6.x, var6.y, var6.z, 9.0F, false, ExplosionInteraction.MOB);
            if (preImpactMotion.lengthSqr() > 1.0E-4) {
               this.mob.setDeltaMovement(preImpactMotion);
               this.mob.hasImpulse = true;
               this.mob.fallDistance = 0.0F;
            }

            this.awayTicks = 0;
         }
      }
   }
}
