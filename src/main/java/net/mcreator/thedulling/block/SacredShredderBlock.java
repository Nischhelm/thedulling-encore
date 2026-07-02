package net.mcreator.thedulling.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class SacredShredderBlock extends ShredderBlock {
   public SacredShredderBlock() {
      super(50.0F, 999999.0F, 2.0F, Properties.of().sound(SoundType.NETHERITE_BLOCK).strength(15.0F, 10.0F).requiresCorrectToolForDrops());
   }

   @Override
   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.sacred_shredder.description_0"));
   }

   @Override
   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }
}
