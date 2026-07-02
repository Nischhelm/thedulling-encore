package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;

public class WyrdTrapdoorBlock extends TrapDoorBlock {
   public WyrdTrapdoorBlock() {
      super(Properties.of().sound(SoundType.STEM).strength(1.5F, 6.0F).noOcclusion().isRedstoneConductor((bs, br, bp) -> false), BlockSetType.STONE);
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 0;
   }
}
