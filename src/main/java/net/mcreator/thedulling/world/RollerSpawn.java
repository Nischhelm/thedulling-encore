package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.RollerEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class RollerSpawn {
   private static final String P_NEXT_SPAWN_TICK = "thedullingRollingNextSpawnTick";
   private static final String E_MANUAL = "thedullingRollingManual";
   private static final String E_HIJACK = "thedullingRollingHijack";
   private static final String E_OWNER = "thedullingRollingOwner";
   private static final String P_MANUAL_COUNT = "thedullingRollingManualCount";
   private static final int MANUAL_CAP_PER_PLAYER = 10;
   private static final int MANUAL_MIN_DELAY = 60;
   private static final int MANUAL_MAX_DELAY = 120;
   private static final double SPAWN_RADIUS_XZ = 8.0;
   private static final int SPAWN_Y_UP = 24;
   private static final int FIND_AIR_TRIES = 20;
   private static boolean lastActive = false;
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   private static boolean isRollingActive(MinecraftServer server) {
      if (server == null) {
         return false;
      } else {
         ServerLevel overworld = server.overworld();
         if (overworld == null) {
            return false;
         } else {
            RollingEventData data = RollingEventData.get(overworld);
            return data != null && data.state == 2;
         }
      }
   }

   @SubscribeEvent
   public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         MinecraftServer server = level.getServer();
         if (isRollingActive(server)) {
            if (!event.loadedFromDisk()) {
               Entity e = event.getEntity();
               if (e instanceof LivingEntity) {
                  if (!(e instanceof ServerPlayer)) {
                     if (!(e instanceof RollerEntity)) {
                        if (!e.getType().is(DULL_ENTITY_TAG)) {
                           UUID id = e.getUUID();
                           server.execute(() -> {
                              Entity live = level.getEntity(id);
                              if (live != null) {
                                 if (live instanceof LivingEntity) {
                                    if (!(live instanceof ServerPlayer)) {
                                       if (!(live instanceof RollerEntity)) {
                                          if (!live.getType().is(DULL_ENTITY_TAG)) {
                                             double x = live.getX();
                                             double y = live.getY();
                                             double z = live.getZ();
                                             float yaw = live.getYRot();
                                             live.discard();
                                             spawnRoller(level, x, y, z, yaw, true, null);
                                          }
                                       }
                                    }
                                 }
                              }
                           });
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         Entity e = event.getEntity();
         if (e instanceof RollerEntity) {
            if (e.getPersistentData().getBoolean("thedullingRollingManual")) {
               if (e.getPersistentData().hasUUID("thedullingRollingOwner")) {
                  MinecraftServer server = level.getServer();
                  if (server != null) {
                     UUID owner = e.getPersistentData().getUUID("thedullingRollingOwner");
                     ServerPlayer sp = findPlayerByUUID(server, owner);
                     if (sp != null) {
                        decManualCount(sp);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            if (level.dimension().equals(Level.OVERWORLD)) {
               MinecraftServer server = level.getServer();
               boolean active = isRollingActive(server);
               if (lastActive && !active) {
                  despawnAllRollers(server);
               }

               lastActive = active;
               if (active) {
                  long now = level.getGameTime();

                  for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                     Level next = sp.level();
                     if (next instanceof ServerLevel) {
                        ServerLevel playerLevel = (ServerLevel)next;
                        long nextx = sp.getPersistentData().contains("thedullingRollingNextSpawnTick")
                           ? sp.getPersistentData().getLong("thedullingRollingNextSpawnTick")
                           : 0L;
                        if (now >= nextx) {
                           int manualCount = getManualCount(sp);
                           if (manualCount >= 10) {
                              sp.getPersistentData().putLong("thedullingRollingNextSpawnTick", now + (long)randBetween(playerLevel.getRandom(), 60, 120));
                           } else {
                              BlockPos spawnPos = findAirNearPlayer(playerLevel, sp, playerLevel.getRandom());
                              if (spawnPos != null) {
                                 boolean spawned = spawnRoller(
                                    playerLevel,
                                    (double)spawnPos.getX() + 0.5,
                                    (double)spawnPos.getY(),
                                    (double)spawnPos.getZ() + 0.5,
                                    sp.getYRot(),
                                    false,
                                    sp.getUUID()
                                 );
                                 if (spawned) {
                                    incManualCount(sp);
                                 }
                              }

                              sp.getPersistentData().putLong("thedullingRollingNextSpawnTick", now + (long)randBetween(playerLevel.getRandom(), 60, 120));
                           }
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
            MinecraftServer server = level.getServer();
            if (isRollingActive(server)) {
               long now = server.overworld().getGameTime();
               if (!sp.getPersistentData().contains("thedullingRollingNextSpawnTick")) {
                  sp.getPersistentData().putLong("thedullingRollingNextSpawnTick", now + (long)randBetween(level.getRandom(), 60, 120));
               }
            }
         }
      }
   }

   private static BlockPos findAirNearPlayer(ServerLevel level, ServerPlayer sp, RandomSource r) {
      double px = sp.getX();
      double pz = sp.getZ();
      int py = sp.blockPosition().getY();

      for (int i = 0; i < 20; i++) {
         double ang = r.nextDouble() * (Math.PI * 2);
         double rad = Math.sqrt(r.nextDouble()) * 8.0;
         double x = px + Math.cos(ang) * rad;
         double z = pz + Math.sin(ang) * rad;
         int y = py + r.nextInt(25);
         BlockPos pos = BlockPos.containing(x, (double)y, z);
         if (level.isLoaded(pos) && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()) {
            return pos;
         }
      }

      return null;
   }

   private static boolean spawnRoller(ServerLevel level, double x, double y, double z, float yaw, boolean hijacked, UUID owner) {
      RollerEntity roller = (RollerEntity)((EntityType)ThedullingModEntities.ROLLER.get()).create(level);
      if (roller == null) {
         return false;
      } else {
         roller.moveTo(x, y, z, yaw, 0.0F);
         if (hijacked) {
            roller.getPersistentData().putBoolean("thedullingRollingHijack", true);
         } else {
            roller.getPersistentData().putBoolean("thedullingRollingManual", true);
            if (owner != null) {
               roller.getPersistentData().putUUID("thedullingRollingOwner", owner);
            }
         }

         roller.finalizeSpawn(level, level.getCurrentDifficultyAt(roller.blockPosition()), MobSpawnType.EVENT, null, null);
         return !level.noCollision(roller) ? false : level.addFreshEntity(roller);
      }
   }

   private static int countManualRollersFor(MinecraftServer server, UUID owner) {
      int count = 0;

      for (ServerLevel level : server.getAllLevels()) {
         for (Entity e : level.getAllEntities()) {
            if (e instanceof RollerEntity
               && e.isAlive()
               && e.getPersistentData().getBoolean("thedullingRollingManual")
               && e.getPersistentData().hasUUID("thedullingRollingOwner")
               && owner.equals(e.getPersistentData().getUUID("thedullingRollingOwner"))) {
               if (++count >= 10) {
                  return count;
               }
            }
         }
      }

      return count;
   }

   private static int getManualCount(ServerPlayer sp) {
      return sp.getPersistentData().getInt("thedullingRollingManualCount");
   }

   private static void setManualCount(ServerPlayer sp, int value) {
      sp.getPersistentData().putInt("thedullingRollingManualCount", Math.max(0, value));
   }

   private static void incManualCount(ServerPlayer sp) {
      setManualCount(sp, getManualCount(sp) + 1);
   }

   private static void decManualCount(ServerPlayer sp) {
      setManualCount(sp, getManualCount(sp) - 1);
   }

   private static ServerPlayer findPlayerByUUID(MinecraftServer server, UUID id) {
      return server.getPlayerList().getPlayer(id);
   }

   private static void despawnAllRollers(MinecraftServer server) {
      if (server != null) {
         for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.getPersistentData().remove("thedullingRollingNextSpawnTick");
            sp.getPersistentData().putInt("thedullingRollingManualCount", 0);
         }

         for (ServerLevel level : server.getAllLevels()) {
            List<Entity> toRemove = new ArrayList<>();

            for (Entity e : level.getAllEntities()) {
               if (e instanceof RollerEntity) {
                  toRemove.add(e);
               }
            }

            for (Entity ex : toRemove) {
               ex.discard();
            }
         }
      }
   }

   private static int randBetween(RandomSource r, int minInclusive, int maxInclusive) {
      return maxInclusive <= minInclusive ? minInclusive : minInclusive + r.nextInt(maxInclusive - minInclusive + 1);
   }
}
