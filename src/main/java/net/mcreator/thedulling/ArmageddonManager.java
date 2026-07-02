package net.mcreator.thedulling;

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
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ArmageddonManager {
   private static final int SOUND_TO_TEXT_DELAY_TICKS = 100;
   private static final int FADE_IN_TICKS = 100;
   private static final int LINGER_TICKS = 200;
   private static final int FADE_OUT_TICKS = 100;
   private static final int BELL_AT_TICKS = 200;
   private static final int TOTAL_TICKS = 500;
   private static final int ARMAGEDDON_TEXT_COLOR = 9055202;
   private static boolean announcementQueued = false;
   private static boolean announcementActive = false;
   private static boolean textStarted = false;
   private static boolean bellPlayed = false;
   private static boolean bloodRainStartedByCutscene = false;
   private static long announcementStartGameTime = 0L;

   private ArmageddonManager() {
   }

   public static void onArmageddonStateChanged(MinecraftServer server, boolean active) {
      if (server != null) {
         if (active) {
            queueAnnouncement();
         } else {
            cancelAnnouncement(server, true);
            BloodRainManager.deactivate(server);
         }
      }
   }

   public static boolean isAnnouncementBusy() {
      return announcementQueued || announcementActive;
   }

   public static void queueAnnouncement() {
      if (!announcementActive && !announcementQueued) {
         announcementQueued = true;
      }
   }

   public static void cancelAnnouncement(MinecraftServer server, boolean clearTitles) {
      announcementQueued = false;
      announcementActive = false;
      textStarted = false;
      bellPlayed = false;
      bloodRainStartedByCutscene = false;
      announcementStartGameTime = 0L;
      if (clearTitles && server != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send(new ClientboundClearTitlesPacket(false));
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      cancelAnnouncement(null, false);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = event.getServer();
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               tick(server, overworld);
            }
         }
      }
   }

   private static void tick(MinecraftServer server, ServerLevel overworld) {
      if (announcementQueued && !announcementActive) {
         announcementQueued = false;
         if (!InfectionStateData.isArmageddonActiveGlobal(overworld)) {
            return;
         }

         startAnnouncement(server, overworld.getGameTime());
      }

      if (!announcementActive) {
         reconcilePersistentArmageddonState(server, overworld);
      } else if (!InfectionStateData.isArmageddonActiveGlobal(overworld)) {
         cancelAnnouncement(server, true);
         BloodRainManager.deactivate(server);
      } else {
         long elapsed = overworld.getGameTime() - announcementStartGameTime;
         if (!textStarted && elapsed >= 100L) {
            textStarted = true;
            if (!bloodRainStartedByCutscene) {
               bloodRainStartedByCutscene = true;
               BloodRainManager.activate(server);
            }

            showArmageddonText(server);
         }

         if (!bellPlayed && elapsed >= 200L) {
            bellPlayed = true;
            playGlobalNotifySound(server, "sun_bell", 1.0F, 0.8F);
         }

         if (elapsed >= 500L) {
            FirstbornBossSequenceManager.unlockFromArmageddonCutscene(server);
            announcementActive = false;
            textStarted = false;
            bellPlayed = false;
            bloodRainStartedByCutscene = false;
            announcementStartGameTime = 0L;
         }
      }
   }

   private static void startAnnouncement(MinecraftServer server, long gameTime) {
      announcementActive = true;
      textStarted = false;
      bellPlayed = false;
      bloodRainStartedByCutscene = false;
      announcementStartGameTime = gameTime;
      playGlobalNotifySound(server, "armageddon", 1.0F, 1.0F);
   }

   private static void showArmageddonText(MinecraftServer server) {
      Component msg = colored("Armageddon.", 9055202);
      ClientboundSetTitlesAnimationPacket anim = new ClientboundSetTitlesAnimationPacket(100, 200, 100);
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
         System.err.println("[TheDulling] Missing Armageddon sound event: thedulling:" + soundId);
      } else {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(sound, SoundSource.MASTER, volume, pitch);
         }
      }
   }

   private static Component colored(String text, int rgb) {
      return Component.literal(text).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
   }

   private static void reconcilePersistentArmageddonState(MinecraftServer server, ServerLevel overworld) {
      if (InfectionStateData.isArmageddonActiveGlobal(overworld)) {
         if (!BloodRainManager.isBloodRainActive(server)) {
            BloodRainManager.activate(server);
         }
      }
   }
}
