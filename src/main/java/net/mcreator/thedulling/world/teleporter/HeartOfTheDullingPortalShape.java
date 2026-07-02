package net.mcreator.thedulling.world.teleporter;

import java.util.Optional;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.BlockUtil.FoundRectangle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.StatePredicate;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HeartOfTheDullingPortalShape {
   private static final int MIN_OUTER = 4;
   private static final int MAX_OUTER = 16;
   private static final StatePredicate FRAME = (state, level, pos) -> state.getBlock() == ThedullingModBlocks.DULLSTONE_BRICKS.get()
         || state.getBlock() == ThedullingModBlocks.WATCHFUL_DULLSTONE_BRICKS.get();
   private final LevelAccessor level;
   private final Axis axis;
   @Nullable
   private BlockPos originMin;
   private int outer = -1;

   public static Optional<HeartOfTheDullingPortalShape> findEmptyPortalShape(LevelAccessor level, BlockPos pos, Axis axis) {
      return findPortalShape(level, pos, s -> s.isValid(), axis);
   }

   public static Optional<HeartOfTheDullingPortalShape> findPortalShape(
      LevelAccessor level, BlockPos pos, Predicate<HeartOfTheDullingPortalShape> filter, Axis axis
   ) {
      HeartOfTheDullingPortalShape s = new HeartOfTheDullingPortalShape(level, pos, axis);
      return filter.test(s) ? Optional.of(s) : Optional.empty();
   }

   public HeartOfTheDullingPortalShape(LevelAccessor level, BlockPos triggerPos, Axis axis) {
      this.level = level;
      this.axis = axis;
      this.originMin = this.findCubeOriginAround(triggerPos);
   }

   public boolean isValid() {
      return this.originMin != null && this.outer >= 4;
   }

   public int getOuterSize() {
      return this.outer;
   }

   @Nullable
   private BlockPos findCubeOriginAround(BlockPos centerish) {
      for (int dx = -15; dx <= 0; dx++) {
         for (int dy = -15; dy <= 0; dy++) {
            for (int dz = -15; dz <= 0; dz++) {
               BlockPos min = new BlockPos(centerish.getX() + dx, centerish.getY() + dy, centerish.getZ() + dz);
               int size = this.findValidOuterSizeAt(min, true);
               if (size >= 4) {
                  this.outer = size;
                  return min;
               }
            }
         }
      }

      return null;
   }

   private int findValidOuterSizeAt(BlockPos min, boolean allowAirInside) {
      BlockState corner = this.level.getBlockState(min);
      if (!FRAME.test(corner, this.level, min)) {
         return -1;
      } else {
         int runX = this.countFrameRun(min, Direction.EAST);
         int runY = this.countFrameRun(min, Direction.UP);
         int runZ = this.countFrameRun(min, Direction.SOUTH);
         int possibleMax = Math.min(16, Math.min(runX, Math.min(runY, runZ)));
         if (possibleMax < 4) {
            return -1;
         } else {
            for (int size = possibleMax; size >= 4; size--) {
               if (this.isValidCubeAt(min, size, allowAirInside)) {
                  return size;
               }
            }

            return -1;
         }
      }
   }

   private int countFrameRun(BlockPos start, Direction dir) {
      int count = 0;
      MutableBlockPos mp = start.mutable();

      for (int i = 0; i < 16; i++) {
         BlockPos p = mp.immutable();
         if (!FRAME.test(this.level.getBlockState(p), this.level, p)) {
            break;
         }

         count++;
         mp.move(dir);
      }

      return count;
   }

   private boolean isValidCubeAt(BlockPos min, int size, boolean allowAirInside) {
      BlockPos max = min.offset(size - 1, size - 1, size - 1);

      for (int x = min.getX(); x <= max.getX(); x++) {
         for (int y = min.getY(); y <= max.getY(); y++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
               int ex = x != min.getX() && x != max.getX() ? 0 : 1;
               int ey = y != min.getY() && y != max.getY() ? 0 : 1;
               int ez = z != min.getZ() && z != max.getZ() ? 0 : 1;
               BlockPos p = new BlockPos(x, y, z);
               BlockState s = this.level.getBlockState(p);
               if (ex + ey + ez >= 2) {
                  if (!FRAME.test(s, this.level, p)) {
                     return false;
                  }
               } else if (!isInsideValid(s, allowAirInside)) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean isInsideValid(BlockState state, boolean allowAirInside) {
      return state.getBlock() == ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get() ? true : allowAirInside && state.isAir();
   }

   public void createPortalBlocks() {
      if (this.originMin != null && this.outer >= 4) {
         BlockState portal = (BlockState)((Block)ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get())
            .defaultBlockState()
            .setValue(NetherPortalBlock.AXIS, this.axis);
         BlockPos min = this.originMin;
         BlockPos max = this.originMin.offset(this.outer - 1, this.outer - 1, this.outer - 1);

         for (int x = min.getX() + 1; x <= max.getX() - 1; x++) {
            for (int y = min.getY() + 1; y <= max.getY() - 1; y++) {
               for (int z = min.getZ() + 1; z <= max.getZ() - 1; z++) {
                  BlockPos p = new BlockPos(x, y, z);
                  this.level.setBlock(p, portal, 18);
                  if (this.level instanceof ServerLevel sl) {
                     sl.getPoiManager().add(p, HeartOfTheDullingTeleporter.poi);
                  }
               }
            }
         }
      }
   }

   public static boolean isValidLitCube(LevelAccessor level, BlockPos frameMin, int outer) {
      if (outer >= 4 && outer <= 16) {
         BlockPos max = frameMin.offset(outer - 1, outer - 1, outer - 1);

         for (int x = frameMin.getX(); x <= max.getX(); x++) {
            for (int y = frameMin.getY(); y <= max.getY(); y++) {
               for (int z = frameMin.getZ(); z <= max.getZ(); z++) {
                  int ex = x != frameMin.getX() && x != max.getX() ? 0 : 1;
                  int ey = y != frameMin.getY() && y != max.getY() ? 0 : 1;
                  int ez = z != frameMin.getZ() && z != max.getZ() ? 0 : 1;
                  int sum = ex + ey + ez;
                  BlockPos p = new BlockPos(x, y, z);
                  BlockState s = level.getBlockState(p);
                  if (sum >= 2) {
                     if (!FRAME.test(s, level, p)) {
                        return false;
                     }
                  } else if (sum == 1) {
                     if (!s.isAir()) {
                        return false;
                     }
                  } else if (s.getBlock() != ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()) {
                     return false;
                  }
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static Vec3 getRelativePosition(FoundRectangle rect, Axis axis, Vec3 pos, EntityDimensions dims) {
      double d0 = (double)rect.axis1Size - (double)dims.width;
      double d1 = (double)rect.axis2Size - (double)dims.height;
      BlockPos min = rect.minCorner;
      double xFrac;
      if (d0 > 0.0) {
         float f = (float)min.get(axis) + dims.width / 2.0F;
         xFrac = Mth.clamp(Mth.inverseLerp(pos.get(axis) - (double)f, 0.0, d0), 0.0, 1.0);
      } else {
         xFrac = 0.5;
      }

      double yFrac;
      if (d1 > 0.0) {
         Axis yAxis = Axis.Y;
         yFrac = Mth.clamp(Mth.inverseLerp(pos.get(yAxis) - (double)min.get(yAxis), 0.0, d1), 0.0, 1.0);
      } else {
         yFrac = 0.0;
      }

      Axis other = axis == Axis.X ? Axis.Z : Axis.X;
      double zOff = pos.get(other) - ((double)min.get(other) + 0.5);
      return new Vec3(xFrac, yFrac, zOff);
   }

   public static PortalInfo createPortalInfo(ServerLevel level, FoundRectangle rect, Axis axis, Vec3 rel, Entity entity, Vec3 velocity, float yRot, float xRot) {
      BlockPos min = rect.minCorner;
      BlockState state = level.getBlockState(min);
      Axis portalAxis = state.getOptionalValue(BlockStateProperties.HORIZONTAL_AXIS).orElse(Axis.X);
      double a1 = (double)rect.axis1Size;
      double a2 = (double)rect.axis2Size;
      EntityDimensions dims = entity.getDimensions(entity.getPose());
      int rotAdj = axis == portalAxis ? 0 : 90;
      Vec3 vel = axis == portalAxis ? velocity : new Vec3(velocity.z, velocity.y, -velocity.x);
      double dx = (double)dims.width / 2.0 + (a1 - (double)dims.width) * rel.x();
      double dy = (a2 - (double)dims.height) * rel.y();
      double dz = 0.5 + rel.z();
      boolean flag = portalAxis == Axis.X;
      Vec3 pos = new Vec3((double)min.getX() + (flag ? dx : dz), (double)min.getY() + dy, (double)min.getZ() + (flag ? dz : dx));
      Vec3 safe = findCollisionFreePosition(pos, level, entity, dims);
      return new PortalInfo(safe, vel, yRot + (float)rotAdj, xRot);
   }

   private static Vec3 findCollisionFreePosition(Vec3 pos, ServerLevel level, Entity entity, EntityDimensions dims) {
      if (!(dims.width > 4.0F) && !(dims.height > 4.0F)) {
         double halfH = (double)dims.height / 2.0;
         Vec3 top = pos.add(0.0, halfH, 0.0);
         VoxelShape shape = Shapes.create(AABB.ofSize(top, (double)dims.width, 0.0, (double)dims.width).expandTowards(0.0, 1.0, 0.0).inflate(1.0E-6));
         Optional<Vec3> free = level.findFreePosition(entity, shape, top, (double)dims.width, (double)dims.height, (double)dims.width);
         return free.<Vec3>map(v -> v.subtract(0.0, halfH, 0.0)).orElse(pos);
      } else {
         return pos;
      }
   }
}
