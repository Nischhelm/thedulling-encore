package net.mcreator.thedulling.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AdapticonBossBarClientData {
   private static final Map<UUID, AdapticonBossBarClientData.BossBarState> STATES = new ConcurrentHashMap<>();

   private AdapticonBossBarClientData() {
   }

   public static void put(UUID bossBarId, int phase, int mode) {
      STATES.put(bossBarId, new AdapticonBossBarClientData.BossBarState(phase, mode));
   }

   public static AdapticonBossBarClientData.BossBarState get(UUID bossBarId) {
      return STATES.get(bossBarId);
   }

   public static void remove(UUID bossBarId) {
      STATES.remove(bossBarId);
   }

   public static void clear() {
      STATES.clear();
   }

   public static record BossBarState(int phase, int mode) {
   }
}
