package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.MatriarchQuest;
import net.mcreator.thedulling.MatriarchQuestManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class BurgeoningQuestTrackerItem extends Item {
   private static final int TRACKER_COLOR = 3794783;

   public BurgeoningQuestTrackerItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.COMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.burgeoning_quest_tracker.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.success(stack);
      } else {
         if (player instanceof ServerPlayer serverPlayer) {
            List<MatriarchQuest> activeQuests = MatriarchQuestManager.getActiveQuests(serverPlayer);
            if (activeQuests.isEmpty()) {
               serverPlayer.sendSystemMessage(Component.literal("No active Burgeoning quests.").withStyle(style -> style.withColor(TextColor.fromRgb(3794783))));
            } else {
               serverPlayer.sendSystemMessage(Component.literal("Current Burgeoning Quests:").withStyle(style -> style.withColor(TextColor.fromRgb(3794783))));

               for (MatriarchQuest quest : activeQuests) {
                  serverPlayer.sendSystemMessage(
                     Component.literal(quest.getProgressLine(serverPlayer)).withStyle(style -> style.withColor(TextColor.fromRgb(3794783)))
                  );
               }
            }
         }

         return InteractionResultHolder.consume(stack);
      }
   }
}
