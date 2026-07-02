package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class MatriarchQuestRegistry {
   private static final List<MatriarchQuest> QUESTS = new ArrayList<>();
   public static final MatriarchQuest STARTER_IRON = register(itemQuest("starter_iron", "Bring Raw Iron", () -> Items.RAW_IRON, 16, true));
   public static final MatriarchQuest INFECTION_BASIC_CORES = register(
      itemQuest("infection_basic_cores", "Collect Basic Cores", () -> (Item)ThedullingModItems.BASIC_CORE.get(), 8, false)
   );
   public static final MatriarchQuest DESTROY_NODE = register(
      itemQuest("destroy_node", "Destroy a Dull Node", () -> (Item)ThedullingModItems.NODE_CORE.get(), 1, false)
   );
   public static final MatriarchQuest THULITE_QUEST = register(
      itemQuest("thulite_quest", "Collect Thulite Shards", () -> (Item)ThedullingModItems.THULITE_SHARD.get(), 4, false)
   );
   public static final MatriarchQuest ENTROPITE_QUEST = register(
      itemQuest("entropite_quest", "Bring Raw Entropite", () -> (Item)ThedullingModItems.RAW_ENTROPITE.get(), 2, true)
   );
   public static final MatriarchQuest VERGLASITE_QUEST = register(
      itemQuest("verglasite_quest", "Bring Verglasite", () -> (Item)ThedullingModItems.VERGLASITE.get(), 1, true)
   );
   public static final MatriarchQuest PLANT_BURGEONING_SEED = register(new MatriarchQuest("plant_burgeoning_seed", "Plant a Burgeoning Seed") {
      @Override
      public String getProgressLine(ServerPlayer player) {
         return this.getDisplayName() + ": " + (MatriarchTravelFlags.hasPlantedBurgeoningSeed(player) ? "1/1" : "0/1");
      }

      @Override
      public boolean isObjectiveComplete(ServerPlayer player) {
         return MatriarchTravelFlags.hasPlantedBurgeoningSeed(player);
      }

      @Override
      public boolean consumeTurnIn(ServerPlayer player) {
         return this.isObjectiveComplete(player);
      }
   });
   public static final MatriarchQuest ALL_DULLING_ADVANCEMENTS = register(new MatriarchQuest("all_dulling_advancements", "Complete Dulling Advancements") {
      @Override
      public String getProgressLine(ServerPlayer player) {
         int total = MatriarchQuestManager.countNamespaceAdvancements(player, "thedulling");
         int completed = Math.min(MatriarchQuestManager.countCompletedNamespaceAdvancements(player, "thedulling"), total);
         return this.getDisplayName() + ": " + completed + "/" + total;
      }

      @Override
      public boolean isObjectiveComplete(ServerPlayer player) {
         int total = MatriarchQuestManager.countNamespaceAdvancements(player, "thedulling");
         return total > 0 && MatriarchQuestManager.countCompletedNamespaceAdvancements(player, "thedulling") >= total;
      }

      @Override
      public boolean consumeTurnIn(ServerPlayer player) {
         return this.isObjectiveComplete(player);
      }
   });

   private static MatriarchQuest register(MatriarchQuest quest) {
      QUESTS.add(quest);
      return quest;
   }

   private static MatriarchQuest itemQuest(String id, String displayName, final Supplier<Item> itemSupplier, final int required, final boolean consumeOnTurnIn) {
      return new MatriarchQuest(id, displayName) {
         @Override
         public String getProgressLine(ServerPlayer player) {
            int current = Math.min(MatriarchQuestManager.countItem(player, itemSupplier.get()), required);
            return this.getDisplayName() + ": " + current + "/" + required;
         }

         @Override
         public boolean isObjectiveComplete(ServerPlayer player) {
            return MatriarchQuestManager.countItem(player, itemSupplier.get()) >= required;
         }

         @Override
         public boolean consumeTurnIn(ServerPlayer player) {
            return !consumeOnTurnIn ? this.isObjectiveComplete(player) : MatriarchQuestManager.removeItems(player, itemSupplier.get(), required);
         }
      };
   }

   public static List<MatriarchQuest> all() {
      return Collections.unmodifiableList(QUESTS);
   }

   public static MatriarchQuest getById(String id) {
      for (MatriarchQuest quest : QUESTS) {
         if (quest.getId().equals(id)) {
            return quest;
         }
      }

      return null;
   }
}
