package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class DullstoneBlockAddedProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      if (Math.random() > 0.9) {
         world.setBlock(BlockPos.containing(x, y + 1.0, z), ((Block)ThedullingModBlocks.DULLSPROUT.get()).defaultBlockState(), 3);
      } else if (Math.random() > 0.9) {
         if (Math.random() > 0.9) {
            world.setBlock(BlockPos.containing(x, y + 1.0, z), ((Block)ThedullingModBlocks.DULLSPRIG.get()).defaultBlockState(), 3);
         } else if (Math.random() > 0.9) {
            if (Math.random() > 0.9) {
               world.setBlock(BlockPos.containing(x, y + 1.0, z), ((Block)ThedullingModBlocks.DULLZOME.get()).defaultBlockState(), 3);
            } else if (Math.random() > 0.9) {
               world.setBlock(BlockPos.containing(x, y + 1.0, z), ((Block)ThedullingModBlocks.DULLGROWTH.get()).defaultBlockState(), 3);
            }
         }
      }

      if (Math.random() > 0.9) {
         ThedullingMod.queueServerWork(
            100, () -> world.setBlock(BlockPos.containing(x, y, z), ((Block)ThedullingModBlocks.DULLROCK.get()).defaultBlockState(), 3)
         );
      }
   }
}
