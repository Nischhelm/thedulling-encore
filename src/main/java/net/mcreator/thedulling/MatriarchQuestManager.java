package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.advancements.Advancement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public class MatriarchQuestManager {
   private static final String ACTIVE_KEY_PREFIX = "thedulling_matriarch_quest_active_";
   private static final String COMPLETED_KEY_PREFIX = "thedulling_matriarch_quest_completed_";
   private static final String PENDING_TURNIN_KEY_PREFIX = "thedulling_matriarch_quest_pending_";

   public static boolean isQuestActive(ServerPlayer player, String questId) {
      return player.getPersistentData().getBoolean("thedulling_matriarch_quest_active_" + questId);
   }

   public static boolean isQuestCompleted(ServerPlayer player, String questId) {
      return player.getPersistentData().getBoolean("thedulling_matriarch_quest_completed_" + questId);
   }

   public static boolean isQuestTurnInPending(ServerPlayer player, String questId) {
      return player.getPersistentData().getBoolean("thedulling_matriarch_quest_pending_" + questId);
   }

   public static boolean assignQuest(ServerPlayer player, MatriarchQuest quest) {
      if (player == null || quest == null) {
         return false;
      } else if (!isQuestCompleted(player, quest.getId()) && !isQuestActive(player, quest.getId())) {
         player.getPersistentData().putBoolean("thedulling_matriarch_quest_active_" + quest.getId(), true);
         player.getPersistentData().putBoolean("thedulling_matriarch_quest_pending_" + quest.getId(), false);
         return true;
      } else {
         return false;
      }
   }

   public static boolean beginQuestTurnIn(ServerPlayer player, MatriarchQuest quest) {
      if (player == null || quest == null) {
         return false;
      } else if (!isQuestActive(player, quest.getId()) || isQuestCompleted(player, quest.getId()) || isQuestTurnInPending(player, quest.getId())) {
         return false;
      } else if (!quest.isObjectiveComplete(player)) {
         return false;
      } else if (!quest.consumeTurnIn(player)) {
         return false;
      } else {
         player.getPersistentData().putBoolean("thedulling_matriarch_quest_pending_" + quest.getId(), true);
         return true;
      }
   }

   public static boolean finishQuestTurnIn(ServerPlayer player, MatriarchQuest quest) {
      if (player == null || quest == null) {
         return false;
      } else if (isQuestActive(player, quest.getId()) && isQuestTurnInPending(player, quest.getId())) {
         player.getPersistentData().putBoolean("thedulling_matriarch_quest_active_" + quest.getId(), false);
         player.getPersistentData().putBoolean("thedulling_matriarch_quest_pending_" + quest.getId(), false);
         player.getPersistentData().putBoolean("thedulling_matriarch_quest_completed_" + quest.getId(), true);
         return true;
      } else {
         return false;
      }
   }

   public static int countNamespaceAdvancements(ServerPlayer player, String namespace) {
      if (player != null && player.server != null && namespace != null && !namespace.isEmpty()) {
         int total = 0;

         for (Advancement advancement : player.server.getAdvancements().getAllAdvancements()) {
            if (namespace.equals(advancement.getId().getNamespace())) {
               total++;
            }
         }

         return total;
      } else {
         return 0;
      }
   }

   public static int countCompletedNamespaceAdvancements(ServerPlayer player, String namespace) {
      if (player != null && player.server != null && namespace != null && !namespace.isEmpty()) {
         int completed = 0;

         for (Advancement advancement : player.server.getAdvancements().getAllAdvancements()) {
            if (namespace.equals(advancement.getId().getNamespace()) && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
               completed++;
            }
         }

         return completed;
      } else {
         return 0;
      }
   }

   public static void prepareReadyQuestTurnIn(ServerPlayer player) {
      for (MatriarchQuest quest : MatriarchQuestRegistry.all()) {
         if (isQuestActive(player, quest.getId()) && !isQuestTurnInPending(player, quest.getId()) && quest.isObjectiveComplete(player)) {
            beginQuestTurnIn(player, quest);
            return;
         }
      }
   }

   public static List<MatriarchQuest> getActiveQuests(ServerPlayer player) {
      List<MatriarchQuest> result = new ArrayList<>();

      for (MatriarchQuest quest : MatriarchQuestRegistry.all()) {
         if (isQuestActive(player, quest.getId())) {
            result.add(quest);
         }
      }

      return result;
   }

   public static void giveTrackerIfMissing(ServerPlayer player) {
      if (player != null) {
         ItemStack tracker = new ItemStack((ItemLike)ThedullingModItems.BURGEONING_QUEST_TRACKER.get());
         if (!player.getInventory().contains(tracker)) {
            giveItemOrDrop(player, tracker);
         }
      }
   }

   public static void giveItemOrDrop(ServerPlayer player, ItemStack stack) {
      if (player != null && !stack.isEmpty()) {
         ItemStack remaining = stack.copy();
         if (!player.getInventory().add(remaining) || !remaining.isEmpty()) {
            player.drop(remaining, false);
         }
      }
   }

   public static int countItem(ServerPlayer player, Item item) {
      int total = 0;

      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (stack.getItem() == item) {
            total += stack.getCount();
         }
      }

      return total;
   }

   public static boolean removeItems(ServerPlayer player, Item item, int amount) {
      if (countItem(player, item) < amount) {
         return false;
      } else {
         int remaining = amount;

         for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() == item) {
               int taken = Math.min(stack.getCount(), remaining);
               stack.shrink(taken);
               remaining -= taken;
            }
         }

         player.getInventory().setChanged();
         return remaining <= 0;
      }
   }
}
