package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class DullrockBlockAddedProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      if (Math.random() > 0.9) {
         ThedullingMod.queueServerWork(
            20, () -> world.setBlock(BlockPos.containing(x, y, z), ((Block)ThedullingModBlocks.DULL_SPAWNER.get()).defaultBlockState(), 3)
         );
      }
   }
}
