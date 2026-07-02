package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class InterstoneVerglasiteOreBlock extends DropExperienceBlock {
   public InterstoneVerglasiteOreBlock() {
      super(Properties.of().sound(SoundType.POLISHED_DEEPSLATE).strength(4.0F, 3.0F).requiresCorrectToolForDrops(), UniformInt.of(3, 9));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }
}
