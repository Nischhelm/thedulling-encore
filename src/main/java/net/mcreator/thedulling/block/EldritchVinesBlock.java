package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.PlantType;

public class EldritchVinesBlock extends SugarCaneBlock {
   public EldritchVinesBlock() {
      super(
         Properties.of()
            .mapColor(MapColor.PLANT)
            .randomTicks()
            .sound(SoundType.TWISTING_VINES)
            .instabreak()
            .noCollission()
            .offsetType(OffsetType.NONE)
            .pushReaction(PushReaction.DESTROY)
      );
   }

   public boolean canSurvive(BlockState blockstate, LevelReader worldIn, BlockPos pos) {
      BlockPos blockpos = pos.below();
      BlockState groundState = worldIn.getBlockState(blockpos);
      return groundState.is(this)
         || groundState.is((Block)ThedullingModBlocks.ELDRITCH_NYLIUM.get())
         || groundState.is((Block)ThedullingModBlocks.ELDRITCH_WART.get())
         || groundState.is((Block)ThedullingModBlocks.ELDRITCH_VINES.get());
   }

   public PlantType getPlantType(BlockGetter world, BlockPos pos) {
      return PlantType.NETHER;
   }

   public void randomTick(BlockState blockstate, ServerLevel world, BlockPos pos, RandomSource random) {
      if (world.isEmptyBlock(pos.above())) {
         int i = 1;

         while (world.getBlockState(pos.below(i)).is(this)) {
            i++;
         }

         if (i < 14) {
            int j = (Integer)blockstate.getValue(AGE);
            if (ForgeHooks.onCropsGrowPre(world, pos, blockstate, true)) {
               if (j == 15) {
                  world.setBlockAndUpdate(pos.above(), this.defaultBlockState());
                  world.setBlock(pos, (BlockState)blockstate.setValue(AGE, 0), 4);
               } else {
                  world.setBlock(pos, (BlockState)blockstate.setValue(AGE, j + 1), 4);
               }
            }
         }
      }
   }
}
