package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DullshardBlock extends Block implements SimpleWaterloggedBlock {
   public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
   public static final EnumProperty<AttachFace> FACE = FaceAttachedHorizontalDirectionalBlock.FACE;
   public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
   private static final VoxelShape SHAPE_FLOOR = Block.box(4.0, 0.0, 4.0, 12.0, 6.0, 12.0);
   private static final VoxelShape SHAPE_CEILING = Block.box(4.0, 10.0, 4.0, 12.0, 16.0, 12.0);
   private static final VoxelShape SHAPE_NORTH = Block.box(4.0, 4.0, 0.0, 12.0, 12.0, 6.0);
   private static final VoxelShape SHAPE_SOUTH = Block.box(4.0, 4.0, 10.0, 12.0, 12.0, 16.0);
   private static final VoxelShape SHAPE_WEST = Block.box(0.0, 4.0, 4.0, 6.0, 12.0, 12.0);
   private static final VoxelShape SHAPE_EAST = Block.box(10.0, 4.0, 4.0, 16.0, 12.0, 12.0);

   private static VoxelShape shardShape(BlockState state) {
      AttachFace face = (AttachFace)state.getValue(FACE);
      Direction facing = (Direction)state.getValue(FACING);
      if (face == AttachFace.FLOOR) {
         return SHAPE_FLOOR;
      } else if (face == AttachFace.CEILING) {
         return SHAPE_CEILING;
      } else {
         Direction hitboxFacing = facing.getOpposite();

         return switch (hitboxFacing) {
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_NORTH;
         };
      }
   }

   public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
      return shardShape(state);
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
      return shardShape(state);
   }

   public VoxelShape getOcclusionShape(BlockState state, BlockGetter world, BlockPos pos) {
      return Shapes.empty();
   }

   public DullshardBlock() {
      super(
         Properties.of()
            .sound(SoundType.AMETHYST_CLUSTER)
            .strength(1.5F)
            .lightLevel(s -> 5)
            .requiresCorrectToolForDrops()
            .noOcclusion()
            .isRedstoneConductor((bs, br, bp) -> false)
      );
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(FACE, AttachFace.WALL))
            .setValue(WATERLOGGED, false)
      );
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
      return state.getFluidState().isEmpty();
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 0;
   }

   public VoxelShape getVisualShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{FACING, FACE, WATERLOGGED});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
      BlockState state;
      if (context.getClickedFace().getAxis() == Axis.Y) {
         state = (BlockState)((BlockState)((BlockState)this.defaultBlockState()
                  .setValue(FACE, context.getClickedFace().getOpposite() == Direction.UP ? AttachFace.CEILING : AttachFace.FLOOR))
               .setValue(FACING, context.getHorizontalDirection()))
            .setValue(WATERLOGGED, water);
      } else {
         state = (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACE, AttachFace.WALL)).setValue(FACING, context.getClickedFace()))
            .setValue(WATERLOGGED, water);
      }

      return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
   }

   public BlockState rotate(BlockState state, Rotation rot) {
      return (BlockState)state.setValue(FACING, rot.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirrorIn) {
      return state.rotate(mirrorIn.getRotation((Direction)state.getValue(FACING)));
   }

   public FluidState getFluidState(BlockState state) {
      return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      AttachFace face = (AttachFace)state.getValue(FACE);
      Direction facing = (Direction)state.getValue(FACING);
      BlockPos supportPos;
      Direction sturdyFace;
      if (face == AttachFace.FLOOR) {
         supportPos = pos.below();
         sturdyFace = Direction.UP;
      } else if (face == AttachFace.CEILING) {
         supportPos = pos.above();
         sturdyFace = Direction.DOWN;
      } else {
         supportPos = pos.relative(facing.getOpposite());
         sturdyFace = facing;
      }

      BlockState supportState = level.getBlockState(supportPos);
      return supportState.isFaceSturdy(level, supportPos, sturdyFace);
   }

   public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor world, BlockPos currentPos, BlockPos facingPos) {
      if ((Boolean)state.getValue(WATERLOGGED)) {
         world.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
      }

      if (!state.canSurvive(world, currentPos)) {
         return state.getValue(WATERLOGGED) ? Fluids.WATER.defaultFluidState().createLegacyBlock() : Blocks.AIR.defaultBlockState();
      } else {
         return super.updateShape(state, facing, facingState, world, currentPos, facingPos);
      }
   }
}
