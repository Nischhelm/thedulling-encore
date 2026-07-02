package net.mcreator.thedulling.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mcreator.thedulling.ChargeLightningStateS2CPacket;
import net.minecraft.client.Minecraft;

public class ClientChargeLightningState {
   private static final Set<Integer> CHARGED_ENTITY_IDS = new HashSet<>();
   private static final List<ChargeLightningStateS2CPacket.LinkData> LINKS = new ArrayList<>();
   private static long lastUpdateGameTime = -999L;

   public static void handle(ChargeLightningStateS2CPacket message) {
      CHARGED_ENTITY_IDS.clear();
      CHARGED_ENTITY_IDS.addAll(message.chargedEntityIds);
      LINKS.clear();
      LINKS.addAll(message.links);
      if (Minecraft.getInstance().level != null) {
         lastUpdateGameTime = Minecraft.getInstance().level.getGameTime();
      }
   }

   public static boolean isCharged(int entityId) {
      return isExpired() ? false : CHARGED_ENTITY_IDS.contains(entityId);
   }

   public static Set<Integer> chargedIds() {
      return isExpired() ? Collections.emptySet() : CHARGED_ENTITY_IDS;
   }

   public static List<ChargeLightningStateS2CPacket.LinkData> links() {
      return isExpired() ? Collections.emptyList() : LINKS;
   }

   private static boolean isExpired() {
      return Minecraft.getInstance().level == null ? true : Minecraft.getInstance().level.getGameTime() - lastUpdateGameTime > 20L;
   }
}
