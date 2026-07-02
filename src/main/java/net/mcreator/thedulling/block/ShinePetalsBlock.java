package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public class ShinePetalsBlock extends PinkPetalsBlock {
   public ShinePetalsBlock() {
      super(
         Properties.of()
            .mapColor(MapColor.PLANT)
            .sound(SoundType.GRASS)
            .instabreak()
            .noCollission()
            .noOcclusion()
            .pushReaction(PushReaction.DESTROY)
            .lightLevel(state -> {
               return switch (state.getValue(BlockStateProperties.FLOWER_AMOUNT)) {
                  case 1 -> 4;
                  case 2 -> 8;
                  case 3 -> 12;
                  default -> 15;
               };
            })
            .emissiveRendering((state, getter, pos) -> true)
      );
   }

   public int getFlammability(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
      return 0;
   }

   public int getFireSpreadSpeed(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
      return 0;
   }
}
