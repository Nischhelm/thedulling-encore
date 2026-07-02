package net.mcreator.thedulling.block;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeHooks;

public class GorestalkBlock extends Block {
   public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
   public static final DirectionProperty FACING = DirectionProperty.create("facing", new Direction[]{Direction.UP, Direction.DOWN});
   public static final BooleanProperty TIP = BooleanProperty.create("tip");
   private static final VoxelShape THIN_UP_SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);
   private static final VoxelShape THIN_DOWN_SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

   public GorestalkBlock() {
      super(
         Properties.of()
            .randomTicks()
            .sound(SoundType.ROOTS)
            .strength(0.5F, 0.5F)
            .noOcclusion()
            .dynamicShape()
            .offsetType(OffsetType.XZ)
            .pushReaction(PushReaction.DESTROY)
      );
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(AGE, 0)).setValue(FACING, Direction.UP)).setValue(TIP, true)
      );
   }

   public BlockPathTypes getBlockPathType(BlockState state, BlockGetter world, BlockPos pos, Mob entity) {
      return BlockPathTypes.FENCE;
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.gorestalk.description_0"));
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction clickedFace = context.getClickedFace();
      if (clickedFace != Direction.UP && clickedFace != Direction.DOWN) {
         return null;
      } else {
         BlockState state = (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, clickedFace)).setValue(TIP, true)).setValue(AGE, 0);
         return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
      }
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      Vec3 offset = state.getOffset(level, pos);
      VoxelShape base = state.getValue(FACING) == Direction.DOWN ? THIN_DOWN_SHAPE : THIN_UP_SHAPE;
      return base.move(offset.x, offset.y, offset.z);
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
      return 0;
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      Direction facing = (Direction)state.getValue(FACING);
      BlockPos supportPos = pos.relative(facing.getOpposite());
      BlockState supportState = level.getBlockState(supportPos);
      return this.isSameChainBlock(supportState, facing) || supportState.is((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get());
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (!state.canSurvive(level, pos)) {
         return Blocks.AIR.defaultBlockState();
      } else {
         Direction facing = (Direction)state.getValue(FACING);
         if (direction == facing) {
            boolean shouldBeTip = !this.isSameChainBlock(neighborState, facing);
            if ((Boolean)state.getValue(TIP) != shouldBeTip) {
               return (BlockState)state.setValue(TIP, shouldBeTip);
            }
         }

         return state;
      }
   }

   public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      Direction facing = (Direction)state.getValue(FACING);
      if ((Boolean)state.getValue(TIP)) {
         BlockPos nextPos = pos.relative(facing);
         if (level.isEmptyBlock(nextPos)) {
            int length = 1;

            while (this.isSameChainBlock(level.getBlockState(pos.relative(facing.getOpposite(), length)), facing)) {
               length++;
            }

            if (length < 9) {
               int age = (Integer)state.getValue(AGE);
               if (ForgeHooks.onCropsGrowPre(level, pos, state, true)) {
                  if (age >= 15) {
                     level.setBlock(
                        nextPos,
                        (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(TIP, true)).setValue(AGE, 0),
                        3
                     );
                     level.setBlock(pos, (BlockState)((BlockState)state.setValue(AGE, 0)).setValue(TIP, false), 3);
                  } else {
                     level.setBlock(pos, (BlockState)state.setValue(AGE, age + 1), 3);
                  }
               }
            }
         }
      }
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{AGE, FACING, TIP});
   }

   private boolean isSameChainBlock(BlockState state, Direction facing) {
      return state.is(this) && state.getValue(FACING) == facing;
   }
}
