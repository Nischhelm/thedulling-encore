package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.procedures.EndullingPustuleMobplayerCollidesWithPlantProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.PlantType;

public class EndullingPustuleBlock extends FlowerBlock {
   public EndullingPustuleBlock() {
      super(
         () -> MobEffects.MOVEMENT_SPEED,
         100,
         Properties.of()
            .mapColor(MapColor.PLANT)
            .sound(SoundType.CANDLE)
            .instabreak()
            .hasPostProcess((bs, br, bp) -> true)
            .emissiveRendering((bs, br, bp) -> true)
            .lightLevel(s -> 5)
            .noCollission()
            .offsetType(OffsetType.XZ)
            .pushReaction(PushReaction.DESTROY)
      );
   }

   public int getEffectDuration() {
      return 100;
   }

   public int getFlammability(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
      return 100;
   }

   public int getFireSpreadSpeed(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
      return 60;
   }

   public boolean mayPlaceOn(BlockState groundState, BlockGetter worldIn, BlockPos pos) {
      return groundState.is((Block)ThedullingModBlocks.ENDULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.ENDULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_ENDULLSTONE_BRICKS.get());
   }

   public boolean canSurvive(BlockState blockstate, LevelReader worldIn, BlockPos pos) {
      BlockPos blockpos = pos.below();
      BlockState groundState = worldIn.getBlockState(blockpos);
      return this.mayPlaceOn(groundState, worldIn, blockpos);
   }

   public PlantType getPlantType(BlockGetter world, BlockPos pos) {
      return PlantType.CAVE;
   }

   public void entityInside(BlockState blockstate, Level world, BlockPos pos, Entity entity) {
      super.entityInside(blockstate, world, pos, entity);
      EndullingPustuleMobplayerCollidesWithPlantProcedure.execute(world, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), entity);
   }
}
