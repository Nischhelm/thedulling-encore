package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class TenebriteBrickStairsBlock extends StairBlock {
   public TenebriteBrickStairsBlock() {
      super(() -> Blocks.AIR.defaultBlockState(), Properties.of().sound(SoundType.DEEPSLATE_BRICKS).strength(9.0F, 29.0F).requiresCorrectToolForDrops());
   }

   public float getExplosionResistance() {
      return 29.0F;
   }

   public boolean isRandomlyTicking(BlockState state) {
      return false;
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 0;
   }
}
