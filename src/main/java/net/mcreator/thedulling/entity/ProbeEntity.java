package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Comparator;
import net.mcreator.thedulling.ProbeBanHandler;
import net.mcreator.thedulling.TerracubeRuntime;
import net.mcreator.thedulling.VfxWaveManager;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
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

public class ProbeEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ProbeEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ProbeEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ProbeEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   public static final float EXPLOSION_RADIUS = 9.0F;
   public static final int CONVERT_RADIUS = 9;
   public static final float EXPLOSION_DAMAGE = 9.0F;
   public static final int STRUCTURE_COUNT = 9;
   public static final int SPREAD_TOTAL_TICKS = 12000;
   private static final int SPREAD_RADIUS = 9;
   private static final int SPREAD_R2 = 81;
   private int submergedSnapCooldown = 0;
   private static final int SONAR_INTERVAL_TICKS = 100;
   private static final double SONAR_PING_RADIUS = 16.0;
   private static final int SONAR_PING_DURATION = 60;
   private static final double INITIAL_PLAYER_DESPAWN_RADIUS = 48.0;
   private static final double INITIAL_PLAYER_DESPAWN_RADIUS_SQR = 2304.0;
   private boolean initialDespawnGateChecked = false;
   public static final int[] SPREAD_OFF_X;
   public static final int[] SPREAD_OFF_Y;
   public static final int[] SPREAD_OFF_Z;
   public boolean veining = false;
   public int veinCount = 0;
   public int veinIndex = 0;
   public int veinStep = 0;
   public int veinLocalIndex = 0;
   public int veinBlocksPerTick = 1;
   public boolean spreading = false;
   public BlockPos spreadOrigin = BlockPos.ZERO;
   public int spreadIndex = 0;
   public int spreadBlocksPerTick = 1;
   public boolean spreadFinished = false;
   public static final int MAX_PLACES_PER_TICK_CAP = 500;
   private static final String NBT_SPREADING = "TerracubeSpreading";
   private static final String NBT_SPREAD_FINISHED = "TerracubeSpreadFinished";
   private static final String NBT_SPREAD_ORIGIN_X = "TerracubeSpreadOriginX";
   private static final String NBT_SPREAD_ORIGIN_Y = "TerracubeSpreadOriginY";
   private static final String NBT_SPREAD_ORIGIN_Z = "TerracubeSpreadOriginZ";
   private static final String NBT_SPREAD_INDEX = "TerracubeSpreadIndex";
   private static final String NBT_SPREAD_BPT = "TerracubeSpreadBlocksPerTick";
   private static final String NBT_VEINING = "TerracubeVeining";
   private static final String NBT_VEIN_COUNT = "TerracubeVeinCount";
   private static final String NBT_VEIN_INDEX = "TerracubeVeinIndex";
   private static final String NBT_VEIN_STEP = "TerracubeVeinStep";
   private static final String NBT_VEIN_LOCAL = "TerracubeVeinLocalIndex";
   private static final String NBT_VEIN_BPT = "TerracubeVeinBlocksPerTick";

   public ProbeEntity(SpawnEntity packet, Level world) {
      this((EntityType<ProbeEntity>)ThedullingModEntities.PROBE.get(), world);
   }

   public ProbeEntity(EntityType<ProbeEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "dullingprobe1");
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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean isPushable() {
      return false;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.getDirectEntity() != source.getEntity()) {
         return false;
      } else {
         return !(source.getEntity() instanceof Player) && !(source.getEntity() instanceof BurgeoningEntity) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("TerracubeSpreading", this.spreading);
      compound.putBoolean("TerracubeSpreadFinished", this.spreadFinished);
      compound.putInt("TerracubeSpreadOriginX", this.spreadOrigin.getX());
      compound.putInt("TerracubeSpreadOriginY", this.spreadOrigin.getY());
      compound.putInt("TerracubeSpreadOriginZ", this.spreadOrigin.getZ());
      compound.putInt("TerracubeSpreadIndex", this.spreadIndex);
      compound.putInt("TerracubeSpreadBlocksPerTick", this.spreadBlocksPerTick);
      compound.putBoolean("TerracubeVeining", this.veining);
      compound.putInt("TerracubeVeinCount", this.veinCount);
      compound.putInt("TerracubeVeinIndex", this.veinIndex);
      compound.putInt("TerracubeVeinStep", this.veinStep);
      compound.putInt("TerracubeVeinLocalIndex", this.veinLocalIndex);
      compound.putInt("TerracubeVeinBlocksPerTick", this.veinBlocksPerTick);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.spreading = compound.getBoolean("TerracubeSpreading");
      this.spreadFinished = compound.getBoolean("TerracubeSpreadFinished");
      if (compound.contains("TerracubeSpreadOriginX")) {
         int ox = compound.getInt("TerracubeSpreadOriginX");
         int oy = compound.getInt("TerracubeSpreadOriginY");
         int oz = compound.getInt("TerracubeSpreadOriginZ");
         this.spreadOrigin = new BlockPos(ox, oy, oz);
      } else {
         this.spreadOrigin = this.blockPosition();
      }

      this.spreadIndex = compound.getInt("TerracubeSpreadIndex");
      this.spreadBlocksPerTick = Math.max(1, compound.getInt("TerracubeSpreadBlocksPerTick"));
      this.veining = compound.getBoolean("TerracubeVeining");
      this.veinCount = compound.getInt("TerracubeVeinCount");
      this.veinIndex = compound.getInt("TerracubeVeinIndex");
      this.veinStep = compound.getInt("TerracubeVeinStep");
      this.veinLocalIndex = compound.getInt("TerracubeVeinLocalIndex");
      this.veinBlocksPerTick = Math.max(1, compound.getInt("TerracubeVeinBlocksPerTick"));
      if (this.spreading) {
         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
         this.setNoGravity(false);
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (!this.initialDespawnGateChecked) {
            this.initialDespawnGateChecked = true;
            if (this.level() instanceof ServerLevel sl && this.shouldInitialDespawn(sl)) {
               this.discard();
               return;
            }
         }

         if (this.tickCount % 100 == 0 && this.level() instanceof ServerLevel sl) {
            this.emitSonarPing(sl);
         }

         if (!this.spreading && this.level() instanceof ServerLevel sl) {
            if (this.submergedSnapCooldown > 0) {
               this.submergedSnapCooldown--;
            } else if (isSubmergedInAnyFluid(sl, this)) {
               boolean snapped = this.snapToFirstSolidBelow(sl);
               this.submergedSnapCooldown = snapped ? 20 : 10;
               if (snapped && !this.spreading) {
                  return;
               }
            }
         }

         if (this.spreading) {
            this.setNoGravity(false);
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            if (this.level() instanceof ServerLevel slx) {
               TerracubeRuntime.doSpreadTick(this, slx);
            }
         } else {
            if (this.onGround() || this.horizontalCollision || this.verticalCollision) {
               TerracubeRuntime.explodeConvertAndBeginSpread(this);
               this.setNoGravity(false);
               this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            }
         }
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 100.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
   }

   private static boolean isSubmergedInAnyFluid(ServerLevel level, Mob e) {
      BlockPos feet = e.blockPosition();
      BlockPos mid = BlockPos.containing(e.getX(), e.getY() + (double)e.getBbHeight() * 0.5, e.getZ());
      BlockPos eyes = BlockPos.containing(e.getX(), e.getEyeY(), e.getZ());
      return !level.getFluidState(feet).isEmpty() || !level.getFluidState(mid).isEmpty() || !level.getFluidState(eyes).isEmpty();
   }

   private boolean shouldInitialDespawn(ServerLevel level) {
      if (!level.dimension().equals(Level.OVERWORLD)) {
         return false;
      } else {
         return ProbeBanHandler.isProbeBanActive(level) ? true : this.hasPlayerWithinInitialDespawnRadius(level);
      }
   }

   private boolean hasPlayerWithinInitialDespawnRadius(ServerLevel level) {
      for (ServerPlayer player : level.players()) {
         if (player != null
            && !player.isRemoved()
            && player.isAlive()
            && player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
            && this.distanceToSqr(player) <= 2304.0) {
            return true;
         }
      }

      return false;
   }

   private void emitSonarPing(ServerLevel level) {
      Vec3 origin = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);
      VfxWaveManager.startPingWave(level, origin, 16.0, 60);
      SoundEvent sonar = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "sonar"));
      if (sonar != null) {
         level.playSound(null, this.getX(), this.getY(0.5), this.getZ(), sonar, SoundSource.HOSTILE, 1.0F, 1.0F);
      }
   }

   private boolean snapToFirstSolidBelow(ServerLevel level) {
      BlockPos start = this.blockPosition();
      int x = start.getX();
      int z = start.getZ();
      int minY = level.getMinBuildHeight();
      int maxScan = 384;
      MutableBlockPos mp = new MutableBlockPos(x, start.getY(), z);
      int scanned = 0;

      for (int y = start.getY(); y >= minY && scanned++ < 384; y--) {
         mp.setY(y);
         BlockState belowState = level.getBlockState(mp);
         if (!belowState.getCollisionShape(level, mp).isEmpty()) {
            BlockPos target = mp.above();
            if (level.getBlockState(target).getCollisionShape(level, target).isEmpty()) {
               double newY = (double)target.getY() + 0.01;
               if (level.noCollision(this, this.getBoundingBox().move(0.0, newY - this.getY(), 0.0))) {
                  this.teleportTo(this.getX(), newY, this.getZ());
                  this.setDeltaMovement(0.0, 0.0, 0.0);
                  this.fallDistance = 0.0F;
                  return true;
               }
            }
         }
      }

      return false;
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
      if (this.deathTime == 1) {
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

   static {
      ArrayList<int[]> tmp = new ArrayList<>();

      for (int dx = -9; dx <= 9; dx++) {
         for (int dy = -9; dy <= 9; dy++) {
            for (int dz = -9; dz <= 9; dz++) {
               int d2 = dx * dx + dy * dy + dz * dz;
               if (d2 <= 81) {
                  tmp.add(new int[]{dx, dy, dz, d2});
               }
            }
         }
      }

      tmp.sort(Comparator.comparingInt(ax -> ax[3]));
      SPREAD_OFF_X = new int[tmp.size()];
      SPREAD_OFF_Y = new int[tmp.size()];
      SPREAD_OFF_Z = new int[tmp.size()];

      for (int i = 0; i < tmp.size(); i++) {
         int[] a = tmp.get(i);
         SPREAD_OFF_X[i] = a[0];
         SPREAD_OFF_Y[i] = a[1];
         SPREAD_OFF_Z[i] = a[2];
      }
   }
}
