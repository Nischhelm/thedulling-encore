package net.mcreator.thedulling.world.feature;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

public class LostExpanseIceClusterFeature extends Feature<NoneFeatureConfiguration> {
   private static final int ATTEMPTS_PER_CHUNK = 8;

   public LostExpanseIceClusterFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      RandomSource random = context.random();
      BlockPos origin = context.origin();
      int chunkMinX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
      int chunkMinZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
      int minY = level.getMinBuildHeight() + 8;
      int maxY = level.getMaxBuildHeight() - 8;
      boolean placedAny = false;

      for (int i = 0; i < 8; i++) {
         int x = chunkMinX + random.nextInt(16);
         int y = Mth.nextInt(random, minY, maxY);
         int z = chunkMinZ + random.nextInt(16);
         BlockPos anchor = new BlockPos(x, y, z);
         if (this.isAnchorBlock(level, anchor)) {
            List<Direction> faces = this.getExposedFaces(level, anchor);
            if (!faces.isEmpty()) {
               Direction face = faces.get(random.nextInt(faces.size()));
               LostExpanseIceClusterFeature.Basis basis = new LostExpanseIceClusterFeature.Basis(anchor, face);
               if (this.placeCluster(level, random, basis)) {
                  placedAny = true;
               }
            }
         }
      }

      return placedAny;
   }

   private boolean placeCluster(WorldGenLevel level, RandomSource random, LostExpanseIceClusterFeature.Basis basis) {
      int coneCount = this.rollConeCount(random);
      List<LostExpanseIceClusterFeature.ConeSpec> cones = new ArrayList<>();
      double maxRadius = 0.0;

      for (int i = 0; i < coneCount; i++) {
         double baseRadius = this.rollConeBaseRadius(random);
         double length = Math.min(42.0, baseRadius * this.randBetween(random, 3.0, 4.8) + this.randBetween(random, 2.0, 5.0));
         Vec3 dir = this.pickConeDirection(random, basis, cones, baseRadius);
         if (dir != null) {
            Vec3 bend = this.pickBendVector(random, basis, dir).scale(length * this.randBetween(random, 0.08, 0.18));
            cones.add(new LostExpanseIceClusterFeature.ConeSpec(baseRadius, length, dir, bend));
            if (baseRadius > maxRadius) {
               maxRadius = baseRadius;
            }
         }
      }

      if (cones.isEmpty()) {
         return false;
      } else {
         Vec3 clusterOrigin = basis.origin.add(basis.n.scale(0.35));
         double massRadius = Mth.clamp(maxRadius * 0.35 + 0.9, 1.6, 4.4);
         Vec3 massCenter = clusterOrigin.subtract(basis.n.scale(massRadius * 0.35));
         this.placeConglomerateMass(level, random, basis, massCenter, massRadius);
         boolean placedAny = false;

         for (LostExpanseIceClusterFeature.ConeSpec cone : cones) {
            if (this.placeCone(level, clusterOrigin, cone)) {
               placedAny = true;
            }
         }

         return placedAny;
      }
   }

   private boolean placeCone(WorldGenLevel level, Vec3 start, LostExpanseIceClusterFeature.ConeSpec cone) {
      Vec3 end = start.add(cone.dir.scale(cone.length));
      Vec3 control = start.add(cone.dir.scale(cone.length * 0.45)).add(cone.bend);
      double step = Mth.clamp(cone.baseRadius * 0.35, 0.8, 2.4);
      int samples = Math.max(6, Mth.ceil(cone.length / step));
      boolean placedAny = false;

      for (int i = 0; i <= samples; i++) {
         double t = (double)i / (double)samples;
         Vec3 point = this.quadraticBezier(start, control, end, t);
         double radius = (double)Mth.lerp((float)t, (float)cone.baseRadius, 0.55F);
         if (this.stampIceSphere(level, point, radius)) {
            placedAny = true;
         }
      }

      BlockPos tipPos = BlockPos.containing(end.x, end.y, end.z);
      if (this.canPlaceIce(level, tipPos)) {
         level.setBlock(tipPos, Blocks.ICE.defaultBlockState(), 2);
         placedAny = true;
      }

      return placedAny;
   }

   private void placeConglomerateMass(WorldGenLevel level, RandomSource random, LostExpanseIceClusterFeature.Basis basis, Vec3 center, double radius) {
      int r = Mth.ceil(radius + 1.0);
      double lateralR = radius;
      double outwardR = radius * 0.85;
      double inwardR = radius * 0.65;

      for (int x = -r; x <= r; x++) {
         for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
               Vec3 sample = new Vec3(center.x + (double)x + 0.5, center.y + (double)y + 0.5, center.z + (double)z + 0.5);
               Vec3 d = sample.subtract(center);
               double du = d.dot(basis.u);
               double dv = d.dot(basis.v);
               double dn = d.dot(basis.n);
               double normalR = dn >= 0.0 ? outwardR : inwardR;
               double value = du * du / (lateralR * lateralR) + dv * dv / (lateralR * lateralR) + dn * dn / (normalR * normalR);
               double fuzz = (this.coordNoise(x, y, z, 91238741L) - 0.5) * 0.18;
               if (value <= 1.0 + fuzz) {
                  BlockPos pos = BlockPos.containing(sample.x, sample.y, sample.z);
                  if (this.canPlaceMass(level, pos)) {
                     BlockState state = random.nextFloat() < 0.28F ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                     level.setBlock(pos, state, 2);
                  }
               }
            }
         }
      }
   }

   private boolean stampIceSphere(WorldGenLevel level, Vec3 center, double radius) {
      int r = Mth.ceil(radius);
      double rSq = radius * radius;
      boolean placedAny = false;

      for (int x = -r; x <= r; x++) {
         for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
               double dx = (double)x + 0.5;
               double dy = (double)y + 0.5;
               double dz = (double)z + 0.5;
               if (!(dx * dx + dy * dy + dz * dz > rSq)) {
                  BlockPos pos = BlockPos.containing(center.x + (double)x, center.y + (double)y, center.z + (double)z);
                  if (this.canPlaceIce(level, pos)) {
                     level.setBlock(pos, Blocks.ICE.defaultBlockState(), 2);
                     placedAny = true;
                  }
               }
            }
         }
      }

      return placedAny;
   }

   private Vec3 pickConeDirection(
      RandomSource random, LostExpanseIceClusterFeature.Basis basis, List<LostExpanseIceClusterFeature.ConeSpec> existing, double newRadius
   ) {
      for (int attempt = 0; attempt < 48; attempt++) {
         Vec3 tangent = basis.u.scale(this.randBetween(random, -1.0, 1.0)).add(basis.v.scale(this.randBetween(random, -1.0, 1.0)));
         if (!(tangent.lengthSqr() < 1.0E-4)) {
            tangent = tangent.normalize();
            Vec3 candidate = basis.n.scale(this.randBetween(random, 0.45, 0.85)).add(tangent.scale(this.randBetween(random, 0.45, 1.15))).normalize();
            double outwardDot = candidate.dot(basis.n);
            if (!(outwardDot < 0.28) && !(outwardDot > 0.93)) {
               boolean overlaps = false;

               for (LostExpanseIceClusterFeature.ConeSpec other : existing) {
                  double sizeNorm = Math.max(this.normRadius(newRadius), this.normRadius(other.baseRadius));
                  double maxDot = 0.94 - 0.12 * sizeNorm;
                  if (candidate.dot(other.dir) > maxDot) {
                     overlaps = true;
                     break;
                  }
               }

               if (!overlaps) {
                  return candidate;
               }
            }
         }
      }

      for (int attemptx = 0; attemptx < 24; attemptx++) {
         Vec3 tangent = basis.u.scale(this.randBetween(random, -1.0, 1.0)).add(basis.v.scale(this.randBetween(random, -1.0, 1.0)));
         if (!(tangent.lengthSqr() < 1.0E-4)) {
            tangent = tangent.normalize();
            Vec3 candidate = basis.n.scale(this.randBetween(random, 0.4, 0.8)).add(tangent.scale(this.randBetween(random, 0.5, 1.15))).normalize();
            double outwardDot = candidate.dot(basis.n);
            if (outwardDot >= 0.24 && outwardDot <= 0.95) {
               return candidate;
            }
         }
      }

      return null;
   }

   private Vec3 pickBendVector(RandomSource random, LostExpanseIceClusterFeature.Basis basis, Vec3 dir) {
      Vec3 bend = basis.u.scale(this.randBetween(random, -1.0, 1.0)).add(basis.v.scale(this.randBetween(random, -1.0, 1.0)));
      if (bend.lengthSqr() < 1.0E-4) {
         bend = basis.u;
      }

      double proj = bend.dot(dir);
      bend = bend.subtract(dir.scale(proj));
      if (bend.lengthSqr() < 1.0E-4) {
         bend = basis.v;
      }

      return bend.normalize();
   }

   private int rollConeCount(RandomSource random) {
      float r = random.nextFloat();
      if (r < 0.44F) {
         return 1;
      } else if (r < 0.74F) {
         return 2;
      } else if (r < 0.9F) {
         return 3;
      } else {
         return r < 0.975F ? 4 : 5;
      }
   }

   private double rollConeBaseRadius(RandomSource random) {
      double t = Math.pow(random.nextDouble(), 3.2);
      return 1.5 + t * 4.5;
   }

   private double normRadius(double radius) {
      return Mth.clamp((radius - 1.5) / 7.5, 0.0, 1.0);
   }

   private List<Direction> getExposedFaces(WorldGenLevel level, BlockPos pos) {
      List<Direction> out = new ArrayList<>(6);

      for (Direction dir : Direction.values()) {
         if (this.isOpenBlock(level, pos.relative(dir))) {
            out.add(dir);
         }
      }

      return out;
   }

   private boolean isAnchorBlock(WorldGenLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return !state.isAir()
         && state.canOcclude()
         && state.getFluidState().isEmpty()
         && !state.getCollisionShape(level, pos).isEmpty()
         && !state.is(Blocks.BEDROCK);
   }

   private boolean isOpenBlock(WorldGenLevel level, BlockPos pos) {
      return level.isOutsideBuildHeight(pos) ? false : level.getBlockState(pos).isAir();
   }

   private boolean canPlaceMass(WorldGenLevel level, BlockPos pos) {
      if (level.isOutsideBuildHeight(pos)) {
         return false;
      } else {
         BlockState state = level.getBlockState(pos);
         return !state.is(Blocks.BEDROCK) && state.getFluidState().isEmpty();
      }
   }

   private boolean canPlaceIce(WorldGenLevel level, BlockPos pos) {
      if (level.isOutsideBuildHeight(pos)) {
         return false;
      } else {
         BlockState state = level.getBlockState(pos);
         return state.isAir() || state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
      }
   }

   private Vec3 quadraticBezier(Vec3 a, Vec3 b, Vec3 c, double t) {
      double inv = 1.0 - t;
      return a.scale(inv * inv).add(b.scale(2.0 * inv * t)).add(c.scale(t * t));
   }

   private double randBetween(RandomSource random, double min, double max) {
      return min + random.nextDouble() * (max - min);
   }

   private double coordNoise(int x, int y, int z, long seed) {
      long h = seed ^ (long)x * -7046029254386353131L;
      h ^= (long)y * -4417276706812531889L;
      h ^= (long)z * 1609587929392839161L;
      h ^= h >>> 30;
      h *= -4658895280553007687L;
      h ^= h >>> 27;
      h *= -7723592293110705685L;
      h ^= h >>> 31;
      return (double)(h & 16777215L) / 1.6777215E7;
   }

   private static final class Basis {
      private final BlockPos anchor;
      private final Direction face;
      private final Vec3 n;
      private final Vec3 u;
      private final Vec3 v;
      private final Vec3 origin;

      private Basis(BlockPos anchor, Direction face) {
         this.anchor = anchor;
         this.face = face;
         this.n = new Vec3((double)face.getStepX(), (double)face.getStepY(), (double)face.getStepZ());
         Vec3 ref = Math.abs(this.n.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         this.u = this.n.cross(ref).normalize();
         this.v = this.n.cross(this.u).normalize();
         this.origin = Vec3.atCenterOf(anchor).add(this.n.scale(0.51));
      }
   }

   private static final class ConeSpec {
      private final double baseRadius;
      private final double length;
      private final Vec3 dir;
      private final Vec3 bend;

      private ConeSpec(double baseRadius, double length, Vec3 dir, Vec3 bend) {
         this.baseRadius = baseRadius;
         this.length = length;
         this.dir = dir;
         this.bend = bend;
      }
   }
}
