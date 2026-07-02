package net.mcreator.thedulling.block;

import net.mcreator.thedulling.procedures.DullfallBlockAddedProcedure;
import net.mcreator.thedulling.procedures.DullfallEntityCollidesInTheBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class DullfallBlock extends FallingBlock {
   public DullfallBlock() {
      super(
         Properties.of()
            .sound(SoundType.STONE)
            .strength(9.0F, 1200.0F)
            .lightLevel(s -> 2)
            .requiresCorrectToolForDrops()
            .hasPostProcess((bs, br, bp) -> true)
            .emissiveRendering((bs, br, bp) -> true)
      );
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public void onPlace(BlockState blockstate, Level world, BlockPos pos, BlockState oldState, boolean moving) {
      super.onPlace(blockstate, world, pos, oldState, moving);
      DullfallBlockAddedProcedure.execute(world, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ());
   }

   public void entityInside(BlockState blockstate, Level world, BlockPos pos, Entity entity) {
      super.entityInside(blockstate, world, pos, entity);
      DullfallEntityCollidesInTheBlockProcedure.execute(world, entity);
   }
}
