package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class StoredNutrientsOnBoneMealSuccessProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      world.setBlock(BlockPos.containing(x, y, z), ((Block)ThedullingModBlocks.DULLBLOOM.get()).defaultBlockState(), 3);
   }
}
