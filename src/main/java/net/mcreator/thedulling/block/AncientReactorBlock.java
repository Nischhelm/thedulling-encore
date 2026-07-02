package net.mcreator.thedulling.block;

import java.util.List;
import net.mcreator.thedulling.block.entity.AncientReactorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.network.NetworkHooks;

public class AncientReactorBlock extends BaseEntityBlock {
   public AncientReactorBlock() {
      super(Properties.of().sound(SoundType.NETHERITE_BLOCK).strength(6.0F, 9.0F).requiresCorrectToolForDrops());
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.ancient_reactor.description_0"));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new AncientReactorBlockEntity(pos, state);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
      if (state.getBlock() != newState.getBlock()) {
         BlockEntity be = level.getBlockEntity(pos);
         if (!level.isClientSide && be != null) {
            be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(handler -> {
               for (int i = 0; i < handler.getSlots(); i++) {
                  ItemStack extracted = handler.extractItem(i, handler.getStackInSlot(i).getCount(), false);
                  if (!extracted.isEmpty()) {
                     Containers.dropItemStack(level, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), extracted);
                  }
               }
            });
         }
      }

      super.onRemove(state, level, pos, newState, isMoving);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         if (level.getBlockEntity(pos) instanceof AncientReactorBlockEntity reactorBe && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, reactorBe, buf -> buf.writeBlockPos(pos));
         }

         return InteractionResult.CONSUME;
      }
   }

   public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
      return level.getBlockEntity(pos) instanceof MenuProvider mp ? mp : null;
   }
}
