package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class BloomstoneBrickSlabBlock extends SlabBlock {
   public BloomstoneBrickSlabBlock() {
      super(Properties.of().sound(SoundType.DRIPSTONE_BLOCK).strength(2.0F, 10.0F).requiresCorrectToolForDrops());
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 0;
   }
}
