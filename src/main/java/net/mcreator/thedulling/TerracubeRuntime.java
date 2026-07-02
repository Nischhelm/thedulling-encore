package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import net.mcreator.thedulling.entity.ProbeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

public final class TerracubeRuntime {
   private static final String TAG_PALETTE_MODE = "thedulling_palette_mode";
   private static final String TAG_VEIN_FULL_COUNT = "thedulling_vein_full_count";
   private static final double VEIN_TOP_EXCLUSION_HALF_ANGLE_DEG = 60.0;
   private static final double VEIN_MAX_UP_DOT = Math.cos(Math.toRadians(60.0));
   private static final TagKey<Block> DULLBLOCK_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("minecraft", "dullblock"));
   private static final String TAG_VEIN_SEED = "thedulling_vein_seed";
   private static final double VEIN_AVG_ARC_SPACING_BLOCKS = 5.5;
   private static final double VEIN_JITTER_FRACTION = 0.35;
   private static final double VEIN_WIGGLE_CHANCE = 0.35;
   private static final double GOLDEN_ANGLE = 2.3999632297286535;
   private static final int[] VEIN_R2_X;
   private static final int[] VEIN_R2_Y;
   private static final int[] VEIN_R2_Z;
   private static final int[] VEIN_R1_X;
   private static final int[] VEIN_R1_Y;
   private static final int[] VEIN_R1_Z;
   private static final int[] VEIN_R0_X = new int[]{0};
   private static final int[] VEIN_R0_Y = new int[]{0};
   private static final int[] VEIN_R0_Z = new int[]{0};

   private TerracubeRuntime() {
   }

   private static int getPaletteMode(ProbeEntity cube) {
      return cube.getPersistentData().getInt("thedulling_palette_mode");
   }

   private static int rollAndStorePaletteMode(ProbeEntity cube, RandomSource random) {
      int mode = 0;
      if (random.nextInt(4) == 0) {
         mode = random.nextBoolean() ? 1 : 2;
      }

      cube.getPersistentData().putInt("thedulling_palette_mode", mode);
      return mode;
   }

   private static int[][] buildOffsetsBall(int r) {
      int r2 = r * r;
      ArrayList<int[]> tmp = new ArrayList<>();

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               int d2 = dx * dx + dy * dy + dz * dz;
               if (d2 <= r2) {
                  tmp.add(new int[]{dx, dy, dz, d2});
               }
            }
         }
      }

      tmp.sort(Comparator.comparingInt(ax -> ax[3]));
      int[] xs = new int[tmp.size()];
      int[] ys = new int[tmp.size()];
      int[] zs = new int[tmp.size()];

      for (int i = 0; i < tmp.size(); i++) {
         int[] a = tmp.get(i);
         xs[i] = a[0];
         ys[i] = a[1];
         zs[i] = a[2];
      }

      return new int[][]{xs, ys, zs};
   }

   private static long mix64(long z) {
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      return z ^ z >>> 31;
   }

   private static double unitDouble(long x) {
      return (double)(x >>> 11) * 1.110223E-16F;
   }

   private static double jitterSigned(long seed, int idx) {
      long m = mix64(seed + (long)idx * -7046029254386353131L);
      return unitDouble(m) - 0.5;
   }

   private static int veinThicknessRadius(int step, int maxLen) {
      double frac = 1.0 - (double)step / (double)maxLen;
      if (frac > 0.66) {
         return 2;
      } else {
         return frac > 0.33 ? 1 : 0;
      }
   }

   private static void buildVeinDirection(int candidateIndex, int fullCount, long seed, double[] out) {
      double n = (double)fullCount;
      double i = (double)candidateIndex;
      double t = (i + 0.5) / n;
      double y = 1.0 - 2.0 * t;
      double rXZ = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      double theta = 2.3999632297286535 * i;
      theta += jitterSigned(seed ^ -6510615555426900571L, candidateIndex) * 0.35;
      y += jitterSigned(seed ^ 6510615555426900570L, candidateIndex) * 0.08;
      double x = Math.cos(theta) * rXZ;
      double z = Math.sin(theta) * rXZ;
      double len = Math.sqrt(x * x + y * y + z * z);
      if (len < 1.0E-9) {
         x = 1.0;
         y = 0.0;
         z = 0.0;
         len = 1.0;
      }

      out[0] = x / len;
      out[1] = y / len;
      out[2] = z / len;
   }

   private static boolean isAllowedVeinDirection(double normalizedY) {
      return normalizedY <= VEIN_MAX_UP_DOT;
   }

   private static int countAcceptedVeinCandidates(int fullCount, long seed) {
      int accepted = 0;
      int validOrdinal = 0;
      double[] dir = new double[3];

      for (int idx = 0; idx < fullCount; idx++) {
         buildVeinDirection(idx, fullCount, seed, dir);
         if (isAllowedVeinDirection(dir[1])) {
            if ((validOrdinal & 1) == 0) {
               accepted++;
            }

            validOrdinal++;
         }
      }

      return accepted;
   }

   private static int findNextAcceptedVeinCandidate(int afterCandidateIndex, int fullCount, long seed) {
      int validOrdinal = 0;
      double[] dir = new double[3];

      for (int idx = 0; idx < fullCount; idx++) {
         buildVeinDirection(idx, fullCount, seed, dir);
         if (isAllowedVeinDirection(dir[1])) {
            boolean accepted = (validOrdinal & 1) == 0;
            validOrdinal++;
            if (accepted && idx > afterCandidateIndex) {
               return idx;
            }
         }
      }

      return fullCount;
   }

   private static BlockPos computeVeinCenter(BlockPos origin, int sphereRadius, int veinStep, int candidateIndex, int fullCount, long seed) {
      double[] dir = new double[3];
      buildVeinDirection(candidateIndex, fullCount, seed, dir);
      double x = dir[0];
      double y = dir[1];
      double z = dir[2];
      double dist = (double)(sphereRadius + veinStep);
      int offX = (int)Math.round(x * dist);
      int offY = (int)Math.round(y * dist);
      int offZ = (int)Math.round(z * dist);
      BlockPos center = origin.offset(offX, offY, offZ);
      double w = jitterSigned(seed, candidateIndex * 10000 + veinStep);
      if (Math.abs(w) > 0.65) {
         int side = w > 0.0 ? 1 : -1;
         double ax = 0.0;
         double ay = 1.0;
         double az = 0.0;
         if (Math.abs(y) > 0.9) {
            ax = 1.0;
            ay = 0.0;
            az = 0.0;
         }

         double tx = y * az - z * ay;
         double ty = z * ax - x * az;
         double tz = x * ay - y * ax;
         double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
         if (tl > 1.0E-9) {
            tx /= tl;
            ty /= tl;
            tz /= tl;
            center = center.offset((int)Math.round(tx * (double)side), (int)Math.round(ty * (double)side), (int)Math.round(tz * (double)side));
         }
      }

      return center;
   }

   private static boolean hasDullblockAnchorAtBase(ServerLevel level, BlockPos baseCenter) {
      for (int i = 0; i < VEIN_R2_X.length; i++) {
         BlockPos p = baseCenter.offset(VEIN_R2_X[i], VEIN_R2_Y[i], VEIN_R2_Z[i]);
         if (level.isLoaded(p) && level.getBlockState(p).is(DULLBLOCK_TAG)) {
            return true;
         }
      }

      return false;
   }

   private static void beginVeins(ProbeEntity cube, ServerLevel level) {
      int r = 9;
      int maxLen = r * 2;
      if (r > 0 && maxLen > 0) {
         double s = 5.5;
         int fullCandidateCount = (int)Math.round((Math.PI * 4) * (double)r * (double)r / (s * s));
         fullCandidateCount = Mth.clamp(fullCandidateCount, 32, 600);
         cube.veining = true;
         cube.veinStep = 0;
         cube.veinLocalIndex = 0;
         cube.veinBlocksPerTick = Math.max(1, cube.spreadBlocksPerTick);
         level.getRandom();
         long seed = level.getRandom().nextLong();
         cube.getPersistentData().putLong("thedulling_vein_seed", seed);
         cube.getPersistentData().putInt("thedulling_vein_full_count", fullCandidateCount);
         int acceptedCount = countAcceptedVeinCandidates(fullCandidateCount, seed);
         cube.veinCount = acceptedCount;
         if (acceptedCount <= 0) {
            cube.veining = false;
            cube.veinCount = 0;
         } else {
            cube.veinIndex = findNextAcceptedVeinCandidate(-1, fullCandidateCount, seed);
            if (cube.veinIndex >= fullCandidateCount) {
               cube.veining = false;
               cube.veinCount = 0;
            }
         }
      } else {
         cube.veining = false;
         cube.veinCount = 0;
      }
   }

   private static void finishAllAndDiscard(ProbeEntity cube, ServerLevel level, int paletteMode) {
      cube.spreadFinished = true;
      cube.veining = false;
      TerracubeStructures.buildRandomStructures(level, cube.spreadOrigin, 9, 9, paletteMode);
      TerracubeNbtPlacement.tryPlacePostSpreadStructure(level, cube.spreadOrigin, 9, paletteMode);
      cube.discard();
   }

   private static void doVeinTick(ProbeEntity cube, ServerLevel level, RandomSource random, boolean isOverworld, int paletteMode) {
      if (!cube.veining) {
         finishAllAndDiscard(cube, level, paletteMode);
      } else {
         int r = 9;
         int maxLen = r * 2;
         if (cube.veinCount <= 0) {
            finishAllAndDiscard(cube, level, paletteMode);
         } else {
            long seed = cube.getPersistentData().getLong("thedulling_vein_seed");
            int fullCount = cube.getPersistentData().getInt("thedulling_vein_full_count");
            if (fullCount <= 0) {
               finishAllAndDiscard(cube, level, paletteMode);
            } else {
               int processed = 0;
               int limit = Math.min(cube.veinBlocksPerTick, 500);

               while (processed < limit) {
                  if (cube.veinIndex >= fullCount) {
                     finishAllAndDiscard(cube, level, paletteMode);
                     return;
                  }

                  if (cube.veinStep == 0 && cube.veinLocalIndex == 0) {
                     BlockPos baseCenter = computeVeinCenter(cube.spreadOrigin, r, 0, cube.veinIndex, fullCount, seed);
                     if (!hasDullblockAnchorAtBase(level, baseCenter)) {
                        cube.veinStep = 0;
                        cube.veinLocalIndex = 0;
                        cube.veinIndex = findNextAcceptedVeinCandidate(cube.veinIndex, fullCount, seed);
                        continue;
                     }
                  }

                  BlockPos center = computeVeinCenter(cube.spreadOrigin, r, cube.veinStep, cube.veinIndex, fullCount, seed);
                  int thick = veinThicknessRadius(cube.veinStep, maxLen);
                  int[] xs;
                  int[] ys;
                  int[] zs;
                  if (thick >= 2) {
                     xs = VEIN_R2_X;
                     ys = VEIN_R2_Y;
                     zs = VEIN_R2_Z;
                  } else if (thick == 1) {
                     xs = VEIN_R1_X;
                     ys = VEIN_R1_Y;
                     zs = VEIN_R1_Z;
                  } else {
                     xs = VEIN_R0_X;
                     ys = VEIN_R0_Y;
                     zs = VEIN_R0_Z;
                  }

                  while (processed < limit && cube.veinLocalIndex < xs.length) {
                     BlockPos p = center.offset(xs[cube.veinLocalIndex], ys[cube.veinLocalIndex], zs[cube.veinLocalIndex]);
                     cube.veinLocalIndex++;
                     processed++;
                     if (level.isLoaded(p)) {
                        TerracubeCorruption.placeVeinPosition(level, p, isOverworld, random, paletteMode);
                     }
                  }

                  if (cube.veinLocalIndex >= xs.length) {
                     cube.veinLocalIndex = 0;
                     cube.veinStep++;
                     if (cube.veinStep >= maxLen) {
                        cube.veinStep = 0;
                        cube.veinIndex = findNextAcceptedVeinCandidate(cube.veinIndex, fullCount, seed);
                     }
                  }
               }
            }
         }
      }
   }

   public static void explodeConvertAndBeginSpread(ProbeEntity cube) {
      if (!cube.level().isClientSide) {
         if (cube.level() instanceof ServerLevel serverLevel) {
            if (!cube.spreading) {
               double x = cube.getX();
               double y = cube.getY(0.5);
               double z = cube.getZ();
               serverLevel.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.2F, 0.9F);
               serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
               serverLevel.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 24, 1.0, 0.6, 1.0, 0.15);
               float r = 9.0F;
               AABB box = new AABB(x - (double)r, y - (double)r, z - (double)r, x + (double)r, y + (double)r, z + (double)r);

               for (LivingEntity le : cube.level().getEntitiesOfClass(LivingEntity.class, box)) {
                  if (le.isAlive() && !(le.distanceToSqr(x, y, z) > (double)(r * r)) && !TerracubeUtil.isDull(le)) {
                     DamageSource src;
                     try {
                        src = cube.damageSources().explosion(cube, null);
                     } catch (Throwable var15) {
                        src = cube.damageSources().generic();
                     }

                     le.hurt(src, 9.0F);
                  }
               }

               RandomSource random = serverLevel.getRandom();
               int mode;
               if (cube.isUnderWater()) {
                  mode = 3;
               } else {
                  mode = rollAndStorePaletteMode(cube, random);
               }

               cube.getPersistentData().putInt("thedulling_palette_mode", mode);
               cube.spreading = true;
               cube.spreadFinished = false;
               cube.spreadOrigin = cube.blockPosition();
               cube.spreadIndex = 0;
               int total = ProbeEntity.SPREAD_OFF_X.length;
               cube.spreadBlocksPerTick = Math.max(1, (int)Math.ceil((double)total / 12000.0));
               cube.veining = false;
               cube.veinCount = 0;
               cube.veinIndex = 0;
               cube.veinStep = 0;
               cube.veinLocalIndex = 0;
               cube.veinBlocksPerTick = cube.spreadBlocksPerTick;
               cube.setDeltaMovement(0.0, 0.0, 0.0);
               cube.setNoGravity(true);
            }
         }
      }
   }

   public static void doSpreadTick(ProbeEntity cube, ServerLevel serverLevel) {
      if (cube.spreading) {
         RandomSource random = serverLevel.getRandom();
         boolean isOverworld = serverLevel.dimension().equals(Level.OVERWORLD);
         int paletteMode = getPaletteMode(cube);
         if (cube.spreadFinished) {
            doVeinTick(cube, serverLevel, random, isOverworld, paletteMode);
         } else {
            int processed = 0;
            int limit = Math.min(cube.spreadBlocksPerTick, 500);

            while (processed < limit && cube.spreadIndex < ProbeEntity.SPREAD_OFF_X.length) {
               BlockPos pos = cube.spreadOrigin
                  .offset(ProbeEntity.SPREAD_OFF_X[cube.spreadIndex], ProbeEntity.SPREAD_OFF_Y[cube.spreadIndex], ProbeEntity.SPREAD_OFF_Z[cube.spreadIndex]);
               cube.spreadIndex++;
               processed++;
               if (serverLevel.isLoaded(pos)) {
                  TerracubeCorruption.convertOnePosition(serverLevel, pos, isOverworld, random, paletteMode);
               }
            }

            if (cube.spreadIndex >= ProbeEntity.SPREAD_OFF_X.length) {
               cube.spreadFinished = true;
               beginVeins(cube, serverLevel);
            }
         }
      }
   }

   static {
      int[][] r2 = buildOffsetsBall(2);
      VEIN_R2_X = r2[0];
      VEIN_R2_Y = r2[1];
      VEIN_R2_Z = r2[2];
      int[][] r1 = buildOffsetsBall(1);
      VEIN_R1_X = r1[0];
      VEIN_R1_Y = r1[1];
      VEIN_R1_Z = r1[2];
   }
}
