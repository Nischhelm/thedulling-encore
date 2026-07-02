package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class ChoirEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ChoirEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ChoirEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ChoirEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> DATA_TRACK_IDX = SynchedEntityData.defineId(ChoirEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Long> DATA_TRACK_END = SynchedEntityData.defineId(ChoirEntity.class, EntityDataSerializers.LONG);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private static final double FOLLOW_RANGE_HARD = 32.0;
   private static final double AURA_RADIUS = 8.0;
   private static final int EFFECT_TICKS = 40;
   private static final int NOTE_TICK_PERIOD = 30;
   private static final int DANCE_MIN_INTERVAL = 40;
   private static final int DANCE_MAX_INTERVAL = 80;
   private static final float DANCE_YAW_DELTA_MIN = 30.0F;
   private static final float DANCE_YAW_DELTA_MAX = 180.0F;
   private int retargetCooldown = 0;
   private int noteTick = 0;
   private final Map<UUID, Integer> danceCooldowns = new HashMap<>();
   private static final ResourceLocation[] DISC_SOUNDS = new ResourceLocation[]{
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.cat"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.blocks"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.chirp"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.far"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.mall"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.mellohi"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.stal"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.strad"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.ward"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.wait"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.pigstep"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.otherside"),
      ResourceLocation.fromNamespaceAndPath("minecraft", "music_disc.relic")
   };
   private static final int[] DISC_DUR_TICKS = new int[]{3700, 6900, 3700, 3480, 3940, 1920, 3000, 3760, 5020, 4760, 2980, 3900, 4380};
   private boolean isTrackPlaying = false;
   private long trackEndGameTime = 0L;
   private int lastDiscIndex = -1;

   public ChoirEntity(SpawnEntity packet, Level world) {
      this((EntityType<ChoirEntity>)ThedullingModEntities.CHOIR.get(), world);
   }

   public ChoirEntity(EntityType<ChoirEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "choirfinal");
      this.entityData.define(DATA_TRACK_IDX, -1);
      this.entityData.define(DATA_TRACK_END, 0L);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public int getSyncedTrackIndex() {
      return (Integer)this.entityData.get(DATA_TRACK_IDX);
   }

   public long getSyncedTrackEnd() {
      return (Long)this.entityData.get(DATA_TRACK_END);
   }

   public static ResourceLocation getDiscSoundId(int idx) {
      return idx >= 0 && idx < DISC_SOUNDS.length ? DISC_SOUNDS[idx] : null;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new ChoirEntity.FollowNearestDullGoal(this, 1.06, 3.0, 32.0));
      this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.9));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
   }

   private boolean isDull(Entity entity) {
      if (entity == null) {
         return false;
      } else if (entity.getTags().contains("dull")) {
         return true;
      } else {
         if (entity instanceof LivingEntity living) {
            try {
               AttributeInstance inst = living.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
               return inst != null && inst.getValue() > 0.0;
            } catch (Throwable var4) {
            }
         }

         return false;
      }
   }

   private boolean isExcludedEscortType(Entity entity) {
      if (entity == null) {
         return true;
      } else {
         EntityType<?> type = entity.getType();
         return type == ThedullingModEntities.STAIN.get()
            || type == ThedullingModEntities.PROBE.get()
            || type == ThedullingModEntities.BUILDER.get()
            || type == ThedullingModEntities.SNATCHER.get()
            || type == ThedullingModEntities.COLLECTOR.get()
            || type == ThedullingModEntities.DEMIGOD.get()
            || type == ThedullingModEntities.WARPMIND.get()
            || type == ThedullingModEntities.SHAMBLING.get()
            || type == ThedullingModEntities.DULLHOVER.get();
      }
   }

   private boolean isNearDancingKaiser() {
      if (this.level() instanceof ServerLevel server) {
         AABB var4 = this.getBoundingBox().inflate(32.0);
         List<KaiserEntity> kaisers = server.getEntitiesOfClass(KaiserEntity.class, var4, kaiser -> kaiser.isAlive() && kaiser.isDancing());
         return !kaisers.isEmpty();
      } else {
         return false;
      }
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "savant"));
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
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.getDirectEntity() instanceof ThrownPotion) {
         return false;
      } else if (source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (++this.noteTick % 30 == 0 && this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.NOTE, this.getX(), this.getY() + 1.2, this.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
         }

         this.handleChoirMusicServer();
         this.applyChoirAura();
         if (this.retargetCooldown > 0) {
            this.retargetCooldown--;
         }
      }
   }

   private void handleChoirMusicServer() {
      if (this.isNearDancingKaiser()) {
         this.stopTrackServer();
      } else {
         long now = this.level().getGameTime();
         if (!this.isTrackPlaying || now >= this.trackEndGameTime) {
            this.startRandomDiscServer();
         }
      }
   }

   private void startRandomDiscServer() {
      if (DISC_SOUNDS.length != 0) {
         int idx;
         if (DISC_SOUNDS.length == 1) {
            idx = 0;
         } else {
            do {
               idx = this.random.nextInt(DISC_SOUNDS.length);
            } while (idx == this.lastDiscIndex);
         }

         int duration = idx >= 0 && idx < DISC_DUR_TICKS.length ? DISC_DUR_TICKS[idx] : 4000;
         this.trackEndGameTime = this.level().getGameTime() + (long)duration;
         this.isTrackPlaying = true;
         this.lastDiscIndex = idx;
         this.entityData.set(DATA_TRACK_IDX, idx);
         this.entityData.set(DATA_TRACK_END, this.trackEndGameTime);
      }
   }

   private void stopTrackServer() {
      if (this.isTrackPlaying || (Integer)this.entityData.get(DATA_TRACK_IDX) >= 0) {
         this.isTrackPlaying = false;
         this.entityData.set(DATA_TRACK_IDX, -1);
         this.entityData.set(DATA_TRACK_END, 0L);
      }
   }

   protected void tickDeath() {
      super.tickDeath();
      if (!this.level().isClientSide) {
         this.stopTrackServer();
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide) {
         this.stopTrackServer();
      }

      super.remove(reason);
   }

   private void applyChoirAura() {
      if (this.level() instanceof ServerLevel server) {
         AABB var7 = this.getBoundingBox().inflate(8.0);

         for (LivingEntity ally : server.getEntitiesOfClass(LivingEntity.class, var7, this::isDull)) {
            this.applyOrRefresh(ally, MobEffects.DAMAGE_BOOST, 40, 2);
            this.applyOrRefresh(ally, MobEffects.MOVEMENT_SPEED, 40, 0);
            this.applyOrRefresh(ally, MobEffects.REGENERATION, 40, 0);
            this.stripHarmfulEffects(ally);
            if (ally instanceof KaiserEntity kaiser) {
               kaiser.onBuffedByChoir(this);
            }

            server.sendParticles(ParticleTypes.NOTE, ally.getX(), ally.getY() + (double)ally.getBbHeight() * 0.7, ally.getZ(), 1, 0.15, 0.15, 0.15, 0.0);
            this.playDanceJitter(ally);
         }
      }
   }

   private void applyOrRefresh(LivingEntity entity, MobEffect effect, int ticks, int amplifier) {
      MobEffectInstance cur = entity.getEffect(effect);
      if (cur == null || cur.getAmplifier() < amplifier || cur.getDuration() <= ticks / 2) {
         entity.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true, true));
      }
   }

   private void stripHarmfulEffects(LivingEntity entity) {
      for (MobEffectInstance inst : new ArrayList<>(entity.getActiveEffects())) {
         try {
            if (!inst.getEffect().isBeneficial()) {
               entity.removeEffect(inst.getEffect());
            }
         } catch (Throwable var6) {
         }
      }
   }

   private void playDanceJitter(LivingEntity entity) {
      UUID id = entity.getUUID();
      int cd = this.danceCooldowns.getOrDefault(id, 0);
      if (cd > 0) {
         this.danceCooldowns.put(id, cd - 1);
      } else {
         int next = this.random.nextInt(41) + 40;
         this.danceCooldowns.put(id, next);
         float delta = 30.0F + this.random.nextFloat() * 150.0F;
         if (this.random.nextBoolean()) {
            delta = -delta;
         }

         float newYaw = entity.getYRot() + delta;
         entity.setYRot(newYaw);
         entity.setYHeadRot(entity.getYHeadRot() + delta);
         entity.setYBodyRot(newYaw);
      }
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
      tag.putBoolean("ChoirPlaying", this.isTrackPlaying);
      tag.putLong("ChoirTrackEnd", this.trackEndGameTime);
      tag.putInt("ChoirLastIdx", this.lastDiscIndex);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }

      this.isTrackPlaying = tag.getBoolean("ChoirPlaying");
      this.trackEndGameTime = tag.getLong("ChoirTrackEnd");
      this.lastDiscIndex = tag.getInt("ChoirLastIdx");
      if (!this.level().isClientSide) {
         long now = this.level().getGameTime();
         if (this.isTrackPlaying && !this.isNearDancingKaiser()) {
            boolean idxOk = this.lastDiscIndex >= 0 && this.lastDiscIndex < DISC_SOUNDS.length;
            boolean endOk = this.trackEndGameTime > now;
            if (idxOk && endOk) {
               this.entityData.set(DATA_TRACK_IDX, this.lastDiscIndex);
               this.entityData.set(DATA_TRACK_END, this.trackEndGameTime);
            } else {
               this.stopTrackServer();
            }
         } else {
            this.stopTrackServer();
         }
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.CHOIR.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.26)
         .add(Attributes.MAX_HEALTH, 50.0)
         .add(Attributes.ARMOR, 4.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 32.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && !(Math.abs(event.getLimbSwingAmount()) > 0.15F)
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState procedurePredicate(AnimationState<?> event) {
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

   private static class FollowNearestDullGoal extends Goal {
      private final ChoirEntity mob;
      private final double speed;
      private final double stopDist;
      private final double maxDist;
      private LivingEntity target;
      private int recalcCooldown = 0;

      FollowNearestDullGoal(ChoirEntity mob, double speed, double stopDist, double maxDist) {
         this.mob = mob;
         this.speed = speed;
         this.stopDist = stopDist;
         this.maxDist = maxDist;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.level().isClientSide) {
            return false;
         } else {
            this.target = this.findEscortTarget();
            return this.target != null;
         }
      }

      public boolean canContinueToUse() {
         return this.target != null && this.target.isAlive() && this.target.distanceToSqr(this.mob) < this.maxDist * this.maxDist;
      }

      public void stop() {
         this.target = null;
         this.mob.getNavigation().stop();
      }

      public void tick() {
         if (this.target != null) {
            this.mob.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            double d2 = this.mob.distanceToSqr(this.target);
            double stop = this.stopDist * this.stopDist;
            if (d2 > stop) {
               if (this.recalcCooldown-- <= 0) {
                  this.recalcCooldown = 10;
                  this.mob.getNavigation().moveTo(this.target, this.speed);
               }
            } else {
               this.mob.getNavigation().stop();
            }

            if (this.mob.retargetCooldown-- <= 0) {
               this.mob.retargetCooldown = 40 + this.mob.random.nextInt(40);
               LivingEntity newTarget = this.findEscortTarget();
               if (newTarget != null && newTarget != this.target) {
                  this.target = newTarget;
               }
            }
         }
      }

      private LivingEntity findEscortTarget() {
         if (this.mob.level() instanceof ServerLevel server) {
            AABB var4 = this.mob.getBoundingBox().inflate(32.0);
            List<LivingEntity> candidates = server.getEntitiesOfClass(
               LivingEntity.class, var4, entity -> entity != this.mob && entity.isAlive() && this.mob.isDull(entity) && !this.mob.isExcludedEscortType(entity)
            );
            if (candidates.isEmpty()) {
               return null;
            } else {
               candidates.sort(
                  Comparator.<LivingEntity>comparingInt(entity -> entity instanceof KaiserEntity ? 0 : 1)
                     .thenComparingDouble(entity -> entity.distanceToSqr(this.mob))
               );
               return candidates.get(0);
            }
         } else {
            return null;
         }
      }
   }
}
