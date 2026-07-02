package net.mcreator.thedulling.event;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn;
import net.minecraftforge.event.entity.living.MobSpawnEvent.PositionCheck;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class HeartNaturalSpawnCap {
   private static final ResourceKey<Level> HEART_DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling"));
   private static final int NATURAL_SPAWN_CAP = 50;
   private static final String NBT_NATURAL_HEART_SPAWN = "thedulling_heart_natural_spawn";
   private static final Set<UUID> LIVE_NATURAL_HEART_MOBS = new HashSet<>();
   private static int liveNaturalHeartMobs = 0;

   @SubscribeEvent
   public static void onPositionCheck(PositionCheck event) {
      if (event.getSpawnType() == MobSpawnType.NATURAL) {
         if (event.getLevel() instanceof ServerLevel level) {
            if (level.dimension().equals(HEART_DIM)) {
               if (liveNaturalHeartMobs >= 50) {
                  event.setResult(Result.DENY);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onFinalizeSpawn(FinalizeSpawn event) {
      if (event.getSpawnType() == MobSpawnType.NATURAL) {
         if (event.getLevel() instanceof ServerLevel level) {
            if (level.dimension().equals(HEART_DIM)) {
               Mob mob = event.getEntity();
               mob.getPersistentData().putBoolean("thedulling_heart_natural_spawn", true);
               if (liveNaturalHeartMobs >= 50) {
                  mob.discard();
                  event.setCanceled(true);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (level.dimension().equals(HEART_DIM)) {
            Entity entity = event.getEntity();
            if (entity instanceof Mob) {
               if (isMarkedNaturalHeartSpawn(entity)) {
                  UUID id = entity.getUUID();
                  if (!LIVE_NATURAL_HEART_MOBS.contains(id) && liveNaturalHeartMobs >= 50) {
                     event.setCanceled(true);
                     entity.discard();
                  } else {
                     if (LIVE_NATURAL_HEART_MOBS.add(id)) {
                        liveNaturalHeartMobs = LIVE_NATURAL_HEART_MOBS.size();
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEntityLeave(EntityLeaveLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (level.dimension().equals(HEART_DIM)) {
            Entity entity = event.getEntity();
            if (entity instanceof Mob) {
               if (LIVE_NATURAL_HEART_MOBS.remove(entity.getUUID())) {
                  liveNaturalHeartMobs = LIVE_NATURAL_HEART_MOBS.size();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            if (level.dimension().equals(HEART_DIM)) {
               if (level.getGameTime() % 100L == 0L) {
                  rebuildAndCullExcess(level);
               }
            }
         }
      }
   }

   private static void rebuildAndCullExcess(ServerLevel level) {
      LIVE_NATURAL_HEART_MOBS.clear();

      for (Entity entity : level.getAllEntities()) {
         if (entity instanceof Mob) {
            Mob mob = (Mob)entity;
            if (mob.isAlive() && isMarkedNaturalHeartSpawn(mob)) {
               if (LIVE_NATURAL_HEART_MOBS.size() >= 50) {
                  mob.discard();
               } else {
                  LIVE_NATURAL_HEART_MOBS.add(mob.getUUID());
               }
            }
         }
      }

      liveNaturalHeartMobs = LIVE_NATURAL_HEART_MOBS.size();
   }

   private static boolean isMarkedNaturalHeartSpawn(Entity entity) {
      return entity.getPersistentData().getBoolean("thedulling_heart_natural_spawn");
   }
}
