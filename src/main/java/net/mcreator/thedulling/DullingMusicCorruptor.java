package net.mcreator.thedulling;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class DullingMusicCorruptor {
   private static final ResourceLocation LAMENTATION = ResourceLocation.fromNamespaceAndPath("thedulling", "lamentation");
   private static final int CUT_MIN = 100;
   private static final int CUT_MAX = 400;
   private static final int RESUME_MIN = 100;
   private static final int RESUME_MAX = 200;
   private static final float LOW_PITCH = 0.6F;
   private static final float LOW_VOL = 1.5F;
   private static final Random RNG_J = new Random();
   private static boolean armed = false;
   private static long cutAtTick = 0L;
   private static ResourceLocation trackedMusic = null;
   private static boolean waitingLow = false;
   private static long resumeAtTick = 0L;
   private static boolean lowPlaying = false;
   private static long lowStartTick = 0L;
   private static ResourceLocation lowMusicLoc = null;
   private static SoundInstance lowInstance = null;
   private static boolean startingLowReplay = false;
   private static boolean lamentationPlaying = false;
   private static SoundInstance lamentationInstance = null;
   private static volatile boolean clientInfectionActiveFallback = false;

   public static void setClientInfectionActiveFallback(boolean active) {
      clientInfectionActiveFallback = active;
   }

   public static boolean isLamentationPlayingClient() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null) {
         updateLamentationState(mc);
      }

      return lamentationPlaying;
   }

   @SubscribeEvent
   public static void onPlaySound(PlaySoundEvent e) {
      SoundInstance si = e.getSound();
      if (si != null) {
         if (si.getSource() == SoundSource.MUSIC) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.level != null) {
               if (isLamentation(si)) {
                  resetCorruptionOnly(mc);
                  lamentationPlaying = true;
                  lamentationInstance = si;
               } else {
                  updateLamentationState(mc);
                  if (lamentationPlaying) {
                     if (!isDullingNamespace(si)) {
                        e.setSound(null);
                     }
                  } else if (isVanillaMusic(si)) {
                     if (isInfectionActiveClient(mc)) {
                        if (!startingLowReplay || lowMusicLoc == null || !lowMusicLoc.equals(si.getLocation())) {
                           if (si != lowInstance) {
                              long now = mc.level.getGameTime();
                              if (waitingLow || lowPlaying) {
                                 e.setSound(null);
                              } else if (armed) {
                                 e.setSound(null);
                              } else {
                                 armed = true;
                                 cutAtTick = now + (long)randBetween(100, 400);
                                 trackedMusic = si.getLocation();
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isLamentation(SoundInstance sound) {
      return sound != null && LAMENTATION.equals(sound.getLocation());
   }

   private static boolean isDullingNamespace(SoundInstance sound) {
      return sound != null && sound.getLocation() != null && "thedulling".equals(sound.getLocation().getNamespace());
   }

   private static boolean isVanillaMusic(SoundInstance sound) {
      return sound != null && sound.getLocation() != null && "minecraft".equals(sound.getLocation().getNamespace());
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.level != null) {
            updateLamentationState(mc);
            if (lamentationPlaying) {
               if (armed || waitingLow || lowPlaying) {
                  resetCorruptionOnly(mc);
               }

               mc.getMusicManager().stopPlaying();
            } else {
               long now = mc.level.getGameTime();
               if (isInfectionActiveClient(mc)) {
                  if (armed && now >= cutAtTick) {
                     mc.getMusicManager().stopPlaying();
                     armed = false;
                     waitingLow = true;
                     resumeAtTick = now + (long)randBetween(100, 200);
                  }

                  if (waitingLow && now >= resumeAtTick) {
                     waitingLow = false;
                     if (trackedMusic != null) {
                        SimpleSoundInstance inst = new SimpleSoundInstance(
                           trackedMusic, SoundSource.MUSIC, 1.5F, 0.6F, RandomSource.create(), false, 0, Attenuation.NONE, 0.0, 0.0, 0.0, true
                        );
                        lowPlaying = true;
                        lowMusicLoc = trackedMusic;
                        lowInstance = inst;
                        lowStartTick = now;
                        startingLowReplay = true;
                        mc.getSoundManager().play(inst);
                        startingLowReplay = false;
                     }
                  }

                  if (lowPlaying && now > lowStartTick + 2L && lowInstance != null && !mc.getSoundManager().isActive(lowInstance)) {
                     lowPlaying = false;
                     lowMusicLoc = null;
                     lowInstance = null;
                     lowStartTick = 0L;
                     trackedMusic = null;
                  }
               } else {
                  if (armed || waitingLow || lowPlaying) {
                     resetCorruptionOnly(mc);
                  }
               }
            }
         }
      }
   }

   private static void updateLamentationState(Minecraft mc) {
      if (lamentationPlaying) {
         if (lamentationInstance == null) {
            lamentationPlaying = false;
         } else {
            if (!mc.getSoundManager().isActive(lamentationInstance)) {
               lamentationPlaying = false;
               lamentationInstance = null;
            }
         }
      }
   }

   private static boolean isInfectionActiveClient(Minecraft mc) {
      try {
         MinecraftServer srv = mc.getSingleplayerServer();
         if (srv != null) {
            ServerLevel overworld = srv.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               return InfectionStateData.isInfectionActive(overworld);
            }
         }
      } catch (Throwable var3) {
      }

      return clientInfectionActiveFallback;
   }

   private static void resetCorruptionOnly(Minecraft mc) {
      if (lowPlaying && lowMusicLoc != null) {
         mc.getSoundManager().stop(lowMusicLoc, SoundSource.MUSIC);
      }

      armed = false;
      waitingLow = false;
      lowPlaying = false;
      cutAtTick = 0L;
      resumeAtTick = 0L;
      lowStartTick = 0L;
      trackedMusic = null;
      lowMusicLoc = null;
      lowInstance = null;
      startingLowReplay = false;
   }

   private static int randBetween(int a, int b) {
      return a + RNG_J.nextInt(b - a + 1);
   }
}
