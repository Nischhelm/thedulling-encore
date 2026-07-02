package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

public final class BurgeoningBloomHelper {
   private static final int SNAPSHOT_RADIUS_XZ = 6;
   private static final int SNAPSHOT_MIN_DY = -3;
   private static final int SNAPSHOT_MAX_DY = 16;

   private BurgeoningBloomHelper() {
   }

   public static boolean bloom(ServerLevel level, BlockPos groundPos, RandomSource random) {
      return tryBloom(level, groundPos, random);
   }

   public static boolean tryBloom(ServerLevel level, BlockPos groundPos, RandomSource random) {
      BlockPos treePos = groundPos.above();
      Map<BlockPos, BlockState> snapshot = captureSnapshot(level, treePos);
      boolean success = bloomInternal(level, groundPos, random);
      if (!success) {
         restoreSnapshot(level, snapshot);
      }

      return success;
   }

   private static boolean bloomInternal(ServerLevel level, BlockPos groundPos, RandomSource random) {
      BlockPos treePos = groundPos.above();
      Set<BlockPos> preexistingBirch = captureExistingBirchMaterial(level, treePos);
      reshapeGround(level, groundPos);
      clearReplaceablesAndLiquidsForTree(level, groundPos);
      level.removeBlock(treePos, false);
      Holder<ConfiguredFeature<?, ?>> holder = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolderOrThrow(TreeFeatures.BIRCH);
      boolean placed = ((ConfiguredFeature)holder.value()).place(level, level.getChunkSource().getGenerator(), random, treePos);
      if (!placed) {
         return false;
      } else {
         replaceSecondNewBirchLogWithHeart(level, treePos, preexistingBirch);
         level.levelEvent(2005, treePos, 0);
         return true;
      }
   }

   private static Map<BlockPos, BlockState> captureSnapshot(ServerLevel level, BlockPos treePos) {
      Map<BlockPos, BlockState> snapshot = new HashMap<>();

      for (int dx = -6; dx <= 6; dx++) {
         for (int dy = -3; dy <= 16; dy++) {
            for (int dz = -6; dz <= 6; dz++) {
               BlockPos pos = treePos.offset(dx, dy, dz);
               snapshot.put(pos.immutable(), level.getBlockState(pos));
            }
         }
      }

      return snapshot;
   }

   private static void restoreSnapshot(ServerLevel level, Map<BlockPos, BlockState> snapshot) {
      for (Entry<BlockPos, BlockState> entry : snapshot.entrySet()) {
         level.setBlock(entry.getKey(), entry.getValue(), 3);
      }
   }

   private static Set<BlockPos> captureExistingBirchMaterial(ServerLevel level, BlockPos treePos) {
      Set<BlockPos> result = new HashSet<>();

      for (int dx = -3; dx <= 3; dx++) {
         for (int dy = 0; dy <= 12; dy++) {
            for (int dz = -3; dz <= 3; dz++) {
               BlockPos pos = treePos.offset(dx, dy, dz);
               BlockState state = level.getBlockState(pos);
               if (isBirchTrunkMaterial(state) || isBirchLeafMaterial(state) || state.is((Block)ThedullingModBlocks.BURGEONING_HEART.get())) {
                  result.add(pos.immutable());
               }
            }
         }
      }

      return result;
   }

   private static void replaceSecondNewBirchLogWithHeart(ServerLevel level, BlockPos treePos, Set<BlockPos> preexistingBirch) {
      List<BlockPos> newLogs = new ArrayList<>();

      for (int dx = -3; dx <= 3; dx++) {
         for (int dy = 0; dy <= 12; dy++) {
            for (int dz = -3; dz <= 3; dz++) {
               BlockPos pos = treePos.offset(dx, dy, dz);
               BlockState state = level.getBlockState(pos);
               if (!preexistingBirch.contains(pos) && isBirchTrunkMaterial(state)) {
                  newLogs.add(pos.immutable());
               }
            }
         }
      }

      if (!newLogs.isEmpty()) {
         newLogs.sort((a, b) -> {
            int yCompare = Integer.compare(a.getY(), b.getY());
            if (yCompare != 0) {
               return yCompare;
            } else {
               double aDist = a.distSqr(treePos);
               double bDist = b.distSqr(treePos);
               return Double.compare(aDist, bDist);
            }
         });
         BlockPos target = newLogs.size() >= 2 ? newLogs.get(1) : newLogs.get(0);
         level.setBlock(target, ((Block)ThedullingModBlocks.BURGEONING_HEART.get()).defaultBlockState(), 3);
      }
   }

   private static boolean isBirchTrunkMaterial(BlockState state) {
      return state.is(Blocks.BIRCH_LOG) || state.is(Blocks.BIRCH_WOOD) || state.is(Blocks.STRIPPED_BIRCH_LOG) || state.is(Blocks.STRIPPED_BIRCH_WOOD);
   }

   private static boolean isBirchLeafMaterial(BlockState state) {
      return state.is(Blocks.BIRCH_LEAVES) || state.is(Blocks.BIRCH_SAPLING) || state.is(Blocks.POTTED_BIRCH_SAPLING);
   }

   private static void reshapeGround(ServerLevel level, BlockPos center) {
      int radius = 3;

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dy = -2; dy <= 3; dy++) {
            for (int dz = -radius; dz <= radius; dz++) {
               if (dx * dx + dz * dz <= radius * radius) {
                  BlockPos pos = center.offset(dx, dy, dz);
                  BlockState state = level.getBlockState(pos);
                  if (!state.isAir() && !isProtectedMaterial(state)) {
                     if (isReplaceableOrLiquid(state)) {
                        level.removeBlock(pos, false);
                     } else if (isConvertibleSolid(level, pos, state)) {
                        BlockState replacement = level.getBlockState(pos.above()).isAir()
                           ? Blocks.GRASS_BLOCK.defaultBlockState()
                           : Blocks.DIRT.defaultBlockState();
                        level.setBlock(pos, replacement, 3);
                     }
                  }
               }
            }
         }
      }
   }

   private static void clearReplaceablesAndLiquidsForTree(ServerLevel level, BlockPos center) {
      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            if (dx * dx + dz * dz <= 5) {
               for (int dy = 1; dy <= 8; dy++) {
                  BlockPos pos = center.offset(dx, dy, dz);
                  BlockState state = level.getBlockState(pos);
                  if (!state.isAir() && !isProtectedMaterial(state) && isReplaceableOrLiquid(state)) {
                     level.removeBlock(pos, false);
                  }
               }
            }
         }
      }
   }

   private static boolean isConvertibleSolid(Level level, BlockPos pos, BlockState state) {
      return (state.blocksMotion() || state.isSolidRender(level, pos)) && !isProtectedMaterial(state);
   }

   private static boolean isReplaceableOrLiquid(BlockState state) {
      return !state.getFluidState().isEmpty() || state.canBeReplaced();
   }

   private static boolean isProtectedMaterial(BlockState state) {
      return state.is(Blocks.GRASS_BLOCK)
         || state.is(Blocks.DIRT)
         || state.is(Blocks.COARSE_DIRT)
         || state.is(Blocks.ROOTED_DIRT)
         || state.is(Blocks.PODZOL)
         || state.is(Blocks.MYCELIUM)
         || state.is(Blocks.BIRCH_LOG)
         || state.is(Blocks.BIRCH_WOOD)
         || state.is(Blocks.STRIPPED_BIRCH_LOG)
         || state.is(Blocks.STRIPPED_BIRCH_WOOD)
         || state.is(Blocks.BIRCH_LEAVES)
         || state.is(Blocks.BIRCH_SAPLING)
         || state.is(Blocks.POTTED_BIRCH_SAPLING)
         || state.is((Block)ThedullingModBlocks.BURGEONING_HEART.get());
   }
}
