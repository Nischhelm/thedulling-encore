package net.mcreator.thedulling.world.feature;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public class GorescapeSurfaceVariantFeature extends Feature<NoneFeatureConfiguration> {
   private static final int ATTEMPTS_PER_CHUNK = 12;
   private static final double SCAB_CHANCE = 0.55;
   private static final double MOUTH_CHANCE = 0.25;

   public GorescapeSurfaceVariantFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      RandomSource random = context.random();
      BlockPos origin = context.origin();
      int chunkMinX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
      int chunkMinZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
      int minY = level.getMinBuildHeight() + 6;
      int maxY = level.getMaxBuildHeight() - 7;
      boolean placedAny = false;

      for (int i = 0; i < 12; i++) {
         int x = chunkMinX + random.nextInt(16);
         int y = Mth.nextInt(random, minY, maxY);
         int z = chunkMinZ + random.nextInt(16);
         BlockPos anchor = new BlockPos(x, y, z);
         if (this.isAnchorBlock(level, anchor)) {
            List<Direction> faces = this.getExposedFaces(level, anchor);
            if (!faces.isEmpty()) {
               Direction face = faces.get(random.nextInt(faces.size()));
               GorescapeSurfaceVariantFeature.Basis basis = new GorescapeSurfaceVariantFeature.Basis(anchor, face);
               double roll = random.nextDouble();
               boolean placed;
               if (roll < 0.55) {
                  placed = this.placeLavaScab(level, random, basis);
               } else if (roll < 0.8) {
                  placed = this.placeMouthDisc(level, random, basis);
               } else {
                  placed = this.placePorousGorestoneSphere(level, random, basis);
               }

               if (placed) {
                  placedAny = true;
               }
            }
         }
      }

      return placedAny;
   }

   private boolean placeLavaScab(WorldGenLevel level, RandomSource random, GorescapeSurfaceVariantFeature.Basis basis) {
      BlockState flesh = ((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get()).defaultBlockState();
      BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
      double halfLength = this.randBetween(random, 4.0, 7.0);
      double maxHalfWidth = this.randBetween(random, 1.7, 3.0);
      double trenchDepth = this.randBetween(random, 1.0, 1.8);
      double rimBand = this.randBetween(random, 0.9, 1.5);
      double rimHeight = this.randBetween(random, 1.0, 2.2);
      int uMax = Mth.ceil(halfLength + 2.0);
      int vMax = Mth.ceil(maxHalfWidth + rimBand + 2.0);
      long seed = random.nextLong();
      boolean placedAny = false;

      for (int iu = -uMax; iu <= uMax; iu++) {
         double u = (double)iu;
         double tipTaper = 1.0 - Math.pow(Math.abs(u) / Math.max(halfLength, 0.001), 1.35);
         if (!(tipTaper <= 0.0)) {
            for (int iv = -vMax; iv <= vMax; iv++) {
               double v = (double)iv;
               double widthNoise = (this.coordNoise(iu, iv, 0, seed) - 0.5) * 0.45;
               double halfWidth = maxHalfWidth * (0.3 + 0.7 * tipTaper) + widthNoise;
               if (halfWidth < 0.75) {
                  halfWidth = 0.75;
               }

               double absV = Math.abs(v);
               if (absV <= halfWidth) {
                  double crossProfile = 1.0 - Math.pow(absV / Math.max(halfWidth, 0.001), 1.6);
                  double depth = trenchDepth * (0.45 + 0.55 * crossProfile) + (this.coordNoise(iu, iv, 1, seed) - 0.5) * 0.35;
                  int depthCells = Math.max(1, Mth.floor(depth + 0.5));

                  for (int d = 1; d < depthCells; d++) {
                     BlockPos carvePos = this.toPos(basis.point(u, v, (double)(-d)));
                     this.clearForFeature(level, carvePos);
                  }

                  BlockPos bottomPos = this.toPos(basis.point(u, v, (double)(-depthCells)));
                  if (random.nextInt(4) == 0) {
                     this.setLavaSource(level, bottomPos);
                  } else {
                     this.setBlockIfReplaceable(level, bottomPos, magma);
                  }

                  placedAny = true;
               }

               double rimOuter = halfWidth + rimBand + (this.coordNoise(iu, iv, 2, seed) - 0.5) * 0.35;
               if (absV > halfWidth && absV <= rimOuter) {
                  double edgeFactor = 1.0 - (absV - halfWidth) / Math.max(rimOuter - halfWidth, 0.001);
                  double height = rimHeight * (0.35 + 0.65 * edgeFactor) * (0.45 + 0.55 * tipTaper) + (this.coordNoise(iu, iv, 3, seed) - 0.5) * 0.25;
                  int hCells = Math.max(1, Mth.floor(height + 0.5));
                  BlockPos rootPos = this.toPos(basis.point(u, v, -1.0));
                  this.setBlockReplacingSolid(level, rootPos, flesh);

                  for (int h = 0; h < hCells; h++) {
                     if (this.coordNoise(iu, iv, 100 + h, seed) > 0.18) {
                        BlockPos rimPos = this.toPos(basis.point(u, v, (double)h));
                        this.setBlockIfOpen(level, rimPos, flesh);
                     }
                  }
               }
            }
         }
      }

      return placedAny;
   }

   private boolean placeMouthDisc(WorldGenLevel level, RandomSource random, GorescapeSurfaceVariantFeature.Basis basis) {
      BlockState flesh = ((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get()).defaultBlockState();
      BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
      double radius = this.randBetween(random, 3.8, 5.5);
      int thickness = 2 + random.nextInt(2);
      double bowlRadius = radius - 0.8;
      double bowlDepth = this.randBetween(random, 1.2, 2.2);
      int r = Mth.ceil(radius + 1.5);
      boolean placedAny = false;

      for (int iu = -r; iu <= r; iu++) {
         for (int iv = -r; iv <= r; iv++) {
            double dist = Math.sqrt((double)(iu * iu + iv * iv));
            if (!(dist > radius)) {
               int localThickness = thickness;
               if (dist > radius - 0.9) {
                  localThickness = Math.max(1, thickness - 1);
               }

               BlockPos rootPos = this.toPos(basis.point((double)iu, (double)iv, -1.0));
               this.setBlockReplacingSolid(level, rootPos, flesh);

               for (int dn = 0; dn < localThickness; dn++) {
                  BlockPos outPos = this.toPos(basis.point((double)iu, (double)iv, (double)dn));
                  this.setBlockIfReplaceable(level, outPos, flesh);
                  placedAny = true;
               }
            }
         }
      }

      for (int iu = -r; iu <= r; iu++) {
         for (int ivx = -r; ivx <= r; ivx++) {
            double dist = Math.sqrt((double)(iu * iu + ivx * ivx));
            if (!(dist > bowlRadius)) {
               double t = 1.0 - dist * dist / Math.max(bowlRadius * bowlRadius, 0.001);
               int carve = Math.max(1, Mth.floor(bowlDepth * t + 0.35));

               for (int c = 0; c < carve; c++) {
                  BlockPos carvePos = this.toPos(basis.point((double)iu, (double)ivx, (double)(thickness - 1 - c)));
                  this.clearForFeature(level, carvePos);
               }
            }
         }
      }

      int basinN = Math.max(0, thickness - 1 - Mth.floor(bowlDepth + 0.25));

      for (int iu = -2; iu <= 2; iu++) {
         for (int ivxx = -2; ivxx <= 2; ivxx++) {
            double dist = Math.sqrt((double)(iu * iu + ivxx * ivxx));
            BlockPos p = this.toPos(basis.point((double)iu, (double)ivxx, (double)basinN));
            if (dist >= 0.9 && dist <= 1.7) {
               this.setBlockIfReplaceable(level, p, magma);
            }
         }
      }

      this.setLavaSource(level, this.toPos(basis.point(0.0, 0.0, (double)basinN)));
      int ringCount = radius > 4.7 ? 2 : 1;

      for (int ring = 0; ring < ringCount; ring++) {
         double ringRadius = ring == 0 ? bowlRadius * 0.72 : bowlRadius * 0.45;
         int teeth = Math.max(6, Mth.floor((float)((Math.PI * 2) * ringRadius / 1.3)));

         for (int i = 0; i < teeth; i++) {
            double angle = (Math.PI * 2) / (double)teeth * (double)i + this.randBetween(random, -0.12, 0.12);
            double u = Math.cos(angle) * ringRadius;
            double v = Math.sin(angle) * ringRadius;
            Vec3 inward = basis.u.scale(-u).add(basis.v.scale(-v));
            Axis axis = this.dominantAxis(inward);
            BlockState tooth = (BlockState)Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
            int toothBaseN = Math.max(0, thickness - 1 - Mth.floor((1.0 - ringRadius / bowlRadius) * bowlDepth + 0.4));
            BlockPos toothPos = this.toPos(basis.point(u, v, (double)toothBaseN));
            if (this.isOpenBlock(level, toothPos)) {
               level.setBlock(toothPos, tooth, 2);
            }

            if (random.nextFloat() < 0.35F) {
               BlockPos toothPos2 = this.toPos(basis.point(u, v, (double)toothBaseN - 1.0));
               if (this.isOpenBlock(level, toothPos2)) {
                  level.setBlock(toothPos2, tooth, 2);
               }
            }
         }
      }

      return placedAny;
   }

   private boolean placePorousGorestoneSphere(WorldGenLevel level, RandomSource random, GorescapeSurfaceVariantFeature.Basis basis) {
      BlockState gorestone = ((Block)ThedullingModBlocks.GORESTONE.get()).defaultBlockState();
      double radius = this.randBetween(random, 3.8, 5.8);
      Vec3 center = basis.origin.add(basis.n.scale(radius - 0.4));
      int r = Mth.ceil(radius);
      boolean placedAny = false;

      for (int x = -r; x <= r; x++) {
         for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
               double d2 = (double)(x * x + y * y + z * z);
               if (!(d2 > radius * radius)) {
                  BlockPos pos = BlockPos.containing(center.x + (double)x, center.y + (double)y, center.z + (double)z);
                  if (this.canReplaceForBulk(level, pos)) {
                     level.setBlock(pos, gorestone, 2);
                     placedAny = true;
                  }
               }
            }
         }
      }

      int holes = 4 + random.nextInt(5);

      for (int i = 0; i < holes; i++) {
         Vec3 dir = this.randomUnitVector(random);
         Vec3 holeCenter = center.add(dir.scale(radius * this.randBetween(random, 0.55, 0.9)));
         double holeRadius = this.randBetween(random, 0.9, 1.8);
         int hr = Mth.ceil(holeRadius);

         for (int x = -hr; x <= hr; x++) {
            for (int y = -hr; y <= hr; y++) {
               for (int zx = -hr; zx <= hr; zx++) {
                  double d2 = (double)(x * x + y * y + zx * zx);
                  if (!(d2 > holeRadius * holeRadius)) {
                     BlockPos pos = BlockPos.containing(holeCenter.x + (double)x, holeCenter.y + (double)y, holeCenter.z + (double)zx);
                     BlockState existing = level.getBlockState(pos);
                     if (existing.is((Block)ThedullingModBlocks.GORESTONE.get())) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                     }
                  }
               }
            }
         }
      }

      return placedAny;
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

   private void clearForFeature(WorldGenLevel level, BlockPos pos) {
      if (!level.isOutsideBuildHeight(pos)) {
         BlockState state = level.getBlockState(pos);
         if (!state.is(Blocks.LAVA) && !state.is(Blocks.MAGMA_BLOCK) && !state.is(Blocks.BEDROCK)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
         }
      }
   }

   private void setLavaSource(WorldGenLevel level, BlockPos pos) {
      if (!level.isOutsideBuildHeight(pos)) {
         level.setBlock(pos, Blocks.LAVA.defaultBlockState(), 2);
         level.scheduleTick(pos, Fluids.LAVA, Fluids.LAVA.getTickDelay(level));
      }
   }

   private void setBlockIfOpen(WorldGenLevel level, BlockPos pos, BlockState state) {
      if (!level.isOutsideBuildHeight(pos)) {
         if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, state, 2);
         }
      }
   }

   private void setBlockIfReplaceable(WorldGenLevel level, BlockPos pos, BlockState state) {
      if (!level.isOutsideBuildHeight(pos)) {
         BlockState existing = level.getBlockState(pos);
         if (existing.isAir()
            || existing.is((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get())
            || existing.is((Block)ThedullingModBlocks.GORESTONE.get())
            || existing.is(Blocks.CAVE_AIR)
            || existing.canBeReplaced()) {
            level.setBlock(pos, state, 2);
         }
      }
   }

   private void setBlockReplacingSolid(WorldGenLevel level, BlockPos pos, BlockState state) {
      if (!level.isOutsideBuildHeight(pos)) {
         BlockState existing = level.getBlockState(pos);
         if (!existing.is(Blocks.BEDROCK) && existing.getFluidState().isEmpty()) {
            level.setBlock(pos, state, 2);
         }
      }
   }

   private boolean canReplaceForBulk(WorldGenLevel level, BlockPos pos) {
      if (level.isOutsideBuildHeight(pos)) {
         return false;
      } else {
         BlockState existing = level.getBlockState(pos);
         return !existing.is(Blocks.BEDROCK) && existing.getFluidState().isEmpty();
      }
   }

   private BlockPos toPos(Vec3 vec) {
      return BlockPos.containing(vec.x, vec.y, vec.z);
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

   private Vec3 randomUnitVector(RandomSource random) {
      double theta = this.randBetween(random, 0.0, Math.PI * 2);
      double z = this.randBetween(random, -1.0, 1.0);
      double r = Math.sqrt(Math.max(0.0, 1.0 - z * z));
      return new Vec3(Math.cos(theta) * r, z, Math.sin(theta) * r);
   }

   private Axis dominantAxis(Vec3 vec) {
      double ax = Math.abs(vec.x);
      double ay = Math.abs(vec.y);
      double az = Math.abs(vec.z);
      if (ay >= ax && ay >= az) {
         return Axis.Y;
      } else {
         return ax >= az ? Axis.X : Axis.Z;
      }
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

      private Vec3 point(double uOff, double vOff, double nOff) {
         return this.origin.add(this.u.scale(uOff)).add(this.v.scale(vOff)).add(this.n.scale(nOff));
      }
   }
}
