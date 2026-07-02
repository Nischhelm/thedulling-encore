package net.mcreator.thedulling.world.feature;

import com.mojang.serialization.Codec;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class ArcaneAbyssKomatiiteConesFeature extends Feature<NoneFeatureConfiguration> {
   private static final ResourceKey<Biome> ARCANE_ABYSS = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("thedulling", "arcane_abyss"));
   private static final BlockState KOMATIITE = ((Block)ThedullingModBlocks.KOMATIITE.get()).defaultBlockState();
   private static final int LAYER_SPACING_MIN = 7;
   private static final int LAYER_SPACING_RANDOM = 7;
   private static final int ATTEMPTS_PER_LAYER_MIN = 1;
   private static final int ATTEMPTS_PER_LAYER_RANDOM = 3;
   private static final int SUPPORT_SCAN_RADIUS_Y = 7;
   private static final int MAX_BLOCKS_PER_FEATURE_CALL = 1600;
   private static final int MAX_RADIUS = 7;
   private static final int MAX_LENGTH = 22;

   public ArcaneAbyssKomatiiteConesFeature() {
      super(NoneFeatureConfiguration.CODEC);
   }

   public ArcaneAbyssKomatiiteConesFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      RandomSource random = context.random();
      BlockPos origin = context.origin();
      if (!level.getBiome(origin).is(ARCANE_ABYSS)) {
         return false;
      } else {
         int chunkBaseX = origin.getX() & -16;
         int chunkBaseZ = origin.getZ() & -16;
         int minY = level.getMinBuildHeight() + 6;
         int maxY = level.getMaxBuildHeight() - 8;
         int placed = 0;
         boolean generatedAny = false;

         for (int y = minY + random.nextInt(Math.max(1, 7)); y < maxY && placed < 1600; y += 7 + random.nextInt(8)) {
            int attempts = 1 + random.nextInt(4);

            for (int i = 0; i < attempts && placed < 1600; i++) {
               int x = chunkBaseX + random.nextInt(16);
               int z = chunkBaseZ + random.nextInt(16);
               int guessY = y + random.nextInt(9) - 4;
               ArcaneAbyssKomatiiteConesFeature.ConeShape shape = randomConeShape(random);
               BlockPos base;
               if (shape.verticalSign > 0) {
                  base = findFloorBase(level, x, guessY, z);
               } else {
                  base = findCeilingBase(level, x, guessY, z);
               }

               if (base != null) {
                  int added = placeCone(level, random, base, shape, 1600 - placed);
                  if (added > 0) {
                     placed += added;
                     generatedAny = true;
                  }
               }
            }
         }

         return generatedAny;
      }
   }

   private static ArcaneAbyssKomatiiteConesFeature.ConeShape randomConeShape(RandomSource random) {
      int roll = random.nextInt(100);
      int radius;
      if (roll < 58) {
         radius = 1 + random.nextInt(2);
      } else if (roll < 84) {
         radius = 2 + random.nextInt(3);
      } else if (roll < 97) {
         radius = 4 + random.nextInt(3);
      } else {
         radius = 6 + random.nextInt(2);
      }

      radius = Math.min(radius, 7);
      int length = radius * 2 + 2 + random.nextInt(radius * 2 + 4);
      length = Math.min(length, 22);
      int verticalSign = random.nextBoolean() ? 1 : -1;
      double horizontalX = 0.0;
      double horizontalZ = 0.0;
      if (random.nextInt(100) < 28) {
         int dx = random.nextInt(3) - 1;
         int dz = random.nextInt(3) - 1;
         if (dx == 0 && dz == 0) {
            dx = random.nextBoolean() ? 1 : -1;
         }

         double strength = 0.22 + random.nextDouble() * 0.42;
         horizontalX = (double)dx * strength;
         horizontalZ = (double)dz * strength;
      }

      return new ArcaneAbyssKomatiiteConesFeature.ConeShape(radius, length, verticalSign, horizontalX, horizontalZ);
   }

   private static BlockPos findFloorBase(WorldGenLevel level, int x, int guessY, int z) {
      int minY = Math.max(level.getMinBuildHeight() + 1, guessY - 7);
      int maxY = Math.min(level.getMaxBuildHeight() - 2, guessY + 7);
      MutableBlockPos mutable = new MutableBlockPos();

      for (int y = maxY; y >= minY; y--) {
         mutable.set(x, y, z);
         if (level.getBlockState(mutable).isAir()) {
            mutable.set(x, y - 1, z);
            if (isSolidSupport(level, mutable)) {
               return new BlockPos(x, y, z);
            }
         }
      }

      return null;
   }

   private static BlockPos findCeilingBase(WorldGenLevel level, int x, int guessY, int z) {
      int minY = Math.max(level.getMinBuildHeight() + 1, guessY - 7);
      int maxY = Math.min(level.getMaxBuildHeight() - 2, guessY + 7);
      MutableBlockPos mutable = new MutableBlockPos();

      for (int y = minY; y <= maxY; y++) {
         mutable.set(x, y, z);
         if (level.getBlockState(mutable).isAir()) {
            mutable.set(x, y + 1, z);
            if (isSolidSupport(level, mutable)) {
               return new BlockPos(x, y, z);
            }
         }
      }

      return null;
   }

   private static boolean isSolidSupport(WorldGenLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return !state.isAir() && state.isCollisionShapeFullBlock(level, pos);
   }

   private static int placeCone(WorldGenLevel level, RandomSource random, BlockPos base, ArcaneAbyssKomatiiteConesFeature.ConeShape shape, int remainingBudget) {
      if (remainingBudget <= 0) {
         return 0;
      } else {
         int placed = 0;
         MutableBlockPos mutable = new MutableBlockPos();

         for (int step = 0; step < shape.length && placed < remainingBudget; step++) {
            double t = (double)step / Math.max(1.0, (double)shape.length - 1.0);
            double centerX = (double)base.getX() + 0.5 + shape.horizontalX * (double)step;
            double centerY = (double)(base.getY() + shape.verticalSign * step);
            double centerZ = (double)base.getZ() + 0.5 + shape.horizontalZ * (double)step;
            int y = (int)Math.floor(centerY);
            if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 1) {
               break;
            }

            double rawRadius = (double)shape.radius * (1.0 - t);
            rawRadius += (random.nextDouble() - 0.5) * 0.35;
            int radius = Math.max(0, (int)Math.ceil(rawRadius));
            int cx = (int)Math.floor(centerX);
            int cz = (int)Math.floor(centerZ);
            double radiusSqr = rawRadius * rawRadius;

            for (int dx = -radius; dx <= radius && placed < remainingBudget; dx++) {
               for (int dz = -radius; dz <= radius && placed < remainingBudget; dz++) {
                  double distSqr = (double)(dx * dx + dz * dz);
                  if (!(distSqr > radiusSqr) && (radius <= 1 || !(distSqr > radiusSqr * 0.7) || random.nextInt(5) != 0)) {
                     mutable.set(cx + dx, y, cz + dz);
                     if (canPlaceConeBlock(level, mutable)) {
                        level.setBlock(mutable, KOMATIITE, 2);
                        placed++;
                     }
                  }
               }
            }
         }

         return placed;
      }
   }

   private static boolean canPlaceConeBlock(WorldGenLevel level, BlockPos pos) {
      if (pos.getY() > level.getMinBuildHeight() && pos.getY() < level.getMaxBuildHeight()) {
         BlockState state = level.getBlockState(pos);
         return state.isAir();
      } else {
         return false;
      }
   }

   private static record ConeShape(int radius, int length, int verticalSign, double horizontalX, double horizontalZ) {
   }
}
