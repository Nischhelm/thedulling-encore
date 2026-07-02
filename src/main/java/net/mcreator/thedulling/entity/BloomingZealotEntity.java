package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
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

public class BloomingZealotEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(BloomingZealotEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(BloomingZealotEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(BloomingZealotEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private static final int COMBAT_TELEPORT_COOLDOWN = 100;
   private int combatTeleportTicks = 100;
   private static final int PICKAXE_SCAN_PERIOD = 80;
   private int pickaxeScanTicks = 0;
   private static final int CLOUD_DURATION_TICKS = 150;
   private static final float CLOUD_START_RADIUS = 2.2F;
   private static final float CLOUD_END_RADIUS = 0.4F;
   private static final int GARDEN_CHECK_PERIOD_MIN = 100;
   private static final int GARDEN_CHECK_PERIOD_RANDOM = 80;
   private int gardenTicker = 0;
   private static final double PICKAXE_HATE_RADIUS = 8.0;
   private static final double MAX_SAFE_HORIZONTAL_DELTA = 2.0;
   private static final double MAX_SAFE_VERTICAL_DELTA = 2.0;
   private static final double PANIC_DELTA_LIMIT = 16.0;
   private boolean swinging;
   private long lastSwing;
   private static final int TELEPORT_RADIUS = 4;
   private static final int TELEPORT_TRIES = 18;
   String prevAnim = "empty";

   public BloomingZealotEntity(SpawnEntity packet, Level world) {
      this((EntityType<BloomingZealotEntity>)ThedullingModEntities.BLOOMING_ZEALOT.get(), world);
   }

   public BloomingZealotEntity(EntityType<BloomingZealotEntity> type, Level world) {
      super(type, world);
      this.xpReward = 100;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
      this.pickaxeScanTicks = this.random.nextInt(80);
      this.gardenTicker = this.random.nextInt(100);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "zealot1");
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
            return 9.0;
         }
      });
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(5, new FloatGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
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

   public boolean canBeAffected(MobEffectInstance effect) {
      return effect.getEffect().getCategory() == MobEffectCategory.HARMFUL ? false : super.canBeAffected(effect);
   }

   public boolean doHurtTarget(Entity victim) {
      boolean res = super.doHurtTarget(victim);
      if (res && victim instanceof LivingEntity le && !this.level().isClientSide) {
         if (this.random.nextBoolean()) {
            le.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
         }

         this.level()
            .playSound(
               null,
               this.blockPosition(),
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.azalea.break")),
               SoundSource.HOSTILE,
               0.6F,
               1.1F
            );
      }

      return res;
   }

   public void aiStep() {
      if (!this.level().isClientSide) {
         this.clampUnsafeVelocity();
      }

      super.aiStep();
      if (!this.level().isClientSide) {
         this.clampUnsafeVelocity();
         this.tickPickaxeHatred();
         this.tickCombatOrGardening();
      }
   }

   private void tickPickaxeHatred() {
      if (--this.pickaxeScanTicks <= 0) {
         this.pickaxeScanTicks = 80 + this.random.nextInt(10);
         Player special = this.findNearbyPickaxeCarrier();
         if (special != null) {
            this.setTarget(special);
         } else {
            if (this.getTarget() instanceof Player p && !this.isWithinPickaxeHate(p) && !hasBloomingPickaxe(p) && this.getLastHurtByMob() == null) {
               this.setTarget(null);
            }
         }
      }
   }

   private void tickCombatOrGardening() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         if (this.combatTeleportTicks-- <= 0) {
            this.teleportNearTargetWithCloud(target);
            this.combatTeleportTicks = 100;
         }
      } else {
         this.combatTeleportTicks = 100;
         if (--this.gardenTicker <= 0) {
            this.gardenTicker = 100 + this.random.nextInt(80);
            this.tryPlaceGardenPlants();
         }
      }
   }

   public void baseTick() {
      if (!this.level().isClientSide) {
         this.clampUnsafeVelocity();
      }

      super.baseTick();
      if (!this.level().isClientSide) {
         this.clampUnsafeVelocity();
      }
   }

   public void travel(Vec3 travelVector) {
      if (!this.level().isClientSide) {
         this.clampUnsafeVelocity();
      }

      super.travel(travelVector);
      if (!this.level().isClientSide) {
         this.clampUnsafeVelocity();
      }
   }

   public void setDeltaMovement(Vec3 vec) {
      super.setDeltaMovement(this.sanitizeDelta(vec));
   }

   public void setDeltaMovement(double x, double y, double z) {
      super.setDeltaMovement(this.sanitizeDelta(new Vec3(x, y, z)));
   }

   private Vec3 sanitizeDelta(Vec3 v) {
      if (v == null) {
         return Vec3.ZERO;
      } else if (Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z)) {
         if (!(Math.abs(v.x) > 16.0) && !(Math.abs(v.y) > 16.0) && !(Math.abs(v.z) > 16.0)) {
            double x = Mth.clamp(v.x, -2.0, 2.0);
            double y = Mth.clamp(v.y, -2.0, 2.0);
            double z = Mth.clamp(v.z, -2.0, 2.0);
            return x == v.x && y == v.y && z == v.z ? v : new Vec3(x, y, z);
         } else {
            System.err
               .println(
                  "[BloomingZealotVelocityGuard] Reset impossible velocity for "
                     + this.getUUID()
                     + " pos=("
                     + this.getX()
                     + ", "
                     + this.getY()
                     + ", "
                     + this.getZ()
                     + ") delta="
                     + v
                     + " effects="
                     + this.getActiveEffects()
               );
            return Vec3.ZERO;
         }
      } else {
         return Vec3.ZERO;
      }
   }

   private void clampUnsafeVelocity() {
      Vec3 old = this.getDeltaMovement();
      Vec3 fixed = this.sanitizeDelta(old);
      if (!fixed.equals(old)) {
         super.setDeltaMovement(fixed);
         this.fallDistance = 0.0F;
         this.hurtMarked = true;
      }
   }

   private void resetMotionAfterTeleport() {
      super.setDeltaMovement(Vec3.ZERO);
      this.fallDistance = 0.0F;
      this.getNavigation().stop();
      this.hurtMarked = true;
   }

   private void teleportNearTargetWithCloud(LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (!this.level().isClientSide) {
            this.clampUnsafeVelocity();
            this.spawnPoisonCloud(this.position());
         }

         BlockPos dest = this.findStandableNear(target.blockPosition(), 4, 18, target.getBlockY());
         if (dest != null && this.safeTeleportTo(dest)) {
            this.resetMotionAfterTeleport();
            if (this.level() instanceof ServerLevel s) {
               s.levelEvent(2003, dest, 0);
            }
         }
      }
   }

   private void spawnPoisonCloud(Vec3 at) {
      AreaEffectCloud cloud = new AreaEffectCloud(this.level(), at.x, at.y, at.z);
      cloud.setOwner(this);
      cloud.setDuration(150);
      cloud.setWaitTime(0);
      cloud.setRadius(2.2F);
      cloud.setRadiusPerTick(-0.012F);
      cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
      this.level().addFreshEntity(cloud);
   }

   private BlockPos findStandableNear(BlockPos center, int radius, int attempts, int targetY) {
      if (this.level() instanceof ServerLevel s) {
         RandomSource var17 = this.getRandom();
         int minY = this.level().getMinBuildHeight() + 2;
         int maxY = this.level().getMaxBuildHeight() - 6;
         int baseY = Mth.clamp(targetY, minY, maxY);

         for (int i = 0; i < attempts; i++) {
            int dx = center.getX() + Mth.nextInt(var17, -radius, radius);
            int dz = center.getZ() + Mth.nextInt(var17, -radius, radius);
            int y = Mth.clamp(baseY + Mth.nextInt(var17, -6, 6), minY, maxY);
            BlockPos feet = new BlockPos(dx, y, dz);
            if (s.isLoaded(feet) && this.isGroundSolid(feet.below()) && this.hasClearance(feet, 4)) {
               EntityDimensions dims = this.getDimensions(Pose.STANDING);
               AABB box = dims.makeBoundingBox((double)dx + 0.5, (double)y, (double)dz + 0.5);
               if (s.noCollision(this, box)) {
                  return feet;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private boolean safeTeleportTo(BlockPos feet) {
      if (this.level() instanceof ServerLevel s) {
         if (!s.isLoaded(feet)) {
            return false;
         } else if (!this.isGroundSolid(feet.below())) {
            return false;
         } else if (!this.hasClearance(feet, 4)) {
            return false;
         } else {
            EntityDimensions dims = this.getDimensions(Pose.STANDING);
            AABB box = dims.makeBoundingBox((double)feet.getX() + 0.5, (double)feet.getY(), (double)feet.getZ() + 0.5);
            if (!s.noCollision(this, box)) {
               return false;
            } else {
               this.teleportTo((double)feet.getX() + 0.5, (double)feet.getY(), (double)feet.getZ() + 0.5);
               this.resetMotionAfterTeleport();
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private boolean isGroundSolid(BlockPos pos) {
      return this.level().getBlockState(pos).isSolid();
   }

   private boolean hasClearance(BlockPos feet, int height) {
      for (int i = 0; i < height; i++) {
         BlockPos p = feet.above(i);
         if (!this.level().getBlockState(p).getCollisionShape(this.level(), p).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private void tryPlaceGardenPlants() {
      int radius = 4;
      BlockPos origin = this.blockPosition();
      int minWorldY = this.level().getMinBuildHeight();
      int maxWorldY = this.level().getMaxBuildHeight() - 1;
      int minY = Mth.clamp(origin.getY() - 3, minWorldY, maxWorldY);
      int maxY = Mth.clamp(origin.getY() + 3, minWorldY, maxWorldY);

      for (int tries = 0; tries < 12; tries++) {
         int dx = origin.getX() + this.random.nextInt(radius * 2 + 1) - radius;
         int dz = origin.getZ() + this.random.nextInt(radius * 2 + 1) - radius;
         int y = Mth.nextInt(this.random, minY, maxY);
         BlockPos soil = new BlockPos(dx, y, dz);
         BlockPos plantPos = soil.above();
         if (this.level().isEmptyBlock(plantPos)) {
            BlockState soilState = this.level().getBlockState(soil);
            if (soilState.getBlock() == ThedullingModBlocks.SWARDSTONE.get()) {
               if (this.random.nextBoolean()) {
                  this.level().setBlock(plantPos, ((Block)ThedullingModBlocks.DULLSWARD.get()).defaultBlockState(), 3);
               } else {
                  this.level().setBlock(plantPos, ((Block)ThedullingModBlocks.SWARDBULB.get()).defaultBlockState(), 3);
               }
               break;
            }
         }
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      return source.is(DamageTypes.DROWN) ? false : super.hurt(source, amount);
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("CombatTp", this.combatTeleportTicks);
      compound.putInt("PickaxeScanTicks", this.pickaxeScanTicks);
      compound.putInt("GardenTicker", this.gardenTicker);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("CombatTp")) {
         this.combatTeleportTicks = compound.getInt("CombatTp");
      }

      if (compound.contains("PickaxeScanTicks")) {
         this.pickaxeScanTicks = Math.max(1, compound.getInt("PickaxeScanTicks"));
      }

      if (compound.contains("GardenTicker")) {
         this.gardenTicker = Math.max(1, compound.getInt("GardenTicker"));
      }

      this.clampUnsafeVelocity();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.BLOOMING_ZEALOT.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.3)
         .add(Attributes.MAX_HEALTH, 140.0)
         .add(Attributes.ARMOR, 9.0)
         .add(Attributes.ATTACK_DAMAGE, 11.0)
         .add(Attributes.FOLLOW_RANGE, 32.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 5.0)
         .add(Attributes.ATTACK_KNOCKBACK, 10.0);
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState<?> event) {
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private Player findNearbyPickaxeCarrier() {
      double radiusSqr = 64.0;

      for (Player p : this.level().players()) {
         if (p.isAlive() && !p.isSpectator() && !(p.distanceToSqr(this) > radiusSqr) && hasBloomingPickaxe(p)) {
            return p;
         }
      }

      return null;
   }

   private boolean isWithinPickaxeHate(Player p) {
      return p.distanceToSqr(this) <= 64.0;
   }

   private static boolean hasBloomingPickaxe(Player p) {
      if (p == null) {
         return false;
      } else {
         ItemStack main = p.getMainHandItem();
         ItemStack off = p.getOffhandItem();
         if (!main.isEmpty() && main.is((Item)ThedullingModItems.BLOOMING_PICKAXE.get())) {
            return true;
         } else if (!off.isEmpty() && off.is((Item)ThedullingModItems.BLOOMING_PICKAXE.get())) {
            return true;
         } else {
            for (ItemStack st : p.getInventory().items) {
               if (!st.isEmpty() && st.is((Item)ThedullingModItems.BLOOMING_PICKAXE.get())) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   @EventBusSubscriber(
      modid = "thedulling"
   )
   public static class ZealotEvents {
      @SubscribeEvent
      public static void onBlockBroken(BreakEvent e) {
         if (e.getLevel() instanceof ServerLevel s) {
            if (e.getState().getBlock() == ThedullingModBlocks.DULLBLOOM.get()) {
               Player breaker = e.getPlayer();
               if (breaker != null) {
                  ItemStack main = breaker.getMainHandItem();
                  if (main.isEmpty() || !main.is((Item)ThedullingModItems.BLOOMING_PICKAXE.get())) {
                     BlockPos pos = e.getPos();

                     for (BloomingZealotEntity z : s.getEntitiesOfClass(BloomingZealotEntity.class, new AABB(pos).inflate(32.0))) {
                        if (z.isAlive()) {
                           z.clampUnsafeVelocity();
                           z.setTarget(breaker);
                           z.teleportNearTargetWithCloud(breaker);
                           z.resetMotionAfterTeleport();
                           z.combatTeleportTicks = 60;
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
