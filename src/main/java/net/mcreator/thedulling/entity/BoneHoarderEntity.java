package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.BurrowCoordinator;
import net.mcreator.thedulling.BurrowTunnelMapper;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.event.BoneSpikeScheduler;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.world.VanityRumbleManager;
import net.mcreator.thedulling.world.VanityWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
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

public class BoneHoarderEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(BoneHoarderEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(BoneHoarderEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(BoneHoarderEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Boolean> CASTING_IDLE = SynchedEntityData.defineId(BoneHoarderEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Float> SYNCED_BODY_YAW = SynchedEntityData.defineId(BoneHoarderEntity.class, EntityDataSerializers.FLOAT);
   private static final int BURROW_COOLDOWN_TICKS = 100;
   private static final int BURROW_DESCEND_TICKS = 35;
   private static final int BURROW_HIDDEN_TICKS = 20;
   private static final int BURROW_TELEGRAPH_TICKS = 35;
   private static final int BURROW_ASCEND_TICKS = 15;
   private static final int BURROW_CHAIN_BUFFER = 25;
   private static final int BURROW_TUNNEL_SEARCH_RADIUS = 4;
   private static final int BURROW_TUNNEL_VERTICAL_SCAN = 18;
   private static final int BURROW_TUNNEL_MAX_NODES = 512;
   private static final int BURROW_TUNNEL_MAX_RESULTS = 8;
   private static final int BURROW_EMERGE_SEPARATION_BLOCKS = 3;
   private static final int ATTACK_MIN_COOLDOWN = 30;
   private static final int ATTACK_MAX_COOLDOWN = 40;
   private static final int SLAM_IMPACT_TICK = 25;
   private static final int SLAM_END_TICK = 40;
   private static final int SOUL_ATTACK_END_TICK = 40;
   private static final int SOUL_BURST_CAST_DELAY = 20;
   private static final int SOUL_BURST_PROJECTILE_COUNT = 6;
   private static final float SOUL_BURST_PROJECTILE_SPEED = 0.85F;
   private static final float SOUL_BURST_PROJECTILE_CONE_HALF_ANGLE = 15.0F;
   private static final double SOUL_BURST_ORIGIN_DISTANCE = 2.0;
   private static final double SOUL_BURST_POSITION_HALF_ANGLE = 45.0;
   private static final int SPIKE_CAST_TICKS = 40;
   private static final int SPIKE_RING_COUNT = 6;
   private static final float BODY_TURN_SPEED = 10.0F;
   private static final float CLIENT_BODY_TURN_SPEED = 9.0F;
   private static final float SYNCED_YAW_EPSILON = 0.25F;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   private boolean playedAttackAnimationForSwing;
   public String animationprocedure = "empty";
   private BoneHoarderEntity.BurrowState burrowState = BoneHoarderEntity.BurrowState.NONE;
   private int burrowTicks = 0;
   private int burrowCooldown = 100;
   private int burrowHiddenTicks = 0;
   private Vec3 burrowSurfacePos = null;
   private Vec3 burrowHiddenPos = null;
   private BlockPos burrowGroundBlock = null;
   private BlockPos burrowSourceGroundBlock = null;
   private BoneHoarderEntity.BossAttack currentAttack = BoneHoarderEntity.BossAttack.NONE;
   private BoneHoarderEntity.BossAttack lastAttack = BoneHoarderEntity.BossAttack.NONE;
   private int attackTick = 0;
   private int attackCooldown = 30;
   private int castingIdleTicks = 0;
   private float frozenAttackYaw = 0.0F;
   private boolean slamDidImpact = false;
   private boolean spikeRingsScheduled = false;
   private int spikeRingAttackEndTick = 120;
   private final List<BoneHoarderEntity.PendingSoulBurst> pendingSoulBursts = new ArrayList<>();
   String prevAnim = "empty";

   public BoneHoarderEntity(SpawnEntity packet, Level world) {
      this((EntityType<BoneHoarderEntity>)ThedullingModEntities.BONE_HOARDER.get(), world);
   }

   public BoneHoarderEntity(EntityType<BoneHoarderEntity> type, Level world) {
      super(type, world);
      this.xpReward = 3000;
      this.setNoAi(false);
      this.setMaxUpStep(0.0F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "bone_hoarder6");
      this.entityData.define(CASTING_IDLE, false);
      this.entityData.define(SYNCED_BODY_YAW, 0.0F);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean isCastingIdle() {
      return (Boolean)this.entityData.get(CASTING_IDLE);
   }

   private void setCastingIdle(boolean casting) {
      this.entityData.set(CASTING_IDLE, casting);
   }

   private void startCastingIdle(int ticks) {
      this.castingIdleTicks = Math.max(this.castingIdleTicks, ticks);
      this.setCastingIdle(true);
   }

   public boolean isBurrowHidden() {
      return this.burrowState == BoneHoarderEntity.BurrowState.HIDDEN || this.burrowState == BoneHoarderEntity.BurrowState.TELEGRAPHING;
   }

   public boolean isBurrowingOrHidden() {
      return this.burrowState != BoneHoarderEntity.BurrowState.NONE;
   }

   public boolean isBusyWithAttack() {
      return this.currentAttack != BoneHoarderEntity.BossAttack.NONE;
   }

   public boolean isBusy() {
      return this.isBurrowingOrHidden() || this.isBusyWithAttack();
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
                  } else if (entity.getType() == this.getType()) {
                     return false;
                  } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
                     return false;
                  } else {
                     if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) {
                        return false;
                     }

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
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class[0]));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderidle"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   private SoundEvent getBurrowSound() {
      SoundEvent boneSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderburrow"));
      return boneSound != null ? boneSound : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofex_emerge"));
   }

   private SoundEvent getEmergeSound() {
      SoundEvent boneSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderemerge"));
      return boneSound != null ? boneSound : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofex_emerge"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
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
      } else if (source.is(DamageTypes.FALLING_ANVIL)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         return this.isBurrowHidden() ? false : super.hurt(source, amount);
      }
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean isPickable() {
      return !this.isBurrowHidden() && super.isPickable();
   }

   public void push(Entity entity) {
   }

   public void knockback(double strength, double xRatio, double zRatio) {
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("BurrowCooldown", this.burrowCooldown);
      compound.putString("BurrowState", this.burrowState.name());
      compound.putInt("BurrowTicks", this.burrowTicks);
      compound.putInt("BurrowHiddenTicks", this.burrowHiddenTicks);
      compound.putInt("AttackCooldown", this.attackCooldown);
      compound.putString("LastBossAttack", this.lastAttack.name());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("BurrowCooldown")) {
         this.burrowCooldown = compound.getInt("BurrowCooldown");
      }

      if (compound.contains("BurrowState")) {
         try {
            this.burrowState = BoneHoarderEntity.BurrowState.valueOf(compound.getString("BurrowState"));
         } catch (Exception var4) {
            this.burrowState = BoneHoarderEntity.BurrowState.NONE;
         }
      }

      if (compound.contains("BurrowTicks")) {
         this.burrowTicks = compound.getInt("BurrowTicks");
      }

      if (compound.contains("BurrowHiddenTicks")) {
         this.burrowHiddenTicks = compound.getInt("BurrowHiddenTicks");
      }

      if (compound.contains("AttackCooldown")) {
         this.attackCooldown = compound.getInt("AttackCooldown");
      }

      if (compound.contains("LastBossAttack")) {
         try {
            this.lastAttack = BoneHoarderEntity.BossAttack.valueOf(compound.getString("LastBossAttack"));
         } catch (Exception var3) {
            this.lastAttack = BoneHoarderEntity.BossAttack.NONE;
         }
      }

      this.currentAttack = BoneHoarderEntity.BossAttack.NONE;
      this.attackTick = 0;
      this.castingIdleTicks = 0;
      this.setCastingIdle(false);
      this.pendingSoulBursts.clear();
      if (this.burrowState != BoneHoarderEntity.BurrowState.NONE) {
         this.burrowState = BoneHoarderEntity.BurrowState.NONE;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.burrowCooldown = 20;
         this.setInvisible(false);
         this.noPhysics = false;
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide()) {
         this.tickClientBodyFacing();
      } else {
         if (this.level() instanceof ServerLevel server) {
            BurrowCoordinator.prune(server);
         }

         this.getNavigation().stop();
         Vec3 vel = this.getDeltaMovement();
         if (Math.abs(vel.x) > 1.0E-4 || Math.abs(vel.z) > 1.0E-4 || Math.abs(vel.y) > 1.0E-4) {
            this.setDeltaMovement(0.0, 0.0, 0.0);
         }

         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            if (this.currentAttack == BoneHoarderEntity.BossAttack.SLAM) {
               this.applyFrozenAttackRotation();
            } else {
               this.faceTarget(target);
            }
         }

         this.updateBurrowLogic();
         this.updateAttackCycler();
         this.setInvisible(this.isBurrowHidden());
         this.noPhysics = this.burrowState != BoneHoarderEntity.BurrowState.NONE;
      }
   }

   private void tickClientBodyFacing() {
      float syncedYaw = (Float)this.entityData.get(SYNCED_BODY_YAW);
      float nextYaw = Mth.approachDegrees(this.getYRot(), syncedYaw, 9.0F);
      this.applyFullBodyYaw(nextYaw, false);
   }

   private void applyFullBodyYaw(float yaw, boolean snapOldYaw) {
      yaw = Mth.wrapDegrees(yaw);
      if (snapOldYaw) {
         this.yRotO = yaw;
         this.yBodyRotO = yaw;
         this.yHeadRotO = yaw;
      } else {
         this.yRotO = this.getYRot();
         this.yBodyRotO = this.yBodyRot;
         this.yHeadRotO = this.yHeadRot;
      }

      this.setYRot(yaw);
      this.yBodyRot = yaw;
      this.setYHeadRot(yaw);
   }

   private void syncBodyYaw(float yaw) {
      yaw = quantizeYaw(yaw);
      float old = (Float)this.entityData.get(SYNCED_BODY_YAW);
      if (Math.abs(Mth.wrapDegrees(yaw - old)) >= 0.25F) {
         this.entityData.set(SYNCED_BODY_YAW, yaw);
      }
   }

   private static float yawFromDelta(double dx, double dz) {
      return (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
   }

   private static float quantizeYaw(float yaw) {
      return (float)Math.round(Mth.wrapDegrees(yaw) * 4.0F) / 4.0F;
   }

   private void faceTarget(LivingEntity target) {
      if (target != null && target.isAlive()) {
         double dx = target.getX() - this.getX();
         double dz = target.getZ() - this.getZ();
         if (!(dx * dx + dz * dz < 1.0E-4)) {
            float desiredYaw = yawFromDelta(dx, dz);
            float nextYaw = Mth.approachDegrees(this.getYRot(), desiredYaw, 10.0F);
            this.applyFullBodyYaw(nextYaw, false);
            this.syncBodyYaw(nextYaw);
         }
      }
   }

   private void applyFrozenAttackRotation() {
      this.applyFullBodyYaw(this.frozenAttackYaw, false);
      this.syncBodyYaw(this.frozenAttackYaw);
   }

   private Vec3 horizontalForwardFromYaw(float yaw) {
      float radians = yaw * (float) (Math.PI / 180.0);
      return new Vec3((double)(-Mth.sin(radians)), 0.0, (double)Mth.cos(radians)).normalize();
   }

   private void updateAttackCycler() {
      this.tickCastingIdle();
      this.tickPendingSoulBursts();
      if (this.currentAttack != BoneHoarderEntity.BossAttack.NONE) {
         this.tickCurrentAttack();
      } else if (!this.isBurrowingOrHidden()) {
         LivingEntity target = this.getTarget();
         if (target == null || !target.isAlive()) {
            this.attackCooldown = 30;
         } else if (this.attackCooldown > 0) {
            this.attackCooldown--;
         } else {
            this.startRandomAttack(target);
         }
      }
   }

   private void tickCastingIdle() {
      if (this.castingIdleTicks > 0) {
         this.castingIdleTicks--;
         if (this.castingIdleTicks <= 0) {
            this.setCastingIdle(false);
         }
      }
   }

   private void startRandomAttack(LivingEntity target) {
      BoneHoarderEntity.BossAttack selected;
      do {
         int roll = this.random.nextInt(3);

         selected = switch (roll) {
            case 0 -> BoneHoarderEntity.BossAttack.SLAM;
            case 1 -> BoneHoarderEntity.BossAttack.SOUL_BURST;
            default -> BoneHoarderEntity.BossAttack.SPIKE_RINGS;
         };
      } while (selected == this.lastAttack);

      this.currentAttack = selected;
      this.attackTick = 0;
      this.slamDidImpact = false;
      this.spikeRingsScheduled = false;
      this.getNavigation().stop();
      if (selected == BoneHoarderEntity.BossAttack.SLAM) {
         this.startSlamAttack();
      } else if (selected == BoneHoarderEntity.BossAttack.SOUL_BURST) {
         this.startSoulBurstAttack();
      } else if (selected == BoneHoarderEntity.BossAttack.SPIKE_RINGS) {
         this.startSpikeRingAttack();
      }
   }

   private void startSlamAttack() {
      this.frozenAttackYaw = this.getYRot();
      this.applyFullBodyYaw(this.frozenAttackYaw, true);
      this.syncBodyYaw(this.frozenAttackYaw);
      this.swing(InteractionHand.MAIN_HAND);
   }

   private void startSoulBurstAttack() {
      this.startCastingIdle(30);
   }

   private void startSpikeRingAttack() {
      this.startCastingIdle(40);
      SoundEvent growl = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hoardergrowl"));
      if (growl != null) {
         this.level().playSound(null, this.blockPosition(), growl, this.getSoundSource(), 1.8F, 0.85F + this.random.nextFloat() * 0.12F);
      }
   }

   private void tickCurrentAttack() {
      this.attackTick++;
      if (this.currentAttack == BoneHoarderEntity.BossAttack.SLAM) {
         this.tickSlamAttack();
      } else if (this.currentAttack == BoneHoarderEntity.BossAttack.SOUL_BURST) {
         this.tickSoulBurstAttack();
      } else if (this.currentAttack == BoneHoarderEntity.BossAttack.SPIKE_RINGS) {
         this.tickSpikeRingAttack();
      }
   }

   private void tickSlamAttack() {
      this.applyFrozenAttackRotation();
      if (!this.slamDidImpact && this.attackTick >= 25) {
         this.slamDidImpact = true;
         this.performSlamImpact();
      }

      if (this.attackTick >= 40) {
         this.endCurrentAttack();
      }
   }

   private void performSlamImpact() {
      if (this.level() instanceof ServerLevel server) {
         Vec3 var5 = this.horizontalForwardFromYaw(this.frozenAttackYaw);
         Vec3 impact = this.position().add(var5.scale(5.0));
         impact = new Vec3(impact.x, this.getY() + 0.1, impact.z);
         SoundEvent impactSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "impact"));
         if (impactSound != null) {
            server.playSound(null, impact.x, impact.y, impact.z, impactSound, SoundSource.HOSTILE, 2.0F, 0.85F + this.random.nextFloat() * 0.12F);
         }

         this.spawnBoneBurst(server, impact.x, impact.y + 0.15, impact.z, 72, 1.9, 0.22, 0.65, 0.38, 0.95);
         this.triggerImpactScreenShake(server, impact.x, impact.y, impact.z);
         server.explode(this, impact.x, impact.y, impact.z, 5.0F, ExplosionInteraction.MOB);
      }
   }

   private void triggerImpactScreenShake(ServerLevel server, double x, double y, double z) {
      if (DullingNetwork.CHANNEL != null) {
         DullingNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(x, y, z, 34.0, server.dimension())), new ScreenShakeS2CPacket(8, 1.45F));
      }
   }

   private void tickSoulBurstAttack() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive() && (this.attackTick == 1 || this.attackTick == 6 || this.attackTick == 11)) {
         this.createSoulBurstAroundSelf(target);
      }

      if (this.attackTick >= 40) {
         this.endCurrentAttack();
      }
   }

   private void createSoulBurstAroundSelf(LivingEntity target) {
      if (this.level() instanceof ServerLevel server) {
         Vec3 var10 = this.horizontalDirectionToTarget(target);
         double randomOffset = (this.random.nextDouble() * 2.0 - 1.0) * Math.toRadians(45.0);
         Vec3 dir = this.rotateHorizontal(var10, randomOffset).normalize();
         Vec3 origin = this.position().add(dir.scale(2.0)).add(0.0, (double)this.getBbHeight() * 0.68, 0.0);
         SoundEvent charge = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowcharge"));
         if (charge != null) {
            server.playSound(null, origin.x, origin.y, origin.z, charge, SoundSource.HOSTILE, 1.2F, 0.95F + this.random.nextFloat() * 0.12F);
         }

         NullifierCollapseVfxEntity fx = new NullifierCollapseVfxEntity(
            (EntityType<NullifierCollapseVfxEntity>)ThedullingModEntities.NULLIFIER_COLLAPSE_VFX.get(), server
         );
         fx.configureCoreOnly(0.65F, 15, 5);
         fx.moveTo(origin.x, origin.y, origin.z, this.getYRot(), this.getXRot());
         server.addFreshEntity(fx);
         this.pendingSoulBursts.add(new BoneHoarderEntity.PendingSoulBurst(origin, target.getUUID(), 20));
      }
   }

   private Vec3 horizontalDirectionToTarget(LivingEntity target) {
      Vec3 dir = new Vec3(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
      return dir.lengthSqr() < 1.0E-4 ? this.horizontalForwardFromYaw(this.getYRot()) : dir.normalize();
   }

   private Vec3 rotateHorizontal(Vec3 dir, double radians) {
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      double x = dir.x * cos - dir.z * sin;
      double z = dir.x * sin + dir.z * cos;
      return new Vec3(x, 0.0, z);
   }

   private void tickPendingSoulBursts() {
      if (this.level() instanceof ServerLevel server) {
         for (int var6 = this.pendingSoulBursts.size() - 1; var6 >= 0; var6--) {
            BoneHoarderEntity.PendingSoulBurst pending = this.pendingSoulBursts.get(var6);
            pending.delay--;
            if (pending.delay <= 0) {
               Entity targetEntity = server.getEntity(pending.targetUuid);
               if (targetEntity instanceof LivingEntity) {
                  LivingEntity living = (LivingEntity)targetEntity;
                  if (living.isAlive()) {
                     this.fireSoulBurst(server, pending.origin, living);
                  }
               }

               this.pendingSoulBursts.remove(var6);
            }
         }
      }
   }

   private void fireSoulBurst(ServerLevel server, Vec3 origin, LivingEntity target) {
      SoundEvent explosion = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowexplosion"));
      if (explosion != null) {
         server.playSound(null, origin.x, origin.y, origin.z, explosion, SoundSource.HOSTILE, 1.2F, 0.95F + this.random.nextFloat() * 0.12F);
      }

      Vec3 baseDirection = target.getEyePosition().subtract(origin);
      if (!(baseDirection.lengthSqr() < 1.0E-4)) {
         baseDirection = baseDirection.normalize();
         EntityType<?> projectileType = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "tortured_soul"));
         if (projectileType != null) {
            for (int i = 0; i < 6; i++) {
               if (projectileType.create(server) instanceof Projectile projectile) {
                  Vec3 shotDirection = this.randomDirectionInCone(baseDirection, 15.0F);
                  projectile.setOwner(this);
                  projectile.setPos(origin.x, origin.y, origin.z);
                  projectile.shoot(shotDirection.x, shotDirection.y, shotDirection.z, 0.85F, 0.0F);
                  server.addFreshEntity(projectile);
               }
            }
         }
      }
   }

   private Vec3 randomDirectionInCone(Vec3 baseDirection, float halfAngleDegrees) {
      Vec3 forward = baseDirection.normalize();
      Vec3 helper = Math.abs(forward.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 right = forward.cross(helper).normalize();
      Vec3 up = right.cross(forward).normalize();
      double maxAngle = Math.toRadians((double)halfAngleDegrees);
      double angle = this.random.nextDouble() * maxAngle;
      double spin = this.random.nextDouble() * Math.PI * 2.0;
      double radial = Math.sin(angle);
      double forwardScale = Math.cos(angle);
      Vec3 offset = right.scale(Math.cos(spin) * radial).add(up.scale(Math.sin(spin) * radial));
      return forward.scale(forwardScale).add(offset).normalize();
   }

   private void tickSpikeRingAttack() {
      if (this.attackTick <= 40) {
         this.spawnEffectCloud();
      }

      if (!this.spikeRingsScheduled && this.attackTick >= 40) {
         this.spikeRingsScheduled = true;
         int maxDelay = this.scheduleBoneSpikeRings();
         this.spikeRingAttackEndTick = 40 + maxDelay + 25;
      }

      if (this.attackTick >= this.spikeRingAttackEndTick) {
         this.endCurrentAttack();
      }
   }

   private void spawnEffectCloud() {
      if (this.level() instanceof ServerLevel server) {
         server.sendParticles(
            (SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(),
            this.getX(),
            this.getY() + (double)this.getBbHeight() * 0.52,
            this.getZ(),
            8,
            (double)this.getBbWidth() * 0.75,
            (double)this.getBbHeight() * 0.35,
            (double)this.getBbWidth() * 0.75,
            0.025
         );
      }
   }

   private int scheduleBoneSpikeRings() {
      if (!(this.level() instanceof ServerLevel server)) {
         return 0;
      } else {
         HashMap<Integer, Integer> var28 = new HashMap<>();
         int maxDelay = 0;
         double centerX = this.getX();
         double centerY = this.getY();
         double centerZ = this.getZ();

         for (int ring = 0; ring < 6; ring++) {
            double t = (double)ring / 5.0;
            double radius = Mth.lerp(t, 2.0, 8.0);
            int spikeCount = 8 + ring * 4;
            int ringBaseDelay = ring * 5;
            double angleOffset = this.random.nextDouble() * Math.PI * 2.0;

            for (int i = 0; i < spikeCount; i++) {
               double angle = angleOffset + (Math.PI * 2) * (double)i / (double)spikeCount;
               double sx = centerX + Math.cos(angle) * radius;
               double sz = centerZ + Math.sin(angle) * radius;
               Integer groundY = findGroundYAt(server, sx, centerY + 2.0, sz);
               if (groundY != null) {
                  int delay = ringBaseDelay + i / 2;

                  while (var28.getOrDefault(delay, 0) >= 2) {
                     delay++;
                  }

                  var28.put(delay, var28.getOrDefault(delay, 0) + 1);
                  maxDelay = Math.max(maxDelay, delay);
                  BoneSpikeScheduler.queue(server, sx, groundY, sz, this, delay, true);
               }
            }
         }

         return maxDelay;
      }
   }

   private static Integer findGroundYAt(ServerLevel level, double x, double startY, double z) {
      int ix = Mth.floor(x);
      int iz = Mth.floor(z);
      int maxY = Mth.clamp(Mth.floor(startY), level.getMinBuildHeight(), level.getMaxBuildHeight() - 2);
      int minY = level.getMinBuildHeight();

      for (int y = maxY; y >= minY; y--) {
         BlockPos pos = new BlockPos(ix, y, iz);
         if (!level.hasChunkAt(pos)) {
            return null;
         }

         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.isCollisionShapeFullBlock(level, pos)) {
            return y;
         }
      }

      return null;
   }

   private void endCurrentAttack() {
      this.lastAttack = this.currentAttack;
      this.currentAttack = BoneHoarderEntity.BossAttack.NONE;
      this.attackTick = 0;
      this.slamDidImpact = false;
      this.spikeRingsScheduled = false;
      this.attackCooldown = 30 + this.random.nextInt(11);
   }

   private void updateBurrowLogic() {
      if (this.burrowState != BoneHoarderEntity.BurrowState.NONE
         && this.burrowState != BoneHoarderEntity.BurrowState.ASCENDING
         && this.shouldAbortCurrentBurrow()) {
         this.abortBurrowAndEmerge();
      }

      switch (this.burrowState) {
         case NONE:
            this.handleUnburrowedState();
            break;
         case DESCENDING:
            this.handleDescendingState();
            break;
         case HIDDEN:
            this.handleHiddenState();
            break;
         case TELEGRAPHING:
            this.handleTelegraphState();
            break;
         case ASCENDING:
            this.handleAscendingState();
      }
   }

   private void handleUnburrowedState() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         if (this.burrowCooldown > 0) {
            this.burrowCooldown--;
         }

         if (this.currentAttack == BoneHoarderEntity.BossAttack.NONE) {
            if (this.burrowCooldown <= 0) {
               this.beginBurrowDescent();
            }
         }
      } else {
         this.burrowCooldown = 100;
      }
   }

   private void beginBurrowDescent() {
      this.burrowState = BoneHoarderEntity.BurrowState.DESCENDING;
      this.burrowTicks = 0;
      this.getNavigation().stop();
      this.burrowSurfacePos = this.position();
      BlockPos currentGround = this.findVisibleEmergenceGround(this.getX(), this.getY(), this.getZ());
      if (currentGround == null) {
         currentGround = this.blockPosition().below();
      }

      this.burrowSourceGroundBlock = currentGround.immutable();
      this.burrowGroundBlock = currentGround.immutable();
      this.burrowHiddenPos = this.burrowSurfacePos.subtract(0.0, (double)this.getBbHeight() + 0.25, 0.0);
      SoundEvent burrowSound = this.getBurrowSound();
      if (burrowSound != null) {
         this.level().playSound(null, this.blockPosition(), burrowSound, this.getSoundSource(), 2.0F, 0.9F + this.random.nextFloat() * 0.1F);
      }
   }

   private void handleDescendingState() {
      this.burrowTicks++;
      double t = Math.min(1.0, (double)this.burrowTicks / 35.0);
      Vec3 pos = lerpVec(this.burrowSurfacePos, this.burrowHiddenPos, t);
      this.setPos(pos.x, pos.y, pos.z);
      this.spawnBurrowDebris(18);
      if (this.burrowTicks >= 35) {
         this.burrowState = BoneHoarderEntity.BurrowState.HIDDEN;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 20;
         this.setInvisible(true);
      }
   }

   private void handleHiddenState() {
      if (this.burrowHiddenPos != null) {
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
      }

      if (this.burrowHiddenTicks > 0) {
         this.burrowHiddenTicks--;
      } else {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            this.beginTelegraphUnderTarget(target);
         } else {
            this.beginTelegraphAtCurrentPosition();
         }
      }
   }

   private boolean shouldAbortCurrentBurrow() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         if (target.level() != this.level()) {
            return true;
         } else {
            if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
               return true;
            }

            return false;
         }
      } else {
         return true;
      }
   }

   private void abortBurrowAndEmerge() {
      BurrowCoordinator.clearOwner(this.getUUID());
      BlockPos ground = this.burrowGroundBlock;
      double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY() + (double)this.getBbHeight();
      if (ground == null || !this.hasVisibleSurfaceAbove(ground)) {
         ground = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
      }

      if (ground == null) {
         this.burrowState = BoneHoarderEntity.BurrowState.NONE;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.setInvisible(false);
         this.noPhysics = false;
         this.burrowCooldown = 100;
         this.burrowSourceGroundBlock = null;
      } else {
         double sx = (double)ground.getX() + 0.5;
         double sy = (double)ground.getY() + 1.0;
         double sz = (double)ground.getZ() + 0.5;
         this.burrowGroundBlock = ground.immutable();
         this.burrowSurfacePos = new Vec3(sx, sy, sz);
         this.burrowHiddenPos = this.position();
         this.burrowState = BoneHoarderEntity.BurrowState.ASCENDING;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.setInvisible(false);
         this.playBurrowEmergeEffects();
      }
   }

   private boolean hasVisibleSurfaceAbove(BlockPos ground) {
      if (this.level() instanceof ServerLevel server && ground != null) {
         BlockState state = server.getBlockState(ground);
         if (state.isAir()) {
            return false;
         }

         if (!state.getFluidState().isEmpty()) {
            return false;
         }

         if (!state.blocksMotion()) {
            return false;
         }

         if (!state.isFaceSturdy(server, ground, Direction.UP)) {
            return false;
         }

         BlockPos above = ground.above();
         BlockState aboveState = server.getBlockState(above);
         if (!aboveState.getFluidState().isEmpty()) {
            return false;
         }

         if (!aboveState.getCollisionShape(server, above).isEmpty()) {
            return false;
         }

         return true;
      }

      return false;
   }

   private BlockPos findVisibleEmergenceGround(double x, double startY, double z) {
      if (this.level() instanceof ServerLevel server) {
         int var14 = Mth.floor(x);
         int iz = Mth.floor(z);
         int maxY = Mth.clamp(Mth.floor(startY), server.getMinBuildHeight(), server.getMaxBuildHeight() - 2);
         int minY = server.getMinBuildHeight();
         MutableBlockPos cursor = new MutableBlockPos();

         for (int y = maxY; y >= minY; y--) {
            cursor.set(var14, y, iz);
            if (this.hasVisibleSurfaceAbove(cursor)) {
               return cursor.immutable();
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private void beginTelegraphAtGround(BlockPos ground) {
      if (ground == null) {
         this.beginTelegraphAtCurrentPosition();
      } else {
         double sx = (double)ground.getX() + 0.5;
         double sy = (double)ground.getY() + 1.0;
         double sz = (double)ground.getZ() + 0.5;
         this.burrowGroundBlock = ground.immutable();
         this.burrowSurfacePos = new Vec3(sx, sy, sz);
         this.burrowHiddenPos = new Vec3(sx, sy - (double)this.getBbHeight() - 0.25, sz);
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
         this.startEmergenceTelegraph();
      }
   }

   private void beginTelegraphAtCurrentPosition() {
      double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY() + (double)this.getBbHeight();
      BlockPos ground = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
      if (ground == null) {
         ground = this.burrowGroundBlock != null ? this.burrowGroundBlock : this.blockPosition().below();
      }

      this.beginTelegraphAtGround(ground);
   }

   private void beginTelegraphUnderTarget(LivingEntity target) {
      if (!(this.level() instanceof ServerLevel server)) {
         this.beginTelegraphAtCurrentPosition();
      } else {
         BlockPos sourceGround = this.burrowSourceGroundBlock;
         if (sourceGround == null || !this.hasVisibleSurfaceAbove(sourceGround)) {
            double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY();
            sourceGround = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
         }

         if (sourceGround == null) {
            this.beginTelegraphAtCurrentPosition();
         } else {
            this.burrowSourceGroundBlock = sourceGround.immutable();
            List<BlockPos> candidates = BurrowTunnelMapper.findConnectedEmergenceGrounds(server, sourceGround, target, 4, 18, 512, 8);
            if (candidates.isEmpty()) {
               this.beginTelegraphAtCurrentPosition();
            } else {
               BurrowCoordinator.Plan plan = BurrowCoordinator.reserve(server, this, target, candidates, 35, 25, 3);
               if (!plan.success || plan.ground == null) {
                  this.beginTelegraphAtCurrentPosition();
               } else if (plan.delayTicks > 0) {
                  this.burrowGroundBlock = plan.ground.immutable();
                  this.burrowHiddenTicks = plan.delayTicks;
               } else {
                  this.beginTelegraphAtGround(plan.ground);
               }
            }
         }
      }
   }

   private void startEmergenceTelegraph() {
      this.burrowState = BoneHoarderEntity.BurrowState.TELEGRAPHING;
      this.burrowTicks = 35;
      SoundEvent burrowSound = this.getBurrowSound();
      if (burrowSound != null) {
         this.level()
            .playSound(
               null,
               this.burrowGroundBlock != null ? this.burrowGroundBlock : BlockPos.containing(this.burrowSurfacePos),
               burrowSound,
               this.getSoundSource(),
               1.5F,
               0.55F + this.random.nextFloat() * 0.1F
            );
      }

      if (this.level() instanceof ServerLevel server) {
         VanityRumbleManager.Settings rumble = new VanityRumbleManager.Settings()
            .radius(5)
            .durationTicks(35)
            .findSolidRange(0, 0)
            .transform(0.01F, 1.06F, 4.0F)
            .requireSturdyBelow(true)
            .jitterY(0.08F, 0.34F)
            .horizJitter(0.06F)
            .updateEveryTicks(2)
            .interpTicks(2, 6)
            .initSpawnsPerTick(220);
         BlockPos rumbleOrigin = this.burrowGroundBlock != null ? this.burrowGroundBlock : BlockPos.containing(this.burrowSurfacePos);
         VanityRumbleManager.start(server, rumbleOrigin, rumble);
      }
   }

   private void handleTelegraphState() {
      if (this.burrowHiddenPos != null) {
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
      }

      this.burrowTicks--;
      if (this.burrowTicks <= 0) {
         this.burrowState = BoneHoarderEntity.BurrowState.ASCENDING;
         this.burrowTicks = 0;
         this.setInvisible(false);
         this.playBurrowEmergeEffects();
      }
   }

   private void playBurrowEmergeEffects() {
      BlockPos origin = this.burrowGroundBlock != null
         ? this.burrowGroundBlock
         : (this.burrowSurfacePos != null ? BlockPos.containing(this.burrowSurfacePos) : this.blockPosition().below());
      SoundEvent emergeSound = this.getEmergeSound();
      if (emergeSound != null) {
         this.level().playSound(null, origin, emergeSound, this.getSoundSource(), 2.0F, 1.0F + this.random.nextFloat() * 0.1F);
      }

      if (this.level() instanceof ServerLevel server) {
         double sx = this.burrowSurfacePos != null ? this.burrowSurfacePos.x : this.getX();
         double sy = this.burrowGroundBlock != null ? (double)this.burrowGroundBlock.getY() + 1.15 : this.getY() + 0.25;
         double sz = this.burrowSurfacePos != null ? this.burrowSurfacePos.z : this.getZ();
         this.spawnBoneBurst(server, sx, sy, sz, 64, 1.7, 0.18, 0.6, 0.32, 0.9);
         VanityWaveManager.Settings wave = new VanityWaveManager.Settings()
            .maxRing(5)
            .stepTicks(2)
            .poleToDiagonalDelayTicks(2)
            .findSolidRange(3, 3)
            .sphericalTerrainFollow(true)
            .includeOrigin(true)
            .heightFalloffPerBlock(0.07F)
            .transform(0.01F, 1.04F, 0.05F)
            .viewRange(64.0F)
            .requireSturdyBelow(true)
            .requireClearAbove(true)
            .anim(0, 4, 1, 8)
            .maxPopsPerTick(192);
         VanityWaveManager.start(server, origin, wave);
      }
   }

   private void handleAscendingState() {
      this.burrowTicks++;
      double t = Math.min(1.0, (double)this.burrowTicks / 15.0);
      Vec3 pos = lerpVec(this.burrowHiddenPos, this.burrowSurfacePos, t);
      this.setPos(pos.x, pos.y, pos.z);
      this.spawnBurrowDebris(24);
      if (this.burrowTicks >= 15) {
         this.burrowState = BoneHoarderEntity.BurrowState.NONE;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.setInvisible(false);
         this.noPhysics = false;
         this.burrowCooldown = 100;
         this.burrowSourceGroundBlock = null;
         if (this.burrowSurfacePos != null) {
            this.setPos(this.burrowSurfacePos.x, this.burrowSurfacePos.y, this.burrowSurfacePos.z);
         }
      }
   }

   private void spawnBurrowDebris(int count) {
      if (this.level() instanceof ServerLevel server) {
         BlockPos particlePos = this.burrowGroundBlock != null ? this.burrowGroundBlock : this.blockPosition().below();
         if (server.hasChunkAt(particlePos)) {
            BlockState state = server.getBlockState(particlePos);
            if (!state.isAir()) {
               double px = this.burrowSurfacePos != null ? this.burrowSurfacePos.x : this.getX();
               double py = this.burrowGroundBlock != null ? (double)this.burrowGroundBlock.getY() + 1.05 : this.getY() + 0.15;
               double pz = this.burrowSurfacePos != null ? this.burrowSurfacePos.z : this.getZ();
               server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), px, py, pz, count, 1.2, 0.18, 1.2, 0.16);
            }
         }
      }
   }

   private void spawnBoneBurst(
      ServerLevel server,
      double cx,
      double cy,
      double cz,
      int count,
      double spawnRadius,
      double horizontalMin,
      double horizontalMax,
      double verticalMin,
      double verticalMax
   ) {
      for (int i = 0; i < count; i++) {
         double angle = this.random.nextDouble() * Math.PI * 2.0;
         double radius = this.random.nextDouble() * spawnRadius;
         double sx = cx + Math.cos(angle) * radius;
         double sz = cz + Math.sin(angle) * radius;
         double horizontalSpeed = horizontalMin + this.random.nextDouble() * Math.max(0.0, horizontalMax - horizontalMin);
         double vx = Math.cos(angle) * horizontalSpeed;
         double vz = Math.sin(angle) * horizontalSpeed;
         double vy = verticalMin + this.random.nextDouble() * Math.max(0.0, verticalMax - verticalMin);
         server.sendParticles((SimpleParticleType)ThedullingModParticleTypes.BONE_PARTICLE.get(), sx, cy, sz, 0, vx, vy, vz, 1.0);
      }
   }

   private static Vec3 lerpVec(Vec3 from, Vec3 to, double t) {
      if (from == null) {
         return to != null ? to : Vec3.ZERO;
      } else {
         return to == null ? from : new Vec3(Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, to.y), Mth.lerp(t, from.z, to.z));
      }
   }

   public static void init() {
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 265.0);
      builder = builder.add(Attributes.ARMOR, 16.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 40.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 5.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         return this.isCastingIdle()
            ? event.setAndContinue(RawAnimation.begin().thenLoop("castingidle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.playedAttackAnimationForSwing = false;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 40L <= this.level().getGameTime()) {
         this.swinging = false;
         this.playedAttackAnimationForSwing = false;
      }

      if (this.swinging && !this.playedAttackAnimationForSwing && event.getController().getAnimationState() == State.STOPPED) {
         this.playedAttackAnimationForSwing = true;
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static enum BossAttack {
      NONE,
      SLAM,
      SOUL_BURST,
      SPIKE_RINGS;
   }

   private static enum BurrowState {
      NONE,
      DESCENDING,
      HIDDEN,
      TELEGRAPHING,
      ASCENDING;
   }

   private static class PendingSoulBurst {
      final Vec3 origin;
      final UUID targetUuid;
      int delay;

      PendingSoulBurst(Vec3 origin, UUID targetUuid, int delay) {
         this.origin = origin;
         this.targetUuid = targetUuid;
         this.delay = delay;
      }
   }
}
