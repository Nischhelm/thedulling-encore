package net.mcreator.thedulling;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class RisingBlockEntity extends Entity {
   private static final EntityDataAccessor<BlockState> DATA_STATE = SynchedEntityData.defineId(RisingBlockEntity.class, EntityDataSerializers.BLOCK_STATE);
   private static final double UPWARD_ACCELERATION = 0.04;
   private static final double DRAG = 0.98;
   private static final double MAX_UPWARD_SPEED = 0.35;
   private static final double PLATFORM_SURFACE_EPSILON = 0.001;
   private static final double PLATFORM_HORIZONTAL_INFLATE = 0.001;
   private static final double PLATFORM_GRAB_BELOW_TOP = 0.2;
   private static final double PLATFORM_GRAB_ABOVE_TOP = 0.35;
   private static final int MAX_LIFE_TICKS = 600;
   private int lifeTicks = 0;

   public RisingBlockEntity(EntityType<? extends RisingBlockEntity> type, Level level) {
      super(type, level);
      this.blocksBuilding = true;
      this.refreshDimensions();
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_STATE, Blocks.AIR.defaultBlockState());
   }

   public void setCarriedState(BlockState state) {
      this.entityData.set(DATA_STATE, state);
   }

   public BlockState getCarriedState() {
      return (BlockState)this.entityData.get(DATA_STATE);
   }

   public boolean hasValidCarriedBlock() {
      BlockState carried = this.getCarriedState();
      return carried != null && !carried.isAir();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.fixed(1.0F, 1.0F);
   }

   public AABB getRisingCollisionBox() {
      return new AABB(this.getX() - 0.5, this.getY(), this.getZ() - 0.5, this.getX() + 0.5, this.getY() + 1.0, this.getZ() + 0.5);
   }

   public boolean canRisingBlockCollideWith(Entity entity) {
      if (!this.hasValidCarriedBlock()) {
         return false;
      } else if (entity == null) {
         return true;
      } else if (entity == this) {
         return false;
      } else if (entity.isRemoved()) {
         return false;
      } else {
         return entity.isSpectator() ? false : !(entity instanceof RisingBlockEntity);
      }
   }

   public boolean isPickable() {
      return !this.isRemoved() && this.hasValidCarriedBlock();
   }

   public boolean isPushable() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return !this.isRemoved() && this.hasValidCarriedBlock();
   }

   public boolean canCollideWith(Entity entity) {
      return this.canRisingBlockCollideWith(entity);
   }

   public void tick() {
      super.tick();
      BlockState carried = this.getCarriedState();
      if (carried != null && !carried.isAir()) {
         this.lifeTicks++;
         AABB oldCollisionBox = this.getRisingCollisionBox();
         double oldY = this.getY();
         Vec3 motion = this.getDeltaMovement().add(0.0, 0.04, 0.0);
         if (motion.y > 0.35) {
            motion = new Vec3(motion.x, 0.35, motion.z);
         }

         this.setDeltaMovement(motion);
         AABB wantedCollisionBox = oldCollisionBox.move(motion);
         boolean hitCeiling = motion.y > 0.0 && this.hasBlockCollision(wantedCollisionBox);
         boolean atBuildLimit = wantedCollisionBox.maxY >= (double)this.level().getMaxBuildHeight();
         boolean expired = this.lifeTicks > 600;
         if (this.level().isClientSide || !hitCeiling && !atBuildLimit && !expired) {
            this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
            double actualDy = this.getY() - oldY;
            AABB newCollisionBox = this.getRisingCollisionBox();
            if (actualDy > 0.0) {
               this.liftEntitiesOnPlatform(oldCollisionBox, newCollisionBox, actualDy);
            }

            this.setDeltaMovement(this.getDeltaMovement().scale(0.98));
         } else {
            this.placeOrDrop((ServerLevel)this.level(), carried);
            this.discard();
         }
      } else {
         this.discard();
      }
   }

   private boolean hasBlockCollision(AABB box) {
      return this.level().getBlockCollisions(this, box).iterator().hasNext();
   }

   private void liftEntitiesOnPlatform(AABB oldBox, AABB newBox, double actualDy) {
      AABB sweptTopArea = union(oldBox, newBox).inflate(0.001, 0.2, 0.001);

      for (Entity entity : this.level().getEntities(this, sweptTopArea, this::canLiftEntity)) {
         AABB entityBox = entity.getBoundingBox();
         if (horizontalOverlap(entityBox, newBox.inflate(0.001, 0.0, 0.001))) {
            double feetY = entityBox.minY;
            double oldTopY = oldBox.maxY;
            double newTopY = newBox.maxY;
            boolean wasOnOldTop = feetY >= oldTopY - 0.2 && feetY <= oldTopY + 0.35;
            boolean isNearNewTop = feetY >= newTopY - 0.2 && feetY <= newTopY + 0.35;
            boolean blockMovedIntoEntity = entityBox.maxY > newBox.minY && entityBox.minY < newBox.maxY && horizontalOverlap(entityBox, newBox);
            if (wasOnOldTop || isNearNewTop || blockMovedIntoEntity) {
               double targetFeetY = newTopY + 0.001;
               double lift = targetFeetY - entity.getBoundingBox().minY;
               if (!(lift <= 0.0)) {
                  entity.move(MoverType.PISTON, new Vec3(0.0, lift, 0.0));
                  entity.fallDistance = 0.0F;
                  entity.setOnGround(true);
                  Vec3 entityMotion = entity.getDeltaMovement();
                  if (entityMotion.y < 0.0) {
                     entity.setDeltaMovement(entityMotion.x, 0.0, entityMotion.z);
                  }
               }
            }
         }
      }
   }

   private boolean canLiftEntity(Entity entity) {
      if (entity == null) {
         return false;
      } else if (entity == this) {
         return false;
      } else if (entity.isRemoved()) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else {
         return entity.isSpectator() ? false : !(entity instanceof RisingBlockEntity);
      }
   }

   private static boolean horizontalOverlap(AABB a, AABB b) {
      return a.maxX > b.minX && a.minX < b.maxX && a.maxZ > b.minZ && a.minZ < b.maxZ;
   }

   private static AABB union(AABB a, AABB b) {
      return new AABB(
         Math.min(a.minX, b.minX),
         Math.min(a.minY, b.minY),
         Math.min(a.minZ, b.minZ),
         Math.max(a.maxX, b.maxX),
         Math.max(a.maxY, b.maxY),
         Math.max(a.maxZ, b.maxZ)
      );
   }

   private void placeOrDrop(ServerLevel level, BlockState carried) {
      BlockPos pos = this.blockPosition();
      BlockPos placePos = pos;

      for (int i = 0; i < 2 && !level.getBlockState(placePos).canBeReplaced(); i++) {
         placePos = placePos.below();
      }

      if (level.isLoaded(placePos)) {
         BlockPos abovePos = placePos.above();
         boolean supported = level.getBlockState(abovePos).isFaceSturdy(level, abovePos, Direction.DOWN);
         boolean replaceable = level.getBlockState(placePos).canBeReplaced();
         if (supported && replaceable) {
            level.setBlock(placePos, carried, 3);
         } else {
            Block.popResource(level, placePos, new ItemStack(carried.getBlock()));
         }
      }
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("BlockState")) {
         this.setCarriedState(NbtUtils.readBlockState(this.level().holderLookup(Registries.BLOCK), tag.getCompound("BlockState")));
      }

      this.lifeTicks = tag.getInt("Life");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      BlockState carried = this.getCarriedState();
      if (carried != null && !carried.isAir()) {
         tag.put("BlockState", NbtUtils.writeBlockState(carried));
      }

      tag.putInt("Life", this.lifeTicks);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
