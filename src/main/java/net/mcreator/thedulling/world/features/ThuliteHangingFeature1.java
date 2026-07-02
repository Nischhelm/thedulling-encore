package net.mcreator.thedulling.world.features;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public class ThuliteHangingFeature1 extends Feature<NoneFeatureConfiguration> {
   private static final int SEARCH_ATTEMPTS = 48;
   private static final int MIN_LENGTH = 9;
   private static final int MAX_LENGTH = 18;
   private static final double MIN_BASE_RADIUS = 2.0;
   private static final double MAX_BASE_RADIUS = 3.4;
   private static final int SURFACE_CLUSTER_CHANCE = 8;
   private static final int BLUNT_TIP_CHANCE = 4;

   public ThuliteHangingFeature1(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      RandomSource random = context.random();
      BlockPos origin = context.origin();
      int chunkMinX = origin.getX() & -16;
      int chunkMinZ = origin.getZ() & -16;
      ThuliteHangingFeature1.Attachment attachment = findAttachment(level, random, chunkMinX, chunkMinZ);
      if (attachment == null) {
         return false;
      } else {
         Vec3 axis = chooseAxis(attachment.face, random);
         int length = Mth.nextInt(random, 9, 18);
         double baseRadius = (double)Mth.lerp(random.nextFloat(), 2.0F, 3.4F);
         boolean bluntTip = random.nextInt(4) == 0;
         double endRadius = bluntTip ? 1.2 + random.nextDouble() * 0.7 : 0.35;
         Vec3 start = Vec3.atCenterOf(attachment.anchor.relative(attachment.face));
         HashMap<BlockPos, BlockState> toPlace = new HashMap<>();
         HashSet<BlockPos> solidPositions = new HashSet<>();
         int solidSteps = bluntTip ? length - 1 : length;
         if (solidSteps < 1) {
            solidSteps = 1;
         }

         for (int step = 0; step < solidSteps; step++) {
            double t = solidSteps <= 1 ? 1.0 : (double)step / (double)(solidSteps - 1);
            double radius = baseRadius + (endRadius - baseRadius) * t;
            Vec3 center = start.add(axis.scale((double)step));
            fillSlice(level, random, center, radius, toPlace, solidPositions);
         }

         for (BlockPos pos : new HashSet<>(solidPositions)) {
            if (random.nextInt(8) == 0 && isExposedToAir(level, solidPositions, pos)) {
               toPlace.put(pos, ((Block)ThedullingModBlocks.THULITE_CLUSTER.get()).defaultBlockState());
            }
         }

         if (bluntTip) {
            BlockPos tipPos = BlockPos.containing(start.add(axis.scale((double)solidSteps)));
            BlockState tipState = level.getBlockState(tipPos);
            if (canReplaceForCone(tipState)) {
               toPlace.put(tipPos, Blocks.GLOWSTONE.defaultBlockState());
            }
         }

         if (toPlace.isEmpty()) {
            return false;
         } else {
            for (Entry<BlockPos, BlockState> entry : toPlace.entrySet()) {
               this.setBlock(level, entry.getKey(), entry.getValue());
            }

            return true;
         }
      }
   }

   private static void fillSlice(
      WorldGenLevel level, RandomSource random, Vec3 center, double radius, HashMap<BlockPos, BlockState> toPlace, HashSet<BlockPos> solidPositions
   ) {
      int minX = Mth.floor(center.x - radius);
      int minY = Mth.floor(center.y - radius);
      int minZ = Mth.floor(center.z - radius);
      int maxX = Mth.floor(center.x + radius);
      int maxY = Mth.floor(center.y + radius);
      int maxZ = Mth.floor(center.z + radius);
      double r2 = radius * radius;

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               BlockPos pos = new BlockPos(x, y, z);
               if (y >= level.getMinBuildHeight()
                  && y < level.getMaxBuildHeight()
                  && (solidPositions.contains(pos) || canReplaceForCone(level.getBlockState(pos)))) {
                  Vec3 blockCenter = Vec3.atCenterOf(pos);
                  if (!(blockCenter.distanceToSqr(center) > r2)) {
                     BlockState state = random.nextFloat() < 0.6F
                        ? ((Block)ThedullingModBlocks.TRAVERTINE.get()).defaultBlockState()
                        : ((Block)ThedullingModBlocks.ARCANE_TRAVERTINE.get()).defaultBlockState();
                     toPlace.put(pos, state);
                     solidPositions.add(pos);
                  }
               }
            }
         }
      }
   }

   private static boolean isExposedToAir(WorldGenLevel level, HashSet<BlockPos> solidPositions, BlockPos pos) {
      for (Direction dir : Direction.values()) {
         BlockPos adj = pos.relative(dir);
         if (!solidPositions.contains(adj) && level.isEmptyBlock(adj)) {
            return true;
         }
      }

      return false;
   }

   private static boolean canReplaceForCone(BlockState state) {
      if (state.isAir()) {
         return true;
      } else {
         return state.getFluidState().getType() == Fluids.WATER ? true : state.canBeReplaced();
      }
   }

   private static Vec3 chooseAxis(Direction face, RandomSource random) {
      if (face == Direction.UP) {
         return new Vec3(0.0, 1.0, 0.0);
      } else if (face == Direction.DOWN) {
         return new Vec3(0.0, -1.0, 0.0);
      } else if (random.nextBoolean()) {
         return new Vec3((double)face.getStepX(), 0.0, (double)face.getStepZ());
      } else {
         int vertical = random.nextBoolean() ? 1 : -1;
         return new Vec3((double)face.getStepX(), (double)vertical, (double)face.getStepZ()).normalize();
      }
   }

   private static ThuliteHangingFeature1.Attachment findAttachment(WorldGenLevel level, RandomSource random, int chunkMinX, int chunkMinZ) {
      List<Direction> dirs = new ArrayList<>();

      for (Direction d : Direction.values()) {
         dirs.add(d);
      }

      int minY = level.getMinBuildHeight() + 6;
      int maxY = level.getMaxBuildHeight() - 6;
      if (maxY <= minY) {
         return null;
      } else {
         for (int i = 0; i < 48; i++) {
            int x = chunkMinX + random.nextInt(16);
            int z = chunkMinZ + random.nextInt(16);
            int y = Mth.nextInt(random, minY, maxY);
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.canOcclude()) {
               Collections.shuffle(dirs, new Random(random.nextLong()));

               for (Direction face : dirs) {
                  if (state.isFaceSturdy(level, pos, face)) {
                     BlockPos openPos = pos.relative(face);
                     BlockState openState = level.getBlockState(openPos);
                     if (canReplaceForCone(openState)) {
                        return new ThuliteHangingFeature1.Attachment(pos, face);
                     }
                  }
               }
            }
         }

         return null;
      }
   }

   private static record Attachment(BlockPos anchor, Direction face) {
   }
}
