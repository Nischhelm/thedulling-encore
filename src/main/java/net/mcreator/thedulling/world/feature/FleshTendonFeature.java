package net.mcreator.thedulling.world.feature;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

public class FleshTendonFeature extends Feature<NoneFeatureConfiguration> {
   private static final int ATTEMPTS_PER_CHUNK = 24;
   private static final double MIN_SPAN = 12.0;
   private static final double MAX_SPAN = 48.0;
   private static final double RAY_STEP = 0.45;
   private static final int MAX_SAMPLES = 56;

   public FleshTendonFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      RandomSource random = context.random();
      BlockPos origin = context.origin();
      int chunkMinX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
      int chunkMinZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
      int minY = level.getMinBuildHeight() + 4;
      int maxY = level.getMaxBuildHeight() - 5;
      boolean placedAny = false;
      BlockState flesh = ((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get()).defaultBlockState();

      for (int attempt = 0; attempt < 24; attempt++) {
         int x = chunkMinX + random.nextInt(16);
         int y = Mth.nextInt(random, minY, maxY);
         int z = chunkMinZ + random.nextInt(16);
         BlockPos anchorPos = new BlockPos(x, y, z);
         if (this.isAnchorBlock(level, anchorPos)) {
            List<Direction> exposedFaces = this.getExposedFaces(level, anchorPos);
            if (!exposedFaces.isEmpty()) {
               Direction face = exposedFaces.get(random.nextInt(exposedFaces.size()));
               Vec3 dir = this.buildRayDirection(face, random);
               FleshTendonFeature.EndHit end = this.findEndAnchor(level, anchorPos, face, dir, random);
               if (end != null) {
                  Vec3 startPoint = Vec3.atCenterOf(anchorPos)
                     .add((double)face.getStepX() * 0.55, (double)face.getStepY() * 0.55, (double)face.getStepZ() * 0.55);
                  Vec3 endPoint = Vec3.atCenterOf(end.anchorPos).subtract(dir.scale(0.55));
                  if (this.generateTendon(level, random, flesh, startPoint, endPoint)) {
                     placedAny = true;
                  }
               }
            }
         }
      }

      return placedAny;
   }

   private boolean generateTendon(WorldGenLevel level, RandomSource random, BlockState flesh, Vec3 start, Vec3 end) {
      Vec3 delta = end.subtract(start);
      double distance = delta.length();
      if (!(distance < 12.0) && !(distance > 48.0)) {
         Vec3 mid = start.add(end).scale(0.5);
         Vec3 dir = delta.normalize();
         Vec3 down = new Vec3(0.0, -1.0, 0.0);
         Vec3 side = dir.cross(down);
         if (side.lengthSqr() < 1.0E-4) {
            side = dir.cross(new Vec3(1.0, 0.0, 0.0));
         }

         side = side.normalize();
         double horizontalFactor = Math.sqrt(delta.x * delta.x + delta.z * delta.z) / distance;
         double sag = Mth.clamp(distance * (0.1 + random.nextDouble() * 0.1), 0.9, 4.2) * horizontalFactor;
         double sideways = (random.nextDouble() - 0.5) * Math.min(4.0, distance * 0.18);
         Vec3 control = mid.add(side.scale(sideways)).add(0.0, -sag, 0.0);
         double baseRadius = 0.75 + random.nextDouble() * 0.5;
         int bulgeCount = 1 + random.nextInt(3);
         double[] bulgeT = new double[bulgeCount];
         double[] bulgeAmp = new double[bulgeCount];
         double[] bulgeWidth = new double[bulgeCount];

         for (int i = 0; i < bulgeCount; i++) {
            bulgeT[i] = 0.18 + random.nextDouble() * 0.64;
            bulgeAmp[i] = 0.18 + random.nextDouble() * 0.45;
            bulgeWidth[i] = 0.08 + random.nextDouble() * 0.1;
         }

         int samples = Mth.clamp((int)Math.ceil(distance * 2.0), 14, 56);
         boolean placedAny = false;

         for (int i = 0; i <= samples; i++) {
            double t = (double)i / (double)samples;
            Vec3 point = this.quadraticBezier(start, control, end, t);
            double radius = baseRadius;

            for (int b = 0; b < bulgeCount; b++) {
               double dt = (t - bulgeT[b]) / bulgeWidth[b];
               radius += bulgeAmp[b] * Math.exp(-(dt * dt));
            }

            if (this.stampSphere(level, point, radius, flesh)) {
               placedAny = true;
            }
         }

         return placedAny;
      } else {
         return false;
      }
   }

   private FleshTendonFeature.EndHit findEndAnchor(WorldGenLevel level, BlockPos startAnchor, Direction face, Vec3 dir, RandomSource random) {
      Vec3 start = Vec3.atCenterOf(startAnchor).add((double)face.getStepX() * 0.55, (double)face.getStepY() * 0.55, (double)face.getStepZ() * 0.55);
      BlockPos lastAir = null;

      for (double d = 1.0; d <= 48.0; d += 0.45) {
         Vec3 sample = start.add(dir.scale(d));
         BlockPos pos = BlockPos.containing(sample);
         if (!pos.equals(startAnchor)) {
            if (!this.isOpenBlock(level, pos)) {
               if (d >= 12.0 && lastAir != null && this.isAnchorBlock(level, pos)) {
                  return new FleshTendonFeature.EndHit(pos.immutable(), d);
               }

               return null;
            }

            lastAir = pos.immutable();
         }
      }

      return null;
   }

   private Vec3 buildRayDirection(Direction face, RandomSource random) {
      Vec3 outward = new Vec3((double)face.getStepX(), (double)face.getStepY(), (double)face.getStepZ());
      Vec3 dir;
      if (face.getAxis().isHorizontal()) {
         double upBias = (random.nextDouble() - 0.5) * 0.35;

         Vec3 lateral = switch (face) {
            case NORTH, SOUTH -> new Vec3((random.nextDouble() - 0.5) * 0.85, upBias, 0.0);
            case EAST, WEST -> new Vec3(0.0, upBias, (random.nextDouble() - 0.5) * 0.85);
            default -> Vec3.ZERO;
         };
         dir = outward.add(lateral).normalize();
      } else {
         Vec3 lateral = new Vec3((random.nextDouble() - 0.5) * 1.25, 0.0, (random.nextDouble() - 0.5) * 1.25);
         dir = outward.add(lateral).normalize();
      }

      if (dir.dot(outward) < 0.45) {
         dir = outward.add(dir.scale(0.35)).normalize();
      }

      return dir;
   }

   private List<Direction> getExposedFaces(WorldGenLevel level, BlockPos pos) {
      List<Direction> faces = new ArrayList<>(6);

      for (Direction dir : Direction.values()) {
         BlockPos adjacent = pos.relative(dir);
         if (this.isOpenBlock(level, adjacent)) {
            faces.add(dir);
         }
      }

      return faces;
   }

   private boolean stampSphere(WorldGenLevel level, Vec3 center, double radius, BlockState flesh) {
      int r = Mth.ceil(radius);
      int minX = Mth.floor(center.x - radius);
      int minY = Mth.floor(center.y - radius);
      int minZ = Mth.floor(center.z - radius);
      int maxX = Mth.floor(center.x + radius);
      int maxY = Mth.floor(center.y + radius);
      int maxZ = Mth.floor(center.z + radius);
      double rSq = radius * radius;
      MutableBlockPos cursor = new MutableBlockPos();
      boolean placedAny = false;

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               double dx = (double)x + 0.5 - center.x;
               double dy = (double)y + 0.5 - center.y;
               double dz = (double)z + 0.5 - center.z;
               if (!(dx * dx + dy * dy + dz * dz > rSq)) {
                  cursor.set(x, y, z);
                  if (this.isOpenBlock(level, cursor)) {
                     level.setBlock(cursor, flesh, 2);
                     placedAny = true;
                  }
               }
            }
         }
      }

      return placedAny;
   }

   private boolean isOpenBlock(WorldGenLevel level, BlockPos pos) {
      return level.getBlockState(pos).isAir();
   }

   private boolean isAnchorBlock(WorldGenLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return !state.isAir() && state.canOcclude() && !state.getCollisionShape(level, pos).isEmpty();
   }

   private Vec3 quadraticBezier(Vec3 a, Vec3 b, Vec3 c, double t) {
      double inv = 1.0 - t;
      return a.scale(inv * inv).add(b.scale(2.0 * inv * t)).add(c.scale(t * t));
   }

   private static final class EndHit {
      private final BlockPos anchorPos;
      private final double distance;

      private EndHit(BlockPos anchorPos, double distance) {
         this.anchorPos = anchorPos;
         this.distance = distance;
      }
   }
}
