package net.mcreator.thedulling.client;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class EnchantedClientState {
   private static final Set<Integer> ENCHANTED_IDS = Collections.newSetFromMap(new ConcurrentHashMap<>());

   public static boolean isEnchanted(int entityId) {
      return ENCHANTED_IDS.contains(entityId);
   }

   public static void setEnchanted(int entityId, boolean value) {
      if (value) {
         ENCHANTED_IDS.add(entityId);
      } else {
         ENCHANTED_IDS.remove(entityId);
      }
   }
}
