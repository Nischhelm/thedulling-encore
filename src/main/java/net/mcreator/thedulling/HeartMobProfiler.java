package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class HeartMobProfiler {
   private static final ResourceKey<Level> HEART_DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling"));
   private static final Map<ResourceLocation, Integer> LIVE = new HashMap<>();
   private static final Map<ResourceLocation, Integer> SPAWNS_THIS_WINDOW = new HashMap<>();
   private static long tickStartNanos = 0L;
   private static long worstTickNanos = 0L;
   private static long lastReportTick = 0L;

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (level.dimension().equals(HEART_DIM)) {
            Entity entity = event.getEntity();
            if (entity instanceof Mob) {
               ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
               if (id != null) {
                  LIVE.merge(id, 1, Integer::sum);
                  if (DullingLogsCommand.logsEnabled()) {
                     SPAWNS_THIS_WINDOW.merge(id, 1, Integer::sum);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (level.dimension().equals(HEART_DIM)) {
            Entity entity = event.getEntity();
            if (entity instanceof Mob) {
               ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
               if (id != null) {
                  LIVE.computeIfPresent(id, (k, v) -> v <= 1 ? null : v - 1);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.level instanceof ServerLevel level) {
         if (level.dimension().equals(HEART_DIM)) {
            if (event.phase == Phase.START) {
               tickStartNanos = System.nanoTime();
            } else if (!DullingLogsCommand.logsEnabled()) {
               SPAWNS_THIS_WINDOW.clear();
               worstTickNanos = 0L;
               lastReportTick = level.getGameTime();
            } else {
               long elapsed = System.nanoTime() - tickStartNanos;
               if (elapsed > worstTickNanos) {
                  worstTickNanos = elapsed;
               }

               long now = level.getGameTime();
               if (now - lastReportTick >= 100L) {
                  lastReportTick = now;
                  int totalLive = LIVE.values().stream().mapToInt(Integer::intValue).sum();
                  int totalSpawned = SPAWNS_THIS_WINDOW.values().stream().mapToInt(Integer::intValue).sum();
                  System.out
                     .println(
                        "[HeartMobProfiler] live="
                           + totalLive
                           + " spawnedLast5s="
                           + totalSpawned
                           + " worstTickMs="
                           + String.format("%.2f", (double)worstTickNanos / 1000000.0)
                           + " topLive=["
                           + top(LIVE)
                           + "] topSpawns=["
                           + top(SPAWNS_THIS_WINDOW)
                           + "]"
                     );
                  SPAWNS_THIS_WINDOW.clear();
                  worstTickNanos = 0L;
               }
            }
         }
      }
   }

   private static String top(Map<ResourceLocation, Integer> map) {
      return map.entrySet()
         .stream()
         .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
         .limit(8L)
         .map(e -> e.getKey().toString() + "=" + e.getValue())
         .collect(Collectors.joining(", "));
   }
}
