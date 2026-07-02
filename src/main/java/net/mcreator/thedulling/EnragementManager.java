package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public class EnragementManager {
   private static final String TAG_ENRAGED = "DullingEnraged";
   private static final String TAG_UNTIL = "DullingEnragedUntil";
   private static final TagKey<EntityType<?>> DULL_ENTITY_TYPE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final Map<UUID, EnragementManager.TrackedEnraged> TRACKED = new HashMap<>();
   public static final int PERMANENT = -1;

   public static void start(Entity entity) {
      start(entity, -1);
   }

   public static void start(Entity entity, int durationTicks) {
      if (entity != null && !entity.level().isClientSide()) {
         boolean wasAlreadyEnraged = isEnraged(entity);
         long until = -1L;
         if (durationTicks > 0) {
            until = entity.level().getGameTime() + (long)durationTicks;
         }

         CompoundTag data = entity.getPersistentData();
         data.putBoolean("DullingEnraged", true);
         data.putLong("DullingEnragedUntil", until);
         TRACKED.put(entity.getUUID(), new EnragementManager.TrackedEnraged(entity.level().dimension(), entity.getId(), entity.getUUID(), until));
         if (!wasAlreadyEnraged && isDullingUnit(entity)) {
            playRageGrowl(entity);
         }

         sync(entity, true, until);
      }
   }

   public static void stop(Entity entity) {
      if (entity != null && !entity.level().isClientSide()) {
         CompoundTag data = entity.getPersistentData();
         data.putBoolean("DullingEnraged", false);
         data.remove("DullingEnragedUntil");
         TRACKED.remove(entity.getUUID());
         sync(entity, false, 0L);
      }
   }

   public static boolean isEnraged(Entity entity) {
      if (entity == null) {
         return false;
      } else if (entity.level().isClientSide()) {
         return EnragementClient.isEnraged(entity);
      } else {
         CompoundTag data = entity.getPersistentData();
         if (!data.getBoolean("DullingEnraged")) {
            return false;
         } else {
            long until = data.getLong("DullingEnragedUntil");
            return until <= 0L || entity.level().getGameTime() <= until;
         }
      }
   }

   public static int getRemainingTicks(Entity entity) {
      if (entity == null) {
         return 0;
      } else {
         CompoundTag data = entity.getPersistentData();
         if (!data.getBoolean("DullingEnraged")) {
            return 0;
         } else {
            long until = data.getLong("DullingEnragedUntil");
            if (until == -1L) {
               return -1;
            } else {
               long remaining = until - entity.level().getGameTime();
               return Math.max(0, (int)remaining);
            }
         }
      }
   }

   public static void toggle(Entity entity) {
      if (isEnraged(entity)) {
         stop(entity);
      } else {
         start(entity);
      }
   }

   private static void sync(Entity entity, boolean enraged, long untilGameTime) {
      if (entity.level() instanceof ServerLevel) {
         DullingNetwork.CHANNEL
            .send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), new EnragementSyncS2CPacket(entity.getId(), enraged, untilGameTime));
      }
   }

   private static boolean isDullingUnit(Entity entity) {
      return entity != null && entity.getType().is(DULL_ENTITY_TYPE_TAG);
   }

   private static void playRageGrowl(Entity entity) {
      if (entity.level() instanceof ServerLevel serverLevel) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "rage_growl"));
         if (sound != null) {
            float pitch = 0.85F + entity.level().getRandom().nextFloat() * 0.3F;
            serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.HOSTILE, 1.5F, pitch);
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!TRACKED.isEmpty()) {
            Iterator<Entry<UUID, EnragementManager.TrackedEnraged>> iterator = TRACKED.entrySet().iterator();

            while (iterator.hasNext()) {
               Entry<UUID, EnragementManager.TrackedEnraged> entry = iterator.next();
               EnragementManager.TrackedEnraged tracked = entry.getValue();
               if (tracked.untilGameTime != -1L) {
                  Level level = event.getServer().getLevel(tracked.dimension);
                  if (level instanceof ServerLevel) {
                     ServerLevel serverLevel = (ServerLevel)level;
                     if (serverLevel.getGameTime() > tracked.untilGameTime) {
                        Entity entity = serverLevel.getEntity(tracked.entityId);
                        if (entity != null && entity.getUUID().equals(tracked.uuid)) {
                           stop(entity);
                        }

                        iterator.remove();
                     }
                  } else {
                     iterator.remove();
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         Entity target = event.getTarget();
         if (target != null && !target.level().isClientSide()) {
            if (isEnraged(target)) {
               long until = target.getPersistentData().getLong("DullingEnragedUntil");
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new EnragementSyncS2CPacket(target.getId(), true, until));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
      Entity entity = event.getEntity();
      if (!entity.level().isClientSide()) {
         if (isEnraged(entity)) {
            long until = entity.getPersistentData().getLong("DullingEnragedUntil");
            TRACKED.put(entity.getUUID(), new EnragementManager.TrackedEnraged(entity.level().dimension(), entity.getId(), entity.getUUID(), until));
            sync(entity, true, until);
         }
      }
   }

   private static record TrackedEnraged(ResourceKey<Level> dimension, int entityId, UUID uuid, long untilGameTime) {
   }
}
