package net.mcreator.thedulling.world.feature;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

public class ShatteredCragWallFeature extends Feature<NoneFeatureConfiguration> {
   private static final ResourceKey<Biome> SHATTERED_CRAGS = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("thedulling", "shattered_crags"));
   private static final int CELL_SIZE = 88;
   private static final int CELL_MARGIN = 14;
   private static final int CELL_SEARCH_RADIUS = 2;
   private static final int MIN_BASE_HEIGHT = 18;
   private static final int MAX_BASE_HEIGHT = 42;
   private static final double MIN_HALF_THICKNESS = 0.85;
   private static final double MAX_HALF_THICKNESS = 2.35;
   private static final int SEGMENT_SAMPLES = 20;

   public ShatteredCragWallFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      BlockPos origin = context.origin();
      long seed = level.getSeed();
      int chunkX = SectionPos.blockToSectionCoord(origin.getX());
      int chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
      int chunkMinX = SectionPos.sectionToBlockCoord(chunkX);
      int chunkMinZ = SectionPos.sectionToBlockCoord(chunkZ);
      int chunkMaxX = chunkMinX + 15;
      int chunkMaxZ = chunkMinZ + 15;
      List<ShatteredCragWallFeature.WallSegment> segments = this.buildRelevantSegments(seed, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ);
      if (segments.isEmpty()) {
         return false;
      } else {
         boolean placedAny = false;

         for (int x = chunkMinX; x <= chunkMaxX; x++) {
            for (int z = chunkMinZ; z <= chunkMaxZ; z++) {
               int surfaceY = this.surfaceY(level, x, z);
               if (surfaceY > level.getMinBuildHeight() + 1 && this.isShatteredCrags(level, x, surfaceY, z)) {
                  ShatteredCragWallFeature.ColumnHit hit = this.evaluateColumn(x, z, segments);
                  if (hit != null) {
                     placedAny |= this.placeWallColumn(level, x, surfaceY, z, hit);
                     this.decorateBaseSnow(level, x, surfaceY, z, hit, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ);
                  }
               }
            }
         }

         return placedAny;
      }
   }

   private List<ShatteredCragWallFeature.WallSegment> buildRelevantSegments(long seed, int chunkMinX, int chunkMaxX, int chunkMinZ, int chunkMaxZ) {
      List<ShatteredCragWallFeature.WallSegment> out = new ArrayList<>();
      int centerX = chunkMinX + chunkMaxX >> 1;
      int centerZ = chunkMinZ + chunkMaxZ >> 1;
      int cellX = Math.floorDiv(centerX, 88);
      int cellZ = Math.floorDiv(centerZ, 88);
      double inflate = 48.0;

      for (int cx = cellX - 2; cx <= cellX + 2; cx++) {
         for (int cz = cellZ - 2; cz <= cellZ + 2; cz++) {
            ShatteredCragWallFeature.Node a = this.getNode(seed, cx, cz);
            if (this.edgeChance(seed, cx, cz, cx + 1, cz, 659918L, 0.78)) {
               ShatteredCragWallFeature.Node b = this.getNode(seed, cx + 1, cz);
               ShatteredCragWallFeature.WallSegment s = this.buildSegment(seed, a, b, false);
               if (s != null && s.intersectsChunk(chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, inflate)) {
                  out.add(s);
               }
            }

            if (this.edgeChance(seed, cx, cz, cx, cz + 1, 729823L, 0.78)) {
               ShatteredCragWallFeature.Node b = this.getNode(seed, cx, cz + 1);
               ShatteredCragWallFeature.WallSegment s = this.buildSegment(seed, a, b, false);
               if (s != null && s.intersectsChunk(chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, inflate)) {
                  out.add(s);
               }
            }

            if (this.edgeChance(seed, cx, cz, cx + 1, cz + 1, 799727L, 0.24)) {
               ShatteredCragWallFeature.Node b = this.getNode(seed, cx + 1, cz + 1);
               ShatteredCragWallFeature.WallSegment s = this.buildSegment(seed, a, b, true);
               if (s != null && s.intersectsChunk(chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, inflate)) {
                  out.add(s);
               }
            }
         }
      }

      return out;
   }

   private ShatteredCragWallFeature.ColumnHit evaluateColumn(int x, int z, List<ShatteredCragWallFeature.WallSegment> segments) {
      double px = (double)x + 0.5;
      double pz = (double)z + 0.5;
      ShatteredCragWallFeature.ColumnHit best = null;
      double bestScore = -1.0;

      for (ShatteredCragWallFeature.WallSegment seg : segments) {
         if (seg.nearChunkColumn(px, pz, 12.0)) {
            ShatteredCragWallFeature.NearestSample nearest = this.nearestPointOnSegment(seg, px, pz);
            if (nearest != null) {
               double thicknessNoise = 0.75 + 0.5 * this.coordNoise(x, z, 91L ^ seg.seedSalt);
               double halfThickness = seg.baseHalfThickness * thicknessNoise;
               if (!(nearest.distance > halfThickness)) {
                  double widthFactor = 1.0 - nearest.distance / Math.max(halfThickness, 0.001);
                  widthFactor = Mth.clamp(widthFactor, 0.0, 1.0);
                  double heightNoise = 0.72 + 0.58 * this.coordNoise(x, z, 57L ^ seg.seedSalt);
                  int height = (int)Math.round((double)seg.baseHeight * heightNoise * (0.72 + 0.28 * widthFactor));
                  height += (int)Math.round((this.coordNoise(x, z, 777L ^ seg.seedSalt) - 0.5) * 10.0);
                  height = Math.max(10, height);
                  double score = widthFactor + (double)height * 0.001;
                  if (score > bestScore) {
                     Vec3 tangent = this.cubicBezierDerivative(seg.start, seg.ctrl1, seg.ctrl2, seg.end, nearest.t);
                     if (!(tangent.lengthSqr() < 1.0E-6)) {
                        tangent = new Vec3(tangent.x, 0.0, tangent.z).normalize();
                        Vec3 normal = new Vec3(-tangent.z, 0.0, tangent.x);
                        best = new ShatteredCragWallFeature.ColumnHit(seg.seedSalt, normal, halfThickness, height);
                        bestScore = score;
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   private ShatteredCragWallFeature.NearestSample nearestPointOnSegment(ShatteredCragWallFeature.WallSegment seg, double px, double pz) {
      double bestDistSq = Double.MAX_VALUE;
      double bestT = 0.0;

      for (int i = 0; i <= 20; i++) {
         double t = (double)i / 20.0;
         Vec3 p = this.cubicBezier(seg.start, seg.ctrl1, seg.ctrl2, seg.end, t);
         double dx = p.x - px;
         double dz = p.z - pz;
         double distSq = dx * dx + dz * dz;
         if (distSq < bestDistSq) {
            bestDistSq = distSq;
            bestT = t;
         }
      }

      double refineStart = Math.max(0.0, bestT - 0.05);
      double refineEnd = Math.min(1.0, bestT + 0.05);

      for (int ix = 0; ix <= 6; ix++) {
         double t = Mth.lerp((double)ix / 6.0, refineStart, refineEnd);
         Vec3 p = this.cubicBezier(seg.start, seg.ctrl1, seg.ctrl2, seg.end, t);
         double dx = p.x - px;
         double dz = p.z - pz;
         double distSq = dx * dx + dz * dz;
         if (distSq < bestDistSq) {
            bestDistSq = distSq;
            bestT = t;
         }
      }

      return new ShatteredCragWallFeature.NearestSample(bestT, Math.sqrt(bestDistSq));
   }

   private boolean placeWallColumn(WorldGenLevel level, int centerX, int surfaceY, int centerZ, ShatteredCragWallFeature.ColumnHit hit) {
      boolean placedAny = false;
      int widthSteps = Math.max(1, Mth.ceil(hit.halfThickness + 1.15));
      int embed = 1 + (int)Math.floor(this.coordNoise(centerX, centerZ, 1234L ^ hit.seedSalt) * 2.0);

      for (int i = -widthSteps; i <= widthSteps; i++) {
         double off = (double)i;
         double abs = Math.abs(off);
         double allowed = hit.halfThickness + (this.coordNoise(centerX + i, centerZ - i, 555L ^ hit.seedSalt) - 0.5) * 0.8;
         if (!(abs > allowed)) {
            int x = Mth.floor((double)centerX + hit.normal.x * off);
            int z = Mth.floor((double)centerZ + hit.normal.z * off);
            int yBase = this.surfaceY(level, x, z);
            if (yBase > level.getMinBuildHeight() + 1 && this.isShatteredCrags(level, x, yBase, z)) {
               double widthFactor = 1.0 - abs / Math.max(hit.halfThickness, 0.001);
               widthFactor = Mth.clamp(widthFactor, 0.0, 1.0);
               int colHeight = Math.max(8, (int)Math.round((double)hit.height * (0.62 + 0.38 * widthFactor)));
               colHeight += (int)Math.round((this.coordNoise(x, z, 31337L ^ hit.seedSalt) - 0.5) * 8.0);
               colHeight = Math.max(8, colHeight);
               int total = colHeight + embed;

               for (int dy = -embed; dy < colHeight; dy++) {
                  int y = yBase + dy;
                  BlockPos pos = new BlockPos(x, y, z);
                  BlockState state = this.chooseBandState(dy + embed, total);
                  if (this.canReplaceCrag(level, pos)) {
                     level.setBlock(pos, state, 2);
                     placedAny = true;
                  }
               }
            }
         }
      }

      return placedAny;
   }

   private void decorateBaseSnow(
      WorldGenLevel level,
      int centerX,
      int surfaceY,
      int centerZ,
      ShatteredCragWallFeature.ColumnHit hit,
      int chunkMinX,
      int chunkMaxX,
      int chunkMinZ,
      int chunkMaxZ
   ) {
      for (int side = -1; side <= 1; side += 2) {
         for (int d = 0; d < 2; d++) {
            double dist = hit.halfThickness + 1.0 + (double)d + this.coordNoise(centerX + side * d, centerZ - side * d, 9001L ^ hit.seedSalt);
            int x = Mth.floor((double)centerX + hit.normal.x * dist * (double)side);
            int z = Mth.floor((double)centerZ + hit.normal.z * dist * (double)side);
            if (x >= chunkMinX && x <= chunkMaxX && z >= chunkMinZ && z <= chunkMaxZ) {
               int y = this.surfaceY(level, x, z);
               if (y > level.getMinBuildHeight() + 1 && this.isShatteredCrags(level, x, y, z)) {
                  BlockPos placePos = new BlockPos(x, y + 1, z);
                  BlockPos groundPos = placePos.below();
                  if (level.isEmptyBlock(placePos) && !level.getBlockState(groundPos).isAir()) {
                     double n = this.coordNoise(x, z, 424242L ^ hit.seedSalt);
                     if (n > 0.8) {
                        level.setBlock(placePos, Blocks.POWDER_SNOW.defaultBlockState(), 2);
                     } else if (n > 0.56) {
                        level.setBlock(placePos, Blocks.SNOW_BLOCK.defaultBlockState(), 2);
                     }
                  }
               }
            }
         }
      }
   }

   private ShatteredCragWallFeature.Node getNode(long seed, int cellX, int cellZ) {
      long h = this.mix(seed, (long)cellX, (long)cellZ, 305441741L);
      int baseX = cellX * 88;
      int baseZ = cellZ * 88;
      int jitterRange = 60;
      int jx = (int)Math.floor(this.unsignedUnit(h) * (double)jitterRange);
      int jz = (int)Math.floor(this.unsignedUnit(Long.rotateLeft(h, 17)) * (double)jitterRange);
      int x = baseX + 14 + jx;
      int z = baseZ + 14 + jz;
      return new ShatteredCragWallFeature.Node(cellX, cellZ, (double)x + 0.5, (double)z + 0.5);
   }

   private ShatteredCragWallFeature.WallSegment buildSegment(long seed, ShatteredCragWallFeature.Node a, ShatteredCragWallFeature.Node b, boolean diagonal) {
      Vec3 start = new Vec3(a.x, 0.0, a.z);
      Vec3 end = new Vec3(b.x, 0.0, b.z);
      Vec3 flat = end.subtract(start);
      double span = Math.sqrt(flat.x * flat.x + flat.z * flat.z);
      if (span < 22.0) {
         return null;
      } else {
         Vec3 dir = new Vec3(flat.x, 0.0, flat.z).normalize();
         Vec3 perp = new Vec3(-dir.z, 0.0, dir.x);
         long salt = this.mix(seed, (long)a.cellX * 7349L + (long)b.cellX * 9151L, (long)a.cellZ * 193L + (long)b.cellZ * 1223L, diagonal ? 99L : 33L);
         double curve1 = this.randBetween(salt, 0, -30.0, 30.0);
         double curve2 = this.randBetween(salt, 1, -30.0, 30.0);
         if (diagonal) {
            curve1 *= 1.2;
            curve2 *= 1.2;
         }

         Vec3 ctrl1 = start.add(flat.scale(0.28)).add(perp.scale(curve1));
         Vec3 ctrl2 = start.add(flat.scale(0.72)).add(perp.scale(curve2));
         double baseHalfThickness = 0.85 + this.unsignedUnit(Long.rotateLeft(salt, 11)) * 1.5;
         int baseHeight = 18 + (int)Math.floor(this.unsignedUnit(Long.rotateLeft(salt, 29)) * 25.0);
         if (diagonal) {
            baseHalfThickness += 0.25;
            baseHeight += 4;
         }

         return new ShatteredCragWallFeature.WallSegment(salt, start, ctrl1, ctrl2, end, baseHalfThickness, baseHeight);
      }
   }

   private boolean edgeChance(long seed, int ax, int az, int bx, int bz, long salt, double chance) {
      return this.unsignedUnit(this.mix(seed, (long)ax * 9127L + (long)bx * 1237L, (long)az * 4481L + (long)bz * 811L, salt)) < chance;
   }

   private BlockState chooseBandState(int index, int totalHeight) {
      double t = (double)index / (double)Math.max(1, totalHeight - 1);
      if (t < 0.3333333333333333) {
         return Blocks.PACKED_ICE.defaultBlockState();
      } else {
         return t < 0.6666666666666666 ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.ICE.defaultBlockState();
      }
   }

   private boolean canReplaceCrag(WorldGenLevel level, BlockPos pos) {
      if (level.isOutsideBuildHeight(pos)) {
         return false;
      } else {
         BlockState existing = level.getBlockState(pos);
         return existing.is(Blocks.BEDROCK) ? false : existing.getFluidState().isEmpty();
      }
   }

   private int surfaceY(WorldGenLevel level, int x, int z) {
      return level.getHeight(Types.WORLD_SURFACE_WG, x, z) - 1;
   }

   private boolean isShatteredCrags(WorldGenLevel level, int x, int y, int z) {
      return level.getBiome(new BlockPos(x, y, z)).is(SHATTERED_CRAGS);
   }

   private Vec3 cubicBezier(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
      double it = 1.0 - t;
      double it2 = it * it;
      double t2 = t * t;
      return p0.scale(it2 * it).add(p1.scale(3.0 * it2 * t)).add(p2.scale(3.0 * it * t2)).add(p3.scale(t2 * t));
   }

   private Vec3 cubicBezierDerivative(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
      double it = 1.0 - t;
      Vec3 a = p1.subtract(p0).scale(3.0 * it * it);
      Vec3 b = p2.subtract(p1).scale(6.0 * it * t);
      Vec3 c = p3.subtract(p2).scale(3.0 * t * t);
      return a.add(b).add(c);
   }

   private double coordNoise(int x, int z, long salt) {
      return this.unsignedUnit(this.mix(-7046029254386353131L, (long)x, (long)z, salt));
   }

   private double unsignedUnit(long value) {
      long bits = value >>> 40 & 16777215L;
      return (double)bits / 1.6777215E7;
   }

   private long mix(long seed, long a, long b, long salt) {
      long h = seed ^ salt;
      h ^= a * -7046029254386353131L;
      h ^= b * -4417276706812531889L;
      h ^= h >>> 30;
      h *= -4658895280553007687L;
      h ^= h >>> 27;
      h *= -7723592293110705685L;
      return h ^ h >>> 31;
   }

   private double randBetween(long salt, int index, double min, double max) {
      double n = this.unsignedUnit(Long.rotateLeft(salt, 13 * (index + 1)));
      return min + n * (max - min);
   }

   private static final class ColumnHit {
      private final long seedSalt;
      private final Vec3 normal;
      private final double halfThickness;
      private final int height;

      private ColumnHit(long seedSalt, Vec3 normal, double halfThickness, int height) {
         this.seedSalt = seedSalt;
         this.normal = normal;
         this.halfThickness = halfThickness;
         this.height = height;
      }
   }

   private static final class NearestSample {
      private final double t;
      private final double distance;

      private NearestSample(double t, double distance) {
         this.t = t;
         this.distance = distance;
      }
   }

   private static final class Node {
      private final int cellX;
      private final int cellZ;
      private final double x;
      private final double z;

      private Node(int cellX, int cellZ, double x, double z) {
         this.cellX = cellX;
         this.cellZ = cellZ;
         this.x = x;
         this.z = z;
      }
   }

   private static final class WallSegment {
      private final long seedSalt;
      private final Vec3 start;
      private final Vec3 ctrl1;
      private final Vec3 ctrl2;
      private final Vec3 end;
      private final double baseHalfThickness;
      private final int baseHeight;
      private final double minX;
      private final double maxX;
      private final double minZ;
      private final double maxZ;

      private WallSegment(long seedSalt, Vec3 start, Vec3 ctrl1, Vec3 ctrl2, Vec3 end, double baseHalfThickness, int baseHeight) {
         this.seedSalt = seedSalt;
         this.start = start;
         this.ctrl1 = ctrl1;
         this.ctrl2 = ctrl2;
         this.end = end;
         this.baseHalfThickness = baseHalfThickness;
         this.baseHeight = baseHeight;
         this.minX = Math.min(Math.min(start.x, ctrl1.x), Math.min(ctrl2.x, end.x));
         this.maxX = Math.max(Math.max(start.x, ctrl1.x), Math.max(ctrl2.x, end.x));
         this.minZ = Math.min(Math.min(start.z, ctrl1.z), Math.min(ctrl2.z, end.z));
         this.maxZ = Math.max(Math.max(start.z, ctrl1.z), Math.max(ctrl2.z, end.z));
      }

      private boolean intersectsChunk(int chunkMinX, int chunkMaxX, int chunkMinZ, int chunkMaxZ, double inflate) {
         return this.maxX >= (double)chunkMinX - inflate
            && this.minX <= (double)chunkMaxX + inflate
            && this.maxZ >= (double)chunkMinZ - inflate
            && this.minZ <= (double)chunkMaxZ + inflate;
      }

      private boolean nearChunkColumn(double x, double z, double inflate) {
         return x >= this.minX - inflate && x <= this.maxX + inflate && z >= this.minZ - inflate && z <= this.maxZ + inflate;
      }
   }
}
