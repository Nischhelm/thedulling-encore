package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class BurrowTunnelMapper {
   private static final Direction[] ACCESS_FACES = new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN};
   private static final Direction[] SEARCH_DIRECTIONS = new Direction[]{
      Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP
   };

   private BurrowTunnelMapper() {
   }

   public static List<BlockPos> findConnectedEmergenceGrounds(
      ServerLevel level, BlockPos sourceGround, LivingEntity target, int horizontalSearchRadius, int verticalScanDown, int maxTunnelNodes, int maxResults
   ) {
      List<BlockPos> results = new ArrayList<>();
      if (level == null || sourceGround == null || target == null || !target.isAlive()) {
         return results;
      } else if (!isTunnelSolid(level, sourceGround)) {
         return results;
      } else {
         int baseX = (int)Math.floor(target.getX());
         int baseZ = (int)Math.floor(target.getZ());
         int startY = (int)Math.floor(target.getY());
         int radius = Math.max(0, horizontalSearchRadius);
         int checkedCandidates = 0;
         int maxCandidateChecks = Math.max(16, maxResults * 8);

         for (int r = 0; r <= radius && results.size() < maxResults; r++) {
            for (int dx = -r; dx <= r && results.size() < maxResults; dx++) {
               for (int dz = -r; dz <= r && results.size() < maxResults; dz++) {
                  if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                     if (++checkedCandidates > maxCandidateChecks) {
                        return results;
                     }

                     BlockPos candidate = findVisibleEmergenceGroundAt(level, baseX + dx, startY, baseZ + dz, verticalScanDown);
                     if (candidate != null && !containsBlock(results, candidate) && canTunnelBetween(level, sourceGround, candidate, maxTunnelNodes)) {
                        results.add(candidate.immutable());
                     }
                  }
               }
            }
         }

         return results;
      }
   }

   public static boolean canTunnelBetween(ServerLevel level, BlockPos sourceGround, BlockPos targetGround, int maxNodes) {
      if (level == null || sourceGround == null || targetGround == null) {
         return false;
      } else if (!sourceGround.equals(targetGround)) {
         if (isTunnelSolid(level, sourceGround) && isTunnelSolid(level, targetGround)) {
            HashSet<Long> targetFaceNodes = new HashSet<>();

            for (Direction face : ACCESS_FACES) {
               BlockPos touch = targetGround.relative(face);
               if (isTunnelSolid(level, touch)) {
                  targetFaceNodes.add(touch.asLong());
               }
            }

            if (targetFaceNodes.isEmpty()) {
               return false;
            } else {
               int detour = 8;
               int minX = Math.min(sourceGround.getX(), targetGround.getX()) - detour;
               int maxX = Math.max(sourceGround.getX(), targetGround.getX()) + detour;
               int minY = Math.max(level.getMinBuildHeight(), Math.min(sourceGround.getY(), targetGround.getY()) - detour);
               int maxY = Math.min(level.getMaxBuildHeight() - 1, Math.max(sourceGround.getY(), targetGround.getY()) + detour);
               int minZ = Math.min(sourceGround.getZ(), targetGround.getZ()) - detour;
               int maxZ = Math.max(sourceGround.getZ(), targetGround.getZ()) + detour;

               for (Direction startFace : ACCESS_FACES) {
                  BlockPos start = sourceGround.relative(startFace);
                  if (isTunnelSolid(level, start) && withinBounds(start, minX, maxX, minY, maxY, minZ, maxZ)) {
                     if (targetFaceNodes.contains(start.asLong())) {
                        return true;
                     }

                     if (boundedSolidBfs(level, start, targetFaceNodes, maxNodes, minX, maxX, minY, maxY, minZ, maxZ)) {
                        return true;
                     }
                  }
               }

               return false;
            }
         } else {
            return false;
         }
      } else {
         return isTunnelSolid(level, sourceGround) && hasUsableTunnelFace(level, sourceGround);
      }
   }

   private static boolean boundedSolidBfs(
      ServerLevel level, BlockPos start, HashSet<Long> targetFaceNodes, int maxNodes, int minX, int maxX, int minY, int maxY, int minZ, int maxZ
   ) {
      ArrayDeque<BlockPos> queue = new ArrayDeque<>();
      HashSet<Long> visited = new HashSet<>();
      queue.add(start.immutable());
      visited.add(start.asLong());
      int expanded = 0;

      while (!queue.isEmpty() && expanded < maxNodes) {
         BlockPos current = queue.removeFirst();
         expanded++;
         if (targetFaceNodes.contains(current.asLong())) {
            return true;
         }

         for (Direction dir : SEARCH_DIRECTIONS) {
            BlockPos next = current.relative(dir);
            long key = next.asLong();
            if (!visited.contains(key) && withinBounds(next, minX, maxX, minY, maxY, minZ, maxZ) && isTunnelSolid(level, next)) {
               visited.add(key);
               queue.add(next.immutable());
            }
         }
      }

      return false;
   }

   private static boolean hasUsableTunnelFace(ServerLevel level, BlockPos ground) {
      for (Direction face : ACCESS_FACES) {
         if (isTunnelSolid(level, ground.relative(face))) {
            return true;
         }
      }

      return false;
   }

   private static BlockPos findVisibleEmergenceGroundAt(ServerLevel level, int x, int startY, int z, int verticalScanDown) {
      int maxY = clamp(startY, level.getMinBuildHeight(), level.getMaxBuildHeight() - 2);
      int minY = Math.max(level.getMinBuildHeight(), maxY - Math.max(1, verticalScanDown));
      MutableBlockPos cursor = new MutableBlockPos();

      for (int y = maxY; y >= minY; y--) {
         cursor.set(x, y, z);
         if (hasVisibleSurfaceAbove(level, cursor)) {
            return cursor.immutable();
         }
      }

      return null;
   }

   private static boolean hasVisibleSurfaceAbove(ServerLevel level, BlockPos ground) {
      if (ground != null && level.hasChunkAt(ground)) {
         BlockState state = level.getBlockState(ground);
         if (state.isAir()) {
            return false;
         } else if (!state.getFluidState().isEmpty()) {
            return false;
         } else if (!state.blocksMotion()) {
            return false;
         } else if (!state.isFaceSturdy(level, ground, Direction.UP)) {
            return false;
         } else {
            BlockPos above = ground.above();
            if (!level.hasChunkAt(above)) {
               return false;
            } else {
               BlockState aboveState = level.getBlockState(above);
               return !aboveState.getFluidState().isEmpty() ? false : aboveState.getCollisionShape(level, above).isEmpty();
            }
         }
      } else {
         return false;
      }
   }

   private static boolean isTunnelSolid(ServerLevel level, BlockPos pos) {
      if (pos != null && level.hasChunkAt(pos)) {
         BlockState state = level.getBlockState(pos);
         if (state.isAir()) {
            return false;
         } else if (!state.getFluidState().isEmpty()) {
            return false;
         } else {
            return !state.blocksMotion() ? false : !state.getCollisionShape(level, pos).isEmpty();
         }
      } else {
         return false;
      }
   }

   private static boolean withinBounds(BlockPos pos, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
      return pos.getX() >= minX && pos.getX() <= maxX && pos.getY() >= minY && pos.getY() <= maxY && pos.getZ() >= minZ && pos.getZ() <= maxZ;
   }

   private static boolean containsBlock(List<BlockPos> list, BlockPos pos) {
      for (BlockPos existing : list) {
         if (existing.equals(pos)) {
            return true;
         }
      }

      return false;
   }

   private static int clamp(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }
}
