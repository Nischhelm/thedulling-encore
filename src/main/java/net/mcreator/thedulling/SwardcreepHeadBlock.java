package net.mcreator.thedulling;

import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SwardcreepHeadBlock extends GrowingPlantHeadBlock {
   private static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

   public SwardcreepHeadBlock() {
      super(Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.FUNGUS).lightLevel(s -> 5), Direction.DOWN, SHAPE, false, 0.0);
   }

   public boolean isRandomlyTicking(BlockState state) {
      return false;
   }

   protected Block getBodyBlock() {
      return (Block)ThedullingModBlocks.SWARDCREEP_PLANT.get();
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos above = pos.above();
      BlockState stAbove = level.getBlockState(above);
      return stAbove.isFaceSturdy(level, above, Direction.DOWN)
         || stAbove.is((Block)ThedullingModBlocks.WYRD_BLOOM.get())
         || stAbove.getBlock() == this.getBodyBlock()
         || stAbove.getBlock() == this;
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (dir == this.growthDirection.getOpposite() && !this.canSurvive(state, level, pos)) {
         return Blocks.AIR.defaultBlockState();
      } else {
         if (dir == this.growthDirection) {
            Block nb = neighborState.getBlock();
            if (nb == this || nb == this.getBodyBlock()) {
               return this.getBodyBlock().defaultBlockState();
            }
         }

         return super.updateShape(state, dir, neighborState, level, pos, neighborPos);
      }
   }

   protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
      return 0;
   }

   protected boolean canGrowInto(BlockState state) {
      return state.isAir();
   }

   public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
      return true;
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      BlockPos pos = ctx.getClickedPos();
      return this.canSurvive(this.defaultBlockState(), ctx.getLevel(), pos) ? this.defaultBlockState() : null;
   }

   public VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
      return SHAPE;
   }

   public VoxelShape getOcclusionShape(BlockState s, BlockGetter w, BlockPos p) {
      return SHAPE;
   }
}
