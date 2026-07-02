package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class DullwarkEntityIsHurtProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      if (Math.random() > 0.9 && Math.random() > 0.5) {
         world.setBlock(BlockPos.containing(x + 3.0, y, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y, z + 3.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x - 3.0, y, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y, z - 3.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x + 3.0, y + 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y + 1.0, z + 3.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x - 3.0, y + 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y + 1.0, z - 3.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x + 3.0, y - 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y - 1.0, z + 3.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x - 3.0, y - 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y - 1.0, z - 3.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
      }
   }
}
