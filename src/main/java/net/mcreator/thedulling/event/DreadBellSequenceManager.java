package net.mcreator.thedulling.event;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DreadBellSequenceManager {
   private static final int TOP_Y = 280;
   private static final int MAX_RADIUS = 16;
   private static final int CONE_DEPTH = 40;
   private static final int TOTAL_BUILD_TICKS = 600;
   private static final int ANCHORITE_SPAWN_TICK = 300;
   private static final int PILLAR_MIN_HEIGHT = 14;
   private static final int PILLAR_MAX_HEIGHT = 18;
   private static final double PILLAR_RING_RADIUS = 14.75;
   private static final List<DreadBellSequenceManager.ActiveBuild> ACTIVE_BUILDS = new ArrayList<>();

   private DreadBellSequenceManager() {
   }

   public static void start(ServerLevel level, BlockPos origin) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         int centerX = origin.getX();
         int centerZ = origin.getZ();
         List<BlockPos> placements = generatePlacements(centerX, centerZ);
         ACTIVE_BUILDS.add(new DreadBellSequenceManager.ActiveBuild(centerX, centerZ, placements));
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!ACTIVE_BUILDS.isEmpty()) {
            ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
            if (overworld != null) {
               Iterator<DreadBellSequenceManager.ActiveBuild> iterator = ACTIVE_BUILDS.iterator();

               while (iterator.hasNext()) {
                  DreadBellSequenceManager.ActiveBuild build = iterator.next();
                  boolean finished = build.tick(overworld);
                  if (finished) {
                     iterator.remove();
                  }
               }
            }
         }
      }
   }

   private static List<BlockPos> generatePlacements(int centerX, int centerZ) {
      List<BlockPos> placements = new ArrayList<>();
      Set<BlockPos> seen = new HashSet<>();
      generateIslandCone(centerX, centerZ, placements, seen);
      generateRuinPillars(centerX, centerZ, placements, seen);
      BlockPos centerTop = new BlockPos(centerX, 280, centerZ);
      placements.sort(Comparator.<BlockPos>comparingDouble(pos -> orderDistanceSq(centerTop, pos)).thenComparing(pos -> -pos.getY()));
      return placements;
   }

   private static void generateIslandCone(int centerX, int centerZ, List<BlockPos> placements, Set<BlockPos> seen) {
      for (int depth = 0; depth <= 40; depth++) {
         int y = 280 - depth;
         double t = 1.0 - (double)depth / 40.0;
         double rawRadius = 16.0 * Math.pow(Math.max(0.0, t), 0.68);
         int radius;
         if (depth == 40) {
            radius = 0;
         } else {
            radius = Math.max(1, (int)Math.ceil(rawRadius));
         }

         for (int dx = -radius - 1; dx <= radius + 1; dx++) {
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
               double dist = Math.sqrt((double)(dx * dx + dz * dz));
               boolean place;
               if (depth == 0) {
                  place = dist <= 16.0;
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

   private static void generateRuinPillars(int centerX, int centerZ, List<BlockPos> placements, Set<BlockPos> seen) {
      long seed = (long)centerX * 341873128712L ^ (long)centerZ * 132897987541L ^ 56617713169L;
      Random random = new Random(seed);
      double angle = random.nextDouble() * Math.PI * 2.0;

      while (angle < 6.293185307179586) {
         int baseX = centerX + (int)Math.round(Math.cos(angle) * 14.75);
         int baseZ = centerZ + (int)Math.round(Math.sin(angle) * 14.75);
         int baseHeight = 14 + random.nextInt(5);

         for (int ox = 0; ox <= 1; ox++) {
            for (int oz = 0; oz <= 1; oz++) {
               int stripHeight = Math.max(8, baseHeight - random.nextInt(4));

               for (int h = 1; h <= stripHeight; h++) {
                  addPlacement(new BlockPos(baseX + ox, 280 + h, baseZ + oz), placements, seen);
               }
            }
         }

         if (random.nextBoolean()) {
            int ox = random.nextInt(2);
            int oz = random.nextInt(2);
            addPlacement(new BlockPos(baseX + ox, 280 + baseHeight + 1, baseZ + oz), placements, seen);
         }

         double spacingBlocks = 5.0 + random.nextDouble() * 1.5;
         angle += spacingBlocks / 14.75;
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

   private static final class ActiveBuild {
      private final int centerX;
      private final int centerZ;
      private final List<BlockPos> placements;
      private int age;
      private int placementIndex;
      private boolean spawnedAnchorite;

      private ActiveBuild(int centerX, int centerZ, List<BlockPos> placements) {
         this.centerX = centerX;
         this.centerZ = centerZ;
         this.placements = placements;
      }

      private boolean tick(ServerLevel level) {
         this.age++;
         if (!this.spawnedAnchorite && this.age >= 300) {
            this.spawnedAnchorite = true;
            this.spawnAnchorite(level);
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

         return this.placementIndex >= this.placements.size() && this.spawnedAnchorite && this.age >= 600;
      }

      private void spawnAnchorite(ServerLevel level) {
         BlockPos centerBlock = new BlockPos(this.centerX, 280, this.centerZ);
         level.setBlock(centerBlock, ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         Entity entity = ((EntityType)ThedullingModEntities.SEPULCHRE_ANCHORITE.get()).create(level);
         if (entity != null) {
            entity.moveTo((double)this.centerX + 0.5, 281.0, (double)this.centerZ + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(entity);
         }
      }
   }
}
