package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class EndullstoneBlock extends Block {
   public static final BooleanProperty MELT_ATTEMPTED = BooleanProperty.create("melt_attempted");

   public EndullstoneBlock() {
      super(Properties.of().sound(SoundType.STONE).strength(2.0F, 10.0F).requiresCorrectToolForDrops());
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(MELT_ATTEMPTED, Boolean.FALSE));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{MELT_ATTEMPTED});
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide && this.hasAirNeighbor(level, pos) && !(Boolean)state.getValue(MELT_ATTEMPTED)) {
         this.scheduleMeltCheck(level, pos);
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
      super.neighborChanged(state, level, pos, block, fromPos, isMoving);
      if (!level.isClientSide && this.hasAirNeighbor(level, pos) && !(Boolean)state.getValue(MELT_ATTEMPTED)) {
         this.scheduleMeltCheck(level, pos);
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      state = level.getBlockState(pos);
      if (state.is(this)) {
         if (!(Boolean)state.getValue(MELT_ATTEMPTED)) {
            boolean exposedToAir = this.hasAirNeighbor(level, pos);
            if (!exposedToAir) {
               level.setBlock(pos, (BlockState)state.setValue(MELT_ATTEMPTED, Boolean.TRUE), 3);
            } else {
               BlockPos abovePos = pos.above();
               boolean airAbove = level.getBlockState(abovePos).isAir();
               if (random.nextInt(10) == 0) {
                  BlockState gelState = ((Block)ThedullingModBlocks.DULLGEL.get()).defaultBlockState();
                  level.setBlock(pos, gelState, 3);
               } else {
                  if (airAbove && random.nextInt(4) == 0) {
                     BlockState plantState = random.nextBoolean()
                        ? ((Block)ThedullingModBlocks.ENDULLING_PUSTULE.get()).defaultBlockState()
                        : ((Block)ThedullingModBlocks.ENDULLING_WEED.get()).defaultBlockState();
                     level.setBlock(abovePos, plantState, 3);
                  }

                  level.setBlock(pos, (BlockState)state.setValue(MELT_ATTEMPTED, Boolean.TRUE), 3);
               }
            }
         }
      }
   }

   private void scheduleMeltCheck(Level level, BlockPos pos) {
      if (!level.isClientSide) {
         RandomSource random = level.random;
         int delay = 15 + random.nextInt(31);
         level.scheduleTick(pos, this, delay);
      }
   }

   private boolean hasAirNeighbor(LevelAccessor level, BlockPos pos) {
      for (Direction dir : Direction.values()) {
         BlockPos neighborPos = pos.relative(dir);
         if (level.getBlockState(neighborPos).isAir()) {
            return true;
         }
      }

      return false;
   }
}
