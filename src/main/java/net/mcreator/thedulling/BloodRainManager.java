package net.mcreator.thedulling;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.network.PacketDistributor;

public class BloodRainManager {
   public static final boolean OVERWORLD_ONLY = true;
   public static boolean CLEAR_VANILLA_RAIN_WHILE_ACTIVE = true;
   public static int VANILLA_CLEAR_WEATHER_TIME = 6000;
   public static int VANILLA_RAIN_TIME_WHEN_CLEARED = 0;

   private BloodRainManager() {
   }

   public static boolean isBloodRainActive(MinecraftServer server) {
      return server == null ? false : BloodRainSavedData.get(server).active;
   }

   public static boolean isBloodRainActive(LevelAccessor world) {
      if (world instanceof ServerLevel serverLevel) {
         return serverLevel.dimension() != Level.OVERWORLD ? false : isBloodRainActive(serverLevel.getServer());
      } else {
         return false;
      }
   }

   public static void activate(MinecraftServer server) {
      setActive(server, true);
   }

   public static void deactivate(MinecraftServer server) {
      setActive(server, false);
   }

   public static boolean toggle(MinecraftServer server) {
      boolean next = !isBloodRainActive(server);
      setActive(server, next);
      return next;
   }

   public static void setActive(MinecraftServer server, boolean active) {
      if (server != null) {
         BloodRainSavedData data = BloodRainSavedData.get(server);
         if (data.active == active) {
            syncAll(server);
         } else {
            data.active = active;
            data.setDirty();
            if (active && CLEAR_VANILLA_RAIN_WHILE_ACTIVE) {
               clearVanillaWeather(server);
            }

            syncAll(server);
         }
      }
   }

   public static void serverTick(MinecraftServer server) {
      if (server != null) {
         if (isBloodRainActive(server) && CLEAR_VANILLA_RAIN_WHILE_ACTIVE) {
            clearVanillaWeather(server);
         }
      }
   }

   public static void clearVanillaWeather(MinecraftServer server) {
      ServerLevel overworld = server.getLevel(Level.OVERWORLD);
      if (overworld != null) {
         overworld.setWeatherParameters(VANILLA_CLEAR_WEATHER_TIME, VANILLA_RAIN_TIME_WHEN_CLEARED, false, false);
      }
   }

   public static void syncAll(MinecraftServer server) {
      boolean active = isBloodRainActive(server);

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         syncToPlayer(player, active);
      }
   }

   public static void syncToPlayer(ServerPlayer player) {
      if (player != null) {
         syncToPlayer(player, isBloodRainActive(player.server));
      }
   }

   public static void syncToPlayer(ServerPlayer player, boolean active) {
      DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BloodRainSyncS2CPacket(active));
   }
}
