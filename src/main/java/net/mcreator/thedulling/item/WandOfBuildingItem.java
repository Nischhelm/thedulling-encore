package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.WandOfBuildingData;
import net.mcreator.thedulling.WandOfBuildingServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class WandOfBuildingItem extends Item {
   public WandOfBuildingItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      Player player = context.getPlayer();
      ItemStack stack = context.getItemInHand();
      if (player == null) {
         return InteractionResult.PASS;
      } else if (player.isCrouching()) {
         if (!level.isClientSide) {
            WandOfBuildingServer.clearSelection(player, stack, true);
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      } else if (WandOfBuildingData.isArmed(stack)) {
         return InteractionResult.sidedSuccess(level.isClientSide);
      } else {
         if (!level.isClientSide && player instanceof ServerPlayer) {
            WandOfBuildingServer.arm(player, stack, context.getClickedPos(), level.getBlockState(context.getClickedPos()));
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.isCrouching() && WandOfBuildingData.isArmed(stack)) {
         if (!level.isClientSide) {
            WandOfBuildingServer.clearSelection(player, stack, true);
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      } else {
         return InteractionResultHolder.pass(stack);
      }
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.literal("RMB block: select. RMB again: build preview. LMB: lock length. Shift+RMB: cancel."));
   }
}
