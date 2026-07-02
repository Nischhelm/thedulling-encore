package net.mcreator.thedulling.system;

import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class DullingHooks {
   public static void onBlockChanged(Level world, BlockPos pos, BlockState oldState, BlockState newState) {
      if (!world.isClientSide()) {
         if (world instanceof ServerLevel serverLevel) {
            if (serverLevel.dimension().equals(Level.OVERWORLD)) {
               DullingWorldData.get(serverLevel).onBlockChanged(serverLevel, pos, oldState, newState);
            }
         }
      }
   }
}
