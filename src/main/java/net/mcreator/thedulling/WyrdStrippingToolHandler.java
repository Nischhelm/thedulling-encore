package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.level.BlockEvent.BlockToolModificationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class WyrdStrippingToolHandler {
   @SubscribeEvent
   public static void onToolModify(BlockToolModificationEvent event) {
      if (event.getToolAction().equals(ToolActions.AXE_STRIP)) {
         BlockState state = event.getState();
         if (state.is((Block)ThedullingModBlocks.WYRD_LOG.get())) {
            BlockState out = ((Block)ThedullingModBlocks.STRIPPED_WYRD_LOG.get()).defaultBlockState();
            if (state.hasProperty(RotatedPillarBlock.AXIS)) {
               out = (BlockState)out.setValue(RotatedPillarBlock.AXIS, (Axis)state.getValue(RotatedPillarBlock.AXIS));
            }

            event.setFinalState(out);
         } else if (state.is((Block)ThedullingModBlocks.WYRD_WOOD.get())) {
            BlockState out = ((Block)ThedullingModBlocks.STRIPPED_WYRD_WOOD.get()).defaultBlockState();
            if (state.hasProperty(RotatedPillarBlock.AXIS)) {
               out = (BlockState)out.setValue(RotatedPillarBlock.AXIS, (Axis)state.getValue(RotatedPillarBlock.AXIS));
            }

            event.setFinalState(out);
         }
      }
   }
}
