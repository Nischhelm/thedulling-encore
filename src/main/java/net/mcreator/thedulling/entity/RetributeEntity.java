package net.mcreator.thedulling.entity;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.procedures.DullChurchSolidBoundingBoxConditionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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

public class RetributeEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(RetributeEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(RetributeEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(RetributeEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final double CANCEL_DISTANCE = 128.0;
   private boolean cancelOnLoad = false;
   private boolean cancelled = false;
   private static final int TOTAL_WAVES = 5;
   private static final int SPAWN_RADIUS = 12;
   private static final int SPAWN_Y_RANGE = 6;
   private static final int SPAWN_ATTEMPTS_PER_MOB = 24;
   private static final int FIRST_WAVE_DELAY_TICKS = 60;
   private static final int BETWEEN_WAVE_DELAY_TICKS = 30;
   private static final int SPAWN_INTERVAL_TICKS = 4;
   private static final int CHECK_INTERVAL_TICKS = 10;
   private int pendingGrunts = 0;
   private int pendingSpecials = 0;
   private boolean spawningPhase = false;
   private int spawnTimer = 0;
   private static final int[] GRUNT_COUNTS = new int[]{3, 2, 3, 0, 3};
   private static final int[] SPECIAL_COUNTS = new int[]{0, 1, 1, 2, 2};
   private int currentWave = 0;
   private boolean waveSpawned = false;
   private int nextWaveCooldown = 60;
   private int checkTimer = 0;
   private boolean finishing = false;
   private final Set<UUID> aliveSpawned = new HashSet<>();
   String prevAnim = "empty";

   public RetributeEntity(SpawnEntity packet, Level world) {
      this((EntityType<RetributeEntity>)ThedullingModEntities.RETRIBUTE.get(), world);
   }

   public RetributeEntity(EntityType<RetributeEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(true);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
      this.moveControl = new FlyingMoveControl(this, 10, true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "retribute1");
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
      Level world = this.level();
      double x = this.getX();
      double y = this.getY();
      double z = this.getZ();
      return DullChurchSolidBoundingBoxConditionProcedure.execute();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected PathNavigation createNavigation(Level world) {
      return new FlyingPathNavigation(this, world);
   }

   protected void registerGoals() {
      super.registerGoals();
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("RetributeWave", this.currentWave);
      compound.putBoolean("RetributeWaveSpawned", this.waveSpawned);
      compound.putInt("RetributeCooldown", this.nextWaveCooldown);
      ListTag list = new ListTag();

      for (UUID id : this.aliveSpawned) {
         list.add(NbtUtils.createUUID(id));
      }

      compound.put("RetributeAlive", list);
      compound.putInt("RetributePendingGrunts", this.pendingGrunts);
      compound.putInt("RetributePendingSpecials", this.pendingSpecials);
      compound.putBoolean("RetributeSpawningPhase", this.spawningPhase);
      compound.putInt("RetributeSpawnTimer", this.spawnTimer);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.currentWave = compound.getInt("RetributeWave");
      this.waveSpawned = compound.getBoolean("RetributeWaveSpawned");
      this.nextWaveCooldown = compound.getInt("RetributeCooldown");
      this.aliveSpawned.clear();
      if (compound.contains("RetributeAlive", 9)) {
         ListTag list = compound.getList("RetributeAlive", 11);

         for (int i = 0; i < list.size(); i++) {
            if (list.get(i) instanceof IntArrayTag ia) {
               this.aliveSpawned.add(NbtUtils.loadUUID(ia));
            }
         }
      }

      this.pendingGrunts = compound.getInt("RetributePendingGrunts");
      this.pendingSpecials = compound.getInt("RetributePendingSpecials");
      this.spawningPhase = compound.getBoolean("RetributeSpawningPhase");
      this.spawnTimer = compound.getInt("RetributeSpawnTimer");
      this.cancelOnLoad = true;
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel sl) {
            if (this.shouldCancelForDistance(sl)) {
               this.cancelRitual(sl);
            } else if (this.cancelOnLoad) {
               Player p = sl.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 256.0, pl -> pl != null && pl.isAlive() && !pl.isSpectator());
               if (p != null) {
                  this.cancelRitual(sl);
               }
            } else {
               this.runWaveSpawner(sl);
            }
         }
      }
   }

   private boolean shouldCancelForDistance(ServerLevel sl) {
      Player p = sl.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 128.0, pl -> pl != null && pl.isAlive() && !pl.isSpectator());
      return p == null;
   }

   private void cancelRitual(ServerLevel sl) {
      if (!this.cancelled) {
         this.cancelled = true;
         this.finishing = true;
         Component msg = Component.literal("Ritual cancelled...");

         for (Player p : sl.players()) {
            p.displayClientMessage(msg, false);
         }

         BlockPos here = this.blockPosition();
         sl.setBlock(here, ((Block)ThedullingModBlocks.WARRIOR_SACRIFICE.get()).defaultBlockState(), 3);
         Player target = sl.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 256.0, pl -> pl != null && pl.isAlive() && !pl.isSpectator());
         if (target == null && !sl.players().isEmpty()) {
            target = (Player)sl.players().get(0);
         }

         if (target != null) {
            ItemStack refund = new ItemStack((ItemLike)ThedullingModItems.WARRIOR_RITUAL.get(), 1);
            if (!target.getInventory().add(refund)) {
               target.drop(refund, false);
            }
         }

         this.discard();
      }
   }

   private void runWaveSpawner(ServerLevel sl) {
      if (!this.finishing) {
         this.checkTimer++;
         if (this.checkTimer >= 10) {
            this.checkTimer = 0;
            Iterator<UUID> it = this.aliveSpawned.iterator();

            while (it.hasNext()) {
               UUID id = it.next();
               Entity e = sl.getEntity(id);
               if (e == null || !e.isAlive()) {
                  it.remove();
               }
            }
         }

         if (this.waveSpawned) {
            if (this.spawningPhase) {
               if (this.spawnTimer > 0) {
                  this.spawnTimer--;
               } else if (this.pendingGrunts > 0) {
                  this.spawnOne(sl, this.randomGrunt(sl.getRandom()));
                  this.pendingGrunts--;
                  this.spawnTimer = 4;
               } else if (this.pendingSpecials > 0) {
                  this.spawnOne(sl, this.randomSpecial(sl.getRandom()));
                  this.pendingSpecials--;
                  this.spawnTimer = 4;
               } else {
                  this.spawningPhase = false;
               }
            }

            if (!this.spawningPhase && this.aliveSpawned.isEmpty()) {
               sl.playSound(null, this.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 10.0F, 0.5F);
               this.waveSpawned = false;
               this.nextWaveCooldown = 30;
               if (this.currentWave >= 5) {
                  this.finishing = true;
                  this.triggerNaturalDeath(sl);
               }
            }
         } else if (this.nextWaveCooldown > 0) {
            this.nextWaveCooldown--;
         } else if (this.currentWave >= 5) {
            this.finishing = true;
            this.triggerNaturalDeath(sl);
         } else {
            this.currentWave++;
            this.spawnWave(sl, this.currentWave);
            this.waveSpawned = true;
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
      return builder.add(Attributes.FLYING_SPEED, 0.0);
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

   private void triggerNaturalDeath(ServerLevel sl) {
      this.setHealth(0.0F);
      this.die(sl.damageSources().genericKill());
   }

   private void spawnWave(ServerLevel sl, int wave) {
      this.aliveSpawned.clear();
      this.pendingGrunts = GRUNT_COUNTS[wave - 1];
      this.pendingSpecials = SPECIAL_COUNTS[wave - 1];
      this.spawningPhase = true;
      this.spawnTimer = 0;
      sl.playSound(null, this.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 0.5F);
   }

   private EntityType<?> randomGrunt(RandomSource r) {
      int i = r.nextInt(4);

      return switch (i) {
         case 0 -> (EntityType)ThedullingModEntities.ROLLER.get();
         case 1 -> (EntityType)ThedullingModEntities.GRASPER.get();
         case 2 -> (EntityType)ThedullingModEntities.DULLCOPTER.get();
         default -> (EntityType)ThedullingModEntities.STALKER.get();
      };
   }

   private EntityType<?> randomSpecial(RandomSource r) {
      int i = r.nextInt(3);

      return switch (i) {
         case 0 -> (EntityType)ThedullingModEntities.BISHOP.get();
         case 1 -> (EntityType)ThedullingModEntities.GOSPELER.get();
         default -> (EntityType)ThedullingModEntities.HEXRINGER.get();
      };
   }

   private void spawnOne(ServerLevel sl, EntityType<?> type) {
      if (type.create(sl) instanceof Mob mob) {
         BlockPos p = this.findSpawnPos(sl);
         mob.moveTo((double)p.getX() + 0.5, (double)p.getY(), (double)p.getZ() + 0.5, sl.getRandom().nextFloat() * 360.0F, 0.0F);
         mob.setPersistenceRequired();
         mob.finalizeSpawn(sl, sl.getCurrentDifficultyAt(p), MobSpawnType.TRIGGERED, null, null);
         if (!sl.noCollision(mob, mob.getBoundingBox())) {
            mob.discard();
         } else {
            sl.addFreshEntity(mob);
            this.aliveSpawned.add(mob.getUUID());
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 199980, 0, false, true));
            sl.playSound(null, p, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 10.0F, 0.9F);
         }
      }
   }

   private BlockPos findSpawnPos(ServerLevel sl) {
      BlockPos base = this.blockPosition();
      RandomSource r = sl.getRandom();
      MutableBlockPos mp = new MutableBlockPos();

      for (int attempt = 0; attempt < 24; attempt++) {
         int dx = r.nextInt(25) - 12;
         int dz = r.nextInt(25) - 12;
         int dy = r.nextInt(13) - 6;
         mp.set(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
         if (sl.hasChunkAt(mp) && mp.getY() >= sl.getMinBuildHeight() && mp.getY() < sl.getMaxBuildHeight()) {
            BlockState at = sl.getBlockState(mp);
            BlockState above = sl.getBlockState(mp.above());
            BlockState below = sl.getBlockState(mp.below());
            if (at.getCollisionShape(sl, mp).isEmpty()
               && above.getCollisionShape(sl, mp.above()).isEmpty()
               && below.isFaceSturdy(sl, mp.below(), Direction.UP)
               && sl.getFluidState(mp).isEmpty()) {
               return mp.immutable();
            }
         }
      }

      return base.above();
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
