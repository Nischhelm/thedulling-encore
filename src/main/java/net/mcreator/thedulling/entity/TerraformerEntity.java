package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import net.mcreator.thedulling.DefenseWaveManager;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.control.MoveControl.Operation;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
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

public class TerraformerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(TerraformerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(TerraformerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(TerraformerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private final ServerBossEvent bossInfo = new ServerBossEvent(this.getDisplayName(), BossBarColor.WHITE, BossBarOverlay.PROGRESS);
   private static final int BLOCK_EAT_RANGE = 18;
   private static final int BLOCK_SEARCH_RX = 10;
   private static final int BLOCK_SEARCH_RY = 5;
   private static final int BLOCK_SEARCH_RZ = 10;
   private static final int BLOCK_BREAK_COOLDOWN_TICKS = 1;
   private static final int BLOCK_POINTS_FOR_YUM = 150;
   private static final int SEARCH_INTERVAL_TICKS = 10;
   private static final int MAX_BLOCK_SEARCH_RX = 64;
   private static final int MAX_BLOCK_SEARCH_RY = 64;
   private static final int MAX_BLOCK_SEARCH_RZ = 64;
   private static final int SEARCH_EXPAND_STEP = 4;
   private static final int CLUSTER_RADIUS = 2;
   private static final int MAX_CLUSTER_BLOCKS = 8;
   private static final int AUTO_BREAK_RADIUS = 3;
   private static final int AUTO_BREAK_MAX_BLOCKS = 50;
   private static final double AUTO_BREAK_MAX_DIST_SQ = 7.5625;
   private static final int TERRACUBE_SUMMON_COOLDOWN_TICKS = 1200;
   private static final int TERRACUBE_HARD_CAP_NEARBY = 6;
   private static final double TERRACUBE_CAP_RADIUS = 32.0;
   private int terracubeCooldownTicks = 0;
   private boolean terracubePending = false;
   private float defenseWaveDamageAccum = 0.0F;
   private static final float TERRAFORMER_YAW_TURN_DEG_PER_TICK = 1.5F;
   private static final float TERRAFORMER_PITCH_TURN_DEG_PER_TICK = 1.0F;
   private static final int SLOW_LOOK_TARGET_MEMORY_TICKS = 20;
   private Vec3 slowLookTarget = null;
   private int slowLookTargetTicks = 0;
   private static final String SUCTION_TAG = "thedulling_terraformer_suction";
   private static final int SUCTION_MAX_LIFE_TICKS = 40;
   private static final int SUCTION_PULL_INTERVAL = 2;
   private static final double SUCTION_PULL_RANGE = 32.0;
   private int suctionCounter = 0;
   private int suctionPullCooldown = 0;
   private int idleStillTicks = 0;
   private int idleTeleportCooldown = 0;
   private static final TagKey<Block> DULLBLOCK_TAG = TagKey.create(Registries.BLOCK, new ResourceLocation("minecraft", "dullblock"));
   private int blockPoints = 0;
   String prevAnim = "empty";

   public TerraformerEntity(SpawnEntity packet, Level world) {
      this((EntityType<TerraformerEntity>)ThedullingModEntities.TERRAFORMER.get(), world);
   }

   public TerraformerEntity(EntityType<TerraformerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 300;
      this.setNoAi(false);
      this.setMaxUpStep(1.0F);
      this.setPersistenceRequired();
      this.moveControl = new TerraformerEntity.TerraformerSlowFlyingMoveControl(this);
      this.lookControl = new TerraformerEntity.TerraformerSlowLookControl(this);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "terraformer");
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

   protected PathNavigation createNavigation(Level world) {
      return new FlyingPathNavigation(this, world);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new TerraformerEntity.BlockEatingGoal(this));
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(3, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullmoan"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullcrumble"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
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
      } else if (source.is(DamageTypes.FALLING_ANVIL)) {
         return false;
      } else if (source.is(DamageTypes.DRAGON_BREATH)) {
         return false;
      } else if (source.is(DamageTypes.WITHER)) {
         return false;
      } else if (source.is(DamageTypes.WITHER_SKULL)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         float before = this.getHealth();
         boolean hurt = super.hurt(source, amount);
         if (hurt && !this.level().isClientSide) {
            float actualDamageTaken = Math.max(0.0F, before - this.getHealth());
            if (actualDamageTaken > 0.0F && this.level() instanceof ServerLevel serverLevel) {
               this.defenseWaveDamageAccum += actualDamageTaken;

               while (this.defenseWaveDamageAccum >= 40.0F) {
                  this.defenseWaveDamageAccum -= 40.0F;
                  DefenseWaveManager.start(serverLevel, this.position());
               }
            }
         }

         return hurt;
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("BlockPoints", this.blockPoints);
      compound.putInt("TerracubeCooldown", this.terracubeCooldownTicks);
      compound.putBoolean("TerracubePending", this.terracubePending);
      compound.putInt("SuctionCounter", this.suctionCounter);
      compound.putFloat("DefenseWaveDamageAccum", this.defenseWaveDamageAccum);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("BlockPoints")) {
         this.blockPoints = compound.getInt("BlockPoints");
      }

      if (compound.contains("TerracubeCooldown")) {
         this.terracubeCooldownTicks = compound.getInt("TerracubeCooldown");
      }

      if (compound.contains("TerracubePending")) {
         this.terracubePending = compound.getBoolean("TerracubePending");
      }

      if (compound.contains("SuctionCounter")) {
         this.suctionCounter = compound.getInt("SuctionCounter");
      }

      if (compound.contains("DefenseWaveDamageAccum")) {
         this.defenseWaveDamageAccum = compound.getFloat("DefenseWaveDamageAccum");
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.5F);
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossInfo.addPlayer(player);
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      super.stopSeenByPlayer(player);
      this.bossInfo.removePlayer(player);
   }

   public void customServerAiStep() {
      super.customServerAiStep();
      this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   private void initSuctionBlockDisplay(BlockDisplay bd, BlockState state) {
      CompoundTag tag = bd.saveWithoutId(new CompoundTag());
      tag.put("block_state", NbtUtils.writeBlockState(state));
      tag.putInt("interpolation_duration", 2);
      tag.putInt("teleport_duration", 2);
      bd.load(tag);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      if (!this.level().isClientSide) {
         this.tickSlowTerraformerRotation();
         this.autoBreakNearbyBlocks();
         if (this.terracubeCooldownTicks > 0) {
            this.terracubeCooldownTicks--;
         }

         if (this.terracubePending && this.terracubeCooldownTicks <= 0) {
            if (this.trySpawnTerracubeWithCap()) {
               this.terracubePending = false;
               this.terracubeCooldownTicks = 1200;
            } else {
               this.terracubeCooldownTicks = 40;
            }
         }

         this.tickSuctionDisplays();
         Vec3 motion = this.getDeltaMovement();
         double speedSq = motion.lengthSqr();
         if (speedSq < 4.0E-4) {
            this.idleStillTicks++;
         } else {
            this.idleStillTicks = 0;
            if (this.idleTeleportCooldown > 0) {
               this.idleTeleportCooldown--;
            }
         }

         if (this.idleStillTicks > 40) {
            if (this.idleTeleportCooldown <= 0) {
               this.idleTeleportCooldown = 60 + this.getRandom().nextInt(60);
               this.tryRandomIdleTeleport();
            } else {
               this.idleTeleportCooldown--;
            }
         }
      }
   }

   private boolean trySpawnTerracubeWithCap() {
      if (this.level() instanceof ServerLevel serverLevel) {
         int nearby = serverLevel.getEntitiesOfClass(ProbeEntity.class, this.getBoundingBox().inflate(32.0), e -> e.isAlive()).size();
         if (nearby >= 6) {
            return false;
         } else if (((EntityType)ThedullingModEntities.PROBE.get()).create(serverLevel) instanceof ProbeEntity cube) {
            cube.moveTo(this.getX(), this.getY() + 1.0, this.getZ(), this.getYRot(), this.getXRot());
            serverLevel.addFreshEntity(cube);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.5);
      builder = builder.add(Attributes.MAX_HEALTH, 370.0);
      builder = builder.add(Attributes.ARMOR, 9.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.FLYING_SPEED, 0.5);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("animation")) : PlayState.STOP;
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

   public int getBlockPoints() {
      return this.blockPoints;
   }

   private void addBlockPoint() {
      int previous = this.blockPoints++;
      if (!this.level().isClientSide) {
         int prevTier = previous / 150;
         int newTier = this.blockPoints / 150;
         if (newTier > prevTier) {
            int thresholdsGained = newTier - prevTier;
            this.terracubePending = true;
            this.heal(20.0F * (float)thresholdsGained);
            if (this.level() instanceof ServerLevel serverLevel) {
               for (ServerPlayer player : serverLevel.players()) {
                  player.sendSystemMessage(Component.literal("<Terraformer> yum"));
               }
            }
         }
      }
   }

   void onBlockEatenInternal(BlockPos pos) {
      this.addBlockPoint();
   }

   private void autoBreakNearbyBlocks() {
      Level level = this.level();
      if (level instanceof ServerLevel serverLevel) {
         BlockPos center = this.blockPosition();
         Vec3 centerVec = this.position();
         MutableBlockPos m = new MutableBlockPos();
         int broken = 0;

         for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
               for (int dz = -3; dz <= 3; dz++) {
                  m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                  double d2 = centerVec.distanceToSqr((double)m.getX() + 0.5, (double)m.getY() + 0.5, (double)m.getZ() + 0.5);
                  if (!(d2 > 7.5625)) {
                     BlockState state = level.getBlockState(m);
                     if (!state.isAir() && !(state.getDestroySpeed(level, m) < 0.0F)) {
                        level.levelEvent(2001, m, Block.getId(state));
                        BlockEntity be = serverLevel.getBlockEntity(m);
                        if (be instanceof Container container) {
                           Block.dropResources(state, serverLevel, m, be);
                        }

                        level.setBlock(m, Blocks.AIR.defaultBlockState(), 3);
                        if (++broken >= 50) {
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void tryRandomIdleTeleport() {
      if (this.level() instanceof ServerLevel serverLevel) {
         Vec3 var21 = this.position();

         for (int i = 0; i < 8; i++) {
            double dx = (this.random.nextDouble() - 0.5) * 16.0;
            double dz = (this.random.nextDouble() - 0.5) * 16.0;
            double dy = (this.random.nextDouble() - 0.5) * 8.0;
            double nx = var21.x + dx;
            double ny = var21.y + dy;
            double nz = var21.z + dz;
            int minY = serverLevel.getMinBuildHeight() + 4;
            int maxY = serverLevel.getMaxBuildHeight() - 4;
            ny = Mth.clamp(ny, (double)minY, (double)maxY);
            Vec3 newPos = new Vec3(nx, ny, nz);
            Vec3 delta = newPos.subtract(var21);
            AABB newBox = this.getBoundingBox().move(delta);
            if (serverLevel.noCollision(this, newBox)) {
               this.teleportTo(newPos.x, newPos.y, newPos.z);
               this.setDeltaMovement(Vec3.ZERO);
               this.idleStillTicks = 0;
               return;
            }
         }
      }
   }

   private void tickSuctionDisplays() {
      if (this.level() instanceof ServerLevel serverLevel) {
         if (this.suctionPullCooldown > 0) {
            this.suctionPullCooldown--;
         } else {
            this.suctionPullCooldown = 2;
            AABB box = this.getBoundingBox().inflate(32.0);
            Vec3 target = this.position().add(0.0, (double)this.getBbHeight() * 0.6, 0.0);

            for (Entity ent : serverLevel.getEntities(
               this, box, e -> e.getType() == EntityType.BLOCK_DISPLAY && e.getTags().contains("thedulling_terraformer_suction")
            )) {
               CompoundTag data = ent.getPersistentData();
               if (data.hasUUID("TerraformerOwner") && data.getUUID("TerraformerOwner").equals(this.getUUID())) {
                  int life = data.getInt("Life") + 2;
                  data.putInt("Life", life);
                  Vec3 cur = ent.position();
                  Vec3 delta = target.subtract(cur);
                  double dist = delta.length();
                  if (!(dist < 0.6) && life < 40) {
                     double speed = 0.25 + Math.min(0.25, dist * 0.02);
                     Vec3 vel = delta.scale(1.0 / dist).scale(speed);
                     Vec3 next = cur.add(vel);
                     ent.moveTo(next.x, next.y, next.z, ent.getYRot(), ent.getXRot());
                  } else {
                     ent.discard();
                  }
               }
            }
         }
      }
   }

   private void maybeSpawnSuctionDisplay(ServerLevel serverLevel, BlockPos pos, BlockState state) {
      this.suctionCounter++;
      if ((this.suctionCounter & 7) == 0) {
         if (EntityType.BLOCK_DISPLAY.create(serverLevel) instanceof BlockDisplay bd) {
            bd.moveTo((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 0.0F, 0.0F);
            bd.setNoGravity(true);
            this.initSuctionBlockDisplay(bd, state);
            bd.addTag("thedulling_terraformer_suction");
            bd.getPersistentData().putUUID("TerraformerOwner", this.getUUID());
            bd.getPersistentData().putInt("Life", 0);
            double rx = (this.random.nextDouble() - 0.5) * 0.08;
            double ry = this.random.nextDouble() * 0.06;
            double rz = (this.random.nextDouble() - 0.5) * 0.08;
            bd.setDeltaMovement(rx, ry, rz);
            serverLevel.addFreshEntity(bd);
         }
      }
   }

   public void setSlowLookTarget(Vec3 target) {
      if (target == null) {
         this.slowLookTarget = null;
         this.slowLookTargetTicks = 0;
      } else {
         this.slowLookTarget = target;
         this.slowLookTargetTicks = 20;
      }
   }

   private void tickSlowTerraformerRotation() {
      Vec3 target = this.slowLookTarget;
      if (target != null && this.slowLookTargetTicks > 0) {
         this.slowLookTargetTicks--;
      } else {
         LivingEntity livingTarget = this.getTarget();
         if (livingTarget == null || !livingTarget.isAlive()) {
            this.slowLookTarget = null;
            this.slowLookTargetTicks = 0;
            return;
         }

         target = livingTarget.getEyePosition();
      }

      double dx = target.x - this.getX();
      double dy = target.y - this.getEyeY();
      double dz = target.z - this.getZ();
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      if (horizontal > 1.0E-5) {
         float wantedYaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
         float newYaw = rotateToward(this.getYRot(), wantedYaw, 1.5F);
         this.setYRot(newYaw);
         this.setYHeadRot(newYaw);
         this.yBodyRot = newYaw;
         this.yBodyRotO = newYaw;
      }

      if (horizontal > 1.0E-5 || Math.abs(dy) > 1.0E-5) {
         float wantedPitch = (float)(-(Mth.atan2(dy, horizontal) * (180.0 / Math.PI)));
         this.setXRot(rotateToward(this.getXRot(), wantedPitch, 1.0F));
      }
   }

   private static float rotateToward(float current, float wanted, float maxDegreesPerTick) {
      float delta = Mth.wrapDegrees(wanted - current);
      float clamped = Mth.clamp(delta, -maxDegreesPerTick, maxDegreesPerTick);
      return current + clamped;
   }

   private static class BlockEatingGoal extends Goal {
      private final TerraformerEntity terraformer;
      private BlockPos targetBlock;
      private int searchCooldown = 0;
      private int breakCooldown = 0;
      private int stuckTicks = 0;
      private double lastDistSq = Double.MAX_VALUE;
      private int curRx = 10;
      private int curRy = 5;
      private int curRz = 10;

      BlockEatingGoal(TerraformerEntity terraformer) {
         this.terraformer = terraformer;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         return !this.terraformer.level().isClientSide;
      }

      public boolean canContinueToUse() {
         return !this.terraformer.level().isClientSide;
      }

      public void start() {
         this.targetBlock = null;
         this.searchCooldown = 0;
         this.breakCooldown = 0;
         this.stuckTicks = 0;
         this.lastDistSq = Double.MAX_VALUE;
         this.curRx = 10;
         this.curRy = 5;
         this.curRz = 10;
      }

      public void tick() {
         Level level = this.terraformer.level();
         if (!level.isClientSide) {
            if (this.targetBlock != null && isValidTargetBlock(level, this.targetBlock, level.getBlockState(this.targetBlock))) {
               Vec3 center = Vec3.atCenterOf(this.targetBlock);
               double distSq = this.terraformer.distanceToSqr(center);
               double maxDist = (double)(this.curRx * this.curRx + this.curRz * this.curRz);
               if (distSq > maxDist * 4.0) {
                  this.targetBlock = null;
                  this.searchCooldown = 10;
               } else {
                  if (distSq <= this.lastDistSq - 0.25) {
                     this.stuckTicks = 0;
                  } else {
                     this.stuckTicks++;
                  }

                  this.lastDistSq = distSq;
                  if (this.stuckTicks >= 80 && this.targetBlock != null) {
                     this.teleportNearTarget();
                  } else {
                     this.terraformer.getMoveControl().setWantedPosition(center.x, center.y, center.z, 1.0);
                     this.terraformer.setSlowLookTarget(center);
                     if (distSq <= 324.0) {
                        if (this.breakCooldown > 0) {
                           this.breakCooldown--;
                           return;
                        }

                        BlockState state = level.getBlockState(this.targetBlock);
                        if (isValidTargetBlock(level, this.targetBlock, state)) {
                           this.breakBlock(level, this.targetBlock, state);
                        }

                        this.targetBlock = null;
                        this.searchCooldown = 2;
                     }
                  }
               }
            } else {
               this.targetBlock = null;
               if (this.searchCooldown > 0) {
                  this.searchCooldown--;
               } else {
                  this.searchCooldown = 10;
                  BlockPos found = this.findTargetBlock();
                  if (found != null) {
                     this.targetBlock = found;
                     this.stuckTicks = 0;
                     this.lastDistSq = Double.MAX_VALUE;
                  }
               }
            }
         }
      }

      private BlockPos findTargetBlock() {
         Level level = this.terraformer.level();
         MutableBlockPos pos = new MutableBlockPos();
         BlockPos best = null;
         int bestY = Integer.MIN_VALUE;
         double bestDist = Double.MAX_VALUE;
         boolean foundTopExposed = false;
         int ox = Mth.floor(this.terraformer.getX());
         int oy = Mth.floor(this.terraformer.getY());
         int oz = Mth.floor(this.terraformer.getZ());

         for (int dx = -this.curRx; dx <= this.curRx; dx++) {
            for (int dy = -this.curRy; dy <= this.curRy; dy++) {
               for (int dz = -this.curRz; dz <= this.curRz; dz++) {
                  pos.set(ox + dx, oy + dy, oz + dz);
                  if (level.isLoaded(pos)) {
                     BlockState state = level.getBlockState(pos);
                     if (isValidTargetBlock(level, pos, state) && isExposedToAir(level, pos)) {
                        boolean topExposed = isTopExposed(level, pos);
                        if (topExposed && !foundTopExposed) {
                           foundTopExposed = true;
                           best = null;
                           bestY = Integer.MIN_VALUE;
                           bestDist = Double.MAX_VALUE;
                        }

                        if (topExposed || !foundTopExposed) {
                           int y = pos.getY();
                           double d = this.terraformer.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
                           if (y > bestY || y == bestY && d < bestDist) {
                              bestY = y;
                              bestDist = d;
                              best = pos.immutable();
                           }
                        }
                     }
                  }
               }
            }
         }

         if (best != null) {
            return best;
         } else {
            boolean canExpand = this.curRx < 64 || this.curRy < 64 || this.curRz < 64;
            if (canExpand) {
               this.curRx = Math.min(64, this.curRx + 4);
               this.curRy = Math.min(64, this.curRy + 4);
               this.curRz = Math.min(64, this.curRz + 4);
            }

            return null;
         }
      }

      private static boolean isValidTargetBlock(Level level, BlockPos pos, BlockState state) {
         if (state.isAir()) {
            return false;
         } else if (!state.getFluidState().isEmpty()) {
            return false;
         } else if (state.getCollisionShape(level, pos).isEmpty()) {
            return false;
         } else {
            return state.is(TerraformerEntity.DULLBLOCK_TAG) ? false : !(state.getDestroySpeed(level, pos) < 0.0F);
         }
      }

      private static boolean isTopExposed(Level level, BlockPos pos) {
         BlockPos up = pos.above();
         BlockState upState = level.getBlockState(up);
         return upState.isAir() || upState.getCollisionShape(level, up).isEmpty();
      }

      private static boolean isExposedToAir(Level level, BlockPos pos) {
         for (Direction dir : Direction.values()) {
            BlockPos n = pos.relative(dir);
            BlockState ns = level.getBlockState(n);
            if (ns.isAir() || ns.getCollisionShape(level, n).isEmpty()) {
               return true;
            }
         }

         return false;
      }

      private void breakBlock(Level level, BlockPos pos, BlockState state) {
         if (level instanceof ServerLevel serverLevel) {
            this.doBreakSingleBlock(serverLevel, pos, state);
            this.breakClusterAround(serverLevel, pos);
            this.curRx = 10;
            this.curRy = 5;
            this.curRz = 10;
            this.breakCooldown = 1;
         }
      }

      private void doBreakSingleBlock(ServerLevel serverLevel, BlockPos pos, BlockState state) {
         serverLevel.levelEvent(2001, pos, Block.getId(state));
         BlockEntity be = serverLevel.getBlockEntity(pos);
         if (be instanceof Container container) {
            Block.dropResources(state, serverLevel, pos, be);
         }

         serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
         this.terraformer.onBlockEatenInternal(pos);
         this.terraformer.maybeSpawnSuctionDisplay(serverLevel, pos, state);
         Vec3 from = Vec3.atCenterOf(pos);
         Vec3 to = this.terraformer.position().add(0.0, (double)this.terraformer.getBbHeight() * 0.5, 0.0);
         Vec3 dir = to.subtract(from);
         double length = dir.length();
         if (length > 0.001) {
            Vec3 step = dir.scale(1.0 / length);
            int segments = Math.max(2, Math.min(8, (int)(length * 3.0)));

            for (int i = 0; i < segments; i++) {
               double t = (double)i / (double)segments;
               double px = from.x + step.x * length * t;
               double py = from.y + step.y * length * t;
               double pz = from.z + step.z * length * t;
               serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), px, py, pz, 6, 0.12, 0.12, 0.12, 0.02);
            }
         }
      }

      private void breakClusterAround(ServerLevel serverLevel, BlockPos center) {
         Level level = serverLevel;
         int broken = 0;
         MutableBlockPos m = new MutableBlockPos();

         for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
               for (int dz = -2; dz <= 2; dz++) {
                  if (dx != 0 || dy != 0 || dz != 0) {
                     m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                     if (level.isLoaded(m)) {
                        BlockState state = level.getBlockState(m);
                        if (isValidTargetBlock(level, m, state) && isExposedToAir(level, m)) {
                           this.doBreakSingleBlock(serverLevel, m, state);
                           if (++broken >= 8) {
                              return;
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      private void teleportNearTarget() {
         if (this.targetBlock != null) {
            if (this.terraformer.level() instanceof ServerLevel serverLevel) {
               Vec3 targetCenter = Vec3.atCenterOf(this.targetBlock);
               double baseX = targetCenter.x;
               double baseZ = targetCenter.z;
               double baseY = targetCenter.y + 3.0;

               for (int dy = 0; dy <= 4; dy++) {
                  double ty = baseY + (double)dy;
                  Vec3 newPos = new Vec3(baseX, ty, baseZ);
                  Vec3 delta = newPos.subtract(this.terraformer.position());
                  AABB newBox = this.terraformer.getBoundingBox().move(delta);
                  if (serverLevel.noCollision(this.terraformer, newBox)) {
                     this.terraformer.teleportTo(newPos.x, newPos.y, newPos.z);
                     this.terraformer.setDeltaMovement(Vec3.ZERO);
                     this.stuckTicks = 0;
                     this.lastDistSq = this.terraformer.distanceToSqr(targetCenter);
                     return;
                  }
               }
            }
         }
      }
   }

   private static class TerraformerSlowFlyingMoveControl extends MoveControl {
      private final TerraformerEntity terraformer;

      TerraformerSlowFlyingMoveControl(TerraformerEntity terraformer) {
         super(terraformer);
         this.terraformer = terraformer;
      }

      public void tick() {
         if (this.operation == Operation.MOVE_TO) {
            this.operation = Operation.WAIT;
            this.mob.setNoGravity(true);
            double dx = this.wantedX - this.mob.getX();
            double dy = this.wantedY - this.mob.getY();
            double dz = this.wantedZ - this.mob.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < 2.5000003E-7) {
               this.mob.setSpeed(0.0F);
               this.mob.setYya(0.0F);
               return;
            }

            Vec3 wanted = new Vec3(this.wantedX, this.wantedY, this.wantedZ);
            this.terraformer.setSlowLookTarget(wanted);
            double speedAttribute = this.mob.onGround()
               ? this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED)
               : this.mob.getAttributeValue(Attributes.FLYING_SPEED);
            float speed = (float)(this.speedModifier * speedAttribute);
            this.mob.setSpeed(speed);
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (Math.abs(dy) > 1.0E-5 || horizontal > 1.0E-5) {
               float wantedPitch = (float)(-(Mth.atan2(dy, horizontal) * (180.0 / Math.PI)));
               this.mob.setXRot(TerraformerEntity.rotateToward(this.mob.getXRot(), wantedPitch, 1.0F));
               this.mob.setYya(dy > 0.0 ? speed : -speed);
            }
         } else {
            this.mob.setSpeed(0.0F);
            this.mob.setYya(0.0F);
         }
      }
   }

   private static class TerraformerSlowLookControl extends LookControl {
      private final TerraformerEntity terraformer;

      TerraformerSlowLookControl(TerraformerEntity terraformer) {
         super(terraformer);
         this.terraformer = terraformer;
      }

      public void setLookAt(double x, double y, double z) {
         this.terraformer.setSlowLookTarget(new Vec3(x, y, z));
      }

      public void setLookAt(double x, double y, double z, float maxYawChange, float maxPitchChange) {
         this.terraformer.setSlowLookTarget(new Vec3(x, y, z));
      }

      public void setLookAt(Entity entity) {
         if (entity != null) {
            this.terraformer.setSlowLookTarget(entity.getEyePosition());
         }
      }

      public void setLookAt(Entity entity, float maxYawChange, float maxPitchChange) {
         if (entity != null) {
            this.terraformer.setSlowLookTarget(entity.getEyePosition());
         }
      }

      public void tick() {
      }
   }
}
