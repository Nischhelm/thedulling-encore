package net.mcreator.thedulling.block;

import java.util.List;
import javax.annotation.Nullable;
import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.block.entity.RedstoneCogboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class RedstoneCogboxBlock extends BaseEntityBlock {
   public RedstoneCogboxBlock() {
      super(Properties.of().sound(SoundType.ANCIENT_DEBRIS).strength(5.0F, 10.0F).requiresCorrectToolForDrops());
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.redstone_cogbox.description_0"));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public boolean isSignalSource(BlockState state) {
      return true;
   }

   public boolean canConnectRedstone(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
      return true;
   }

   public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction dir) {
      if (level.getBlockEntity(pos) instanceof RedstoneCogboxBlockEntity cogbox) {
         return cogbox.isPowered() ? 15 : 0;
      } else {
         return 0;
      }
   }

   public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction dir) {
      return this.getSignal(state, level, pos, dir);
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new RedstoneCogboxBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide
         ? null
         : createTickerHelper(type, (BlockEntityType)ThedullingModBlockEntities.REDSTONE_COGBOX.get(), RedstoneCogboxBlockEntity::serverTick);
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos fromPos, boolean isMoving) {
      super.neighborChanged(state, level, pos, neighborBlock, fromPos, isMoving);
      if (!level.isClientSide) {
         if (level.getBlockEntity(pos) instanceof RedstoneCogboxBlockEntity cogboxBE) {
            cogboxBE.updateFromLecterns();
         }
      }
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide) {
         if (level.getBlockEntity(pos) instanceof RedstoneCogboxBlockEntity cogboxBE) {
            cogboxBE.updateFromLecterns();
         }
      }
   }
}
