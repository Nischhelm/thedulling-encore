package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.entity.TheAdapticonEntity;
import net.mcreator.thedulling.event.AdapticonArenaSequenceManager;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.network.AdapticonBeaconS2CPacket;
import net.mcreator.thedulling.network.AdapticonBossHudS2CPacket;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class AdapticonBossSequenceManager {
   private static final int BASE_MINUTES = 10;
   private static final int DEATH_INCREMENT_MINUTES = 5;
   private static final int MAX_TOTAL_MINUTES = 60;
   private static final int MAX_EXTRA_MINUTES = 50;
   private static final int HUD_SYNC_INTERVAL_TICKS = 20;
   private static final int METEOR_PENDING_TIMEOUT_TICKS = 240;
   private static final int FIRST_SACRELIGE_COUNTDOWN_TICKS = 1000;
   private static final int FIRST_DIALOGUE_TRIGGER_TICKS = 900;
   private static final int LOOK_UP_STAY_TICKS = 80;
   private static final int DIALOGUE_LINE_1_TICK = 100;
   private static final int DIALOGUE_LINE_2_TICK = 220;
   private static final int DIALOGUE_LINE_3_TICK = 380;
   private static final int DIALOGUE_LINE_4_TICK = 600;
   private static final int DIALOGUE_LINE_5_TICK = 820;
   private static final int ARENA_TOP_Y = 280;
   private static final double ARENA_MIN_DISTANCE = 16.0;
   private static final double ARENA_MAX_DISTANCE = 32.0;
   private static final int BEACON_TRIGGER_MIN_Y = 275;
   private static final double BEACON_TRIGGER_RADIUS = 3.0;
   private static final double BEACON_TRIGGER_RADIUS_SQ = 9.0;
   private static final int BEACON_REQUIRED_STAND_TICKS = 80;
   private static final Map<UUID, Integer> BEACON_STAND_TICKS = new HashMap<>();
   private static final int ADAPTICON_BRICK_RED = 9124410;
   private static boolean introSequenceActive = false;
   private static int introSequenceTicks = 0;
   private static final int ECLIPSE_AFTER_DEATH_DELAY_TICKS = 1280;
   private static int pendingEclipseActivationTicks = -1;
   private static final Set<UUID> ACTIVE_ADAPTICONS = new HashSet<>();

   private AdapticonBossSequenceManager() {
   }

   public static void setBossAvailable(MinecraftServer server, boolean available) {
      if (server != null) {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            AdapticonBossSequenceData data = AdapticonBossSequenceData.get(overworld);
            boolean old = data.isBossAvailable();
            if (old != available) {
               data.setBossAvailable(available);
               resetIntroSequenceRuntime();
               if (available) {
                  data.setCountdownTicks(minutesToTicks(10 + data.getExtraMinutes()));
                  data.setMeteorPending(false);
                  data.setMeteorPendingTicks(0);
                  data.clearTargetPlayer();
                  server.getPlayerList()
                     .broadcastSystemMessage(
                        Component.literal(
                              "The Adapticon is coming for you, take time to prepare wisely. If you wish to skip the timer, type \"SACRELIGE\" in chat."
                           )
                           .withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.RED}),
                        false
                     );
               } else {
                  data.setMeteorPending(false);
                  data.setMeteorPendingTicks(0);
                  data.clearTargetPlayer();
               }

               syncHudToAll(server);
            }
         }
      }
   }

   public static boolean isBossAvailable(MinecraftServer server) {
      if (server == null) {
         return false;
      } else {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         return overworld == null ? false : AdapticonBossSequenceData.get(overworld).isBossAvailable();
      }
   }

   public static void onAdapticonBecameActive(TheAdapticonEntity adapticon) {
      if (adapticon != null && !adapticon.level().isClientSide) {
         ACTIVE_ADAPTICONS.add(adapticon.getUUID());
         MinecraftServer server = adapticon.getServer();
         if (server != null) {
            syncBeaconToAll(server);
         }
      }
   }

   public static void onAdapticonRemoved(TheAdapticonEntity adapticon) {
      if (adapticon != null && !adapticon.level().isClientSide) {
         ACTIVE_ADAPTICONS.remove(adapticon.getUUID());
         MinecraftServer server = adapticon.getServer();
         if (server != null) {
            syncBeaconToAll(server);
         }
      }
   }

   private static boolean hasLivingAdapticon() {
      return !ACTIVE_ADAPTICONS.isEmpty();
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            tickPendingEclipse(server);
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               AdapticonBossSequenceData data = AdapticonBossSequenceData.get(overworld);
               if (data.isBossAvailable()) {
                  boolean adapticonPresent = hasTrackedAdapticonPresent(server);
                  if (data.isMeteorPending()) {
                     if (adapticonPresent) {
                        data.setMeteorPending(false);
                        data.setMeteorPendingTicks(0);
                        syncBeaconToAll(server);
                     } else if (data.getMeteorPendingTicks() > 0) {
                        data.setMeteorPendingTicks(data.getMeteorPendingTicks() - 1);
                     } else {
                        data.setMeteorPending(false);
                        syncBeaconToAll(server);
                     }
                  }

                  if (data.getCountdownTicks() > 0 && !data.isAdapticonArenaReady() && !AdapticonArenaSequenceManager.hasActiveBuild()) {
                     data.setCountdownTicks(data.getCountdownTicks() - 1);
                  }

                  if (data.getCountdownTicks() <= 0
                     && !data.isAdapticonArenaReady()
                     && !AdapticonArenaSequenceManager.hasActiveBuild()
                     && !adapticonPresent
                     && !data.isMeteorPending()
                     && !introSequenceActive) {
                     ServerPlayer target = pickArenaPlacementPlayer(server, data);
                     if (target != null) {
                        BlockPos arenaTop = pickArenaTopNearPlayer(overworld, target);
                        data.setCountdownTicks(0);
                        data.clearTargetPlayer();
                        AdapticonArenaSequenceManager.start(overworld, arenaTop);
                        syncHudToAll(server);
                        syncBeaconToAll(server);
                     }
                  }

                  tickFirstSpawnDialogue(server, data);
                  if (data.isAdapticonArenaReady() && !adapticonPresent && !data.isMeteorPending() && !introSequenceActive) {
                     tickAdapticonBeaconPlayers(server, overworld, data);
                  } else {
                     BEACON_STAND_TICKS.clear();
                  }

                  if (server.getTickCount() % 20 == 0) {
                     syncHudToAll(server);
                     syncBeaconToAll(server);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerChat(ServerChatEvent event) {
      MinecraftServer server = event.getPlayer().server;
      if (server != null) {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            AdapticonBossSequenceData data = AdapticonBossSequenceData.get(overworld);
            if (data.isBossAvailable()) {
               if ("SACRELIGE".equals(event.getRawText().trim())) {
                  if (!data.isAdapticonArenaReady()
                     && !AdapticonArenaSequenceManager.hasActiveBuild()
                     && !data.isMeteorPending()
                     && !introSequenceActive
                     && !hasLivingAdapticon()) {
                     data.setTargetPlayerUuid(event.getPlayer().getUUID());
                     data.setCountdownTicks(20);
                     syncHudToAll(server);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      ACTIVE_ADAPTICONS.clear();
      BEACON_STAND_TICKS.clear();
      AdapticonArenaSequenceManager.clearActiveBuilds();
      pendingEclipseActivationTicks = -1;
      resetIntroSequenceRuntime();
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      Entity dead = event.getEntity();
      if (dead != null && !dead.level().isClientSide()) {
         if (dead instanceof ServerPlayer player) {
            BEACON_STAND_TICKS.remove(player.getUUID());
            syncBeaconToPlayer(player);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         syncHudToPlayer(player);
         syncBeaconToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BEACON_STAND_TICKS.remove(player.getUUID());
         syncHudToPlayer(player);
         syncBeaconToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BEACON_STAND_TICKS.remove(player.getUUID());
         syncHudToPlayer(player);
         syncBeaconToPlayer(player);
      }
   }

   public static void onAdapticonLostTargetAndDespawned(TheAdapticonEntity adapticon) {
      if (adapticon != null && !adapticon.level().isClientSide) {
         MinecraftServer server = adapticon.getServer();
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               ACTIVE_ADAPTICONS.remove(adapticon.getUUID());
               resetIntroSequenceRuntime();
               AdapticonBossSequenceData data = AdapticonBossSequenceData.get(overworld);
               if (data.isBossAvailable()) {
                  data.setCountdownTicks(0);
                  data.setMeteorPending(false);
                  data.setMeteorPendingTicks(0);
                  data.clearTargetPlayer();
                  syncHudToAll(server);
                  syncBeaconToAll(server);
               }
            }
         }
      }
   }

   private static TheAdapticonEntity findAdapticonByUuid(MinecraftServer server, UUID uuid) {
      if (server != null && uuid != null) {
         for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(uuid) instanceof TheAdapticonEntity adapticon && !adapticon.isRemoved()) {
               return adapticon;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static List<TheAdapticonEntity> resolveActiveAdapticons(MinecraftServer server) {
      List<TheAdapticonEntity> found = new ArrayList<>();
      if (server == null) {
         return found;
      } else {
         Iterator<UUID> it = ACTIVE_ADAPTICONS.iterator();

         while (it.hasNext()) {
            UUID uuid = it.next();
            TheAdapticonEntity adapticon = findAdapticonByUuid(server, uuid);
            if (adapticon != null && !adapticon.isRemoved()) {
               found.add(adapticon);
            } else {
               it.remove();
            }
         }

         if (found.isEmpty()) {
            for (ServerLevel level : server.getAllLevels()) {
               for (Entity entity : level.getEntities().getAll()) {
                  if (entity instanceof TheAdapticonEntity) {
                     TheAdapticonEntity adapticon = (TheAdapticonEntity)entity;
                     if (!adapticon.isRemoved()) {
                        found.add(adapticon);
                        ACTIVE_ADAPTICONS.add(adapticon.getUUID());
                     }
                  }
               }
            }
         }

         return found;
      }
   }

   private static boolean hasTrackedAdapticonPresent(MinecraftServer server) {
      return !resolveActiveAdapticons(server).isEmpty();
   }

   private static boolean hasDeathCutsceneAdapticon(MinecraftServer server) {
      for (TheAdapticonEntity adapticon : resolveActiveAdapticons(server)) {
         if (adapticon.isDeathCutsceneActive()) {
            return true;
         }
      }

      return false;
   }

   private static void schedulePendingEclipse() {
      pendingEclipseActivationTicks = 1280;
   }

   private static void tickPendingEclipse(MinecraftServer server) {
      if (pendingEclipseActivationTicks >= 0 && server != null) {
         if (pendingEclipseActivationTicks > 0) {
            pendingEclipseActivationTicks--;
            if (pendingEclipseActivationTicks > 0) {
               return;
            }
         }

         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            DullingWorldData.get(overworld).activateEclipseMode();
         }

         pendingEclipseActivationTicks = -1;
      }
   }

   public static void onAdapticonDeathCutsceneFinished(TheAdapticonEntity adapticon) {
      if (adapticon != null && !adapticon.level().isClientSide) {
         MinecraftServer server = adapticon.getServer();
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               ACTIVE_ADAPTICONS.remove(adapticon.getUUID());
               BEACON_STAND_TICKS.clear();
               resetIntroSequenceRuntime();
               AdapticonBossSequenceData data = AdapticonBossSequenceData.get(overworld);
               data.setExtraMinutes(0);
               data.setCountdownTicks(0);
               data.setMeteorPending(false);
               data.setMeteorPendingTicks(0);
               data.clearTargetPlayer();
               data.setAdapticonArenaReady(true);
               schedulePendingEclipse();
               syncHudToAll(server);
               syncBeaconToAll(server);
            }
         }
      }
   }

   private static void onAdapticonKilled(MinecraftServer server) {
      ServerLevel overworld = server.getLevel(Level.OVERWORLD);
      if (overworld != null) {
         AdapticonBossSequenceData data = AdapticonBossSequenceData.get(overworld);
         data.setExtraMinutes(0);
         data.setCountdownTicks(0);
         data.setMeteorPending(false);
         data.setMeteorPendingTicks(0);
         data.clearTargetPlayer();
         data.setAdapticonArenaReady(true);
         DullingWorldData.get(overworld).activateEclipseMode();
         syncHudToAll(server);
         syncBeaconToAll(server);
      }
   }

   private static ServerPlayer pickRandomOverworldPlayer(MinecraftServer server) {
      ServerLevel overworld = server.getLevel(Level.OVERWORLD);
      if (overworld == null) {
         return null;
      } else {
         List<ServerPlayer> candidates = new ArrayList<>();

         for (ServerPlayer player : overworld.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative()) {
               candidates.add(player);
            }
         }

         return candidates.isEmpty() ? null : candidates.get(overworld.random.nextInt(candidates.size()));
      }
   }

   private static ServerPlayer pickArenaPlacementPlayer(MinecraftServer server, AdapticonBossSequenceData data) {
      if (server == null) {
         return null;
      } else {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld == null) {
            return null;
         } else {
            UUID storedUuid = data != null ? data.getTargetPlayerUuid() : null;
            if (storedUuid != null) {
               ServerPlayer stored = server.getPlayerList().getPlayer(storedUuid);
               if (stored != null && stored.isAlive() && !stored.isSpectator() && Level.OVERWORLD.equals(stored.serverLevel().dimension())) {
                  return stored;
               }
            }

            List<ServerPlayer> nonSpectators = new ArrayList<>();

            for (ServerPlayer player : overworld.players()) {
               if (player.isAlive() && !player.isSpectator()) {
                  nonSpectators.add(player);
               }
            }

            if (!nonSpectators.isEmpty()) {
               return nonSpectators.get(overworld.random.nextInt(nonSpectators.size()));
            } else {
               if (storedUuid != null) {
                  ServerPlayer stored = server.getPlayerList().getPlayer(storedUuid);
                  if (stored != null && stored.isAlive() && stored.isSpectator() && Level.OVERWORLD.equals(stored.serverLevel().dimension())) {
                     return stored;
                  }
               }

               List<ServerPlayer> spectators = new ArrayList<>();

               for (ServerPlayer playerx : overworld.players()) {
                  if (playerx.isAlive() && playerx.isSpectator()) {
                     spectators.add(playerx);
                  }
               }

               return !spectators.isEmpty() ? spectators.get(overworld.random.nextInt(spectators.size())) : null;
            }
         }
      }
   }

   private static void resetIntroSequenceRuntime() {
      introSequenceActive = false;
      introSequenceTicks = 0;
   }

   private static void maybeStartFirstSpawnDialogue(MinecraftServer server, AdapticonBossSequenceData data) {
      if (server != null && data != null) {
         if (!data.hasFirstSpawnDialogueCompleted()) {
            if (!introSequenceActive) {
               if (data.getCountdownTicks() == 900) {
                  introSequenceActive = true;
                  introSequenceTicks = 0;
                  playGlobalAdapticonSpeech(server);
               }
            }
         }
      }
   }

   private static void tickFirstSpawnDialogue(MinecraftServer server, AdapticonBossSequenceData data) {
      if (introSequenceActive && server != null && data != null) {
         introSequenceTicks++;
         if (introSequenceTicks == 100) {
            broadcastAdapticonDialogue(server, "MENE MENE TEKHAL UPHARSIN");
         } else if (introSequenceTicks == 220) {
            broadcastAdapticonDialogue(server, "THOU CANST NOT IMAGINE THE WEIGHT THAT SPEAKETH NOW.");
         } else if (introSequenceTicks == 380) {
            broadcastAdapticonDialogue(server, "I HAVE STOOD BEYOND THE VEIL OF IMPERIA, WATCHED THEIR NUMINA FALL TO NULLITY.");
         } else if (introSequenceTicks == 600) {
            broadcastAdapticonDialogue(server, "FOR THY DEFIANCE, I WILL BREAK THEE FIRST, AND ALL THINGS AFTER.");
         } else if (introSequenceTicks == 820) {
            showLookUpTitle(server);
         }

         if (introSequenceTicks >= 900) {
            data.setFirstSpawnDialogueCompleted(true);
            ServerPlayer target = findOnlinePlayer(server, data.getTargetPlayerUuid());
            resetIntroSequenceRuntime();
            if (target != null && target.isAlive() && !target.isSpectator()) {
               startAdapticonMeteor(server, data, target);
            } else {
               data.clearTargetPlayer();
               syncBeaconToAll(server);
            }
         }
      }
   }

   private static void playGlobalAdapticonSpeech(MinecraftServer server) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "adapticonspeech"));
      if (sound != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(sound, SoundSource.MASTER, 1.0F, 1.0F);
         }
      }
   }

   private static void broadcastAdapticonDialogue(MinecraftServer server, String line) {
      Component message = Component.literal("<The Adapticon> " + line).withStyle(style -> style.withColor(TextColor.fromRgb(9124410)));
      server.getPlayerList().broadcastSystemMessage(message, false);
   }

   private static void showLookUpTitle(MinecraftServer server) {
      Component title = Component.literal("LOOK UP.").withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.RED});

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 80, 0));
         player.connection.send(new ClientboundSetTitleTextPacket(title));
      }
   }

   private static int minutesToTicks(int minutes) {
      return Math.max(0, minutes) * 60 * 20;
   }

   public static void onAdapticonArenaFinished(ServerLevel level, BlockPos beaconPos) {
      if (level != null && beaconPos != null && !level.isClientSide && level.dimension().equals(Level.OVERWORLD)) {
         MinecraftServer server = level.getServer();
         if (server != null) {
            AdapticonBossSequenceData data = AdapticonBossSequenceData.get(level);
            if (data.isBossAvailable()) {
               data.setCountdownTicks(0);
               data.setMeteorPending(false);
               data.setMeteorPendingTicks(0);
               data.clearTargetPlayer();
               data.setAdapticonBeaconPos(beaconPos);
               data.setAdapticonArenaReady(true);
               server.getPlayerList()
                  .broadcastSystemMessage(
                     Component.literal("The Adapticon waits in the light above.").withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.RED}),
                     false
                  );
               syncHudToAll(server);
               syncBeaconToAll(server);
            }
         }
      }
   }

   private static BlockPos pickArenaTopNearPlayer(ServerLevel overworld, ServerPlayer player) {
      double angle = overworld.random.nextDouble() * Math.PI * 2.0;
      double dist = 16.0 + overworld.random.nextDouble() * 16.0;
      int x = Mth.floor(player.getX() + Math.cos(angle) * dist);
      int z = Mth.floor(player.getZ() + Math.sin(angle) * dist);
      return new BlockPos(x, 280, z);
   }

   private static void tickAdapticonBeaconPlayers(MinecraftServer server, ServerLevel overworld, AdapticonBossSequenceData data) {
      if (!shouldBeaconBeActive(data)) {
         BEACON_STAND_TICKS.clear();
      } else {
         Set<UUID> seenThisTick = new HashSet<>();

         for (ServerPlayer player : overworld.players()) {
            if (player != null && player.isAlive() && !player.isSpectator()) {
               UUID uuid = player.getUUID();
               seenThisTick.add(uuid);
               if (!isPlayerInsideAdapticonTrigger(player, data)) {
                  BEACON_STAND_TICKS.remove(uuid);
               } else {
                  int ticks = BEACON_STAND_TICKS.getOrDefault(uuid, 0) + 1;
                  if (ticks >= 80) {
                     triggerAdapticonFromBeacon(server, player, data);
                     return;
                  }

                  BEACON_STAND_TICKS.put(uuid, ticks);
               }
            }
         }

         BEACON_STAND_TICKS.keySet().removeIf(uuidx -> !seenThisTick.contains(uuidx));
      }
   }

   private static boolean isPlayerInsideAdapticonTrigger(ServerPlayer player, AdapticonBossSequenceData data) {
      if (player.getY() < 275.0) {
         return false;
      } else {
         double dx = (double)data.getAdapticonBeaconX() + 0.5 - player.getX();
         double dz = (double)data.getAdapticonBeaconZ() + 0.5 - player.getZ();
         return dx * dx + dz * dz <= 9.0;
      }
   }

   private static void triggerAdapticonFromBeacon(MinecraftServer server, ServerPlayer player, AdapticonBossSequenceData data) {
      if (server != null && player != null && data != null) {
         if (shouldBeaconBeActive(data)) {
            BEACON_STAND_TICKS.clear();
            data.setTargetPlayerUuid(player.getUUID());
            if (!data.hasFirstSpawnDialogueCompleted()) {
               introSequenceActive = true;
               introSequenceTicks = 0;
               playGlobalAdapticonSpeech(server);
               syncHudToAll(server);
               syncBeaconToAll(server);
            } else {
               startAdapticonMeteor(server, data, player);
            }
         }
      }
   }

   private static void startAdapticonMeteor(MinecraftServer server, AdapticonBossSequenceData data, ServerPlayer target) {
      if (server != null && data != null && target != null) {
         if (!hasLivingAdapticon() && !data.isMeteorPending()) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               if (target.isAlive() && !target.isSpectator()) {
                  data.setTargetPlayerUuid(target.getUUID());
                  data.setMeteorPending(true);
                  data.setMeteorPendingTicks(240);
                  AdapticonMeteorManager.startAt(overworld, target.position(), (EntityType<?>)ThedullingModEntities.THE_ADAPTICON.get());
                  syncHudToAll(server);
                  syncBeaconToAll(server);
               } else {
                  data.clearTargetPlayer();
                  syncBeaconToAll(server);
               }
            }
         }
      }
   }

   private static ServerPlayer findOnlinePlayer(MinecraftServer server, UUID uuid) {
      return server != null && uuid != null ? server.getPlayerList().getPlayer(uuid) : null;
   }

   private static boolean shouldBeaconBeActive(AdapticonBossSequenceData data) {
      return data != null && data.isBossAvailable() && data.isAdapticonArenaReady() && !introSequenceActive && !data.isMeteorPending() && !hasLivingAdapticon();
   }

   private static void syncBeaconToAll(MinecraftServer server) {
      if (server != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncBeaconToPlayer(player);
         }
      }
   }

   private static void syncBeaconToPlayer(ServerPlayer player) {
      if (player != null) {
         MinecraftServer server = player.server;
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               AdapticonBossSequenceData data = AdapticonBossSequenceData.get(overworld);
               boolean active = shouldBeaconBeActive(data) && Level.OVERWORLD.equals(player.serverLevel().dimension());
               DullingNetwork.CHANNEL
                  .send(
                     PacketDistributor.PLAYER.with(() -> player),
                     new AdapticonBeaconS2CPacket(active, data.getAdapticonBeaconX(), data.getAdapticonBeaconY(), data.getAdapticonBeaconZ())
                  );
            }
         }
      }
   }

   private static void syncHudToAll(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         syncHudToPlayer(player);
      }
   }

   private static void syncHudToPlayer(ServerPlayer player) {
      if (player != null) {
         MinecraftServer server = player.server;
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               AdapticonBossSequenceData data = AdapticonBossSequenceData.get(overworld);
               int countdown = Math.max(0, data.getCountdownTicks());
               boolean visible = data.isBossAvailable() && countdown > 0 && Level.OVERWORLD.equals(player.serverLevel().dimension());
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AdapticonBossHudS2CPacket(visible, countdown));
            }
         }
      }
   }
}
