package net.mcreator.thedulling;

import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling"
)
public class SycophantHunt {
   private static final int WARNING_DELAY_TICKS = 200;
   private static final String PENDING = "PendingSpawn";
   private static final String SPAWN_AT = "SpawnAtGameTime";
   private static final int MIN_COOLDOWN_TICKS = 12000;
   private static final int MAX_COOLDOWN_TICKS = 24000;
   private static final int RETRY_TICKS = 200;
   private static final double HUNT_RADIUS = 64.0;
   private static final double MIN_RADIUS = 16.0;
   private static final int MAX_ATTEMPTS = 32;
   private static final String ROOT = "thedulling_sycophant_hunt";
   private static final String NEXT_HUNT = "NextHuntGameTime";

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
               if (!AdapticonBossSequenceManager.isBossAvailable(server)) {
                  DullingWorldData data = DullingWorldData.get(overworld);
                  if (data.getInfectionTier() >= 6) {
                     long gameTime = overworld.getGameTime();

                     for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                        if (player != null && player.level().dimension().equals(Level.OVERWORLD) && player.isAlive()) {
                           CompoundTag persisted = getPersistedPlayerTag(player);
                           CompoundTag tag = persisted.getCompound("thedulling_sycophant_hunt");
                           if (!persisted.contains("thedulling_sycophant_hunt")) {
                              tag = new CompoundTag();
                              persisted.put("thedulling_sycophant_hunt", tag);
                           }

                           long next = tag.contains("NextHuntGameTime") ? tag.getLong("NextHuntGameTime") : -1L;
                           boolean pending = tag.getBoolean("PendingSpawn");
                           long spawnAt = tag.contains("SpawnAtGameTime") ? tag.getLong("SpawnAtGameTime") : -1L;
                           if (next < 0L) {
                              tag.putLong("NextHuntGameTime", gameTime + (long)randomCooldown(player.getRandom()));
                              tag.putBoolean("PendingSpawn", false);
                              tag.putLong("SpawnAtGameTime", -1L);
                              persisted.put("thedulling_sycophant_hunt", tag);
                           } else if (pending) {
                              if (spawnAt < 0L) {
                                 tag.putLong("SpawnAtGameTime", gameTime + 20L);
                                 persisted.put("thedulling_sycophant_hunt", tag);
                              } else if (gameTime < spawnAt) {
                                 persisted.put("thedulling_sycophant_hunt", tag);
                              } else if (hasSycophantNearby(overworld, player, 128.0)) {
                                 tag.putBoolean("PendingSpawn", false);
                                 tag.putLong("SpawnAtGameTime", -1L);
                                 tag.putLong("NextHuntGameTime", gameTime + (long)randomCooldown(player.getRandom()));
                                 persisted.put("thedulling_sycophant_hunt", tag);
                              } else {
                                 boolean spawned = trySpawnSycophantForPlayer(overworld, player);
                                 if (spawned) {
                                    tag.putBoolean("PendingSpawn", false);
                                    tag.putLong("SpawnAtGameTime", -1L);
                                    tag.putLong("NextHuntGameTime", gameTime + (long)randomCooldown(player.getRandom()));
                                 } else {
                                    tag.putBoolean("PendingSpawn", true);
                                    tag.putLong("SpawnAtGameTime", gameTime + 200L);
                                 }

                                 persisted.put("thedulling_sycophant_hunt", tag);
                              }
                           } else if (gameTime < next) {
                              persisted.put("thedulling_sycophant_hunt", tag);
                           } else if (hasSycophantNearby(overworld, player, 128.0)) {
                              tag.putLong("NextHuntGameTime", gameTime + (long)randomCooldown(player.getRandom()));
                              tag.putBoolean("PendingSpawn", false);
                              tag.putLong("SpawnAtGameTime", -1L);
                              persisted.put("thedulling_sycophant_hunt", tag);
                           } else {
                              server.getPlayerList().broadcastSystemMessage(Component.literal("Something wicked this way comes."), false);
                              tag.putBoolean("PendingSpawn", true);
                              tag.putLong("SpawnAtGameTime", gameTime + 200L);
                              persisted.put("thedulling_sycophant_hunt", tag);
                           }
                        }
                     }
                  }
               } else {
                  for (ServerPlayer playerx : server.getPlayerList().getPlayers()) {
                     if (playerx != null) {
                        CompoundTag persistedx = getPersistedPlayerTag(playerx);
                        CompoundTag tagx = persistedx.getCompound("thedulling_sycophant_hunt");
                        if (!persistedx.contains("thedulling_sycophant_hunt")) {
                           tagx = new CompoundTag();
                           persistedx.put("thedulling_sycophant_hunt", tagx);
                        }

                        if (tagx.getBoolean("PendingSpawn") || tagx.contains("SpawnAtGameTime") && tagx.getLong("SpawnAtGameTime") >= 0L) {
                           tagx.putBoolean("PendingSpawn", false);
                           tagx.putLong("SpawnAtGameTime", -1L);
                           persistedx.put("thedulling_sycophant_hunt", tagx);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean trySpawnSycophantForPlayer(ServerLevel level, ServerPlayer player) {
      EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "sycophant"));
      if (type == null) {
         return false;
      } else {
         RandomSource r = player.getRandom();
         Vec3 p = player.position();
         int minY = level.getMinBuildHeight() + 2;
         int maxY = level.getMaxBuildHeight() - 4;

         for (int i = 0; i < 32; i++) {
            double dist = 16.0 + r.nextDouble() * 48.0;
            double angle = r.nextDouble() * Math.PI * 2.0;
            double x = p.x + Math.cos(angle) * dist;
            double z = p.z + Math.sin(angle) * dist;
            int y = (int)Math.floor(p.y + (double)(-8 + r.nextInt(25)));
            if (y < minY) {
               y = minY;
            }

            if (y > maxY) {
               y = maxY;
            }

            BlockPos center = BlockPos.containing(x, (double)y, z);
            if (level.hasChunkAt(center) && isClear3x3x3Air(level, center)) {
               AABB box = new AABB(x - 1.5, (double)y, z - 1.5, x + 1.5, (double)y + 3.0, z + 1.5);
               if (level.noCollision(box)) {
                  Entity e = type.create(level);
                  if (e != null) {
                     e.moveTo(x + 0.5, (double)y, z + 0.5, r.nextFloat() * 360.0F, 0.0F);
                     if (e instanceof Mob mob) {
                        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(center), MobSpawnType.EVENT, null, null);
                        mob.setTarget(player);
                     }

                     level.addFreshEntity(e);
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private static boolean isClear3x3x3Air(ServerLevel level, BlockPos center) {
      for (int dx = -1; dx <= 1; dx++) {
         for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
               BlockPos p = center.offset(dx, dy, dz);
               if (!level.isEmptyBlock(p)) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean hasSycophantNearby(ServerLevel level, ServerPlayer player, double radius) {
      EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "sycophant"));
      if (type == null) {
         return false;
      } else {
         AABB box = player.getBoundingBox().inflate(radius);
         return !level.getEntities(type, box, e -> e != null && e.isAlive()).isEmpty();
      }
   }

   private static int randomCooldown(RandomSource r) {
      return 12000 + r.nextInt(12001);
   }

   private static CompoundTag getPersistedPlayerTag(ServerPlayer player) {
      CompoundTag root = player.getPersistentData();
      CompoundTag persisted = root.getCompound("PlayerPersisted");
      if (!root.contains("PlayerPersisted")) {
         root.put("PlayerPersisted", persisted);
      }

      return persisted;
   }
}
