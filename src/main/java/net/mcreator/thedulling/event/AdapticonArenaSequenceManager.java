package net.mcreator.thedulling.event;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.mcreator.thedulling.AdapticonBossSequenceManager;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class AdapticonArenaSequenceManager {
   private static final int TOP_Y = 280;
   private static final int MAIN_RADIUS = 16;
   private static final int MAIN_CONE_DEPTH = 40;
   private static final int SATELLITE_RADIUS = 8;
   private static final int SATELLITE_CONE_DEPTH = 20;
   private static final double SATELLITE_DISTANCE = 34.0;
   private static final int TOTAL_BUILD_TICKS = 600;
   private static final int ANCHORITE_SPAWN_TICK = 300;
   private static final int SATELLITE_PILLAR_MIN_HEIGHT = 8;
   private static final int SATELLITE_PILLAR_MAX_HEIGHT = 12;
   private static final List<AdapticonArenaSequenceManager.ActiveBuild> ACTIVE_BUILDS = new ArrayList<>();

   private AdapticonArenaSequenceManager() {
   }

   public static boolean hasActiveBuild() {
      return !ACTIVE_BUILDS.isEmpty();
   }

   public static void start(ServerLevel level, BlockPos centerTop) {
      if (level != null && level.dimension().equals(Level.OVERWORLD) && centerTop != null) {
         ACTIVE_BUILDS.clear();
         int centerX = centerTop.getX();
         int centerZ = centerTop.getZ();
         List<BlockPos> satelliteCenters = new ArrayList<>();
         List<BlockPos> placements = generatePlacements(centerX, 280, centerZ, satelliteCenters);
         ACTIVE_BUILDS.add(new AdapticonArenaSequenceManager.ActiveBuild(centerX, 280, centerZ, placements, satelliteCenters));
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!ACTIVE_BUILDS.isEmpty()) {
            ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
            if (overworld != null) {
               Iterator<AdapticonArenaSequenceManager.ActiveBuild> iterator = ACTIVE_BUILDS.iterator();

               while (iterator.hasNext()) {
                  AdapticonArenaSequenceManager.ActiveBuild build = iterator.next();
                  if (build.tick(overworld)) {
                     iterator.remove();
                  }
               }
            }
         }
      }
   }

   private static List<BlockPos> generatePlacements(int centerX, int topY, int centerZ, List<BlockPos> satelliteCenters) {
      List<BlockPos> placements = new ArrayList<>();
      Set<BlockPos> seen = new HashSet<>();
      generateIslandCone(centerX, topY, centerZ, 16, 40, placements, seen);
      long seed = (long)centerX * 341873128712L ^ (long)centerZ * 132897987541L ^ 745721151675L;
      Random random = new Random(seed);
      double baseAngle = random.nextDouble() * Math.PI * 2.0;

      for (int i = 0; i < 3; i++) {
         double angle = baseAngle + (double)i * (Math.PI * 2.0 / 3.0);
         int sx = centerX + (int)Math.round(Math.cos(angle) * 34.0);
         int sz = centerZ + (int)Math.round(Math.sin(angle) * 34.0);
         BlockPos satelliteCenter = new BlockPos(sx, topY, sz);
         satelliteCenters.add(satelliteCenter);
         generateIslandCone(sx, topY, sz, 8, 20, placements, seen);
         generateSatelliteEdgePillars(sx, topY, sz, placements, seen, random);
         generateFragmentedBridge(centerX, topY, centerZ, sx, sz, placements, seen);
      }

      BlockPos centerTop = new BlockPos(centerX, topY, centerZ);
      placements.sort(Comparator.<BlockPos>comparingDouble(pos -> orderDistanceSq(centerTop, pos)).thenComparing(pos -> -pos.getY()));
      return placements;
   }

   private static void generateIslandCone(int centerX, int topY, int centerZ, int maxRadius, int coneDepth, List<BlockPos> placements, Set<BlockPos> seen) {
      for (int depth = 0; depth <= coneDepth; depth++) {
         int y = topY - depth;
         double t = 1.0 - (double)depth / (double)coneDepth;
         double rawRadius = (double)maxRadius * Math.pow(Math.max(0.0, t), 0.68);
         int radius;
         if (depth == coneDepth) {
            radius = 0;
         } else {
            radius = Math.max(1, (int)Math.ceil(rawRadius));
         }

         for (int dx = -radius - 1; dx <= radius + 1; dx++) {
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
               double dist = Math.sqrt((double)(dx * dx + dz * dz));
               boolean place;
               if (depth == 0) {
                  place = dist <= (double)maxRadius;
               } else if (radius <= 0) {
                  place = dx == 0 && dz == 0;
               } else {
                  double noise = edgeNoise(centerX + dx, y, centerZ + dz);
                  double edgeRadius = rawRadius + noise;
                  place = dist <= rawRadius - 1.0 || dist <= edgeRadius;
               }

               if (place) {
                  addPlacement(new BlockPos(centerX + dx, y, centerZ + dz), placements, seen);
               }
            }
         }
      }
   }

   private static void generateSatelliteEdgePillars(int centerX, int topY, int centerZ, List<BlockPos> placements, Set<BlockPos> seen, Random random) {
      double angle = random.nextDouble() * Math.PI * 2.0;

      while (angle < 6.293185307179586) {
         int baseX = centerX + (int)Math.round(Math.cos(angle) * 8.35);
         int baseZ = centerZ + (int)Math.round(Math.sin(angle) * 8.35);
         int height = 8 + random.nextInt(5);

         for (int h = 1; h <= height; h++) {
            addPlacement(new BlockPos(baseX, topY + h, baseZ), placements, seen);
         }

         if (random.nextBoolean()) {
            addPlacement(new BlockPos(baseX, topY + height + 1, baseZ), placements, seen);
         }

         double spacingBlocks = 3.0 + random.nextDouble() * 1.0;
         angle += spacingBlocks / 8.0;
      }
   }

   private static void generateFragmentedBridge(
      int centerX, int topY, int centerZ, int satelliteX, int satelliteZ, List<BlockPos> placements, Set<BlockPos> seen
   ) {
      double vx = (double)(satelliteX - centerX);
      double vz = (double)(satelliteZ - centerZ);
      double len = Math.sqrt(vx * vx + vz * vz);
      if (!(len < 0.001)) {
         double nx = vx / len;
         double nz = vz / len;
         double px = -nz;
         double pz = nx;
         double start = 17.5;
         double end = len - 8.0 - 1.5;

         for (double d = start; d <= end; d++) {
            int step = (int)Math.round(d);
            long hash = bridgeHash(centerX, centerZ, satelliteX, satelliteZ, step);
            if (Math.floorMod(hash, 6) != 0) {
               int halfWidth = Math.floorMod(hash, 5) == 0 ? 1 : 0;

               for (int w = -halfWidth; w <= halfWidth; w++) {
                  int x = (int)Math.round((double)centerX + nx * d + px * (double)w);
                  int z = (int)Math.round((double)centerZ + nz * d + pz * (double)w);
                  int y = topY;
                  if (Math.floorMod(hash + (long)w * 31L, 11) == 0) {
                     y = topY - 1;
                  }

                  addPlacement(new BlockPos(x, y, z), placements, seen);
               }
            }
         }
      }
   }

   private static void addPlacement(BlockPos pos, List<BlockPos> placements, Set<BlockPos> seen) {
      if (seen.add(pos)) {
         placements.add(pos);
      }
   }

   private static double orderDistanceSq(BlockPos centerTop, BlockPos pos) {
      double dx = (double)(pos.getX() - centerTop.getX());
      double dy = (double)(pos.getY() - centerTop.getY());
      double dz = (double)(pos.getZ() - centerTop.getZ());
      return dx * dx + dz * dz + dy * dy * 0.35;
   }

   private static double edgeNoise(int x, int y, int z) {
      long n = (long)x * 73428767L ^ (long)y * 912931L ^ (long)z * 42317861L;
      n = n << 13 ^ n;
      long hashed = n * (n * n * 15731L + 789221L) + 1376312589L & 2147483647L;
      double normalized = (double)hashed / 2.147483647E9;
      return -0.35 + normalized * 0.95;
   }

   private static long bridgeHash(int centerX, int centerZ, int satelliteX, int satelliteZ, int step) {
      long n = 1469598103934665603L;
      n ^= (long)centerX;
      n *= 1099511628211L;
      n ^= (long)centerZ;
      n *= 1099511628211L;
      n ^= (long)satelliteX;
      n *= 1099511628211L;
      n ^= (long)satelliteZ;
      n *= 1099511628211L;
      n ^= (long)step;
      return n * 1099511628211L;
   }

   public static void clearActiveBuilds() {
      ACTIVE_BUILDS.clear();
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      clearActiveBuilds();
   }

   private static final class ActiveBuild {
      private final int centerX;
      private final int topY;
      private final int centerZ;
      private final List<BlockPos> placements;
      private final List<BlockPos> satelliteCenters;
      private int age;
      private int placementIndex;
      private boolean spawnedAnchorites;
      private boolean finishedCallbackSent;

      private ActiveBuild(int centerX, int topY, int centerZ, List<BlockPos> placements, List<BlockPos> satelliteCenters) {
         this.centerX = centerX;
         this.topY = topY;
         this.centerZ = centerZ;
         this.placements = placements;
         this.satelliteCenters = satelliteCenters;
      }

      private boolean tick(ServerLevel level) {
         this.age++;
         if (!this.spawnedAnchorites && this.age >= 300) {
            this.spawnedAnchorites = true;
            this.spawnSatelliteAnchorites(level);
         }

         int remainingBlocks = this.placements.size() - this.placementIndex;
         if (remainingBlocks > 0) {
            int remainingTicks = Math.max(1, 600 - this.age + 1);
            int blocksThisTick = Math.max(1, (remainingBlocks + remainingTicks - 1) / remainingTicks);

            for (int i = 0; i < blocksThisTick && this.placementIndex < this.placements.size(); i++) {
               BlockPos pos = this.placements.get(this.placementIndex++);
               level.setBlock(pos, ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
            }
         }

         if (this.placementIndex >= this.placements.size() && this.spawnedAnchorites && this.age >= 600) {
            if (!this.finishedCallbackSent) {
               this.finishedCallbackSent = true;
               this.placeBeaconAndFinish(level);
            }

            return true;
         } else {
            return false;
         }
      }

      private void spawnSatelliteAnchorites(ServerLevel level) {
         for (BlockPos center : this.satelliteCenters) {
            level.setBlock(center, ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
            Entity entity = ((EntityType)ThedullingModEntities.SEPULCHRE_ANCHORITE.get()).create(level);
            if (entity != null) {
               entity.moveTo((double)center.getX() + 0.5, (double)center.getY() + 1.0, (double)center.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
               level.addFreshEntity(entity);
            }
         }
      }

      private void placeBeaconAndFinish(ServerLevel level) {
         BlockPos centerFloor = new BlockPos(this.centerX, this.topY, this.centerZ);
         BlockPos beaconPos = new BlockPos(this.centerX, this.topY + 1, this.centerZ);
         level.setBlock(centerFloor, ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         AdapticonBossSequenceManager.onAdapticonArenaFinished(level, beaconPos);
      }
   }
}
