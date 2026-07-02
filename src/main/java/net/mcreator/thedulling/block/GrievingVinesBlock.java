package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GrievingVinesBlock extends Block {
   public GrievingVinesBlock() {
      super(Properties.of().sound(SoundType.VINE).instabreak().noCollission().noOcclusion().isRedstoneConductor((bs, br, bp) -> false));
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
      return true;
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 0;
   }

   public VoxelShape getVisualShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      if (context.getClickedFace() != Direction.DOWN) {
         return null;
      } else {
         BlockState state = this.defaultBlockState();
         return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
      }
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos abovePos = pos.above();
      BlockState above = level.getBlockState(abovePos);
      return above.is(this) || above.isFaceSturdy(level, abovePos, Direction.DOWN);
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return dir == Direction.UP && !state.canSurvive(level, pos)
         ? Blocks.AIR.defaultBlockState()
         : super.updateShape(state, dir, neighborState, level, pos, neighborPos);
   }

   public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
      return true;
   }
}
