package net.mcreator.thedulling;

import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DullingBlockEvents {
   @SubscribeEvent
   public static void onBlockBreak(BreakEvent event) {
      LevelAccessor accessor = event.getLevel();
      if (!accessor.isClientSide()) {
         if (accessor instanceof ServerLevel serverLevel) {
            if (serverLevel.dimension().equals(Level.OVERWORLD)) {
               BlockPos pos = event.getPos();
               BlockState oldState = event.getState();
               BlockState newState = Blocks.AIR.defaultBlockState();
               DullingWorldData.get(serverLevel).onBlockChanged(serverLevel, pos, oldState, newState);
            }
         }
      }
   }
}
