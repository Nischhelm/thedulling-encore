package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.Deque;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingTierAnnouncementHandler {
   private static final int FADE_IN_TICKS = 20;
   private static final int STAY_TICKS = 60;
   private static final int FADE_OUT_TICKS = 20;
   private static final int ANNOUNCE_SPACING_TICKS = 100;
   private static final Deque<Integer> PENDING_TIERS = new ArrayDeque<>();
   private static long nextAnnouncementGameTime = 0L;
   private static final int ECLIPSE_SOUND_TO_TEXT_DELAY_TICKS = 100;
   private static final int ECLIPSE_FADE_IN_TICKS = 200;
   private static final int ECLIPSE_LINGER_TICKS = 100;
   private static final int ECLIPSE_FADE_OUT_TICKS = 100;
   private static final int ECLIPSE_BELL_AT_TICKS = 300;
   private static final int ECLIPSE_TOTAL_TICKS = 500;
   private static final int ECLIPSE_TEXT_COLOR = 9109504;
   private static boolean eclipseAnnouncementQueued = false;
   private static boolean eclipseAnnouncementActive = false;
   private static boolean eclipseTextStarted = false;
   private static boolean eclipseBellPlayed = false;
   private static long eclipseAnnouncementStartGameTime = 0L;

   public static void queueEclipseModeAnnouncement() {
      if (!eclipseAnnouncementActive) {
         eclipseAnnouncementQueued = true;
      }
   }

   public static void cancelEclipseModeAnnouncement() {
      eclipseAnnouncementQueued = false;
      eclipseAnnouncementActive = false;
      eclipseTextStarted = false;
      eclipseBellPlayed = false;
      eclipseAnnouncementStartGameTime = 0L;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
               DullingWorldData data = DullingWorldData.get(overworld);
               if (!tickEclipseAnnouncement(server, overworld, data)) {
                  if (!ArmageddonManager.isAnnouncementBusy()) {
                     int currentTier = data.getInfectionTier();
                     if (currentTier >= 1) {
                        int highestAnnounced = data.getHighestTierAnnounced();
                        int lastQueued = highestAnnounced;
                        if (!PENDING_TIERS.isEmpty()) {
                           Integer tail = PENDING_TIERS.peekLast();
                           if (tail != null) {
                              lastQueued = Math.max(highestAnnounced, tail);
                           }
                        }

                        if (currentTier > lastQueued) {
                           for (int t = lastQueued + 1; t <= currentTier; t++) {
                              if (t >= 1 && t <= 6) {
                                 PENDING_TIERS.addLast(t);
                              }
                           }
                        }

                        if (!PENDING_TIERS.isEmpty()) {
                           long gameTime = overworld.getGameTime();
                           if (gameTime >= nextAnnouncementGameTime) {
                              int tierToAnnounce = PENDING_TIERS.removeFirst();
                              announceTier(overworld, tierToAnnounce);
                              data.setHighestTierAnnounced(Math.max(data.getHighestTierAnnounced(), tierToAnnounce));
                              nextAnnouncementGameTime = gameTime + 100L;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean tickEclipseAnnouncement(MinecraftServer server, ServerLevel overworld, DullingWorldData data) {
      long gameTime = overworld.getGameTime();
      if (eclipseAnnouncementQueued && !eclipseAnnouncementActive) {
         eclipseAnnouncementQueued = false;
         if (!data.isEclipseModeActive()) {
            return false;
         }

         startEclipseAnnouncement(server, gameTime);
      }

      if (!eclipseAnnouncementActive) {
         return false;
      } else {
         long elapsed = gameTime - eclipseAnnouncementStartGameTime;
         if (!eclipseTextStarted && elapsed >= 100L) {
            eclipseTextStarted = true;
            showEclipseText(server);
         }

         if (!eclipseBellPlayed && elapsed >= 300L) {
            eclipseBellPlayed = true;
            playGlobalNotifySound(server, "sun_bell", 1.0F, 1.0F);
         }

         if (elapsed >= 500L) {
            eclipseAnnouncementActive = false;
            eclipseTextStarted = false;
            eclipseBellPlayed = false;
            eclipseAnnouncementStartGameTime = 0L;
            nextAnnouncementGameTime = Math.max(nextAnnouncementGameTime, gameTime + 20L);
            return true;
         } else {
            return true;
         }
      }
   }

   private static void startEclipseAnnouncement(MinecraftServer server, long gameTime) {
      eclipseAnnouncementActive = true;
      eclipseTextStarted = false;
      eclipseBellPlayed = false;
      eclipseAnnouncementStartGameTime = gameTime;
      playGlobalNotifySound(server, "sun_darkness", 1.0F, 1.0F);
   }

   private static void showEclipseText(MinecraftServer server) {
      Component msg = colored("Death.", 9109504);
      ClientboundSetTitlesAnimationPacket anim = new ClientboundSetTitlesAnimationPacket(200, 100, 100);
      ClientboundSetTitleTextPacket emptyTitle = new ClientboundSetTitleTextPacket(Component.literal(""));
      ClientboundSetSubtitleTextPacket subtitle = new ClientboundSetSubtitleTextPacket(msg);

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         player.connection.send(new ClientboundClearTitlesPacket(false));
         player.connection.send(anim);
         player.connection.send(emptyTitle);
         player.connection.send(subtitle);
      }
   }

   private static void playGlobalNotifySound(MinecraftServer server, String soundId, float volume, float pitch) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", soundId));
      if (sound == null) {
         System.err.println("[TheDulling] Missing sound event for Eclipse announcement: thedulling:" + soundId);
      } else {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(sound, SoundSource.MASTER, volume, pitch);
         }
      }
   }

   private static void announceTier(ServerLevel level, int tier) {
      String soundId = tier == 6 ? "confess" : "church_bell";
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", soundId));
      float pitch = pitchForTier(tier);
      Component msg = messageForTier(tier);
      ClientboundSetTitlesAnimationPacket anim = new ClientboundSetTitlesAnimationPacket(20, 60, 20);
      ClientboundSetTitleTextPacket emptyTitle = new ClientboundSetTitleTextPacket(Component.literal(""));
      ClientboundSetSubtitleTextPacket subtitle = new ClientboundSetSubtitleTextPacket(msg);

      for (ServerPlayer player : level.players()) {
         if (sound != null) {
            player.playNotifySound(sound, SoundSource.MASTER, 1.0F, pitch);
         }

         player.connection.send(new ClientboundClearTitlesPacket(false));
         player.connection.send(anim);
         player.connection.send(emptyTitle);
         player.connection.send(subtitle);
      }
   }

   private static float pitchForTier(int tier) {
      return switch (tier) {
         case 1 -> 1.0F;
         case 2 -> 0.9F;
         case 3 -> 0.8F;
         case 4 -> 0.7F;
         case 5 -> 0.6F;
         default -> 1.0F;
      };
   }

   private static Component messageForTier(int tier) {
      return (Component)(switch (tier) {
         case 1 -> colored("We are here.", 10526880);
         case 2 -> colored("Pray.", 16765514);
         case 3 -> colored("Conform.", 16747562);
         case 4 -> colored("Worship.", 11550762);
         case 5 -> colored("Crumble.", 7995422);
         case 6 -> colored("Confess...", 13684944);
         default -> Component.empty();
      });
   }

   private static Component colored(String text, int rgb) {
      return Component.literal(text).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
   }
}
