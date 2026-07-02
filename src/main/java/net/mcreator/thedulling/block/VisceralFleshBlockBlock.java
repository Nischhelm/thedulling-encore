package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class VisceralFleshBlockBlock extends Block {
   public VisceralFleshBlockBlock() {
      super(Properties.of().sound(SoundType.HONEY_BLOCK).strength(4.0F, 3.0F).speedFactor(0.5F).jumpFactor(0.5F));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }
}
