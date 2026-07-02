package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.HearthwalkerDelayedMeleeGoal;
import net.mcreator.thedulling.HearthwalkerDriver;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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

public class HearthwalkerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(HearthwalkerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(HearthwalkerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(HearthwalkerEntity.class, EntityDataSerializers.STRING);
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("minecraft", "dull"));
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final HearthwalkerDriver hearthwalkerDriver = new HearthwalkerDriver(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";
   private static final ResourceLocation HEARTHWALKER_STOMP_SOUND_ID = new ResourceLocation("thedulling:hearthwalkerstomp");
   private static final int WALK_SOUND_LOOP_TICKS = 80;
   private static final int WALK_STOMP_TICK_1 = 22;
   private static final int WALK_STOMP_TICK_2 = 62;
   private int walkSoundTimer = 0;
   private long lastStompSoundGameTime = Long.MIN_VALUE;
   private Vec3 desiredPosition = null;
   private Vec3 idleWanderTarget = null;
   private int idleDecisionCooldown = 40;
   private int idleLookTicks = 0;
   private float idleLookYaw = 0.0F;
   private static final int AUTO_STOMP_INTERVAL_TICKS = 10;
   private static final int AUTO_STOMP_PAD = 1;
   private static final double AUTO_STOMP_EPS = 1.0E-4;
   private static final double AUTO_STOMP_SUPPORT_RATIO = 0.2;
   private static final int NUISANCE_CLEAR_INTERVAL_TICKS = 5;
   private static final double NUISANCE_CLEAR_PAD_XZ = 0.75;
   private static final double NUISANCE_CLEAR_PAD_Y = 0.15;
   private static final int NUISANCE_MAX_BREAKS_PER_PULSE = 96;
   private static final TagKey<Block> REPLACEABLE_BLOCKS = TagKey.create(Registries.BLOCK, new ResourceLocation("minecraft", "replaceable"));

   public HearthwalkerEntity(SpawnEntity packet, Level world) {
      this((EntityType<HearthwalkerEntity>)ThedullingModEntities.HEARTHWALKER.get(), world);
   }

   public HearthwalkerEntity(EntityType<HearthwalkerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 800;
      this.setNoAi(false);
      this.setMaxUpStep(5.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "hearthwalker");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public void setDesiredPosition(BlockPos pos) {
      if (pos == null) {
         this.clearDesiredPosition();
      } else {
         this.desiredPosition = Vec3.atBottomCenterOf(pos);
         this.idleWanderTarget = null;
         this.idleLookTicks = 0;
         this.hearthwalkerDriver.reset();
      }
   }

   public void setDesiredPosition(Vec3 pos) {
      if (pos == null) {
         this.clearDesiredPosition();
      } else {
         this.desiredPosition = pos;
         this.idleWanderTarget = null;
         this.idleLookTicks = 0;
         this.hearthwalkerDriver.reset();
      }
   }

   public void clearDesiredPosition() {
      this.desiredPosition = null;
      this.idleWanderTarget = null;
      this.idleLookTicks = 0;
      this.hearthwalkerDriver.stop();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new HearthwalkerDelayedMeleeGoal(this, 1.0, true, 73, 52, 45));
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (!super.canUse()) {
               return false;
            } else {
               LivingEntity attacker = this.mob.getLastHurtByMob();
               if (attacker instanceof HearthwalkerEntity) {
                  this.mob.setLastHurtByMob(null);
                  this.mob.setTarget(null);
                  return false;
               } else {
                  return attacker != null && attacker.isAlive();
               }
            }
         }

         public void start() {
            LivingEntity attacker = this.mob.getLastHurtByMob();
            if (attacker instanceof HearthwalkerEntity) {
               this.mob.setLastHurtByMob(null);
               this.mob.setTarget(null);
            } else {
               super.start();
               this.alertOthers();
            }
         }
      });
      this.targetSelector
         .addGoal(
            3,
            new NearestAttackableTargetGoal(
               this,
               LivingEntity.class,
               10,
               true,
               false,
               entity -> entity != null && entity.isAlive() && !(entity instanceof HearthwalkerEntity) && entity.getType().is(DULL_ENTITY_TAG)
            )
         );
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public int getHeadRotSpeed() {
      return 2;
   }

   public int getMaxHeadYRot() {
      return 10;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:hearthwalker"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:hearthwalkerhurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:hearthwalkerdeath"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return source.is(DamageTypes.FALLING_ANVIL) ? false : super.hurt(source, amount);
      }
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

   public void tick() {
      super.tick();
      this.handleWalkSoundKeyframeFallback();
      if (this.level() instanceof ServerLevel serverLevel) {
         this.getNavigation().stop();
         this.tickPathlessHearthwalkerBrain(serverLevel);
         if (this.tickCount % 10 == 0) {
            this.doAutoStompIfUnsupported(serverLevel);
         }

         if (this.tickCount % 5 == 0) {
            this.clearNuisanceBlocks(serverLevel);
         }
      }
   }

   private void tickPathlessHearthwalkerBrain(ServerLevel level) {
      LivingEntity target = this.getTarget();
      if (target != null && (!target.isAlive() || target.isRemoved())) {
         this.setTarget(null);
         target = null;
      }

      if (target != null) {
         this.idleWanderTarget = null;
         this.idleLookTicks = 0;
      } else if (this.desiredPosition != null) {
         if (this.hasReachedFlat(this.desiredPosition, 2.25)) {
            this.hearthwalkerDriver.stop();
         } else {
            this.hearthwalkerDriver.tickTowards(this.desiredPosition, 0.85, 2.25);
         }
      } else {
         this.tickIdleWanderAndLook(level);
      }
   }

   private void tickIdleWanderAndLook(ServerLevel level) {
      if (this.idleWanderTarget != null) {
         if (!this.hasReachedFlat(this.idleWanderTarget, 2.5) && this.idleDecisionCooldown > 0) {
            this.hearthwalkerDriver.tickTowards(this.idleWanderTarget, 0.45, 2.5);
            this.idleDecisionCooldown--;
         } else {
            this.idleWanderTarget = null;
            this.idleDecisionCooldown = 35 + this.getRandom().nextInt(75);
            this.hearthwalkerDriver.stop();
         }
      } else if (this.idleLookTicks > 0) {
         this.hearthwalkerDriver.tickLookYaw(this.idleLookYaw);
         this.idleLookTicks--;
      } else {
         this.hearthwalkerDriver.stop();
         if (this.idleDecisionCooldown > 0) {
            this.idleDecisionCooldown--;
         } else {
            if (this.getRandom().nextFloat() < 0.58F) {
               double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
               double distance = 8.0 + this.getRandom().nextDouble() * 18.0;
               double x = this.getX() + Math.cos(angle) * distance;
               double z = this.getZ() + Math.sin(angle) * distance;
               this.idleWanderTarget = new Vec3(x, this.getY(), z);
               this.idleDecisionCooldown = 100 + this.getRandom().nextInt(120);
            } else {
               this.idleLookYaw = Mth.wrapDegrees(this.getYRot() + -80.0F + this.getRandom().nextFloat() * 160.0F);
               this.idleLookTicks = 45 + this.getRandom().nextInt(90);
               this.idleDecisionCooldown = this.idleLookTicks + 20;
            }
         }
      }
   }

   private boolean hasReachedFlat(Vec3 pos, double radius) {
      double dx = pos.x - this.getX();
      double dz = pos.z - this.getZ();
      return dx * dx + dz * dz <= radius * radius;
   }

   private float getDesiredYawTo(Vec3 targetPos) {
      double dx = targetPos.x - this.getX();
      double dz = targetPos.z - this.getZ();
      return dx * dx + dz * dz < 1.0E-6 ? this.getYRot() : (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
   }

   private void handleWalkSoundKeyframeFallback() {
      if (this.level() instanceof ServerLevel) {
         if (!this.shouldUseWalkSoundTiming()) {
            this.walkSoundTimer = 0;
         } else {
            int phase = this.walkSoundTimer % 80;
            if (phase == 22 || phase == 62) {
               this.playHearthwalkerStompSound();
            }

            this.walkSoundTimer++;
         }
      }
   }

   private boolean shouldUseWalkSoundTiming() {
      if (!this.isAlive() || this.isDeadOrDying()) {
         return false;
      } else if (this.isInWaterOrBubble()) {
         return false;
      } else {
         double dx = this.getX() - this.xOld;
         double dz = this.getZ() - this.zOld;
         return dx * dx + dz * dz > 1.0E-5;
      }
   }

   private void playHearthwalkerStompSound() {
      if (this.level() instanceof ServerLevel serverLevel) {
         long var6 = serverLevel.getGameTime();
         if (this.lastStompSoundGameTime != var6) {
            this.lastStompSoundGameTime = var6;
            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(HEARTHWALKER_STOMP_SOUND_ID);
            if (sound != null) {
               float pitch = 0.92F + this.getRandom().nextFloat() * 0.16F;
               serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), sound, this.getSoundSource(), 2.0F, pitch);
            }
         }
      }
   }

   private double getFootprintSupportRatio(ServerLevel level) {
      AABB bb = this.getBoundingBox();
      int y = Mth.floor(bb.minY - 0.05);
      int minX = Mth.floor(bb.minX + 1.0E-4);
      int maxX = Mth.floor(bb.maxX - 1.0E-4);
      int minZ = Mth.floor(bb.minZ + 1.0E-4);
      int maxZ = Mth.floor(bb.maxZ - 1.0E-4);
      if (minX <= maxX && minZ <= maxZ) {
         int total = 0;
         int supported = 0;
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
               total++;
               pos.set(x, y, z);
               BlockState bs = level.getBlockState(pos);
               if (!bs.isAir() && bs.getFluidState().isEmpty() && !bs.getCollisionShape(level, pos).isEmpty() && bs.isFaceSturdy(level, pos, Direction.UP)) {
                  supported++;
               }
            }
         }

         return total <= 0 ? 1.0 : (double)supported / (double)total;
      } else {
         return 1.0;
      }
   }

   private void doAutoStompIfUnsupported(ServerLevel level) {
      if (this.onGround()) {
         AABB bb = this.getBoundingBox();
         int y = Mth.floor(bb.minY - 0.05);
         int minX = Mth.floor(bb.minX + 1.0E-4);
         int maxX = Mth.floor(bb.maxX - 1.0E-4);
         int minZ = Mth.floor(bb.minZ + 1.0E-4);
         int maxZ = Mth.floor(bb.maxZ - 1.0E-4);
         if (minX <= maxX && minZ <= maxZ) {
            if (!(this.getFootprintSupportRatio(level) >= 0.2)) {
               int breakMinX = minX - 1;
               int breakMaxX = maxX + 1;
               int breakMinZ = minZ - 1;
               int breakMaxZ = maxZ + 1;
               MutableBlockPos pos = new MutableBlockPos();

               for (int x = breakMinX; x <= breakMaxX; x++) {
                  for (int z = breakMinZ; z <= breakMaxZ; z++) {
                     pos.set(x, y, z);
                     BlockState bs = level.getBlockState(pos);
                     if (this.canAutoStompBreak(level, pos, bs)) {
                        this.silentRemoveBlock(level, pos);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean canAutoStompBreak(ServerLevel level, BlockPos pos, BlockState bs) {
      if (bs.isAir()) {
         return false;
      } else if (!bs.getFluidState().isEmpty()) {
         return false;
      } else if (bs.hasBlockEntity()) {
         return false;
      } else {
         return this.isProtectedBlock(bs) ? false : !(bs.getDestroySpeed(level, pos) < 0.0F);
      }
   }

   private void clearNuisanceBlocks(ServerLevel level) {
      AABB bb = this.getBoundingBox().inflate(0.75, 0.15, 0.75);
      int minX = Mth.floor(bb.minX);
      int maxX = Mth.floor(bb.maxX);
      int minY = Mth.floor(bb.minY);
      int maxY = Mth.floor(bb.maxY);
      int minZ = Mth.floor(bb.minZ);
      int maxZ = Mth.floor(bb.maxZ);
      int broken = 0;
      MutableBlockPos pos = new MutableBlockPos();

      for (int y = minY; y <= maxY; y++) {
         for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
               pos.set(x, y, z);
               BlockState bs = level.getBlockState(pos);
               if (this.canClearNuisanceBlock(level, pos, bs)) {
                  this.silentRemoveBlock(level, pos);
                  if (++broken >= 96) {
                     return;
                  }
               }
            }
         }
      }
   }

   private boolean canClearNuisanceBlock(ServerLevel level, BlockPos pos, BlockState bs) {
      if (bs.isAir()) {
         return false;
      } else if (!bs.getFluidState().isEmpty()) {
         return false;
      } else if (bs.hasBlockEntity()) {
         return false;
      } else if (this.isProtectedBlock(bs)) {
         return false;
      } else {
         return bs.getDestroySpeed(level, pos) < 0.0F ? false : this.isNuisanceBlock(bs);
      }
   }

   private boolean isNuisanceBlock(BlockState bs) {
      if (bs.is(REPLACEABLE_BLOCKS)) {
         return true;
      } else if (bs.is(BlockTags.LEAVES)) {
         return true;
      } else {
         Block block = bs.getBlock();
         return block == Blocks.SNOW
            || block == Blocks.CACTUS
            || block == Blocks.SUGAR_CANE
            || block == Blocks.POWDER_SNOW
            || block == Blocks.BAMBOO
            || block == Blocks.BAMBOO_SAPLING
            || block == Blocks.GRASS
            || block == Blocks.TALL_GRASS
            || block == Blocks.FERN
            || block == Blocks.LARGE_FERN
            || block == Blocks.DEAD_BUSH
            || block == Blocks.SWEET_BERRY_BUSH
            || block == Blocks.COBWEB
            || block == Blocks.MOSS_CARPET
            || block == Blocks.PINK_PETALS;
      }
   }

   private boolean isProtectedBlock(BlockState bs) {
      Block block = bs.getBlock();
      return block == Blocks.BEDROCK
         || block == Blocks.BARRIER
         || block == Blocks.COMMAND_BLOCK
         || block == Blocks.CHAIN_COMMAND_BLOCK
         || block == Blocks.REPEATING_COMMAND_BLOCK
         || block == Blocks.STRUCTURE_BLOCK
         || block == Blocks.JIGSAW
         || block == Blocks.END_PORTAL_FRAME
         || block == Blocks.END_PORTAL
         || block == Blocks.END_GATEWAY;
   }

   private void silentRemoveBlock(ServerLevel level, BlockPos pos) {
      level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 800.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 40.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 64.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         } else if (this.isDeadOrDying()) {
            return event.setAndContinue(RawAnimation.begin().thenPlay("death"));
         } else {
            return this.isInWaterOrBubble()
               ? event.setAndContinue(RawAnimation.begin().thenLoop("swim"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
         }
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
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 72L <= this.level().getGameTime()) {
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
      if (this.deathTime == 65) {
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
      AnimationController<HearthwalkerEntity> movementController = new AnimationController(this, "movement", 0, this::movementPredicate);
      movementController.setSoundKeyframeHandler(event -> {
         String sound = event.getKeyframeData().getSound();
         if ("hearthwalkerstomp".equals(sound) || "thedulling:hearthwalkerstomp".equals(sound)) {
            this.playHearthwalkerStompSound();
         }
      });
      data.add(new AnimationController[]{movementController});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
