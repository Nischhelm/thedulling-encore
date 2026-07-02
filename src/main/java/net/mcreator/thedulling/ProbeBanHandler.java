package net.mcreator.thedulling;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ProbeBanHandler {
   private static volatile boolean probeBanActive = false;
   private static boolean timedBanActive = false;
   private static boolean timedRestoreValue = false;
   private static long timedBanEndGameTime = -1L;

   private ProbeBanHandler() {
   }

   public static boolean isProbeBanActive() {
      return probeBanActive;
   }

   public static boolean isProbeBanActive(ServerLevel level) {
      return level != null && level.dimension().equals(Level.OVERWORLD) && probeBanActive;
   }

   public static void setProbeBanActive(boolean active) {
      probeBanActive = active;
      timedBanActive = false;
      timedRestoreValue = false;
      timedBanEndGameTime = -1L;
   }

   public static void setProbeBanActive(ServerLevel level, boolean active) {
      if (level != null && level.dimension().equals(Level.OVERWORLD)) {
         setProbeBanActive(active);
      }
   }

   public static boolean toggleProbeBanActive() {
      setProbeBanActive(!probeBanActive);
      return probeBanActive;
   }

   public static boolean toggleProbeBanActive(ServerLevel level) {
      return level != null && level.dimension().equals(Level.OVERWORLD) ? toggleProbeBanActive() : false;
   }

   public static void setTimedProbeBan(ServerLevel level, boolean active, double minutes) {
      if (level != null && level.dimension().equals(Level.OVERWORLD)) {
         setTimedProbeBan(level.getServer(), active, minutes);
      }
   }

   public static void setTimedProbeBan(MinecraftServer server, boolean active, double minutes) {
      if (server != null) {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            if (minutes <= 0.0) {
               setProbeBanActive(active);
            } else {
               timedRestoreValue = probeBanActive;
               probeBanActive = active;
               long durationTicks = Math.max(1L, Math.round(minutes * 60.0 * 20.0));
               timedBanEndGameTime = overworld.getGameTime() + durationTicks;
               timedBanActive = true;
            }
         }
      }
   }

   public static boolean isTimedProbeBanActive() {
      return timedBanActive;
   }

   public static long getTimedProbeBanEndGameTime() {
      return timedBanActive ? timedBanEndGameTime : -1L;
   }

   public static void clearTimedProbeBan(boolean restorePreviousValue) {
      if (restorePreviousValue && timedBanActive) {
         probeBanActive = timedRestoreValue;
      }

      timedBanActive = false;
      timedRestoreValue = false;
      timedBanEndGameTime = -1L;
   }

   public static void clearAll() {
      probeBanActive = false;
      timedBanActive = false;
      timedRestoreValue = false;
      timedBanEndGameTime = -1L;
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent event) {
      clearAll();
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      clearAll();
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = event.getServer();
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               tick(overworld);
            }
         }
      }
   }

   private static void tick(ServerLevel overworld) {
      if (timedBanActive) {
         if (timedBanEndGameTime < 0L) {
            clearTimedProbeBan(false);
         } else {
            if (overworld.getGameTime() >= timedBanEndGameTime) {
               probeBanActive = timedRestoreValue;
               timedBanActive = false;
               timedRestoreValue = false;
               timedBanEndGameTime = -1L;
            }
         }
      }
   }
}
