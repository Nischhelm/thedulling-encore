package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class TerracubeStructures {
   private static final int JOB_TOTAL_TICKS = 120;
   private static final int MAX_PLACES_PER_TICK_CAP = 500;
   private static final boolean AVOID_ENTITY_HITBOXES = true;
   private static final List<TerracubeStructures.BuildJob> JOBS = new ArrayList<>();
   private static final float TIER0_SIZE_SCALE = 0.12F;
   private static final float TIER5_SIZE_SCALE = 1.0F;
   private static final float TIER6_SIZE_SCALE = 1.25F;

   private TerracubeStructures() {
   }

   private static float getStructureSizeScale(int tier) {
      if (tier <= 0) {
         return 0.12F;
      } else if (tier >= 6) {
         return 1.25F;
      } else {
         return tier >= 5 ? 1.0F : 0.12F + 0.88F * ((float)tier / 5.0F);
      }
   }

   private static int scaledRandomInclusive(RandomSource random, int minInclusive, int maxInclusive, float scale, int absoluteMin) {
      int scaledMin = Math.max(absoluteMin, Math.round((float)minInclusive * scale));
      int scaledMax = Math.max(scaledMin, Math.round((float)maxInclusive * scale));
      return scaledMin + random.nextInt(scaledMax - scaledMin + 1);
   }

   private static int scaledValue(int value, float scale, int absoluteMin) {
      return Math.max(absoluteMin, Math.round((float)value * scale));
   }

   public static void buildRandomStructures(ServerLevel level, BlockPos origin, int radius, int structureCount, int paletteMode) {
      RandomSource random = level.getRandom();
      DullingWorldData data = DullingWorldData.get(level);
      int infectionTier = data.getInfectionTier(level);
      float sizeScale = getStructureSizeScale(infectionTier);
      ArrayList<TerracubeStructures.Placement> placements = new ArrayList<>();
      if (paletteMode == 2) {
         queueDullsoilCavernsAndTheolith(level, origin, radius, structureCount, random, placements, sizeScale);
      } else {
         boolean darkslate = paletteMode == 1;
         int loops = darkslate ? structureCount * 2 : structureCount;

         for (int i = 0; i < loops; i++) {
            BlockPos base = null;

            for (int attempts = 0; attempts < 20 && base == null; attempts++) {
               int dx = random.nextInt(radius * 2 + 1) - radius;
               int dy = random.nextInt(radius * 2 + 1) - radius;
               int dz = random.nextInt(radius * 2 + 1) - radius;
               BlockPos candidate = origin.offset(dx, dy, dz);
               if (!(candidate.distSqr(origin) > (double)(radius * radius))) {
                  base = findAnchorAboveSolid(level, candidate, 8);
               }
            }

            if (base != null) {
               int shapeType;
               if (darkslate) {
                  int roll = random.nextInt(6);
                  if (roll <= 1) {
                     shapeType = 4;
                  } else {
                     shapeType = random.nextInt(4);
                  }
               } else {
                  shapeType = random.nextInt(5);
               }

               switch (shapeType) {
                  case 0:
                     queueColumn(level, base, random, placements, paletteMode, sizeScale);
                     break;
                  case 1:
                     queueCube(level, base, random, placements, paletteMode, sizeScale);
                     break;
                  case 2:
                     queuePlate(level, base, random, placements, paletteMode, sizeScale);
                     break;
                  case 3:
                     queuePyramid(level, base, random, placements, paletteMode, sizeScale);
                     break;
                  case 4:
                     queueBrickPillars(level, base, random, placements, paletteMode, sizeScale);
               }
            }
         }
      }

      if (!placements.isEmpty()) {
         int total = placements.size();
         int perTick = Math.max(1, (int)Math.ceil((double)total / 120.0));
         perTick = Math.min(perTick, 500);
         synchronized (JOBS) {
            JOBS.add(new TerracubeStructures.BuildJob(level, placements, perTick));
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         synchronized (JOBS) {
            if (!JOBS.isEmpty()) {
               Iterator<TerracubeStructures.BuildJob> it = JOBS.iterator();

               while (it.hasNext()) {
                  TerracubeStructures.BuildJob job = it.next();
                  if (job.level != null && job.level.getServer() != null) {
                     int placedThisTick = 0;

                     while (placedThisTick < job.blocksPerTick && job.index < job.placements.size()) {
                        TerracubeStructures.Placement p = job.placements.get(job.index++);
                        placedThisTick++;
                        if (job.level.isLoaded(p.pos) && !intersectsAnyEntity(job.level, p.pos)) {
                           if (p.action == TerracubeStructures.Placement.Action.PLACE_DULLSTONE) {
                              TerracubeCorruption.placeDullstone(job.level, p.pos);
                           } else if (p.action == TerracubeStructures.Placement.Action.CARVE_AIR) {
                              tryCarveAir(job.level, p.pos);
                           } else {
                              tryPlaceDirect(job.level, p.pos, p.blockToPlace);
                           }
                        }
                     }

                     if (job.index >= job.placements.size()) {
                        it.remove();
                     }
                  } else {
                     it.remove();
                  }
               }
            }
         }
      }
   }

   private static boolean intersectsAnyEntity(ServerLevel level, BlockPos pos) {
      AABB box = new AABB(pos);
      return !level.getEntitiesOfClass(Entity.class, box, e -> e.isAlive()).isEmpty();
   }

   public static BlockPos findAnchorAboveSolid(ServerLevel level, BlockPos start, int maxDrop) {
      BlockPos pos = start;
      int minY = level.getMinBuildHeight() + 1;
      int maxY = level.getMaxBuildHeight() - 1;
      if (start.getY() > maxY) {
         pos = new BlockPos(start.getX(), maxY, start.getZ());
      }

      if (pos.getY() < minY) {
         pos = new BlockPos(pos.getX(), minY, pos.getZ());
      }

      for (int i = 0; i < maxDrop; i++) {
         BlockPos below = pos.below();
         if (below.getY() < minY) {
            break;
         }

         BlockState belowState = level.getBlockState(below);
         VoxelShape shape = belowState.getCollisionShape(level, below);
         if (!shape.isEmpty()) {
            return pos;
         }

         pos = below;
      }

      return null;
   }

   private static void queuePaletteSolid(BlockPos pos, List<TerracubeStructures.Placement> out, int paletteMode) {
      if (paletteMode == 1) {
         out.add(TerracubeStructures.Placement.direct(pos, (Block)ThedullingModBlocks.DARKSLATE.get()));
      } else if (paletteMode == 3) {
         out.add(TerracubeStructures.Placement.direct(pos, (Block)ThedullingModBlocks.MARINESTONE.get()));
      } else {
         out.add(TerracubeStructures.Placement.dullstone(pos));
      }
   }

   private static void queueColumn(
      ServerLevel level, BlockPos base, RandomSource random, List<TerracubeStructures.Placement> out, int paletteMode, float sizeScale
   ) {
      boolean darkslate = paletteMode == 1;
      int height = darkslate ? scaledRandomInclusive(random, 2, 5, sizeScale, 1) : scaledRandomInclusive(random, 3, 8, sizeScale, 1);

      for (int dy = 0; dy < height; dy++) {
         queuePaletteSolid(base.above(dy), out, paletteMode);
      }
   }

   private static void queueCube(
      ServerLevel level, BlockPos base, RandomSource random, List<TerracubeStructures.Placement> out, int paletteMode, float sizeScale
   ) {
      boolean darkslate = paletteMode == 1;
      int half = darkslate ? scaledRandomInclusive(random, 1, 2, sizeScale, 1) : scaledRandomInclusive(random, 1, 4, sizeScale, 1);

      for (int dx = -half; dx <= half; dx++) {
         for (int dy = 0; dy <= half * 2; dy++) {
            for (int dz = -half; dz <= half; dz++) {
               queuePaletteSolid(base.offset(dx, dy, dz), out, paletteMode);
            }
         }
      }
   }

   private static void queuePlate(
      ServerLevel level, BlockPos base, RandomSource random, List<TerracubeStructures.Placement> out, int paletteMode, float sizeScale
   ) {
      boolean darkslate = paletteMode == 1;
      int radius = darkslate ? scaledRandomInclusive(random, 2, 4, sizeScale, 1) : scaledRandomInclusive(random, 3, 8, sizeScale, 1);

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dz * dz <= radius * radius) {
               queuePaletteSolid(base.offset(dx, 0, dz), out, paletteMode);
            }
         }
      }
   }

   private static void queuePyramid(
      ServerLevel level, BlockPos base, RandomSource random, List<TerracubeStructures.Placement> out, int paletteMode, float sizeScale
   ) {
      boolean darkslate = paletteMode == 1;
      int baseRadius = darkslate ? scaledRandomInclusive(random, 3, 6, sizeScale, 1) : scaledRandomInclusive(random, 5, 10, sizeScale, 1);

      for (int layer = 0; layer <= baseRadius / 2; layer++) {
         int radius = baseRadius - layer;

         for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
               if (dx * dx + dz * dz <= radius * radius) {
                  queuePaletteSolid(base.offset(dx, layer, dz), out, paletteMode);
               }
            }
         }
      }
   }

   private static void queueBrickPillars(
      ServerLevel level, BlockPos center, RandomSource random, List<TerracubeStructures.Placement> out, int paletteMode, float sizeScale
   ) {
      boolean inEnd = level.dimension().equals(Level.END);
      boolean darkslate = paletteMode == 1;
      boolean aquatic = paletteMode == 3;
      int pillarCount;
      int spread;
      if (darkslate && !inEnd) {
         pillarCount = scaledRandomInclusive(random, 2, 5, sizeScale, 1);
         spread = scaledValue(12, sizeScale, 1);
      } else {
         pillarCount = scaledRandomInclusive(random, 1, 3, sizeScale, 1);
         spread = scaledValue(10, sizeScale, 1);
      }

      Block bricksBlock;
      Block accentBlock;
      if (inEnd) {
         bricksBlock = (Block)ThedullingModBlocks.ENDULLSTONE_BRICKS.get();
         accentBlock = (Block)ThedullingModBlocks.WATCHFUL_ENDULLSTONE_BRICKS.get();
      } else if (darkslate) {
         bricksBlock = (Block)ThedullingModBlocks.DARKSLATE_BRICKS.get();
         accentBlock = (Block)ThedullingModBlocks.DARKSLATE_TILES.get();
      } else if (aquatic) {
         bricksBlock = (Block)ThedullingModBlocks.MARINESTONE_BRICKS.get();
         accentBlock = (Block)ThedullingModBlocks.MARINESTONE.get();
      } else {
         bricksBlock = (Block)ThedullingModBlocks.DULLSTONE_BRICKS.get();
         accentBlock = (Block)ThedullingModBlocks.CRACKED_DULLSTONE_BRICKS.get();
      }

      int minY = level.getMinBuildHeight();
      int maxY = level.getMaxBuildHeight() - 1;

      for (int i = 0; i < pillarCount; i++) {
         int offX = random.nextInt(spread * 2 + 1) - spread;
         int offZ = random.nextInt(spread * 2 + 1) - spread;
         BlockPos candidate = center.offset(offX, 0, offZ);
         BlockPos anchor = findAnchorAboveSolid(level, candidate, 16);
         if (anchor != null && anchor.getY() >= minY && anchor.getY() <= maxY) {
            int height;
            if (aquatic && !inEnd) {
               height = scaledRandomInclusive(random, 18, 50, sizeScale, 1);
            } else if (darkslate && !inEnd) {
               height = scaledRandomInclusive(random, 8, 20, sizeScale, 1);
            } else {
               height = scaledRandomInclusive(random, 12, 36, sizeScale, 1);
            }

            if (anchor.getY() + height > maxY) {
               height = maxY - anchor.getY();
               if (height <= 0) {
                  continue;
               }
            }

            int width = darkslate && !inEnd ? scaledRandomInclusive(random, 2, 3, sizeScale, 1) : scaledRandomInclusive(random, 2, 4, sizeScale, 1);
            int half = width / 2;
            int totalBlocks = 0;
            int airBlocks = 0;

            for (int dy = 0; dy < height; dy++) {
               for (int dx = -half; dx < width - half; dx++) {
                  for (int dz = -half; dz < width - half; dz++) {
                     BlockPos pos = anchor.offset(dx, dy, dz);
                     if (level.isLoaded(pos)) {
                        totalBlocks++;
                        BlockState s = level.getBlockState(pos);
                        if (s.isAir() || aquatic && !s.getFluidState().isEmpty()) {
                           airBlocks++;
                        }
                     }
                  }
               }
            }

            if (totalBlocks != 0 && airBlocks * 2 >= totalBlocks) {
               for (int dy = 0; dy < height; dy++) {
                  for (int dx = -half; dx < width - half; dx++) {
                     for (int dzx = -half; dzx < width - half; dzx++) {
                        boolean isCorner = (dx == -half || dx == width - half - 1) && (dzx == -half || dzx == width - half - 1);
                        if (!isCorner || !(random.nextFloat() < 0.4F)) {
                           Block blockToPlace;
                           if (aquatic && !inEnd) {
                              if (isCorner && (dy == height - 1 || dy % 6 == 0) && random.nextFloat() < 0.35F) {
                                 blockToPlace = (Block)ThedullingModBlocks.MARINE_LANTERN.get();
                              } else {
                                 blockToPlace = random.nextFloat() < 0.6F
                                    ? (Block)ThedullingModBlocks.MARINESTONE_BRICKS.get()
                                    : (Block)ThedullingModBlocks.MARINESTONE.get();
                              }
                           } else if (darkslate && !inEnd) {
                              blockToPlace = random.nextBoolean() ? bricksBlock : accentBlock;
                           } else {
                              blockToPlace = random.nextFloat() < 0.2F ? accentBlock : bricksBlock;
                           }

                           out.add(TerracubeStructures.Placement.direct(anchor.offset(dx, dy, dzx), blockToPlace));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void tryPlaceDirect(ServerLevel level, BlockPos pos, Block blockToPlace) {
      BlockState existing = level.getBlockState(pos);
      if (!TerracubeUtil.isProtectedInteractable(level, pos, existing)) {
         if (!TerracubeUtil.isThoriumProtected(level, pos)) {
            if (!TerracubeUtil.isCorruptionImmune(existing)) {
               boolean isFluid = !existing.getFluidState().isEmpty();
               if (existing.isAir() || isFluid || existing.getDestroySpeed(level, pos) != -1.0F) {
                  BlockState toPlace = blockToPlace.defaultBlockState();
                  if (existing.hasProperty(BlockStateProperties.WATERLOGGED) && toPlace.hasProperty(BlockStateProperties.WATERLOGGED)) {
                     toPlace = (BlockState)toPlace.setValue(BlockStateProperties.WATERLOGGED, (Boolean)existing.getValue(BlockStateProperties.WATERLOGGED));
                  }

                  level.setBlock(pos, toPlace, 3);
               }
            }
         }
      }
   }

   private static void tryCarveAir(ServerLevel level, BlockPos pos) {
      BlockState existing = level.getBlockState(pos);
      if (!TerracubeUtil.isProtectedInteractable(level, pos, existing)) {
         if (!TerracubeUtil.isThoriumProtected(level, pos)) {
            if (!TerracubeUtil.isCorruptionImmune(existing)) {
               if (existing.isAir() || existing.getDestroySpeed(level, pos) != -1.0F) {
                  if (!existing.isAir()) {
                     level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                  }
               }
            }
         }
      }
   }

   private static void queueDullsoilCavernsAndTheolith(
      ServerLevel level, BlockPos origin, int radius, int structureCount, RandomSource random, List<TerracubeStructures.Placement> out, float sizeScale
   ) {
      long r2 = (long)radius * (long)radius;
      HashSet<Long> plannedAir = new HashSet<>();
      ArrayList<BlockPos> caveNodes = new ArrayList<>();
      int cavernFeatures = Math.max(8, structureCount * 4);
      BlockPos seed = randomPointInSphere(origin, radius, random);
      if (seed != null) {
         int seedRadius = scaledRandomInclusive(random, 2, 5, sizeScale, 1);
         queueCarveSphere(level, origin, r2, seed, seedRadius, out, plannedAir);
         caveNodes.add(seed);
      }

      for (int i = 1; i < cavernFeatures && !caveNodes.isEmpty(); i++) {
         BlockPos start = caveNodes.get(random.nextInt(caveNodes.size()));
         boolean tunnel = random.nextBoolean();
         int dir = random.nextInt(6);
         int dx = dir == 0 ? 1 : (dir == 1 ? -1 : 0);
         int dy = dir == 2 ? 1 : (dir == 3 ? -1 : 0);
         int dz = dir == 4 ? 1 : (dir == 5 ? -1 : 0);
         if (tunnel) {
            int length = scaledRandomInclusive(random, 8, 20, sizeScale, 1);
            int carveR = scaledRandomInclusive(random, 1, 2, sizeScale, 1);
            BlockPos end = queueConnectedPath(level, origin, r2, start, dx, dy, dz, length, carveR, out, plannedAir);
            caveNodes.add(end);
         } else {
            int connectorLength = scaledRandomInclusive(random, 3, 8, sizeScale, 1);
            int connectorR = scaledRandomInclusive(random, 1, 2, sizeScale, 1);
            BlockPos chamberCenter = queueConnectedPath(level, origin, r2, start, dx, dy, dz, connectorLength, connectorR, out, plannedAir);
            int chamberR = scaledRandomInclusive(random, 2, 5, sizeScale, 1);
            queueCarveSphere(level, origin, r2, chamberCenter, chamberR, out, plannedAir);
            caveNodes.add(chamberCenter);
         }
      }

      Block theolith = (Block)ThedullingModBlocks.THEOLITH.get();
      int towerCount = Math.max(20, structureCount * 18);

      for (int ix = 0; ix < towerCount && !caveNodes.isEmpty(); ix++) {
         BlockPos sample = caveNodes.get(random.nextInt(caveNodes.size()));
         boolean tryFloorFirst = random.nextBoolean();
         if (tryFloorFirst) {
            if (!tryQueueFloorTower(level, origin, r2, sample, random, theolith, out, plannedAir, sizeScale)) {
               tryQueueCeilingTower(level, origin, r2, sample, random, theolith, out, plannedAir, sizeScale);
            }
         } else if (!tryQueueCeilingTower(level, origin, r2, sample, random, theolith, out, plannedAir, sizeScale)) {
            tryQueueFloorTower(level, origin, r2, sample, random, theolith, out, plannedAir, sizeScale);
         }
      }
   }

   private static BlockPos randomPointInSphere(BlockPos origin, int radius, RandomSource random) {
      for (int attempts = 0; attempts < 16; attempts++) {
         int dx = random.nextInt(radius * 2 + 1) - radius;
         int dy = random.nextInt(radius * 2 + 1) - radius;
         int dz = random.nextInt(radius * 2 + 1) - radius;
         BlockPos p = origin.offset(dx, dy, dz);
         if (p.distSqr(origin) <= (double)((long)radius * (long)radius)) {
            return p;
         }
      }

      return null;
   }

   private static BlockPos queueConnectedPath(
      ServerLevel level,
      BlockPos origin,
      long r2,
      BlockPos start,
      int dx,
      int dy,
      int dz,
      int length,
      int carveR,
      List<TerracubeStructures.Placement> out,
      HashSet<Long> plannedAir
   ) {
      BlockPos p = start;
      BlockPos last = start;
      queueCarveSphere(level, origin, r2, start, carveR, out, plannedAir);

      for (int s = 0; s < length; s++) {
         BlockPos next = p.offset(dx, dy, dz);
         if (next.distSqr(origin) > (double)r2) {
            break;
         }

         queueCarveSphere(level, origin, r2, next, carveR, out, plannedAir);
         last = next;
         p = next;
      }

      return last;
   }

   private static void queueCarveSphere(
      ServerLevel level, BlockPos origin, long r2, BlockPos center, int rad, List<TerracubeStructures.Placement> out, HashSet<Long> plannedAir
   ) {
      int rad2 = rad * rad;

      for (int dx = -rad; dx <= rad; dx++) {
         for (int dy = -rad; dy <= rad; dy++) {
            for (int dz = -rad; dz <= rad; dz++) {
               if (dx * dx + dy * dy + dz * dz <= rad2) {
                  BlockPos p = center.offset(dx, dy, dz);
                  if (!(p.distSqr(origin) > (double)r2)) {
                     long key = p.asLong();
                     if (plannedAir.add(key)) {
                        out.add(TerracubeStructures.Placement.carveAir(p));
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean tryQueueFloorTower(
      ServerLevel level,
      BlockPos origin,
      long r2,
      BlockPos sample,
      RandomSource random,
      Block theolith,
      List<TerracubeStructures.Placement> out,
      HashSet<Long> plannedAir,
      float sizeScale
   ) {
      BlockPos airAboveFloor = findAnchorAboveSolidAfterPlannedCarves(level, sample, 12, plannedAir);
      if (airAboveFloor == null) {
         return false;
      } else {
         BlockPos floor = airAboveFloor.below();
         if (airAboveFloor.distSqr(origin) > (double)r2) {
            return false;
         } else if (!isAirAfterPlannedCarves(level, airAboveFloor, plannedAir)) {
            return false;
         } else if (!isSolidAfterPlannedCarves(level, floor, plannedAir)) {
            return false;
         } else {
            int height = scaledRandomInclusive(random, 4, 16, sizeScale, 1);

            for (int i = 0; i < height; i++) {
               BlockPos p = airAboveFloor.above(i);
               if (p.distSqr(origin) > (double)r2) {
                  return false;
               }

               if (!level.isLoaded(p)) {
                  return false;
               }

               if (!isAirAfterPlannedCarves(level, p, plannedAir)) {
                  return false;
               }
            }

            for (int i = 0; i < height; i++) {
               out.add(TerracubeStructures.Placement.direct(airAboveFloor.above(i), theolith));
            }

            return true;
         }
      }
   }

   private static boolean tryQueueCeilingTower(
      ServerLevel level,
      BlockPos origin,
      long r2,
      BlockPos sample,
      RandomSource random,
      Block theolith,
      List<TerracubeStructures.Placement> out,
      HashSet<Long> plannedAir,
      float sizeScale
   ) {
      BlockPos airBelowCeiling = findAnchorBelowSolidAfterPlannedCarves(level, sample, 12, plannedAir);
      if (airBelowCeiling == null) {
         return false;
      } else {
         BlockPos ceiling = airBelowCeiling.above();
         if (airBelowCeiling.distSqr(origin) > (double)r2) {
            return false;
         } else if (!isAirAfterPlannedCarves(level, airBelowCeiling, plannedAir)) {
            return false;
         } else if (!isSolidAfterPlannedCarves(level, ceiling, plannedAir)) {
            return false;
         } else {
            int height = scaledRandomInclusive(random, 4, 16, sizeScale, 1);

            for (int i = 0; i < height; i++) {
               BlockPos p = airBelowCeiling.below(i);
               if (p.distSqr(origin) > (double)r2) {
                  return false;
               }

               if (!level.isLoaded(p)) {
                  return false;
               }

               if (!isAirAfterPlannedCarves(level, p, plannedAir)) {
                  return false;
               }
            }

            for (int i = 0; i < height; i++) {
               out.add(TerracubeStructures.Placement.direct(airBelowCeiling.below(i), theolith));
            }

            return true;
         }
      }
   }

   private static boolean isAirAfterPlannedCarves(ServerLevel level, BlockPos pos, HashSet<Long> plannedAir) {
      return plannedAir.contains(pos.asLong()) || level.getBlockState(pos).isAir();
   }

   private static boolean isSolidAfterPlannedCarves(ServerLevel level, BlockPos pos, HashSet<Long> plannedAir) {
      return plannedAir.contains(pos.asLong()) ? false : !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
   }

   private static BlockPos findAnchorAboveSolidAfterPlannedCarves(ServerLevel level, BlockPos start, int maxDrop, HashSet<Long> plannedAir) {
      BlockPos pos = start;
      int minY = level.getMinBuildHeight() + 1;
      int maxY = level.getMaxBuildHeight() - 1;
      if (start.getY() > maxY) {
         pos = new BlockPos(start.getX(), maxY, start.getZ());
      }

      if (pos.getY() < minY) {
         pos = new BlockPos(pos.getX(), minY, pos.getZ());
      }

      for (int i = 0; i < maxDrop; i++) {
         BlockPos below = pos.below();
         if (below.getY() < minY) {
            break;
         }

         if (isAirAfterPlannedCarves(level, pos, plannedAir) && isSolidAfterPlannedCarves(level, below, plannedAir)) {
            return pos;
         }

         pos = below;
      }

      return null;
   }

   private static BlockPos findAnchorBelowSolidAfterPlannedCarves(ServerLevel level, BlockPos start, int maxRise, HashSet<Long> plannedAir) {
      BlockPos pos = start;
      int minY = level.getMinBuildHeight() + 1;
      int maxY = level.getMaxBuildHeight() - 2;
      if (start.getY() > maxY) {
         pos = new BlockPos(start.getX(), maxY, start.getZ());
      }

      if (pos.getY() < minY) {
         pos = new BlockPos(pos.getX(), minY, pos.getZ());
      }

      for (int i = 0; i < maxRise; i++) {
         BlockPos above = pos.above();
         if (above.getY() > maxY + 1) {
            break;
         }

         if (isAirAfterPlannedCarves(level, pos, plannedAir) && isSolidAfterPlannedCarves(level, above, plannedAir)) {
            return pos;
         }

         pos = pos.above();
      }

      return null;
   }

   public static BlockPos findAnchorBelowSolid(ServerLevel level, BlockPos start, int maxRise) {
      BlockPos pos = start;
      int minY = level.getMinBuildHeight() + 1;
      int maxY = level.getMaxBuildHeight() - 2;
      if (start.getY() > maxY) {
         pos = new BlockPos(start.getX(), maxY, start.getZ());
      }

      if (pos.getY() < minY) {
         pos = new BlockPos(pos.getX(), minY, pos.getZ());
      }

      for (int i = 0; i < maxRise; i++) {
         BlockPos above = pos.above();
         if (above.getY() > maxY + 1) {
            break;
         }

         BlockState aboveState = level.getBlockState(above);
         VoxelShape shape = aboveState.getCollisionShape(level, above);
         if (!shape.isEmpty()) {
            return pos;
         }

         pos = pos.above();
      }

      return null;
   }

   private static final class BuildJob {
      final ServerLevel level;
      final ArrayList<TerracubeStructures.Placement> placements;
      final int blocksPerTick;
      int index = 0;

      BuildJob(ServerLevel level, ArrayList<TerracubeStructures.Placement> placements, int blocksPerTick) {
         this.level = level;
         this.placements = placements;
         this.blocksPerTick = blocksPerTick;
      }
   }

   private static final class Placement {
      final BlockPos pos;
      final TerracubeStructures.Placement.Action action;
      final Block blockToPlace;

      private Placement(BlockPos pos, TerracubeStructures.Placement.Action action, Block blockToPlace) {
         this.pos = pos;
         this.action = action;
         this.blockToPlace = blockToPlace;
      }

      static TerracubeStructures.Placement dullstone(BlockPos pos) {
         return new TerracubeStructures.Placement(pos, TerracubeStructures.Placement.Action.PLACE_DULLSTONE, null);
      }

      static TerracubeStructures.Placement direct(BlockPos pos, Block blockToPlace) {
         return new TerracubeStructures.Placement(pos, TerracubeStructures.Placement.Action.PLACE_DIRECT, blockToPlace);
      }

      static TerracubeStructures.Placement carveAir(BlockPos pos) {
         return new TerracubeStructures.Placement(pos, TerracubeStructures.Placement.Action.CARVE_AIR, null);
      }

      static enum Action {
         PLACE_DULLSTONE,
         PLACE_DIRECT,
         CARVE_AIR;
      }
   }
}
