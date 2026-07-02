package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.DullingInfoMessageBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class AncientMossClumpItem extends Item {
   public AncientMossClumpItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.ancient_moss_clump.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide) {
         if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.pass(stack);
         }

         MinecraftServer server = serverLevel.getServer();
         if (server == null) {
            return InteractionResultHolder.pass(stack);
         }

         for (Component msg : DullingInfoMessageBuilder.buildMessages(server)) {
            player.sendSystemMessage(msg);
         }
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }
}
