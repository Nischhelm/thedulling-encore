package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class TramplerOnEntityTickUpdateProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      if (world.getBlockState(BlockPos.containing(x, y - 1.0, z)).canOcclude() && world.getBlockState(BlockPos.containing(x, y - 2.0, z)).canOcclude()) {
         world.setBlock(BlockPos.containing(x, y - 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x - 1.0, y - 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x + 1.0, y - 1.0, z), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y - 1.0, z + 1.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x, y - 1.0, z - 1.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x + 1.0, y - 1.0, z + 1.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x + 1.0, y - 1.0, z - 1.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x - 1.0, y - 1.0, z + 1.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         world.setBlock(BlockPos.containing(x - 1.0, y - 1.0, z - 1.0), ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
      }
   }
}
