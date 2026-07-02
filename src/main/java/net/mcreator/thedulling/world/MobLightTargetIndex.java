package net.mcreator.thedulling.world;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.event.level.ChunkEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class MobLightTargetIndex {
   public static final TagKey<Block> MOB_LIGHT_TARGETS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("thedulling", "mob_light_targets"));
   private static final Map<ResourceKey<Level>, Map<Long, Set<BlockPos>>> INDEX = new HashMap<>();
   private static final Map<ResourceKey<Level>, Set<Long>> SCANNED_CHUNKS = new HashMap<>();

   private MobLightTargetIndex() {
   }

   public static boolean isTarget(BlockState state) {
      return state != null && state.is(MOB_LIGHT_TARGETS);
   }

   public static BlockPos findNearest(ServerLevel level, BlockPos center, int radius) {
      if (level != null && center != null && radius > 0) {
         int minChunkX = Math.floorDiv(center.getX() - radius, 16);
         int maxChunkX = Math.floorDiv(center.getX() + radius, 16);
         int minChunkZ = Math.floorDiv(center.getZ() - radius, 16);
         int maxChunkZ = Math.floorDiv(center.getZ() + radius, 16);

         for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
               ensureChunkScanned(level, chunkX, chunkZ);
            }
         }

         Map<Long, Set<BlockPos>> byChunk = INDEX.get(level.dimension());
         if (byChunk != null && !byChunk.isEmpty()) {
            double radiusSqr = (double)(radius * radius);
            double cx = (double)center.getX() + 0.5;
            double cy = (double)center.getY() + 0.5;
            double cz = (double)center.getZ() + 0.5;
            BlockPos best = null;
            double bestSqr = Double.MAX_VALUE;

            for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
               for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                  long key = ChunkPos.asLong(chunkX, chunkZ);
                  Set<BlockPos> positions = byChunk.get(key);
                  if (positions != null && !positions.isEmpty()) {
                     Iterator<BlockPos> iterator = positions.iterator();

                     while (iterator.hasNext()) {
                        BlockPos pos = iterator.next();
                        if (level.isLoaded(pos)) {
                           if (!isTarget(level.getBlockState(pos))) {
                              iterator.remove();
                           } else {
                              double dx = (double)pos.getX() + 0.5 - cx;
                              double dy = (double)pos.getY() + 0.5 - cy;
                              double dz = (double)pos.getZ() + 0.5 - cz;
                              double distSqr = dx * dx + dy * dy + dz * dz;
                              if (!(distSqr > radiusSqr) && distSqr < bestSqr) {
                                 bestSqr = distSqr;
                                 best = pos.immutable();
                              }
                           }
                        }
                     }
                  }
               }
            }

            return best;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void refresh(ServerLevel level, BlockPos pos) {
      if (level != null && pos != null) {
         long chunkKey = chunkKeyFor(pos);
         Map<Long, Set<BlockPos>> byChunk = INDEX.computeIfAbsent(level.dimension(), ignored -> new HashMap<>());
         Set<BlockPos> positions = byChunk.computeIfAbsent(chunkKey, ignored -> new HashSet<>());
         BlockPos immutable = pos.immutable();
         if (isTarget(level.getBlockState(immutable))) {
            positions.add(immutable);
         } else {
            positions.remove(immutable);
         }

         if (positions.isEmpty()) {
            byChunk.remove(chunkKey);
         }
      }
   }

   public static void remove(ServerLevel level, BlockPos pos) {
      if (level != null && pos != null) {
         Map<Long, Set<BlockPos>> byChunk = INDEX.get(level.dimension());
         if (byChunk != null) {
            long chunkKey = chunkKeyFor(pos);
            Set<BlockPos> positions = byChunk.get(chunkKey);
            if (positions != null) {
               positions.remove(pos.immutable());
               if (positions.isEmpty()) {
                  byChunk.remove(chunkKey);
               }
            }
         }
      }
   }

   private static void ensureChunkScanned(ServerLevel level, int chunkX, int chunkZ) {
      ResourceKey<Level> dimension = level.dimension();
      long chunkKey = ChunkPos.asLong(chunkX, chunkZ);
      Set<Long> scanned = SCANNED_CHUNKS.computeIfAbsent(dimension, ignored -> new HashSet<>());
      if (!scanned.contains(chunkKey)) {
         LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
         if (chunk != null) {
            scanned.add(chunkKey);
            scanChunk(level, chunk);
         }
      }
   }

   private static void scanChunk(ServerLevel level, LevelChunk chunk) {
      Map<Long, Set<BlockPos>> byChunk = INDEX.computeIfAbsent(level.dimension(), ignored -> new HashMap<>());
      ChunkPos chunkPos = chunk.getPos();
      long chunkKey = chunkPos.toLong();
      Set<BlockPos> positions = new HashSet<>();
      int minX = chunkPos.getMinBlockX();
      int maxX = chunkPos.getMaxBlockX();
      int minZ = chunkPos.getMinBlockZ();
      int maxZ = chunkPos.getMaxBlockZ();
      MutableBlockPos mutable = new MutableBlockPos();

      for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
         for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
               mutable.set(x, y, z);
               if (isTarget(level.getBlockState(mutable))) {
                  positions.add(mutable.immutable());
               }
            }
         }
      }

      if (positions.isEmpty()) {
         byChunk.remove(chunkKey);
      } else {
         byChunk.put(chunkKey, positions);
      }
   }

   private static long chunkKeyFor(BlockPos pos) {
      return ChunkPos.asLong(Math.floorDiv(pos.getX(), 16), Math.floorDiv(pos.getZ(), 16));
   }

   @SubscribeEvent
   public static void onBlockPlaced(EntityPlaceEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         refresh(level, event.getPos());
      }
   }

   @SubscribeEvent
   public static void onBlockBroken(BreakEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         remove(level, event.getPos());
      }
   }

   @SubscribeEvent
   public static void onChunkUnloaded(Unload event) {
      if (event.getLevel() instanceof ServerLevel level) {
         long var6 = event.getChunk().getPos().toLong();
         Map<Long, Set<BlockPos>> byChunk = INDEX.get(level.dimension());
         if (byChunk != null) {
            byChunk.remove(var6);
         }

         Set<Long> scanned = SCANNED_CHUNKS.get(level.dimension());
         if (scanned != null) {
            scanned.remove(var6);
         }
      }
   }
}
