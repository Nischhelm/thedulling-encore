package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class StoredNutrientsOnTickUpdateProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      ThedullingMod.queueServerWork(100, () -> {
         if (world.getBlockState(BlockPos.containing(x, y - 1.0, z)).getBlock() != ThedullingModBlocks.STORED_NUTRIENTS.get()) {
            world.setBlock(BlockPos.containing(x, y - 1.0, z), ((Block)ThedullingModBlocks.NUTRIENT_CASING.get()).defaultBlockState(), 3);
         }

         if (world.getBlockState(BlockPos.containing(x, y + 1.0, z)).getBlock() != ThedullingModBlocks.STORED_NUTRIENTS.get()) {
            world.setBlock(BlockPos.containing(x, y + 1.0, z), ((Block)ThedullingModBlocks.NUTRIENT_CASING.get()).defaultBlockState(), 3);
         }

         if (world.getBlockState(BlockPos.containing(x + 1.0, y, z)).getBlock() != ThedullingModBlocks.STORED_NUTRIENTS.get()) {
            world.setBlock(BlockPos.containing(x + 1.0, y, z), ((Block)ThedullingModBlocks.NUTRIENT_CASING.get()).defaultBlockState(), 3);
         }

         if (world.getBlockState(BlockPos.containing(x - 1.0, y, z)).getBlock() != ThedullingModBlocks.STORED_NUTRIENTS.get()) {
            world.setBlock(BlockPos.containing(x - 1.0, y, z), ((Block)ThedullingModBlocks.NUTRIENT_CASING.get()).defaultBlockState(), 3);
         }

         if (world.getBlockState(BlockPos.containing(x, y, z - 1.0)).getBlock() != ThedullingModBlocks.STORED_NUTRIENTS.get()) {
            world.setBlock(BlockPos.containing(x, y, z - 1.0), ((Block)ThedullingModBlocks.NUTRIENT_CASING.get()).defaultBlockState(), 3);
         }

         if (world.getBlockState(BlockPos.containing(x, y, z + 1.0)).getBlock() != ThedullingModBlocks.STORED_NUTRIENTS.get()) {
            world.setBlock(BlockPos.containing(x, y, z + 1.0), ((Block)ThedullingModBlocks.NUTRIENT_CASING.get()).defaultBlockState(), 3);
         }
      });
   }
}
