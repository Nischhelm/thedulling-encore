package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluids;

public class ThuliteClusterBlock extends Block {
   public ThuliteClusterBlock() {
      super(Properties.of().sound(SoundType.POINTED_DRIPSTONE).strength(4.0F).requiresCorrectToolForDrops().randomTicks());
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      Block growthBlock = (Block)ThedullingModBlocks.THULITE_GROWTH.get();

      for (Direction dir : Direction.values()) {
         if (random.nextInt(8) == 0) {
            BlockPos growPos = pos.relative(dir);
            BlockState growPosState = level.getBlockState(growPos);
            boolean waterlogged = growPosState.getFluidState().getType() == Fluids.WATER;
            if (growPosState.isAir() || waterlogged) {
               BlockState newGrowthState = makeGrowthStateForFace(growthBlock.defaultBlockState(), dir, waterlogged);
               if (newGrowthState.canSurvive(level, growPos)) {
                  level.setBlock(growPos, newGrowthState, 3);
               }
            }
         }
      }
   }

   private static BlockState makeGrowthStateForFace(BlockState state, Direction dir, boolean waterlogged) {
      if (dir == Direction.UP) {
         return (BlockState)((BlockState)((BlockState)state.setValue(ThuliteGrowthBlock.FACE, AttachFace.FLOOR))
               .setValue(ThuliteGrowthBlock.FACING, Direction.NORTH))
            .setValue(ThuliteGrowthBlock.WATERLOGGED, waterlogged);
      } else {
         return dir == Direction.DOWN
            ? (BlockState)((BlockState)((BlockState)state.setValue(ThuliteGrowthBlock.FACE, AttachFace.CEILING))
                  .setValue(ThuliteGrowthBlock.FACING, Direction.NORTH))
               .setValue(ThuliteGrowthBlock.WATERLOGGED, waterlogged)
            : (BlockState)((BlockState)((BlockState)state.setValue(ThuliteGrowthBlock.FACE, AttachFace.WALL)).setValue(ThuliteGrowthBlock.FACING, dir))
               .setValue(ThuliteGrowthBlock.WATERLOGGED, waterlogged);
      }
   }
}
