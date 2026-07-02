package net.mcreator.thedulling.world;

import java.util.Optional;
import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public class RollingEvent {
   private static final int REQUIRED_TIER = 5;
   private static final long MUSIC_STOP_PERIOD_TICKS = 40L;
   private static final long UNLOCK_MIN_DELAY_TICKS = 500L;
   private static final int DAY_TICKS = 24000;
   private static final int MIN_GAP_TICKS = 48000;
   private static final int MAX_GAP_TICKS = 96000;
   private static final long COMING_TO_BEGIN_TICKS = 100L;
   private static final long EVENT_DURATION_TICKS = 6000L;
   private static final long LOONBOON_LOOP_PERIOD_TICKS = 3000L;
   private static final ResourceLocation LOONBOON_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "loonboon");

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            if (level.dimension().equals(Level.OVERWORLD)) {
               RollingEventData data = RollingEventData.get(level);
               long now = level.getGameTime();
               int tier = DullingWorldData.get(level).getInfectionTier();
               if (!data.unlocked && tier >= 5) {
                  data.unlocked = true;
                  data.unlockGameTime = now;
                  data.nextTriggerTime = now + 500L;
                  data.state = 0;
                  data.stateStartTime = -1L;
                  data.eventEndTime = -1L;
                  data.nextLoopTime = -1L;
                  data.setDirty();
               }

               if (data.unlocked) {
                  boolean ruleAllows = level.getGameRules().getBoolean(ThedullingModGameRules.ROLLING_EVENT_ALLOWED);
                  if (!ruleAllows && !data.forcedByCommand) {
                     if (data.state != 0) {
                        stopLoonboonForAll(level);
                        stopMusicForAll(level);
                        broadcast(level, messageWithStyledRolling(" has ended..."));
                        data.nextTriggerTime = now + randomBetween(level.getRandom(), 48000, 96000);
                        data.nextMusicStopTime = -1L;
                        data.state = 0;
                        data.stateStartTime = -1L;
                        data.eventEndTime = -1L;
                        data.nextLoopTime = -1L;
                        data.forcedByCommand = false;
                        data.setDirty();
                     }
                  } else {
                     if (data.state == 0) {
                        if (data.nextTriggerTime < 0L) {
                           data.nextTriggerTime = now + 48000L;
                           data.setDirty();
                        }

                        if (now >= data.nextTriggerTime) {
                           data.forcedByCommand = false;
                           broadcast(level, messageWithStyledRolling(" is coming..."));
                           data.state = 1;
                           data.stateStartTime = now;
                           data.setDirty();
                        }
                     } else if (data.state == 1) {
                        if (data.stateStartTime >= 0L && now >= data.stateStartTime + 100L) {
                           broadcast(level, messageWithStyledRolling(" has begun!"));
                           stopMusicForAll(level);
                           restartLoonboonForAll(level);
                           data.state = 2;
                           data.stateStartTime = now;
                           data.eventEndTime = now + 6000L;
                           data.nextLoopTime = now + 3000L;
                           data.nextMusicStopTime = now + 40L;
                           data.setDirty();
                        }
                     } else if (data.state == 2) {
                        if (data.nextMusicStopTime >= 0L && now >= data.nextMusicStopTime) {
                           stopMusicForAll(level);
                           data.nextMusicStopTime = now + 40L;
                           data.setDirty();
                        }

                        if (data.eventEndTime >= 0L && now >= data.eventEndTime) {
                           stopLoonboonForAll(level);
                           data.forcedByCommand = false;
                           broadcast(level, messageWithStyledRolling(" has ended..."));
                           data.nextTriggerTime = now + randomBetween(level.getRandom(), 48000, 96000);
                           data.nextMusicStopTime = -1L;
                           data.state = 0;
                           data.stateStartTime = -1L;
                           data.eventEndTime = -1L;
                           data.nextLoopTime = -1L;
                           data.setDirty();
                        } else if (data.nextLoopTime >= 0L && now >= data.nextLoopTime) {
                           restartLoonboonForAll(level);
                           data.nextLoopTime = now + 3000L;
                           data.setDirty();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer sp) {
         if (sp.level() instanceof ServerLevel level) {
            if (level.dimension().equals(Level.OVERWORLD)) {
               RollingEventData data = RollingEventData.get(level);
               if (data.state == 2) {
                  stopMusicForPlayer(sp);
                  restartLoonboonForPlayer(sp);
               }
            }
         }
      }
   }

   private static Component rollingStyled() {
      return Component.literal("The Rolling").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD});
   }

   private static Component messageWithStyledRolling(String suffix) {
      return Component.empty().append(rollingStyled()).append(Component.literal(suffix));
   }

   private static void broadcast(ServerLevel level, Component msg) {
      level.getServer().getPlayerList().broadcastSystemMessage(msg, false);
   }

   private static void stopMusicForPlayer(ServerPlayer sp) {
      sp.connection.send(new ClientboundStopSoundPacket(null, SoundSource.MUSIC));
   }

   private static void stopMusicForAll(ServerLevel level) {
      for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
         stopMusicForPlayer(sp);
      }
   }

   private static SoundEvent loonboonEvent() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(LOONBOON_ID);
   }

   private static void restartLoonboonForAll(ServerLevel level) {
      SoundEvent s = loonboonEvent();
      if (s != null) {
         for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
            restartLoonboonForPlayer(sp);
         }
      }
   }

   private static void restartLoonboonForPlayer(ServerPlayer sp) {
      Optional<Holder<SoundEvent>> holderOpt = ForgeRegistries.SOUND_EVENTS.getHolder(LOONBOON_ID);
      if (!holderOpt.isEmpty()) {
         sp.connection.send(new ClientboundStopSoundPacket(LOONBOON_ID, SoundSource.MASTER));
         sp.connection
            .send(
               new ClientboundSoundPacket(holderOpt.get(), SoundSource.MASTER, sp.getX(), sp.getY(), sp.getZ(), 1.0F, 1.0F, sp.level().getRandom().nextLong())
            );
      }
   }

   private static void stopLoonboonForAll(ServerLevel level) {
      for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
         sp.connection.send(new ClientboundStopSoundPacket(LOONBOON_ID, SoundSource.MASTER));
      }
   }

   private static long randomBetween(RandomSource r, int minInclusive, int maxInclusive) {
      return maxInclusive <= minInclusive ? (long)minInclusive : (long)minInclusive + (long)r.nextInt(maxInclusive - minInclusive + 1);
   }
}
