package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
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

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class FirstbornBossSequenceManager {
   private static final int BEAM_CENTER_X = 0;
   private static final int BEAM_CENTER_Z = 0;
   private static final int BEAM_ORIGIN_Y = 60;
   private static final double BEAM_TRIGGER_RADIUS = 3.0;
   private static final double BEAM_TRIGGER_RADIUS_SQ = 9.0;
   private static final int BEAM_REQUIRED_STAND_TICKS = 80;
   private static final int BEAM_FADE_OUT_TICKS = 100;
   private static final int SPAWN_SOUND_TO_ENTITY_DELAY_TICKS = 1124;
   private static final int SYNC_INTERVAL_TICKS = 40;
   private static final int FIRSTBORN_RED = 16719904;
   private static final Map<UUID, Integer> BEAM_STAND_TICKS = new HashMap<>();
   private static final Set<UUID> ACTIVE_FIRSTBORNS = new HashSet<>();

   private FirstbornBossSequenceManager() {
   }

   public static void unlockFromArmageddonCutscene(MinecraftServer server) {
      if (server != null) {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            FirstbornBossSequenceData data = FirstbornBossSequenceData.get(overworld);
            boolean shouldBroadcast = !data.hasInvitationDelivered();
            data.setInvitationDelivered(true);
            data.setBeaconUnlocked(true);
            data.setSpawnSequenceActive(false);
            data.setSpawnSequenceTicks(0);
            data.setFightActive(false);
            data.clearTargetPlayer();
            if (shouldBroadcast) {
               broadcastFirstbornInvitation(server);
            }

            syncBeamToAll(server);
         }
      }
   }

   public static void setFightActive(MinecraftServer server, boolean active) {
      if (server != null) {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            FirstbornBossSequenceData data = FirstbornBossSequenceData.get(overworld);
            data.setFightActive(active);
            if (!active) {
               data.setSpawnSequenceActive(false);
               data.setSpawnSequenceTicks(0);
            }

            BEAM_STAND_TICKS.clear();
            syncBeamToAll(server);
         }
      }
   }

   public static void setSpawnSequenceActive(MinecraftServer server, boolean active) {
      if (server != null) {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            FirstbornBossSequenceData data = FirstbornBossSequenceData.get(overworld);
            data.setSpawnSequenceActive(active);
            if (!active) {
               data.setSpawnSequenceTicks(0);
            }

            BEAM_STAND_TICKS.clear();
            syncBeamToAll(server);
         }
      }
   }

   public static void onFirstbornAvatarBecameActive(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         ACTIVE_FIRSTBORNS.add(firstborn.getUUID());
         MinecraftServer server = firstborn.getServer();
         if (server != null) {
            setFightActive(server, true);
         }
      }
   }

   public static void onFirstbornAvatarRemoved(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         ACTIVE_FIRSTBORNS.remove(firstborn.getUUID());
         MinecraftServer server = firstborn.getServer();
         if (server != null) {
            syncBeamToAll(server);
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = event.getServer();
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               FirstbornBossSequenceData data = FirstbornBossSequenceData.get(overworld);
               boolean firstbornPresent = hasTrackedFirstbornPresent(server);
               if (data.isSpawnSequenceActive()) {
                  tickSpawnSequence(server, overworld, data);
               } else if (data.isFightActive() && !firstbornPresent) {
                  data.setFightActive(false);
                  data.clearTargetPlayer();
                  syncBeamToAll(server);
               }

               if (shouldBeamBeActive(data)) {
                  tickBeamPlayers(server, overworld, data);
               } else {
                  BEAM_STAND_TICKS.clear();
               }

               if (server.getTickCount() % 40 == 0) {
                  syncBeamToAll(server);
               }
            }
         }
      }
   }

   private static void tickSpawnSequence(MinecraftServer server, ServerLevel overworld, FirstbornBossSequenceData data) {
      int ticks = data.getSpawnSequenceTicks() + 1;
      data.setSpawnSequenceTicks(ticks);
      if (ticks >= 1124) {
         spawnFirstbornAvatar(server, overworld, data);
      }
   }

   private static void spawnFirstbornAvatar(MinecraftServer server, ServerLevel overworld, FirstbornBossSequenceData data) {
      ServerPlayer target = findOnlinePlayer(server, data.getTargetPlayerUuid());
      if (target == null || !target.isAlive() || target.isSpectator() || !Level.OVERWORLD.equals(target.serverLevel().dimension())) {
         target = pickFallbackTarget(overworld);
      }

      if (target == null) {
         data.setSpawnSequenceActive(false);
         data.setSpawnSequenceTicks(0);
         data.setFightActive(false);
         data.clearTargetPlayer();
         syncSpawnWindStopToAll(server);
         syncBeamToAll(server);
      } else {
         FirstbornAvatarEntity firstborn = new FirstbornAvatarEntity((EntityType<FirstbornAvatarEntity>)ThedullingModEntities.FIRSTBORN_AVATAR.get(), overworld);
         double x = target.getX();
         double y = target.getY() + 9.0;
         double z = target.getZ();
         firstborn.moveTo(x, y, z, target.getYRot() + 180.0F, 0.0F);
         firstborn.setTarget(target);
         firstborn.setNoGravity(true);
         firstborn.useConcealedIdleAnim();
         firstborn.setVortexRadiusImmediate(5.0F);
         firstborn.setHoverParameters(16.0, 16.0);
         overworld.addFreshEntity(firstborn);
         ACTIVE_FIRSTBORNS.add(firstborn.getUUID());
         ServerPlayer originalTrigger = findOnlinePlayer(server, data.getTargetPlayerUuid());
         ServerPlayer shakeTarget = originalTrigger != null ? originalTrigger : target;
         sendSpawnScreenShake(shakeTarget);
         data.setTargetPlayerUuid(target.getUUID());
         data.setSpawnSequenceActive(false);
         data.setSpawnSequenceTicks(0);
         data.setFightActive(true);
         syncSpawnWindStopToAll(server);
         syncBeamToAll(server);
      }
   }

   @SubscribeEvent
   public static void onPlayerLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         syncBeamToPlayer(player);
         syncSpawnWindToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BEAM_STAND_TICKS.remove(player.getUUID());
         syncBeamToPlayer(player);
         syncSpawnWindToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BEAM_STAND_TICKS.remove(player.getUUID());
         syncBeamToPlayer(player);
         syncSpawnWindToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      Entity dead = event.getEntity();
      if (dead instanceof ServerPlayer player) {
         BEAM_STAND_TICKS.remove(player.getUUID());
         syncBeamToPlayer(player);
         syncSpawnWindToPlayer(player);
      } else {
         if (dead instanceof FirstbornAvatarEntity firstborn && !dead.level().isClientSide) {
            ACTIVE_FIRSTBORNS.remove(firstborn.getUUID());
            MinecraftServer server = firstborn.getServer();
            if (server != null) {
               ServerLevel overworld = server.getLevel(Level.OVERWORLD);
               if (overworld != null) {
                  FirstbornBossSequenceData data = FirstbornBossSequenceData.get(overworld);
                  data.setFightActive(false);
                  data.setSpawnSequenceActive(false);
                  data.setSpawnSequenceTicks(0);
                  data.clearTargetPlayer();
                  syncBeamToAll(server);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      BEAM_STAND_TICKS.clear();
      ACTIVE_FIRSTBORNS.clear();
   }

   private static void tickBeamPlayers(MinecraftServer server, ServerLevel overworld, FirstbornBossSequenceData data) {
      Set<UUID> seenThisTick = new HashSet<>();

      for (ServerPlayer player : overworld.players()) {
         if (player != null && player.isAlive() && !player.isSpectator()) {
            UUID uuid = player.getUUID();
            seenThisTick.add(uuid);
            if (!isPlayerInsideFirstbornTrigger(player)) {
               BEAM_STAND_TICKS.remove(uuid);
            } else {
               int ticks = BEAM_STAND_TICKS.getOrDefault(uuid, 0) + 1;
               if (ticks >= 80) {
                  triggerFirstbornFromBeam(server, player, data);
                  return;
               }

               BEAM_STAND_TICKS.put(uuid, ticks);
            }
         }
      }

      BEAM_STAND_TICKS.keySet().removeIf(uuidx -> !seenThisTick.contains(uuidx));
   }

   private static boolean isPlayerInsideFirstbornTrigger(ServerPlayer player) {
      if (player != null && Level.OVERWORLD.equals(player.serverLevel().dimension())) {
         double dx = 0.5 - player.getX();
         double dz = 0.5 - player.getZ();
         return dx * dx + dz * dz <= 9.0;
      } else {
         return false;
      }
   }

   private static void triggerFirstbornFromBeam(MinecraftServer server, ServerPlayer player, FirstbornBossSequenceData data) {
      if (server != null && player != null && data != null) {
         if (shouldBeamBeActive(data)) {
            BEAM_STAND_TICKS.clear();
            data.setTargetPlayerUuid(player.getUUID());
            data.setSpawnSequenceActive(true);
            data.setSpawnSequenceTicks(0);
            data.setFightActive(false);
            playGlobalNotifySound(server, "firstbornspawn", 1.0F, 1.0F);
            syncBeamFadeToAll(server);
            syncSpawnWindStartToAll(server, player, 1124, 0);
         }
      }
   }

   private static boolean shouldBeamBeActive(FirstbornBossSequenceData data) {
      return data != null && data.isBeaconUnlocked() && !data.isSpawnSequenceActive() && !data.isFightActive();
   }

   private static void syncBeamToAll(MinecraftServer server) {
      if (server != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncBeamToPlayer(player);
         }
      }
   }

   private static void syncBeamToPlayer(ServerPlayer player) {
      if (player != null) {
         MinecraftServer server = player.server;
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               FirstbornBossSequenceData data = FirstbornBossSequenceData.get(overworld);
               if (!data.isSpawnSequenceActive() || data.getSpawnSequenceTicks() >= 100) {
                  boolean active = shouldBeamBeActive(data) && Level.OVERWORLD.equals(player.serverLevel().dimension());
                  DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FirstbornBeaconS2CPacket(active, 0, 0, 60));
               }
            }
         }
      }
   }

   private static void syncBeamFadeToAll(MinecraftServer server) {
      if (server != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player != null && Level.OVERWORLD.equals(player.serverLevel().dimension())) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FirstbornBeaconS2CPacket(false, 0, 0, 60, 100));
            }
         }
      }
   }

   private static void syncSpawnWindStartToAll(MinecraftServer server, ServerPlayer target, int durationTicks, int elapsedTicks) {
      if (server != null && target != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player != null && Level.OVERWORLD.equals(player.serverLevel().dimension())) {
               DullingNetwork.CHANNEL
                  .send(PacketDistributor.PLAYER.with(() -> player), new FirstbornSpawnWindS2CPacket(true, target.getId(), durationTicks, elapsedTicks));
            }
         }
      }
   }

   private static void syncSpawnWindStopToAll(MinecraftServer server) {
      if (server != null) {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FirstbornSpawnWindS2CPacket(false, -1, 0, 0));
         }
      }
   }

   private static void syncSpawnWindToPlayer(ServerPlayer player) {
      if (player != null) {
         MinecraftServer server = player.server;
         if (server != null) {
            ServerLevel overworld = server.getLevel(Level.OVERWORLD);
            if (overworld != null) {
               FirstbornBossSequenceData data = FirstbornBossSequenceData.get(overworld);
               if (!data.isSpawnSequenceActive()) {
                  DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FirstbornSpawnWindS2CPacket(false, -1, 0, 0));
               } else if (!Level.OVERWORLD.equals(player.serverLevel().dimension())) {
                  DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FirstbornSpawnWindS2CPacket(false, -1, 0, 0));
               } else {
                  ServerPlayer target = findOnlinePlayer(server, data.getTargetPlayerUuid());
                  if (target != null && Level.OVERWORLD.equals(target.serverLevel().dimension())) {
                     int elapsed = data.getSpawnSequenceTicks();
                     int remaining = Math.max(1, 1124 - elapsed);
                     DullingNetwork.CHANNEL
                        .send(PacketDistributor.PLAYER.with(() -> player), new FirstbornSpawnWindS2CPacket(true, target.getId(), 1124, elapsed));
                  }
               }
            }
         }
      }
   }

   private static void sendSpawnScreenShake(ServerPlayer player) {
      if (player != null) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(50, 2.8F));
      }
   }

   private static void playGlobalNotifySound(MinecraftServer server, String soundId, float volume, float pitch) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", soundId));
      if (sound == null) {
         System.err.println("[TheDulling] Missing Firstborn sound event: thedulling:" + soundId);
      } else {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(sound, SoundSource.MASTER, volume, pitch);
         }
      }
   }

   private static ServerPlayer findOnlinePlayer(MinecraftServer server, UUID uuid) {
      return server != null && uuid != null ? server.getPlayerList().getPlayer(uuid) : null;
   }

   private static ServerPlayer pickFallbackTarget(ServerLevel overworld) {
      if (overworld == null) {
         return null;
      } else {
         List<ServerPlayer> candidates = new ArrayList<>();

         for (ServerPlayer player : overworld.players()) {
            if (player != null && player.isAlive() && !player.isSpectator()) {
               candidates.add(player);
            }
         }

         return candidates.isEmpty() ? null : candidates.get(overworld.random.nextInt(candidates.size()));
      }
   }

   private static FirstbornAvatarEntity findFirstbornByUuid(MinecraftServer server, UUID uuid) {
      if (server != null && uuid != null) {
         for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(uuid) instanceof FirstbornAvatarEntity firstborn && !firstborn.isRemoved()) {
               return firstborn;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static List<FirstbornAvatarEntity> resolveActiveFirstborns(MinecraftServer server) {
      List<FirstbornAvatarEntity> found = new ArrayList<>();
      if (server == null) {
         return found;
      } else {
         Iterator<UUID> iterator = ACTIVE_FIRSTBORNS.iterator();

         while (iterator.hasNext()) {
            UUID uuid = iterator.next();
            FirstbornAvatarEntity firstborn = findFirstbornByUuid(server, uuid);
            if (firstborn != null && !firstborn.isRemoved()) {
               found.add(firstborn);
            } else {
               iterator.remove();
            }
         }

         if (found.isEmpty()) {
            for (ServerLevel level : server.getAllLevels()) {
               for (Entity entity : level.getEntities().getAll()) {
                  if (entity instanceof FirstbornAvatarEntity) {
                     FirstbornAvatarEntity firstborn = (FirstbornAvatarEntity)entity;
                     if (!firstborn.isRemoved()) {
                        found.add(firstborn);
                        ACTIVE_FIRSTBORNS.add(firstborn.getUUID());
                     }
                  }
               }
            }
         }

         return found;
      }
   }

   private static boolean hasTrackedFirstbornPresent(MinecraftServer server) {
      return !resolveActiveFirstborns(server).isEmpty();
   }

   private static void broadcastFirstbornInvitation(MinecraftServer server) {
      Component message = Component.literal(
            "<???>: Heretic. At last, you have earned the honor of my attention.\n\nYou have brought many grievances unto my Church. You entered my inner sanctum. You insulted my Adapticon. Most offensive of all, you disobeyed my blessing of invulnerability, and shattered one of my Demigods.\n\nAnd now you dare to undo my work, allowing your disgusting sun to show its face to the cosmos once more.\n\nFor this final offense, I shall bear the flesh and bone of false gods fallen before my Church, and personally grant you a most glorious death.\n\nCome to me. I await your answer at the place where you doomed this world."
         )
         .withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
      server.getPlayerList().broadcastSystemMessage(message, false);
   }
}
