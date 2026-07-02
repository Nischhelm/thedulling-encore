package net.mcreator.thedulling.world.feature;

import com.mojang.serialization.Codec;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class DeceasedTreeFeature extends Feature<NoneFeatureConfiguration> {
   private static final TagKey<Block> ANCHOR_TAG = BlockTags.create(ResourceLocation.fromNamespaceAndPath("thedulling", "deceased_tree_anchor"));
   private static final Direction[] HORIZONTALS = new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

   public DeceasedTreeFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      RandomSource random = context.random();
      BlockPos origin = context.origin();
      boolean giant = random.nextInt(12) == 0;
      int size = giant ? (random.nextInt(3) == 0 ? 3 : 2) : 1;
      int height = giant ? (size == 3 ? Mth.nextInt(random, 10, 18) : Mth.nextInt(random, 8, 15)) : Mth.nextInt(random, 4, 8);
      int minX = size == 1 ? origin.getX() : origin.getX() - random.nextInt(size);
      int minZ = size == 1 ? origin.getZ() : origin.getZ() - random.nextInt(size);
      List<boolean[][]> masks = new ArrayList<>(height);

      for (int i = 0; i < height; i++) {
         masks.add(this.buildLayerMask(size, random));
      }

      boolean canGrowUp = this.hasValidAnchor(level, origin, minX, minZ, masks.get(0), false) && this.canPlaceVolume(level, origin, minX, minZ, masks, 1);
      boolean canGrowDown = this.hasValidAnchor(level, origin, minX, minZ, masks.get(0), true) && this.canPlaceVolume(level, origin, minX, minZ, masks, -1);
      if (!canGrowUp && !canGrowDown) {
         return false;
      } else {
         boolean upsideDown = canGrowUp && canGrowDown ? random.nextBoolean() : canGrowDown;
         int dirY = upsideDown ? -1 : 1;
         BlockState trunkState = (BlockState)((Block)ThedullingModBlocks.DECEASED_LOG.get()).defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y);

         for (int layer = 0; layer < height; layer++) {
            int y = origin.getY() + layer * dirY;
            boolean[][] mask = masks.get(layer);

            for (int dx = 0; dx < size; dx++) {
               for (int dz = 0; dz < size; dz++) {
                  if (mask[dx][dz]) {
                     level.setBlock(new BlockPos(minX + dx, y, minZ + dz), trunkState, 2);
                  }
               }
            }

            if (layer > 0 && layer < height - 1) {
               float branchChance = size == 1 ? 0.28F : 0.16F;
               if (random.nextFloat() < branchChance) {
                  this.tryPlaceBranch(level, random, minX, minZ, y, mask);
               }
            }
         }

         return true;
      }
   }

   private boolean hasValidAnchor(WorldGenLevel level, BlockPos origin, int minX, int minZ, boolean[][] baseMask, boolean upsideDown) {
      int size = baseMask.length;
      int supportY = upsideDown ? origin.getY() + 1 : origin.getY() - 1;
      int trunkY = origin.getY();

      for (int dx = 0; dx < size; dx++) {
         for (int dz = 0; dz < size; dz++) {
            if (baseMask[dx][dz]) {
               BlockPos trunkPos = new BlockPos(minX + dx, trunkY, minZ + dz);
               BlockPos supportPos = new BlockPos(minX + dx, supportY, minZ + dz);
               if (!this.isReplaceable(level, trunkPos)) {
                  return false;
               }

               if (!level.getBlockState(supportPos).is(ANCHOR_TAG)) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private boolean canPlaceVolume(WorldGenLevel level, BlockPos origin, int minX, int minZ, List<boolean[][]> masks, int dirY) {
      for (int layer = 0; layer < masks.size(); layer++) {
         int y = origin.getY() + layer * dirY;
         boolean[][] mask = masks.get(layer);
         int size = mask.length;

         for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
               if (mask[dx][dz]) {
                  BlockPos pos = new BlockPos(minX + dx, y, minZ + dz);
                  if (!this.isReplaceable(level, pos)) {
                     return false;
                  }
               }
            }
         }
      }

      return true;
   }

   private void tryPlaceBranch(WorldGenLevel level, RandomSource random, int minX, int minZ, int y, boolean[][] mask) {
      Direction dir = HORIZONTALS[random.nextInt(HORIZONTALS.length)];
      BlockPos base = this.findBranchBase(minX, minZ, y, mask, dir);
      if (base != null) {
         BlockPos target = base.relative(dir);
         if (this.isReplaceable(level, target)) {
            BlockState branchState = (BlockState)((Block)ThedullingModBlocks.DECEASED_LOG.get())
               .defaultBlockState()
               .setValue(RotatedPillarBlock.AXIS, dir.getAxis());
            level.setBlock(target, branchState, 2);
         }
      }
   }

   private BlockPos findBranchBase(int minX, int minZ, int y, boolean[][] mask, Direction dir) {
      int size = mask.length;
      double center = (double)(size - 1) / 2.0;
      BlockPos best = null;
      int bestPrimary = Integer.MIN_VALUE;
      double bestSecondary = Double.MAX_VALUE;

      for (int dx = 0; dx < size; dx++) {
         for (int dz = 0; dz < size; dz++) {
            if (mask[dx][dz]) {
               int worldX = minX + dx;
               int worldZ = minZ + dz;
               int primary;
               double secondary;
               switch (dir) {
                  case EAST:
                     primary = worldX;
                     secondary = Math.abs((double)dz - center);
                     break;
                  case WEST:
                     primary = -worldX;
                     secondary = Math.abs((double)dz - center);
                     break;
                  case SOUTH:
                     primary = worldZ;
                     secondary = Math.abs((double)dx - center);
                     break;
                  case NORTH:
                     primary = -worldZ;
                     secondary = Math.abs((double)dx - center);
                     break;
                  default:
                     primary = 0;
                     secondary = 0.0;
               }

               if (best == null || primary > bestPrimary || primary == bestPrimary && secondary < bestSecondary) {
                  bestPrimary = primary;
                  bestSecondary = secondary;
                  best = new BlockPos(worldX, y, worldZ);
               }
            }
         }
      }

      return best;
   }

   private boolean[][] buildLayerMask(int size, RandomSource random) {
      boolean[][] mask = new boolean[size][size];

      for (int x = 0; x < size; x++) {
         for (int z = 0; z < size; z++) {
            mask[x][z] = true;
         }
      }

      if (size == 1) {
         return mask;
      } else {
         List<int[]> removable = new ArrayList<>();
         if (size == 2) {
            removable.add(new int[]{0, 0});
            removable.add(new int[]{0, 1});
            removable.add(new int[]{1, 0});
            removable.add(new int[]{1, 1});
         } else {
            for (int x = 0; x < size; x++) {
               for (int z = 0; z < size; z++) {
                  if (x != 1 || z != 1) {
                     removable.add(new int[]{x, z});
                  }
               }
            }
         }

         int maxRemove = size == 2 ? 2 : 5;
         int targetRemovals = random.nextInt(maxRemove + 1);
         int removed = 0;
         int minRemaining = size == 2 ? 2 : 4;

         for (int attempts = 0; attempts < 32 && removed < targetRemovals && !removable.isEmpty(); attempts++) {
            int idx = random.nextInt(removable.size());
            int[] cell = removable.remove(idx);
            mask[cell[0]][cell[1]] = false;
            if (this.isConnected(mask) && this.countFilled(mask) >= minRemaining) {
               removed++;
            } else {
               mask[cell[0]][cell[1]] = true;
            }
         }

         return mask;
      }
   }

   private int countFilled(boolean[][] mask) {
      int count = 0;

      for (int x = 0; x < mask.length; x++) {
         for (int z = 0; z < mask.length; z++) {
            if (mask[x][z]) {
               count++;
            }
         }
      }

      return count;
   }

   private boolean isConnected(boolean[][] mask) {
      int size = mask.length;
      int total = this.countFilled(mask);
      if (total <= 0) {
         return false;
      } else {
         boolean[][] visited = new boolean[size][size];
         ArrayDeque<int[]> queue = new ArrayDeque<>();

         label62:
         for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
               if (mask[x][z]) {
                  visited[x][z] = true;
                  queue.add(new int[]{x, z});
                  break label62;
               }
            }
         }

         int seen = 0;
         int[][] dirs = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

         while (!queue.isEmpty()) {
            int[] cur = queue.removeFirst();
            seen++;

            for (int[] d : dirs) {
               int nx = cur[0] + d[0];
               int nz = cur[1] + d[1];
               if (nx >= 0 && nz >= 0 && nx < size && nz < size && mask[nx][nz] && !visited[nx][nz]) {
                  visited[nx][nz] = true;
                  queue.addLast(new int[]{nx, nz});
               }
            }
         }

         return seen == total;
      }
   }

   private boolean isReplaceable(WorldGenLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return state.isAir() || state.canBeReplaced();
   }
}
