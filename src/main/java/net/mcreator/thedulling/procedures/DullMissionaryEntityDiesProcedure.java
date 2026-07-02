package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class DullMissionaryEntityDiesProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      if (world instanceof ServerLevel level) {
         BlockPos pos = BlockPos.containing(x, y, z);
         BlockState oldState = level.getBlockState(pos);
         BlockState newState = ((Block)ThedullingModBlocks.DULLNODE.get()).defaultBlockState();
         level.setBlock(pos, newState, 3);
         DullingWorldData.get(level).onBlockChanged(level, pos, oldState, newState);
      }
   }
}
