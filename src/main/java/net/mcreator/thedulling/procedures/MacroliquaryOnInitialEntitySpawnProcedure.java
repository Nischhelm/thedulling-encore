package net.mcreator.thedulling.procedures;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;

public class MacroliquaryOnInitialEntitySpawnProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      world.setBlock(BlockPos.containing(x, y, z), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 0.0, y + 1.0, z + 0.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y + 1.0, z + 0.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y + 1.0, z + 0.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y + 1.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y + 1.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 0.0, y + 1.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 0.0, y + 1.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y + 1.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y + 1.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 0.0, y - 1.0, z + 0.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y - 1.0, z + 0.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y - 1.0, z + 0.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y - 1.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y - 1.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 0.0, y - 1.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 0.0, y - 1.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y - 1.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y - 1.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y + 0.0, z + 0.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y + 0.0, z + 0.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y + 0.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y + 0.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 0.0, y + 0.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 0.0, y + 0.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x + 1.0, y + 0.0, z - 1.0), Blocks.AIR.defaultBlockState(), 3);
      world.setBlock(BlockPos.containing(x - 1.0, y + 0.0, z + 1.0), Blocks.AIR.defaultBlockState(), 3);
   }
}
