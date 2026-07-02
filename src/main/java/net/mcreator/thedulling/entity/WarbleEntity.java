package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.client.WarbleClientSoundManager;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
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

public class WarbleEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(WarbleEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(WarbleEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(WarbleEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean discOverrideActive = false;
   private static final EntityDataAccessor<String> DATA_TRACK_SOUND = SynchedEntityData.defineId(WarbleEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Long> DATA_TRACK_END = SynchedEntityData.defineId(WarbleEntity.class, EntityDataSerializers.LONG);
   private ItemStack insertedDisc = ItemStack.EMPTY;
   private boolean isTrackPlaying = false;
   private long trackEndGameTime = 0L;
   private String lastSoundId = "";
   private String lastShuffleSoundId = "";
   private static final double AURA_RADIUS = 8.0;
   private static final int EFFECT_TICKS = 40;
   private static final int NOTE_TICK_PERIOD = 30;
   private static final double NOTE_COLOR_LIGHT_BLUE = 0.66;
   private int noteTick = 0;
   String prevAnim = "empty";

   public WarbleEntity(SpawnEntity packet, Level world) {
      this((EntityType<WarbleEntity>)ThedullingModEntities.WARBLE.get(), world);
   }

   public WarbleEntity(EntityType<WarbleEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "microchoir1");
      this.entityData.define(DATA_TRACK_SOUND, "");
      this.entityData.define(DATA_TRACK_END, 0L);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public String getClientTrackSoundId() {
      return (String)this.entityData.get(DATA_TRACK_SOUND);
   }

   public long getClientTrackEnd() {
      return (Long)this.entityData.get(DATA_TRACK_END);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new WarbleEntity.FollowNearestPlayerGoal(this, 1.1, 3.0, 32.0));
      this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.chicken.step")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      Entity attacker = source.getEntity();
      Entity direct = source.getDirectEntity();
      if (attacker instanceof Player p && direct == attacker && !p.isCrouching()) {
         return false;
      }

      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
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
      compound.putBoolean("WarblePlaying", this.isTrackPlaying);
      compound.putLong("WarbleTrackEnd", this.trackEndGameTime);
      compound.putString("WarbleSoundId", this.lastSoundId);
      compound.putBoolean("DiscOverrideActive", this.discOverrideActive);
      if (!this.insertedDisc.isEmpty()) {
         CompoundTag discTag = new CompoundTag();
         this.insertedDisc.save(discTag);
         compound.put("InsertedDisc", discTag);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.isTrackPlaying = compound.getBoolean("WarblePlaying");
      this.trackEndGameTime = compound.getLong("WarbleTrackEnd");
      this.lastSoundId = compound.getString("WarbleSoundId");
      this.discOverrideActive = compound.getBoolean("DiscOverrideActive");
      if (!compound.contains("DiscOverrideActive") && !this.insertedDisc.isEmpty()) {
         this.discOverrideActive = false;
      }

      if (compound.contains("InsertedDisc")) {
         this.insertedDisc = ItemStack.of(compound.getCompound("InsertedDisc"));
      } else {
         this.insertedDisc = ItemStack.EMPTY;
      }

      if (!this.level().isClientSide) {
         long now = this.level().getGameTime();
         boolean endOk = this.trackEndGameTime > now;
         boolean soundOk = this.lastSoundId != null && !this.lastSoundId.isEmpty();
         if (this.isTrackPlaying && endOk && soundOk) {
            this.entityData.set(DATA_TRACK_SOUND, this.lastSoundId);
            this.entityData.set(DATA_TRACK_END, this.trackEndGameTime);
         } else {
            this.stopTrackServer();
            if (this.insertedDisc.isEmpty()) {
               this.startRandomDiscServer();
            }
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (this.level().isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WarbleClientSoundManager.tick(this));
      } else {
         if (++this.noteTick % 30 == 0 && this.level() instanceof ServerLevel s) {
            s.sendParticles(ParticleTypes.NOTE, this.getX(), this.getY() + 1.0, this.getZ(), 1, 0.2, 0.2, 0.2, 0.66);
         }

         this.handleWarbleMusicServer();
         this.applyWarbleAura();
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 2.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      return builder.add(Attributes.FOLLOW_RANGE, 32.0);
   }

   public InteractionResult mobInteract(Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (this.level().isClientSide) {
         if (held.getItem() instanceof RecordItem) {
            return InteractionResult.SUCCESS;
         } else {
            return held.isEmpty() && !this.insertedDisc.isEmpty() ? InteractionResult.SUCCESS : super.mobInteract(player, hand);
         }
      } else if (held.getItem() instanceof RecordItem rec) {
         if (!this.insertedDisc.isEmpty()) {
            ItemStack eject = this.insertedDisc.copy();
            this.insertedDisc = ItemStack.EMPTY;
            if (!player.getInventory().add(eject)) {
               player.drop(eject, false);
            }
         }

         ItemStack one = held.copy();
         one.setCount(1);
         this.insertedDisc = one;
         this.discOverrideActive = true;
         if (!player.getAbilities().instabuild) {
            held.shrink(1);
         }

         this.startDiscFromRecordItemServer(rec);
         return InteractionResult.CONSUME;
      } else if (held.isEmpty() && !this.insertedDisc.isEmpty()) {
         ItemStack eject = this.insertedDisc.copy();
         this.insertedDisc = ItemStack.EMPTY;
         this.discOverrideActive = false;
         if (!player.getInventory().add(eject)) {
            player.drop(eject, false);
         }

         this.startRandomDiscServer();
         return InteractionResult.CONSUME;
      } else {
         return super.mobInteract(player, hand);
      }
   }

   private void handleWarbleMusicServer() {
      long now = this.level().getGameTime();
      if (!this.insertedDisc.isEmpty() && this.discOverrideActive) {
         if (!this.isTrackPlaying || now >= this.trackEndGameTime) {
            this.discOverrideActive = false;
            this.startRandomDiscServer();
         }
      } else {
         if (!this.isTrackPlaying || now >= this.trackEndGameTime) {
            this.startRandomDiscServer();
         }
      }
   }

   private void startRandomDiscServer() {
      ResourceLocation[] vanilla = new ResourceLocation[]{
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
      int[] dur = new int[]{3700, 6900, 3700, 3480, 3940, 1920, 3000, 3760, 5020, 4760, 2980, 3900, 4380};
      if (vanilla.length != 0) {
         int idx;
         if (vanilla.length == 1) {
            idx = 0;
         } else {
            do {
               idx = this.random.nextInt(vanilla.length);
            } while (vanilla[idx].toString().equals(this.lastShuffleSoundId));
         }

         int ticks = idx >= 0 && idx < dur.length ? dur[idx] : 4000;
         String soundId = vanilla[idx].toString();
         this.trackEndGameTime = this.level().getGameTime() + (long)ticks;
         this.isTrackPlaying = true;
         this.lastSoundId = soundId;
         this.lastShuffleSoundId = soundId;
         this.entityData.set(DATA_TRACK_SOUND, soundId);
         this.entityData.set(DATA_TRACK_END, this.trackEndGameTime);
      }
   }

   private void startDiscFromRecordItemServer(RecordItem rec) {
      SoundEvent se = rec.getSound();
      ResourceLocation key = ForgeRegistries.SOUND_EVENTS.getKey(se);
      if (key != null) {
         int ticks;
         try {
            ticks = rec.getLengthInTicks();
         } catch (Throwable var7) {
            ticks = 4000;
         }

         long now = this.level().getGameTime();
         this.trackEndGameTime = now + (long)ticks;
         this.isTrackPlaying = true;
         this.lastSoundId = key.toString();
         this.entityData.set(DATA_TRACK_SOUND, this.lastSoundId);
         this.entityData.set(DATA_TRACK_END, this.trackEndGameTime);
      }
   }

   private void stopTrackServer() {
      this.isTrackPlaying = false;
      this.trackEndGameTime = 0L;
      this.lastSoundId = "";
      this.entityData.set(DATA_TRACK_SOUND, "");
      this.entityData.set(DATA_TRACK_END, 0L);
   }

   private void applyWarbleAura() {
      if (this.level() instanceof ServerLevel s) {
         AABB var6 = this.getBoundingBox().inflate(8.0);
         this.applyWarbleBuffs(this);

         for (LivingEntity e : s.getEntitiesOfClass(LivingEntity.class, var6, this::isPlayerOrOwned)) {
            this.applyWarbleBuffs(e);
         }
      }
   }

   private boolean isPlayerOrOwned(LivingEntity e) {
      if (e == null || !e.isAlive()) {
         return false;
      } else if (e instanceof Player) {
         return true;
      } else if (e instanceof TamableAnimal ta) {
         return ta.isTame() && ta.getOwnerUUID() != null;
      } else if (e instanceof OwnableEntity oe) {
         UUID id = oe.getOwnerUUID();
         return id != null;
      } else {
         return false;
      }
   }

   private void applyWarbleBuffs(LivingEntity e) {
      this.applyOrRefresh(e, MobEffects.MOVEMENT_SPEED, 40, 0);
      this.applyOrRefresh(e, MobEffects.DIG_SPEED, 40, 1);
      this.applyOrRefresh(e, MobEffects.SATURATION, 40, 0);
   }

   private void applyOrRefresh(LivingEntity e, MobEffect effect, int ticks, int amplifier) {
      MobEffectInstance cur = e.getEffect(effect);
      if (cur == null || cur.getAmplifier() < amplifier || cur.getDuration() <= ticks / 2) {
         e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true, true));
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
      if (!this.level().isClientSide) {
         this.stopTrackServer();
      }

      this.deathTime++;
      if (this.deathTime == 20) {
         this.dropInsertedDiscIfAny();
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   private void dropInsertedDiscIfAny() {
      if (!this.level().isClientSide) {
         if (this.insertedDisc != null && !this.insertedDisc.isEmpty()) {
            this.spawnAtLocation(this.insertedDisc.copy());
            this.insertedDisc = ItemStack.EMPTY;
            this.discOverrideActive = false;
         }
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide) {
         this.stopTrackServer();
      } else {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WarbleClientSoundManager.stop(this));
      }

      super.remove(reason);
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

   private static class FollowNearestPlayerGoal extends Goal {
      private final WarbleEntity mob;
      private final double speed;
      private final double stopDist;
      private final double maxDist;
      private Player target;
      private int recalcCooldown = 0;
      private int retargetCooldown = 0;

      FollowNearestPlayerGoal(WarbleEntity mob, double speed, double stopDist, double maxDist) {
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
            this.target = this.findPlayer();
            return this.target != null;
         }
      }

      public boolean canContinueToUse() {
         return this.target != null && this.target.isAlive() && !this.target.isSpectator() && this.target.distanceToSqr(this.mob) < this.maxDist * this.maxDist;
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

            if (this.retargetCooldown-- <= 0) {
               this.retargetCooldown = 40 + this.mob.random.nextInt(40);
               Player newT = this.findPlayer();
               if (newT != null && newT != this.target) {
                  this.target = newT;
               }
            }
         }
      }

      private Player findPlayer() {
         if (this.mob.level() instanceof ServerLevel s) {
            AABB var4 = this.mob.getBoundingBox().inflate(this.maxDist);
            List<Player> candidates = s.getEntitiesOfClass(Player.class, var4, p -> p.isAlive() && !p.isSpectator());
            if (candidates.isEmpty()) {
               return null;
            } else {
               candidates.sort(Comparator.comparingDouble(p -> p.distanceToSqr(this.mob)));
               return candidates.get(0);
            }
         } else {
            return null;
         }
      }
   }
}
