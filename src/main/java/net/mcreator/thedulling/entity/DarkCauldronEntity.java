package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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

public class DarkCauldronEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DarkCauldronEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DarkCauldronEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DarkCauldronEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";
   private static final int SWARMER_LIFETIME_TICKS = 200;
   private static final int MIN_COOLDOWN = 50;
   private static final int MAX_COOLDOWN = 70;
   private long nextSummonTick = 0L;
   private final List<UUID> spawnedSwarmers = new ArrayList<>();
   private static final String NBT_TEXTURE = "Texture";
   private static final String NBT_NEXT_SUMMON = "NextSummon";
   private static final String NBT_SPAWNED = "SpawnedSwarmerCount";

   public DarkCauldronEntity(SpawnEntity packet, Level world) {
      this((EntityType<DarkCauldronEntity>)ThedullingModEntities.DARK_CAULDRON.get(), world);
   }

   public DarkCauldronEntity(EntityType<DarkCauldronEntity> type, Level world) {
      super(type, world);
      this.xpReward = 60;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "cauldrontext11");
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
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return (double)(this.mob.getBbWidth() * this.mob.getBbWidth() + entity.getBbWidth());
         }
      });
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, null));
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "cauldron"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.death"));
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
      tag.putLong("NextSummon", this.nextSummonTick);
      tag.putInt("SpawnedSwarmerCount", this.spawnedSwarmers.size());

      for (int i = 0; i < this.spawnedSwarmers.size(); i++) {
         tag.putUUID("Swarmer_" + i, this.spawnedSwarmers.get(i));
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }

      if (tag.contains("NextSummon")) {
         this.nextSummonTick = tag.getLong("NextSummon");
      }

      this.spawnedSwarmers.clear();
      int n = tag.getInt("SpawnedSwarmerCount");

      for (int i = 0; i < n; i++) {
         if (tag.hasUUID("Swarmer_" + i)) {
            this.spawnedSwarmers.add(tag.getUUID("Swarmer_" + i));
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel sl) {
            LivingEntity tgt = this.getTarget();
            if (tgt != null && tgt.isAlive()) {
               long now = sl.getGameTime();
               if (now >= this.nextSummonTick) {
                  this.trySummonSwarmer(sl, tgt);
                  int cd = 50 + this.getRandom().nextInt(21);
                  this.nextSummonTick = now + (long)cd;
               }
            }

            this.cullExpiredSwarmers(sl);
         }
      }
   }

   private void trySummonSwarmer(ServerLevel sl, LivingEntity target) {
      EntityType<SwarmerEntity> type = (EntityType<SwarmerEntity>)ThedullingModEntities.SWARMER.get();
      if (type != null) {
         RandomSource rng = this.getRandom();

         for (int attempts = 0; attempts < 8; attempts++) {
            double sx = this.getX() + (rng.nextDouble() - 0.5) * 0.8;
            double sz = this.getZ() + (rng.nextDouble() - 0.5) * 0.8;
            int y0 = (int)Math.floor(this.getY());
            BlockPos candidate = this.findStandableTwoBlockAir(sl, new BlockPos((int)Math.floor(sx), y0, (int)Math.floor(sz)), 2);
            if (candidate != null) {
               SwarmerEntity swarmer = (SwarmerEntity)type.create(sl);
               if (swarmer != null) {
                  double px = (double)candidate.getX() + 0.5;
                  double py = (double)candidate.getY();
                  double pz = (double)candidate.getZ() + 0.5;
                  swarmer.moveTo(px, py, pz, this.getYRot(), 0.0F);
                  swarmer.setTarget(target);
                  long dieAt = sl.getGameTime() + 200L;
                  swarmer.getPersistentData().putLong("thedulling_cauldron_die_at", dieAt);
                  swarmer.getPersistentData().putInt("thedulling_cauldron_smoke", 1);
                  sl.addFreshEntity(swarmer);
                  this.spawnedSwarmers.add(swarmer.getUUID());
                  SoundEvent splat = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "splat"));
                  if (splat != null) {
                     sl.playSound(null, candidate, splat, SoundSource.HOSTILE, 1.0F, 1.0F);
                  }

                  return;
               }
            }
         }
      }
   }

   private BlockPos findStandableTwoBlockAir(ServerLevel sl, BlockPos around, int verticalRange) {
      if (this.isStandableWithHeadroom(sl, around)) {
         return around;
      } else {
         for (int d = 1; d <= verticalRange; d++) {
            BlockPos up = around.above(d);
            if (this.isStandableWithHeadroom(sl, up)) {
               return up;
            }

            BlockPos down = around.below(d);
            if (this.isStandableWithHeadroom(sl, down)) {
               return down;
            }
         }

         return null;
      }
   }

   private boolean isStandableWithHeadroom(ServerLevel sl, BlockPos pos) {
      BlockPos below = pos.below();
      if (!sl.getBlockState(below).isFaceSturdy(sl, below, Direction.UP)) {
         return false;
      } else if (sl.isEmptyBlock(pos) && sl.isEmptyBlock(pos.above())) {
         AABB aabb = EntityType.ZOMBIE.getDimensions().makeBoundingBox((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5);
         return sl.noCollision(aabb);
      } else {
         return false;
      }
   }

   private void cullExpiredSwarmers(ServerLevel sl) {
      if (!this.spawnedSwarmers.isEmpty()) {
         long now = sl.getGameTime();
         Iterator<UUID> it = this.spawnedSwarmers.iterator();

         while (it.hasNext()) {
            UUID id = it.next();
            Entity e = sl.getEntity(id);
            if (e != null && e.isAlive()) {
               long dieAt = e.getPersistentData().getLong("thedulling_cauldron_die_at");
               if (dieAt > 0L && now >= dieAt) {
                  this.puffAndDiscard(sl, e);
                  it.remove();
               }
            } else {
               it.remove();
            }
         }
      }
   }

   protected void tickDeath() {
      super.tickDeath();
      if (this.deathTime == 1 && this.level() instanceof ServerLevel sl) {
         this.killAllSwarmers(sl);
      }

      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   private void killAllSwarmers(ServerLevel sl) {
      for (UUID id : this.spawnedSwarmers) {
         Entity e = sl.getEntity(id);
         if (e != null && e.isAlive()) {
            this.puffAndDiscard(sl, e);
         }
      }

      this.spawnedSwarmers.clear();
   }

   private void puffAndDiscard(ServerLevel sl, Entity e) {
      for (int i = 0; i < 12; i++) {
         double ox = (sl.random.nextDouble() - 0.5) * 0.6;
         double oy = sl.random.nextDouble() * 0.4 + 0.1;
         double oz = (sl.random.nextDouble() - 0.5) * 0.6;
         sl.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX() + ox, e.getY() + 0.2 + oy, e.getZ() + oz, 1, 0.0, 0.0, 0.0, 0.0);
      }

      e.discard();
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

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.DARK_CAULDRON.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.2)
         .add(Attributes.MAX_HEALTH, 50.0)
         .add(Attributes.ARMOR, 6.0)
         .add(Attributes.ATTACK_DAMAGE, 5.0)
         .add(Attributes.FOLLOW_RANGE, 32.0);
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
