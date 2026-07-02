package net.mcreator.thedulling;

import com.mojang.serialization.Codec;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class WyrdMushTreeFeature extends Feature<NoneFeatureConfiguration> {
   public WyrdMushTreeFeature() {
      super(Codec.unit(NoneFeatureConfiguration.INSTANCE));
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
      WorldGenLevel level = ctx.level();
      RandomSource rand = ctx.random();
      BlockPos origin = ctx.origin().immutable();
      BlockPos floor = findFloorOnSwardstone(level, origin);
      boolean upsideDown = false;
      BlockPos base;
      if (floor != null) {
         base = floor;
      } else {
         BlockPos ceiling = findCeilingOnBloomstone(level, origin);
         if (ceiling == null) {
            return false;
         }

         upsideDown = true;
         base = ceiling;
      }

      BlockState LOG = (BlockState)((Block)ThedullingModBlocks.WYRD_LOG.get()).defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y);
      BlockState BLOOM = ((Block)ThedullingModBlocks.WYRD_BLOOM.get()).defaultBlockState();
      boolean isGiant = !upsideDown && rand.nextFloat() < 0.08F;
      boolean isBulb = !isGiant && rand.nextFloat() < 0.06F;
      if (isGiant) {
         return this.placeGiant(level, rand, base, LOG, BLOOM);
      } else {
         return isBulb ? this.placeBulb(level, rand, base, LOG, BLOOM, upsideDown) : this.placeNormal(level, rand, base, LOG, BLOOM, upsideDown);
      }
   }

   private boolean placeBulb(WorldGenLevel level, RandomSource rand, BlockPos base, BlockState LOG, BlockState BLOOM, boolean upsideDown) {
      int stemH = randRange(rand, 9, 18);
      int domeR = randRange(rand, 5, 8);
      int stemRadiusBase = rand.nextFloat() < 0.35F ? 2 : 1;
      if (!checkColumnSpace(level, base, stemH, upsideDown)) {
         return false;
      } else {
         BlockPos domeCenter = endPos(base, stemH, upsideDown);
         if (!checkHemisphereSpace(level, domeCenter, domeR, upsideDown)) {
            return false;
         } else {
            double dx = 0.0;
            double dz = 0.0;
            double amp = 0.15 + rand.nextDouble() * 0.25;
            double theta = rand.nextDouble() * Math.PI * 2.0;

            for (int i = 0; i < stemH; i++) {
               int y = upsideDown ? -i - 1 : i + 1;
               theta += (rand.nextDouble() - 0.5) * 0.22;
               dx += Math.cos(theta) * amp * 0.22;
               dz += Math.sin(theta) * amp * 0.22;
               BlockPos center = base.offset((int)Math.round(dx), y, (int)Math.round(dz));
               int r = i < 2 ? stemRadiusBase : 1;
               placeFilledDisc(level, center, r, LOG);
            }

            placeHemisphere(level, domeCenter, domeR, BLOOM, upsideDown);
            placeFilledDisc(level, domeCenter, Math.max(1, domeR - 2), BLOOM);
            int vineMin = 2;
            int vineMax = 6;
            double chance = 0.22;
            BlockPos bottomDiscCenter = upsideDown ? domeCenter : domeCenter;
            int bottomDiscR = Math.max(2, domeR - 1);
            generateSwardcreepUnderDisc(level, rand, bottomDiscCenter, bottomDiscR, vineMin, vineMax, chance);
            return true;
         }
      }
   }

   private static void placeHemisphere(WorldGenLevel level, BlockPos center, int r, BlockState state, boolean upsideDown) {
      int yDir = upsideDown ? -1 : 1;

      for (int dy = 0; dy <= r; dy++) {
         int y = dy * yDir;
         int rr = (int)Math.floor(Math.sqrt((double)Math.max(0, r * r - dy * dy)));
         BlockPos layer = center.offset(0, y, 0);

         for (int dx = -rr; dx <= rr; dx++) {
            for (int dz = -rr; dz <= rr; dz++) {
               if (dx * dx + dz * dz <= rr * rr) {
                  BlockPos p = layer.offset(dx, 0, dz);
                  if (isAirish(level, p)) {
                     level.setBlock(p, state, 2);
                  }
               }
            }
         }
      }
   }

   private static boolean checkHemisphereSpace(WorldGenLevel level, BlockPos center, int r, boolean upsideDown) {
      int yDir = upsideDown ? -1 : 1;

      for (int dy = 0; dy <= r; dy++) {
         int rr = (int)Math.floor(Math.sqrt((double)Math.max(0, r * r - dy * dy)));
         BlockPos layer = center.offset(0, dy * yDir, 0);

         for (int dx = -rr; dx <= rr; dx++) {
            for (int dz = -rr; dz <= rr; dz++) {
               if (dx * dx + dz * dz <= rr * rr && !isAirish(level, layer.offset(dx, 0, dz))) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private boolean placeNormal(WorldGenLevel level, RandomSource rand, BlockPos base, BlockState LOG, BlockState BLOOM, boolean upsideDown) {
      int h = randRange(rand, 7, 18);
      int rOuter = 4 + rand.nextInt(2);
      int rInner = Math.max(2, rOuter - 2);
      if (!checkColumnSpace(level, base, h, upsideDown)) {
         return false;
      } else {
         BlockPos capCenter = endPos(base, h, upsideDown);
         if (!checkDiscSpace(level, capCenter, rOuter)) {
            return false;
         } else {
            double dx = 0.0;
            double dz = 0.0;
            double driftAmp = 0.25 + rand.nextDouble() * 0.6;
            double theta = rand.nextDouble() * Math.PI * 2.0;

            for (int i = 0; i < h; i++) {
               int y = upsideDown ? -i - 1 : i + 1;
               int radius = this.trunkRadiusNormal(i, h, rand);
               theta += (rand.nextDouble() - 0.5) * 0.35;
               dx += Math.cos(theta) * driftAmp * 0.35;
               dz += Math.sin(theta) * driftAmp * 0.35;
               BlockPos layerCenter = base.offset((int)Math.round(dx), y, (int)Math.round(dz));
               placeFilledDisc(level, layerCenter, radius, LOG);
            }

            placeDisc(level, capCenter, rOuter, BLOOM);
            placeDisc(level, capCenter.above(upsideDown ? -1 : 1), Math.max(1, rInner), BLOOM);
            placeDisc(level, capCenter.above(upsideDown ? -2 : 2), rOuter, BLOOM);
            BlockPos bottomCap = upsideDown ? capCenter.above(-2) : capCenter;
            generateSwardcreepUnderDisc(level, rand, bottomCap, rOuter, 2, 7, 0.28);
            return true;
         }
      }
   }

   private int trunkRadiusNormal(int i, int h, RandomSource rand) {
      float t = (float)i / (float)Math.max(1, h);
      float base = 1.2F + 0.5F * (float)Math.sin((double)t * Math.PI);
      base += (rand.nextFloat() - 0.5F) * 0.35F;
      return Mth.clamp(Math.round(base), 1, 2);
   }

   private boolean placeGiant(WorldGenLevel level, RandomSource rand, BlockPos base, BlockState LOG, BlockState BLOOM) {
      int h = randRange(rand, 22, 36);
      int topOuter = 8 + rand.nextInt(4);
      int topInner = Math.max(3, topOuter - 3);
      if (!checkColumnSpace(level, base, h, false)) {
         return false;
      } else {
         double dx = 0.0;
         double dz = 0.0;
         double driftAmp = 0.2 + rand.nextDouble() * 0.4;
         double theta = rand.nextDouble() * Math.PI * 2.0;
         int rBase = 4 + rand.nextInt(2);
         int shelfCount = 2 + rand.nextInt(3);
         int[] shelves = new int[shelfCount];

         for (int k = 0; k < shelfCount; k++) {
            shelves[k] = 4 + rand.nextInt(Math.max(2, h - 10));
         }

         for (int i = 0; i < h; i++) {
            theta += (rand.nextDouble() - 0.5) * 0.28;
            dx += Math.cos(theta) * driftAmp * 0.3;
            dz += Math.sin(theta) * driftAmp * 0.3;
            BlockPos var33 = base.above(i + 1).offset((int)Math.round(dx), 0, (int)Math.round(dz));
            float t = (float)i / (float)h;
            float inv = 1.0F - t;
            float baseR = 1.5F + inv * ((float)rBase - 1.5F);
            baseR += (float)((rand.nextDouble() - 0.5) * 0.5);
            int r = Mth.clamp(Math.round(baseR), 2, 5);
            placeFilledDisc(level, var33, r, LOG);

            for (int sh : shelves) {
               if (i == sh) {
                  Direction dir = Plane.HORIZONTAL.getRandomDirection(rand);
                  int shelfR = 3 + rand.nextInt(2);
                  BlockPos shelfCenter = var33.relative(dir, Math.max(1, r) + 1);
                  placeDisc(level, shelfCenter, shelfR, BLOOM);
               }
            }
         }

         BlockPos capCenter = base.above(h).offset((int)Math.round(dx * 0.35), 0, (int)Math.round(dz * 0.35));
         if (!checkDiscSpace(level, capCenter, topOuter)) {
            return false;
         } else {
            placeDisc(level, capCenter, topOuter, BLOOM);
            placeDisc(level, capCenter.above(1), topInner, BLOOM);
            placeDisc(level, capCenter.above(2), topOuter, BLOOM);
            generateSwardcreepUnderDisc(level, rand, capCenter, topOuter, 3, 12, 0.34);
            return true;
         }
      }
   }

   private static BlockPos endPos(BlockPos base, int h, boolean upsideDown) {
      return upsideDown ? base.below(h + 1) : base.above(h);
   }

   private static void placeFilledDisc(WorldGenLevel level, BlockPos center, int r, BlockState state) {
      if (r > 0) {
         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               if (dx * dx + dz * dz <= r * r) {
                  BlockPos p = center.offset(dx, 0, dz);
                  if (isAirish(level, p)) {
                     level.setBlock(p, state, 2);
                  }
               }
            }
         }
      }
   }

   private static void placeDisc(WorldGenLevel level, BlockPos center, int r, BlockState state) {
      if (r > 0) {
         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               if (dx * dx + dz * dz <= r * r) {
                  BlockPos p = center.offset(dx, 0, dz);
                  if (isReplaceableForBloom(level, p)) {
                     level.setBlock(p, state, 2);
                  }
               }
            }
         }
      }
   }

   private static boolean isAirish(WorldGenLevel level, BlockPos pos) {
      BlockState s = level.getBlockState(pos);
      return s.isAir() || s.getFluidState().isEmpty() && s.canBeReplaced();
   }

   private static int randRange(RandomSource r, int a, int b) {
      return a + r.nextInt(b - a + 1);
   }

   private static BlockPos findFloorOnSwardstone(WorldGenLevel level, BlockPos start) {
      Block sward = (Block)ThedullingModBlocks.SWARDSTONE.get();
      MutableBlockPos cursor = start.mutable();

      for (int i = 0; i < 64 && cursor.getY() > level.getMinBuildHeight(); i++) {
         if (isAirish(level, cursor) && level.getBlockState(cursor.below()).is(sward)) {
            return cursor.below();
         }

         cursor.move(0, -1, 0);
      }

      return null;
   }

   private static BlockPos findCeilingOnBloomstone(WorldGenLevel level, BlockPos start) {
      Block bloomstone = (Block)ThedullingModBlocks.BLOOMSTONE.get();
      MutableBlockPos cursor = start.mutable();

      for (int i = 0; i < 64 && cursor.getY() < level.getMaxBuildHeight() - 1; i++) {
         if (isAirish(level, cursor) && level.getBlockState(cursor.above()).is(bloomstone)) {
            return cursor.above();
         }

         cursor.move(0, 1, 0);
      }

      return null;
   }

   private static boolean checkColumnSpace(WorldGenLevel level, BlockPos base, int h, boolean upsideDown) {
      int yStep = upsideDown ? -1 : 1;
      int yStart = upsideDown ? -1 : 1;

      for (int i = 0; i < h; i++) {
         BlockPos layer = base.offset(0, yStart + i * yStep, 0);

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (!isAirish(level, layer.offset(dx, 0, dz))) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean isReplaceableForBloom(WorldGenLevel level, BlockPos p) {
      BlockState s = level.getBlockState(p);
      return !s.isAir() && (!s.getFluidState().isEmpty() || !s.canBeReplaced()) ? s.is((Block)ThedullingModBlocks.WYRD_LOG.get()) : true;
   }

   private static boolean checkDiscSpace(WorldGenLevel level, BlockPos center, int rOuter) {
      for (int y = 0; y <= 2; y++) {
         BlockPos c = center.above(y);
         int rr = y == 1 ? Math.max(1, rOuter - 2) : rOuter;

         for (int dx = -rr; dx <= rr; dx++) {
            for (int dz = -rr; dz <= rr; dz++) {
               if (dx * dx + dz * dz <= rr * rr && !isReplaceableForBloom(level, c.offset(dx, 0, dz))) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static void generateSwardcreepUnderDisc(
      WorldGenLevel level, RandomSource rand, BlockPos discCenter, int radius, int lenMin, int lenMax, double chance
   ) {
      Block head = (Block)ThedullingModBlocks.SWARDCREEP.get();
      Block body = (Block)ThedullingModBlocks.SWARDCREEP_PLANT.get();
      int minY = level.getMinBuildHeight();

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dz * dz <= radius * radius && !(rand.nextDouble() > chance)) {
               BlockPos anchor = discCenter.offset(dx, 0, dz);
               BlockPos p = anchor.below();
               if (level.getBlockState(anchor).is((Block)ThedullingModBlocks.WYRD_BLOOM.get()) && p.getY() > minY && isAirish(level, p)) {
                  int len = randRange(rand, lenMin, lenMax);
                  BlockPos last = p;
                  boolean placedAny = false;

                  for (int i = 1; i < len && isAirish(level, p); i++) {
                     level.setBlock(p, body.defaultBlockState(), 2);
                     placedAny = true;
                     last = p;
                     p = p.below();
                     if (p.getY() <= minY) {
                        break;
                     }
                  }

                  if (!placedAny) {
                     level.setBlock(anchor.below(), head.defaultBlockState(), 2);
                  } else {
                     level.setBlock(last, head.defaultBlockState(), 2);
                  }
               }
            }
         }
      }
   }
}
