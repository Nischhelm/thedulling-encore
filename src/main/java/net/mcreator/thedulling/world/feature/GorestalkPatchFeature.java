package net.mcreator.thedulling.world.feature;

import com.mojang.serialization.Codec;
import net.mcreator.thedulling.block.GorestalkBlock;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class GorestalkPatchFeature extends Feature<NoneFeatureConfiguration> {
   private static final int MAX_HEIGHT = 9;
   private static final int PATCH_CHANCE = 22;
   private static final int PATCH_RADIUS = 9;
   private static final int MIN_PATCH_SIZE = 9;
   private static final int MAX_PATCH_SIZE = 18;

   public GorestalkPatchFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      RandomSource random = context.random();
      BlockPos origin = context.origin();
      int chunkMinX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
      int chunkMinZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
      int minY = level.getMinBuildHeight() + 1;
      int maxY = level.getMaxBuildHeight() - 2;
      boolean placedAny = false;

      for (int x = chunkMinX; x < chunkMinX + 16; x++) {
         for (int z = chunkMinZ; z < chunkMinZ + 16; z++) {
            for (int y = minY; y <= maxY; y++) {
               BlockPos supportPos = new BlockPos(x, y, z);
               BlockState supportState = level.getBlockState(supportPos);
               if (supportState.is((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get())) {
                  if (level.isEmptyBlock(supportPos.above()) && random.nextInt(22) == 0 && this.placePatch(level, random, supportPos, Direction.UP)) {
                     placedAny = true;
                  }

                  if (level.isEmptyBlock(supportPos.below()) && random.nextInt(22) == 0 && this.placePatch(level, random, supportPos, Direction.DOWN)) {
                     placedAny = true;
                  }
               }
            }
         }
      }

      return placedAny;
   }

   private boolean placePatch(WorldGenLevel level, RandomSource random, BlockPos centerSupport, Direction facing) {
      boolean placed = false;
      if (this.placeSingleStalk(level, random, centerSupport, facing)) {
         placed = true;
      }

      int attempts = 9 + random.nextInt(10);

      for (int i = 0; i < attempts; i++) {
         int dx = random.nextInt(19) - 9;
         int dz = random.nextInt(19) - 9;
         BlockPos candidateSupport = centerSupport.offset(dx, 0, dz);
         if (level.getBlockState(candidateSupport).is((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get())
            && level.isEmptyBlock(candidateSupport.relative(facing))
            && this.placeSingleStalk(level, random, candidateSupport, facing)) {
            placed = true;
         }
      }

      return placed;
   }

   private boolean placeSingleStalk(WorldGenLevel level, RandomSource random, BlockPos supportPos, Direction facing) {
      if (!level.getBlockState(supportPos).is((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get())) {
         return false;
      } else {
         BlockPos basePos = supportPos.relative(facing);
         if (!level.isEmptyBlock(basePos)) {
            return false;
         } else {
            int maxAvailable = 0;

            while (maxAvailable < 9 && level.isEmptyBlock(basePos.relative(facing, maxAvailable))) {
               maxAvailable++;
            }

            if (maxAvailable <= 0) {
               return false;
            } else {
               int height = 1 + random.nextInt(maxAvailable);

               for (int i = 0; i < height; i++) {
                  BlockPos placePos = basePos.relative(facing, i);
                  boolean tip = i == height - 1;
                  BlockState state = (BlockState)((BlockState)((BlockState)((Block)ThedullingModBlocks.GORESTALK.get())
                           .defaultBlockState()
                           .setValue(GorestalkBlock.FACING, facing))
                        .setValue(GorestalkBlock.TIP, tip))
                     .setValue(GorestalkBlock.AGE, 0);
                  level.setBlock(placePos, state, 2);
               }

               return true;
            }
         }
      }
   }
}
