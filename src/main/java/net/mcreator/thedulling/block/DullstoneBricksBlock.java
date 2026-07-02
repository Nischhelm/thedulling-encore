package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class DullstoneBricksBlock extends Block {
   public DullstoneBricksBlock() {
      super(Properties.of().sound(SoundType.STONE).strength(3.0F, 10.0F).requiresCorrectToolForDrops());
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide) {
         if (!oldState.is(state.getBlock())) {
            if (level instanceof ServerLevel sl) {
               if (sl.getRandom().nextInt(6) == 0) {
                  int delay = 30 + sl.getRandom().nextInt(31);
                  sl.scheduleTick(pos, this, delay);
               }
            }
         }
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (state.is(this)) {
         level.setBlock(pos, ((Block)ThedullingModBlocks.WATCHFUL_DULLSTONE_BRICKS.get()).defaultBlockState(), 3);
      }
   }
}
