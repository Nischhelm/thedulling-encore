package net.mcreator.thedulling.block;

import java.util.List;
import net.mcreator.thedulling.RisingBlockEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class ExoticObsidianBlock extends Block {
   public ExoticObsidianBlock() {
      super(Properties.of().sound(SoundType.STONE).strength(50.0F, 1200.0F).requiresCorrectToolForDrops());
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.exotic_obsidian.description_0"));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
      super.onPlace(state, level, pos, oldState, moving);
      if (!level.isClientSide) {
         level.scheduleTick(pos, this, 2);
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
      super.neighborChanged(state, level, pos, block, fromPos, moving);
      if (!level.isClientSide) {
         level.scheduleTick(pos, this, 2);
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (!hasCeilingSupport(level, pos) && pos.getY() < level.getMaxBuildHeight() - 1) {
         spawnRisingEntity(level, pos, state);
      }
   }

   private static boolean hasCeilingSupport(Level level, BlockPos pos) {
      BlockPos abovePos = pos.above();
      BlockState above = level.getBlockState(abovePos);
      return above.isFaceSturdy(level, abovePos, Direction.DOWN);
   }

   private static void spawnRisingEntity(ServerLevel level, BlockPos pos, BlockState state) {
      level.removeBlock(pos, false);
      RisingBlockEntity e = new RisingBlockEntity((EntityType<? extends RisingBlockEntity>)ThedullingModEntities.RISING_BLOCK.get(), level);
      e.setCarriedState(state);
      e.setPos((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5);
      level.addFreshEntity(e);
   }
}
