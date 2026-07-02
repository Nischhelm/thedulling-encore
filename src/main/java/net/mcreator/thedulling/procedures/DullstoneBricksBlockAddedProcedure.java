package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class DullstoneBricksBlockAddedProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      if (Math.random() > 0.6) {
         ThedullingMod.queueServerWork(100, () -> {
            if (world.getBlockState(BlockPos.containing(x, y, z)).getBlock() == ThedullingModBlocks.DULLSTONE_BRICKS.get()) {
               world.setBlock(BlockPos.containing(x, y, z), ((Block)ThedullingModBlocks.WATCHFUL_DULLSTONE_BRICKS.get()).defaultBlockState(), 3);
            }
         });
      }
   }
}
