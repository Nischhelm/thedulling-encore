package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class MatriarchPlayerPersistence {
   private static final String DIALOGUE_SEEN_PREFIX = "thedulling_matriarch_seen_";
   private static final String QUEST_ACTIVE_PREFIX = "thedulling_matriarch_quest_active_";
   private static final String QUEST_COMPLETED_PREFIX = "thedulling_matriarch_quest_completed_";
   private static final String QUEST_PENDING_PREFIX = "thedulling_matriarch_quest_pending_";
   private static final String QUEST_FLAG_PREFIX = "thedulling_matriarch_flag_";

   @SubscribeEvent
   public static void onPlayerClone(Clone event) {
      Player oldPlayer = event.getOriginal();
      Player newPlayer = event.getEntity();
      if (oldPlayer != null && newPlayer != null) {
         event.getOriginal().reviveCaps();

         try {
            copyPrefixedPersistentData(oldPlayer, newPlayer, "thedulling_matriarch_seen_");
            copyPrefixedPersistentData(oldPlayer, newPlayer, "thedulling_matriarch_quest_active_");
            copyPrefixedPersistentData(oldPlayer, newPlayer, "thedulling_matriarch_quest_completed_");
            copyPrefixedPersistentData(oldPlayer, newPlayer, "thedulling_matriarch_quest_pending_");
            copyPrefixedPersistentData(oldPlayer, newPlayer, "thedulling_matriarch_flag_");
         } finally {
            event.getOriginal().invalidateCaps();
         }
      }
   }

   private static void copyPrefixedPersistentData(Player oldPlayer, Player newPlayer, String prefix) {
      List<String> keysToCopy = new ArrayList<>();

      for (String key : oldPlayer.getPersistentData().getAllKeys()) {
         if (key.startsWith(prefix)) {
            keysToCopy.add(key);
         }
      }

      for (String keyx : keysToCopy) {
         Tag value = oldPlayer.getPersistentData().get(keyx);
         if (value != null) {
            newPlayer.getPersistentData().put(keyx, value.copy());
         }
      }
   }
}
