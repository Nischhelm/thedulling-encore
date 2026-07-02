package net.mcreator.thedulling.base;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.debug.PerfProbe;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BaseLocator {
   private static final double W_BED = 200.0;
   private static final double W_HOUSE = 6.0;
   private static final double W_PLACE = 1.0;
   private static final double W_PRES = 0.002;
   private static final double TAU_TICKS = 5184000.0;
   private static final double MIN_CHUNK_SCORE = 10.0;
   private static final double SMOOTH_SELF_W = 0.6;
   private static final double SMOOTH_NB_W = 0.1;
   private static final double HYST_MIN_IMPROVE = 1.15;
   private static final int OLD_CLUSTER_SAMPLE_RADIUS_CHUNKS = 3;
   private static final int RECOMPUTE_PERIOD_TICKS = 6000;
   private static final Long2LongOpenHashMap NEXT_ALLOWED_TICK = new Long2LongOpenHashMap();

   private BaseLocator() {
   }

   private static long keyOf(UUID id) {
      return id.getMostSignificantBits() ^ id.getLeastSignificantBits();
   }

   public static void recomputeAndStoreBase(ServerLevel lvl, UUID playerId) {
      PerfProbe.begin("BaseLocator.recompute");

      try {
         long now = lvl.getGameTime();
         long k = keyOf(playerId);
         long next = NEXT_ALLOWED_TICK.get(k);
         if (now < next) {
            PerfProbe.count("BaseLocator.throttled", 1L);
         } else {
            NEXT_ALLOWED_TICK.put(k, now + 6000L);
            BaseIndexSavedData data = BaseIndexSavedData.get(lvl);
            Map<Long, BaseIndexSavedData.ChunkStats> map = data.perPlayer.get(playerId);
            if (map != null && !map.isEmpty()) {
               PerfProbe.begin("BaseLocator.decayAndTrim");
               Long2DoubleOpenHashMap rawScore = new Long2DoubleOpenHashMap(Math.max(16, map.size()));
               rawScore.defaultReturnValue(0.0);
               LongArrayList toTrim = new LongArrayList();

               for (Entry<Long, BaseIndexSavedData.ChunkStats> ent : map.entrySet()) {
                  long ck = ent.getKey();
                  BaseIndexSavedData.ChunkStats s = ent.getValue();
                  double base = (double)s.housePlaced * 6.0 + (double)s.placedTotal * 1.0 + (double)s.presenceTicks * 0.002;
                  if (base <= 0.0) {
                     toTrim.add(ck);
                  } else {
                     long dt = Math.max(0L, now - s.lastTouched);
                     if (base < 10.0) {
                        if (dt > 100L) {
                           toTrim.add(ck);
                           continue;
                        }
                     } else {
                        double maxDt = 5184000.0 * Math.log(base / 10.0);
                        if ((double)dt > maxDt) {
                           toTrim.add(ck);
                           continue;
                        }
                     }

                     double sc = decayed(base, dt, 5184000.0);
                     if (sc >= 10.0) {
                        rawScore.put(ck, sc);
                     } else {
                        toTrim.add(ck);
                     }
                  }
               }

               PerfProbe.count("BaseLocator.trimmedEntries", (long)toTrim.size());
               PerfProbe.count("BaseLocator.rawScore.size", (long)rawScore.size());
               PerfProbe.end("BaseLocator.decayAndTrim");
               if (!toTrim.isEmpty()) {
                  for (int i = 0; i < toTrim.size(); i++) {
                     map.remove(toTrim.getLong(i));
                  }

                  data.setDirty();
               }

               if (!rawScore.isEmpty()) {
                  BlockPos bed = data.bedSpawns.get(playerId);
                  if (bed != null) {
                     long bedC = BaseIndexSavedData.chunkKey(bed);
                     rawScore.addTo(bedC, 200.0);
                     PerfProbe.count("BaseLocator.bedMerge", 1L);
                  }

                  PerfProbe.begin("BaseLocator.smooth");
                  Long2DoubleOpenHashMap smoothed = new Long2DoubleOpenHashMap(rawScore.size() * 2);
                  smoothed.defaultReturnValue(0.0);
                  LongIterator it = rawScore.keySet().iterator();

                  while (it.hasNext()) {
                     long key = it.nextLong();
                     ChunkPos cp = longToChunk(key);
                     double s = 0.6 * rawScore.get(key);
                     s += 0.1 * rawScore.get(ChunkPos.asLong(cp.x + 1, cp.z));
                     s += 0.1 * rawScore.get(ChunkPos.asLong(cp.x - 1, cp.z));
                     s += 0.1 * rawScore.get(ChunkPos.asLong(cp.x, cp.z + 1));
                     s += 0.1 * rawScore.get(ChunkPos.asLong(cp.x, cp.z - 1));
                     if (s >= 10.0) {
                        smoothed.put(key, s);
                     }
                  }

                  PerfProbe.count("BaseLocator.smoothed.size", (long)smoothed.size());
                  PerfProbe.end("BaseLocator.smooth");
                  if (!smoothed.isEmpty()) {
                     PerfProbe.begin("BaseLocator.cluster");
                     ObjectArrayList<LongArrayList> clusters = cluster(smoothed.keySet());
                     PerfProbe.count("BaseLocator.cluster.count", (long)clusters.size());
                     PerfProbe.end("BaseLocator.cluster");
                     LongArrayList best = null;
                     double bestTotal = -1.0;
                     ObjectListIterator var48 = clusters.iterator();

                     while (var48.hasNext()) {
                        LongArrayList cl = (LongArrayList)var48.next();
                        double sum = 0.0;

                        for (int i2 = 0; i2 < cl.size(); i2++) {
                           sum += smoothed.get(cl.getLong(i2));
                        }

                        if (sum > bestTotal) {
                           bestTotal = sum;
                           best = cl;
                        }
                     }

                     if (best != null && !(bestTotal <= 0.0)) {
                        BlockPos oldCenter = getBaseCenter(lvl, playerId);
                        if (oldCenter != null) {
                           double oldTotal = approxClusterTotalAround(oldCenter, smoothed);
                           if (oldTotal > 0.0 && bestTotal < oldTotal * 1.15) {
                              putBaseCenter(lvl, playerId, oldCenter);
                              BaseIndexSavedData.get(lvl).setDirty();
                              PerfProbe.count("BaseLocator.hysteresis.keptOld", 1L);
                              return;
                           }
                        }

                        PerfProbe.begin("BaseLocator.centroid");
                        double cx = 0.0;
                        double cz = 0.0;
                        double wsum = 0.0;

                        for (int i3 = 0; i3 < best.size(); i3++) {
                           long k2 = best.getLong(i3);
                           double w = smoothed.get(k2);
                           ChunkPos cp = longToChunk(k2);
                           cx += (double)cp.getMiddleBlockX() * w;
                           cz += (double)cp.getMiddleBlockZ() * w;
                           wsum += w;
                        }

                        if (!(wsum <= 0.0)) {
                           int x = Mth.floor(cx / wsum);
                           int z = Mth.floor(cz / wsum);
                           int y = safeHeight(lvl, x, z);
                           BlockPos baseCenter = new BlockPos(x, y, z);
                           PerfProbe.end("BaseLocator.centroid");
                           putBaseCenter(lvl, playerId, baseCenter);
                           BaseIndexSavedData.get(lvl).setDirty();
                           PerfProbe.count("BaseLocator.newCenter.wsumRounded", (long)((int)Math.round(wsum)));
                        } else {
                           PerfProbe.end("BaseLocator.centroid");
                        }
                     }
                  }
               }
            }
         }
      } finally {
         PerfProbe.end("BaseLocator.recompute");
      }
   }

   public static BlockPos getBaseCenter(ServerLevel lvl, UUID id) {
      BaseIndexSavedData data = BaseIndexSavedData.get(lvl);
      String dim = BaseIndexSavedData.dimKey(lvl);
      Map<UUID, BlockPos> byPlayer = data.baseCentersPerDim.get(dim);
      if (byPlayer != null) {
         BlockPos p = byPlayer.get(id);
         if (p != null) {
            return p;
         }
      }

      return data.baseCenters.get(id);
   }

   public static AABB getBaseAABB(ServerLevel lvl, UUID id, int radius) {
      BlockPos c = getBaseCenter(lvl, id);
      return c == null ? AABB.ofSize(new Vec3(0.0, 0.0, 0.0), 0.0, 0.0, 0.0) : new AABB(c).inflate((double)radius);
   }

   public static boolean isInBase(ServerLevel lvl, UUID id, BlockPos p, int radius) {
      BlockPos c = getBaseCenter(lvl, id);
      return c != null && p.closerThan(c, (double)radius);
   }

   private static void putBaseCenter(ServerLevel lvl, UUID id, BlockPos center) {
      BaseIndexSavedData data = BaseIndexSavedData.get(lvl);
      String dim = BaseIndexSavedData.dimKey(lvl);
      data.baseCentersPerDim.computeIfAbsent(dim, k -> new HashMap<>()).put(id, center);
      if (lvl.getServer().overworld() == lvl) {
         data.baseCenters.put(id, center);
      }
   }

   private static int safeHeight(ServerLevel lvl, int x, int z) {
      return lvl.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
   }

   private static double decayed(double raw, long dt, double tauTicks) {
      if (raw <= 0.0) {
         return 0.0;
      } else {
         return tauTicks <= 0.0 ? raw : raw * Math.exp(-((double)dt) / tauTicks);
      }
   }

   private static ChunkPos longToChunk(long key) {
      return new ChunkPos(ChunkPos.getX(key), ChunkPos.getZ(key));
   }

   private static ObjectArrayList<LongArrayList> cluster(LongSet keys) {
      LongOpenHashSet pool = new LongOpenHashSet(keys);
      LongOpenHashSet seen = new LongOpenHashSet();
      ObjectArrayList<LongArrayList> out = new ObjectArrayList();
      LongIterator it = pool.iterator();

      while (it.hasNext()) {
         long start = it.nextLong();
         if (seen.add(start)) {
            LongArrayFIFOQueue q = new LongArrayFIFOQueue();
            LongArrayList comp = new LongArrayList();
            q.enqueue(start);

            while (!q.isEmpty()) {
               long cur = q.dequeueLong();
               comp.add(cur);
               ChunkPos c = longToChunk(cur);
               long n1 = ChunkPos.asLong(c.x + 1, c.z);
               long n2 = ChunkPos.asLong(c.x - 1, c.z);
               long n3 = ChunkPos.asLong(c.x, c.z + 1);
               long n4 = ChunkPos.asLong(c.x, c.z - 1);
               if (pool.contains(n1) && seen.add(n1)) {
                  q.enqueue(n1);
               }

               if (pool.contains(n2) && seen.add(n2)) {
                  q.enqueue(n2);
               }

               if (pool.contains(n3) && seen.add(n3)) {
                  q.enqueue(n3);
               }

               if (pool.contains(n4) && seen.add(n4)) {
                  q.enqueue(n4);
               }
            }

            out.add(comp);
         }
      }

      return out;
   }

   private static double approxClusterTotalAround(BlockPos center, Long2DoubleOpenHashMap smoothed) {
      int cx = center.getX() >> 4;
      int cz = center.getZ() >> 4;
      int r = 3;
      double sum = 0.0;

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            sum += smoothed.get(ChunkPos.asLong(cx + dx, cz + dz));
         }
      }

      return sum;
   }

   static {
      NEXT_ALLOWED_TICK.defaultReturnValue(0L);
   }
}
