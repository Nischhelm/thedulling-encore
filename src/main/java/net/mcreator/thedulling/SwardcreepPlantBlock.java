package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SwardcreepPlantBlock extends GrowingPlantBodyBlock {
   private static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

   public SwardcreepPlantBlock() {
      super(Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.FUNGUS).lightLevel(s -> 5), Direction.DOWN, SHAPE, false);
   }

   protected GrowingPlantHeadBlock getHeadBlock() {
      return (GrowingPlantHeadBlock)ThedullingModBlocks.SWARDCREEP.get();
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos above = pos.above();
      Block b = level.getBlockState(above).getBlock();
      return b == this.getHeadBlock() || b == this;
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return dir == Direction.UP && !this.canSurvive(state, level, pos)
         ? Blocks.AIR.defaultBlockState()
         : super.updateShape(state, dir, neighborState, level, pos, neighborPos);
   }

   public boolean isLadder(BlockState state, LevelReader world, BlockPos pos, LivingEntity entity) {
      return true;
   }

   public VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
      return SHAPE;
   }

   public VoxelShape getOcclusionShape(BlockState s, BlockGetter w, BlockPos p) {
      return SHAPE;
   }
}
