package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.IPlantable;

public class DullrockBlock extends Block {
   public static final BooleanProperty P_UP = BooleanProperty.create("p_up");
   public static final BooleanProperty P_DOWN = BooleanProperty.create("p_down");
   public static final BooleanProperty P_NORTH = BooleanProperty.create("p_north");
   public static final BooleanProperty P_SOUTH = BooleanProperty.create("p_south");
   public static final BooleanProperty P_EAST = BooleanProperty.create("p_east");
   public static final BooleanProperty P_WEST = BooleanProperty.create("p_west");

   public DullrockBlock() {
      super(Properties.of().sound(SoundType.DEEPSLATE).strength(2.0F, 6.0F).requiresCorrectToolForDrops());
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(P_UP, false))
                        .setValue(P_DOWN, false))
                     .setValue(P_NORTH, false))
                  .setValue(P_SOUTH, false))
               .setValue(P_EAST, false))
            .setValue(P_WEST, false)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{P_UP, P_DOWN, P_NORTH, P_SOUTH, P_EAST, P_WEST});
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public boolean canSustainPlant(BlockState state, BlockGetter world, BlockPos pos, Direction direction, IPlantable plantable) {
      return true;
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (oldState.getBlock() != this) {
         if (!level.isClientSide) {
            if (level instanceof ServerLevel s) {
               BlockState newState = state;
               boolean changed = false;

               for (Direction d : Direction.values()) {
                  BlockPos adj = pos.relative(d);
                  if (s.isEmptyBlock(adj) && s.random.nextInt(8) == 0) {
                     BooleanProperty prop = propFor(d);
                     if (!(Boolean)newState.getValue(prop)) {
                        newState = (BlockState)newState.setValue(prop, true);
                        changed = true;
                        int delay = 30 + s.random.nextInt(31);
                        s.scheduleTick(pos, this, delay);
                     }
                  }
               }

               if (changed) {
                  s.setBlock(pos, newState, 2);
               }
            }
         }
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      super.tick(state, level, pos, random);
      Direction pending = firstPending(state);
      if (pending != null) {
         BlockPos shardPos = pos.relative(pending);
         BlockState cleared = (BlockState)state.setValue(propFor(pending), false);
         level.setBlock(pos, cleared, 2);
         if (level.isEmptyBlock(shardPos)) {
            BlockState shard = ((Block)ThedullingModBlocks.DULLSHARD.get()).defaultBlockState();
            boolean water = level.getFluidState(shardPos).getType() == Fluids.WATER;
            shard = (BlockState)shard.setValue(DullshardBlock.WATERLOGGED, water);
            if (pending.getAxis() == Axis.Y) {
               shard = (BlockState)((BlockState)shard.setValue(DullshardBlock.FACE, pending == Direction.UP ? AttachFace.FLOOR : AttachFace.CEILING))
                  .setValue(DullshardBlock.FACING, Plane.HORIZONTAL.getRandomDirection(random));
            } else {
               shard = (BlockState)((BlockState)shard.setValue(DullshardBlock.FACE, AttachFace.WALL)).setValue(DullshardBlock.FACING, pending);
            }

            level.setBlock(shardPos, shard, 3);
         }
      }
   }

   private static BooleanProperty propFor(Direction d) {
      return switch (d) {
         case UP -> P_UP;
         case DOWN -> P_DOWN;
         case NORTH -> P_NORTH;
         case SOUTH -> P_SOUTH;
         case EAST -> P_EAST;
         case WEST -> P_WEST;
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static Direction firstPending(BlockState s) {
      if ((Boolean)s.getValue(P_UP)) {
         return Direction.UP;
      } else if ((Boolean)s.getValue(P_DOWN)) {
         return Direction.DOWN;
      } else if ((Boolean)s.getValue(P_NORTH)) {
         return Direction.NORTH;
      } else if ((Boolean)s.getValue(P_SOUTH)) {
         return Direction.SOUTH;
      } else if ((Boolean)s.getValue(P_EAST)) {
         return Direction.EAST;
      } else {
         return s.getValue(P_WEST) ? Direction.WEST : null;
      }
   }
}
