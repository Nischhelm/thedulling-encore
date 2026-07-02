package net.mcreator.thedulling.entity;

import java.util.ArrayDeque;
import java.util.EnumSet;
import net.mcreator.thedulling.init.ThedullingModBlocks;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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

public class BuilderEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(BuilderEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(BuilderEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(BuilderEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private BlockPos currentBuildTarget = null;
   private BuilderEntity.Phase phase = BuilderEntity.Phase.SEEK_TARGET;
   private int travelNoProgressTicks = 0;
   private int travelHardTimeoutTicks = 0;
   private double lastDX = 0.0;
   private double lastDY = 0.0;
   private double lastDZ = 0.0;
   private double lastGotoX;
   private double lastGotoY;
   private double lastGotoZ;
   private final ArrayDeque<BlockPos> buildQueue = new ArrayDeque<>();
   private static final int BLOCKS_PER_TICK_BUDGET = 12;
   private int terracubeCooldown = 0;

   public BuilderEntity(SpawnEntity packet, Level world) {
      this((EntityType<BuilderEntity>)ThedullingModEntities.BUILDER.get(), world);
   }

   public BuilderEntity(EntityType<BuilderEntity> type, Level world) {
      super(type, world);
      this.xpReward = 50;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new FlyingMoveControl(this, 10, true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "builderfinal");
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

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new PanicGoal(this, 1.2));
      this.goalSelector.addGoal(1, new BuilderEntity.BuildPlannerGoal(1.08));
      this.goalSelector.addGoal(2, new FloatGoal(this));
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

   public boolean causeFallDamage(float l, float d, DamageSource source) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      this.setNoGravity(true);
      if (!this.level().isClientSide) {
         this.tickTerracubeSpawner();
      }
   }

   private void tickTerracubeSpawner() {
      if (this.terracubeCooldown > 0) {
         this.terracubeCooldown--;
      } else {
         this.terracubeCooldown = 1200 + this.getRandom().nextInt(601);
         Entity terracube = ((EntityType)ThedullingModEntities.RAMPART.get()).create(this.level());
         if (terracube != null) {
            terracube.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            this.level().addFreshEntity(terracube);
         }
      }
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.0F);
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
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.32)
         .add(Attributes.MAX_HEALTH, 40.0)
         .add(Attributes.ARMOR, 0.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 32.0)
         .add(Attributes.FLYING_SPEED, 0.36);
   }

   private Block dullstone() {
      return (Block)ThedullingModBlocks.DULLSTONE.get();
   }

   private Block dullBricks() {
      return (Block)ThedullingModBlocks.DULLSTONE_BRICKS.get();
   }

   private Block packed() {
      return (Block)ThedullingModBlocks.PACKED_DULLSTONE.get();
   }

   private boolean isEntityFreeBox(BlockPos pos, int w, int h, int d) {
      AABB box = new AABB(
         (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (double)(pos.getX() + w), (double)(pos.getY() + h), (double)(pos.getZ() + d)
      );
      return this.level().noCollision(box);
   }

   private boolean canReplace(BlockPos pos) {
      BlockState st = this.level().getBlockState(pos);
      return st.isAir() || st.canBeReplaced();
   }

   private boolean isSolidAt(BlockPos p) {
      BlockState s = this.level().getBlockState(p);
      if (s.isAir()) {
         return false;
      } else {
         try {
            if (s.isSolidRender(this.level(), p)) {
               return true;
            }
         } catch (Throwable var4) {
         }

         try {
            return !s.getCollisionShape(this.level(), p).isEmpty();
         } catch (Throwable var5) {
            return !s.canBeReplaced();
         }
      }
   }

   private boolean hasAnchorNeighbor(BlockPos p) {
      return this.isSolidAt(p.below())
         || this.isSolidAt(p.above())
         || this.isSolidAt(p.west())
         || this.isSolidAt(p.east())
         || this.isSolidAt(p.north())
         || this.isSolidAt(p.south());
   }

   private Block chooseDullPalette(RandomSource rng) {
      return rng.nextInt(4) == 0 ? this.dullBricks() : this.dullstone();
   }

   private void tryPlaceDull(BlockPos pos) {
      if (this.isEntityFreeBox(pos, 1, 2, 1)) {
         if (this.canReplace(pos)) {
            if (this.level().getFluidState(pos).isEmpty()) {
               if (this.hasAnchorNeighbor(pos)) {
                  this.level().setBlock(pos, this.chooseDullPalette(this.getRandom()).defaultBlockState(), 2);
               }
            }
         }
      }
   }

   private void tryPlaceDull(MutableBlockPos pos) {
      if (this.isEntityFreeBox(pos, 1, 2, 1)) {
         if (this.canReplace(pos)) {
            if (this.level().getFluidState(pos).isEmpty()) {
               if (this.hasAnchorNeighbor(pos)) {
                  this.level().setBlock(pos, this.chooseDullPalette(this.getRandom()).defaultBlockState(), 2);
               }
            }
         }
      }
   }

   private void clearAirColumn(int x, int yStart, int z, int height) {
      MutableBlockPos m = new MutableBlockPos();

      for (int i = 0; i < height; i++) {
         m.set(x, yStart + i, z);
         if (!this.isEntityFreeBox(m, 1, 2, 1)) {
            break;
         }

         BlockState st = this.level().getBlockState(m);
         if (!st.isAir()) {
            this.level().setBlock(m, Blocks.AIR.defaultBlockState(), 2);
         }
      }
   }

   private double centerX(BlockPos p) {
      return (double)p.getX() + 0.5;
   }

   private double centerY(BlockPos p) {
      return (double)p.getY() + 0.5;
   }

   private double centerZ(BlockPos p) {
      return (double)p.getZ() + 0.5;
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

   private class BuildPlannerGoal extends Goal {
      private final double speed;

      public BuildPlannerGoal(double speed) {
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
         this.speed = speed;
      }

      public boolean canUse() {
         return true;
      }

      public boolean canContinueToUse() {
         return true;
      }

      public boolean isInterruptable() {
         return false;
      }

      public void tick() {
         switch (BuilderEntity.this.phase) {
            case SEEK_TARGET:
               BuilderEntity.this.currentBuildTarget = this.pickBuildTarget();
               if (BuilderEntity.this.currentBuildTarget != null) {
                  BuilderEntity.this.travelNoProgressTicks = 0;
                  BuilderEntity.this.travelHardTimeoutTicks = 0;
                  this.gotoPos(
                     BuilderEntity.this.centerX(BuilderEntity.this.currentBuildTarget),
                     BuilderEntity.this.centerY(BuilderEntity.this.currentBuildTarget),
                     BuilderEntity.this.centerZ(BuilderEntity.this.currentBuildTarget),
                     this.speed
                  );
                  BuilderEntity.this.phase = BuilderEntity.Phase.TRAVEL;
               }
               break;
            case TRAVEL:
               if (BuilderEntity.this.currentBuildTarget == null) {
                  BuilderEntity.this.phase = BuilderEntity.Phase.SEEK_TARGET;
               } else {
                  double tx = BuilderEntity.this.centerX(BuilderEntity.this.currentBuildTarget);
                  double ty = BuilderEntity.this.centerY(BuilderEntity.this.currentBuildTarget);
                  double tz = BuilderEntity.this.centerZ(BuilderEntity.this.currentBuildTarget);
                  if (!this.isNear(tx, ty, tz, 3.6)) {
                     this.gotoPos(tx, ty, tz, this.speed);
                     this.watchdogTravel(tx, ty, tz);
                     if (BuilderEntity.this.travelHardTimeoutTicks > 240) {
                        BuilderEntity.this.currentBuildTarget = null;
                        BuilderEntity.this.phase = BuilderEntity.Phase.SEEK_TARGET;
                     }
                  } else {
                     BuilderEntity.this.phase = BuilderEntity.Phase.EXECUTE;
                  }
               }
               break;
            case EXECUTE:
               if (BuilderEntity.this.buildQueue.isEmpty() && BuilderEntity.this.currentBuildTarget != null) {
                  this.enqueueFormationWork(BuilderEntity.this.currentBuildTarget);
               }

               this.placeQueuedBlocksBudgeted();
               if (BuilderEntity.this.buildQueue.isEmpty()) {
                  BuilderEntity.this.currentBuildTarget = null;
                  BuilderEntity.this.phase = BuilderEntity.Phase.SEEK_TARGET;
               }
         }
      }

      private boolean isNear(double tx, double ty, double tz, double r) {
         double dx = BuilderEntity.this.getX() - tx;
         double dy = BuilderEntity.this.getY() - ty;
         double dz = BuilderEntity.this.getZ() - tz;
         return dx * dx + dy * dy + dz * dz <= r * r;
      }

      private void gotoPos(double tx, double ty, double tz, double spd) {
         PathNavigation nav = BuilderEntity.this.getNavigation();
         if (!nav.isInProgress() || tx != BuilderEntity.this.lastGotoX || ty != BuilderEntity.this.lastGotoY || tz != BuilderEntity.this.lastGotoZ) {
            BuilderEntity.this.lastGotoX = tx;
            BuilderEntity.this.lastGotoY = ty;
            BuilderEntity.this.lastGotoZ = tz;
            if (!nav.moveTo(tx, ty, tz, spd)) {
               nav.stop();
               BuilderEntity.this.getMoveControl().setWantedPosition(tx, ty, tz, spd);
            }
         }
      }

      private void watchdogTravel(double tx, double ty, double tz) {
         double dx = BuilderEntity.this.getX() - tx;
         double dy = BuilderEntity.this.getY() - ty;
         double dz = BuilderEntity.this.getZ() - tz;
         double prog = Math.abs(dx - BuilderEntity.this.lastDX) + Math.abs(dy - BuilderEntity.this.lastDY) + Math.abs(dz - BuilderEntity.this.lastDZ);
         BuilderEntity.this.lastDX = dx;
         BuilderEntity.this.lastDY = dy;
         BuilderEntity.this.lastDZ = dz;
         if (prog < 0.02) {
            BuilderEntity.this.travelNoProgressTicks++;
         } else {
            BuilderEntity.this.travelNoProgressTicks = 0;
         }

         if (BuilderEntity.this.travelNoProgressTicks >= 25) {
            this.gotoPos(tx, ty, tz, this.speed);
            BuilderEntity.this.travelNoProgressTicks = 0;
         }

         BuilderEntity.this.travelHardTimeoutTicks++;
      }

      private BlockPos pickBuildTarget() {
         RandomSource rng = BuilderEntity.this.getRandom();
         BlockPos center = BuilderEntity.this.blockPosition();
         int radMin = 6;
         int radMax = 32;
         int attempts = 0;
         if (attempts < 36) {
            int rad = radMin + rng.nextInt(Math.max(1, radMax - radMin + 1));
            double ang = rng.nextDouble() * Math.PI * 2.0;
            int x = center.getX() + (int)Math.round(Math.cos(ang) * (double)rad);
            int z = center.getZ() + (int)Math.round(Math.sin(ang) * (double)rad);
            BlockPos surface = BuilderEntity.this.level().getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            return new BlockPos(x, surface.getY(), z);
         } else {
            return null;
         }
      }

      private void placeQueuedBlocksBudgeted() {
         int n = 0;

         for (MutableBlockPos m = new MutableBlockPos(); n < 12 && !BuilderEntity.this.buildQueue.isEmpty(); n++) {
            BlockPos p = BuilderEntity.this.buildQueue.pollFirst();
            m.set(p.getX(), p.getY(), p.getZ());
            BuilderEntity.this.tryPlaceDull(m);
         }
      }

      private void enqueueFormationWork(BlockPos origin) {
         RandomSource rng = BuilderEntity.this.getRandom();
         switch (rng.nextInt(7)) {
            case 0:
               this.enqueuePillar(origin, 3 + rng.nextInt(6));
               break;
            case 1:
               this.enqueueSlabPlate(origin, 2 + rng.nextInt(3));
               BuilderEntity.this.clearAirColumn(origin.getX(), origin.getY() + 1, origin.getZ(), 2);
               break;
            case 2:
               this.enqueueCross(origin);
               break;
            case 3:
               this.enqueueCubeChunk(origin, 1 + rng.nextInt(2));
               break;
            case 4:
               this.enqueuePyramid(origin, 2 + rng.nextInt(3));
               break;
            case 5:
               this.enqueueInvertedPyramid(origin, 2 + rng.nextInt(3));
               break;
            default:
               this.enqueueBlobSphereish(origin, 2 + rng.nextInt(3));
         }
      }

      private void offerIfBuildable(MutableBlockPos m) {
         BuilderEntity.this.buildQueue.add(m.immutable());
      }

      private void enqueuePillar(BlockPos o, int h) {
         MutableBlockPos m = new MutableBlockPos();
         int x = o.getX();
         int y = o.getY();
         int z = o.getZ();

         for (int i = 0; i < h; i++) {
            m.set(x, y + i, z);
            this.offerIfBuildable(m);
         }
      }

      private void enqueueSlabPlate(BlockPos o, int r) {
         MutableBlockPos m = new MutableBlockPos();
         int ox = o.getX();
         int oy = o.getY();
         int oz = o.getZ();

         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               m.set(ox + dx, oy, oz + dz);
               this.offerIfBuildable(m);
            }
         }
      }

      private void enqueueCross(BlockPos o) {
         MutableBlockPos mx = new MutableBlockPos();
         MutableBlockPos mz = new MutableBlockPos();
         int ox = o.getX();
         int oy = o.getY();
         int oz = o.getZ();

         for (int i = -3; i <= 3; i++) {
            mx.set(ox + i, oy, oz);
            mz.set(ox, oy, oz + i);
            this.offerIfBuildable(mx);
            this.offerIfBuildable(mz);
         }
      }

      private void enqueueCubeChunk(BlockPos o, int r) {
         MutableBlockPos m = new MutableBlockPos();
         int cx = o.getX();
         int cy = o.getY();
         int cz = o.getZ();

         for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
               for (int dz = -r; dz <= r; dz++) {
                  m.set(cx + dx, cy + dy, cz + dz);
                  this.offerIfBuildable(m);
               }
            }
         }
      }

      private void enqueuePyramid(BlockPos o, int r) {
         MutableBlockPos m = new MutableBlockPos();
         int ox = o.getX();
         int oy = o.getY();
         int oz = o.getZ();

         for (int y = 0; y <= r; y++) {
            int rr = r - y;

            for (int dx = -rr; dx <= rr; dx++) {
               for (int dz = -rr; dz <= rr; dz++) {
                  m.set(ox + dx, oy + y, oz + dz);
                  this.offerIfBuildable(m);
               }
            }
         }
      }

      private void enqueueInvertedPyramid(BlockPos o, int r) {
         MutableBlockPos m = new MutableBlockPos();
         int ox = o.getX();
         int oy = o.getY();
         int oz = o.getZ();

         for (int y = 0; y <= r; y++) {
            int rr = r - y;

            for (int dx = -rr; dx <= rr; dx++) {
               for (int dz = -rr; dz <= rr; dz++) {
                  m.set(ox + dx, oy - y, oz + dz);
                  this.offerIfBuildable(m);
               }
            }
         }
      }

      private void enqueueBlobSphereish(BlockPos o, int r) {
         MutableBlockPos m = new MutableBlockPos();
         int ox = o.getX();
         int oy = o.getY();
         int oz = o.getZ();

         for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
               for (int dz = -r; dz <= r; dz++) {
                  if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) <= r) {
                     m.set(ox + dx, oy + dy, oz + dz);
                     this.offerIfBuildable(m);
                  }
               }
            }
         }
      }
   }

   private static enum Phase {
      SEEK_TARGET,
      TRAVEL,
      EXECUTE;
   }
}
