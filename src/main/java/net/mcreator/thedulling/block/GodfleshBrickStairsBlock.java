package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class GodfleshBrickStairsBlock extends StairBlock {
   public GodfleshBrickStairsBlock() {
      super(() -> Blocks.AIR.defaultBlockState(), Properties.of().sound(SoundType.MUD).strength(12.0F).requiresCorrectToolForDrops());
   }

   public float getExplosionResistance() {
      return 12.0F;
   }

   public boolean isRandomlyTicking(BlockState state) {
      return false;
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 0;
   }
}
