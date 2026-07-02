package net.mcreator.thedulling.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public class BlockyHangingPillarsFeature extends Feature<BlockyHangingPillarsFeature.Config> {
   public BlockyHangingPillarsFeature(Codec<BlockyHangingPillarsFeature.Config> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<BlockyHangingPillarsFeature.Config> ctx) {
      WorldGenLevel level = ctx.level();
      BlockPos origin = ctx.origin();
      BlockyHangingPillarsFeature.Config cfg = (BlockyHangingPillarsFeature.Config)ctx.config();
      RandomSource chunkRand = new XoroshiroRandomSource(
         level.getSeed() ^ (long)origin.getX() * 341873128712L ^ (long)origin.getZ() * 132897987541L ^ cfg.noiseSeed()
      );
      int placed = 0;
      int minY = level.getMinBuildHeight();
      int maxY = level.getMaxBuildHeight();
      ChunkPos chunk = new ChunkPos(origin);
      int minX = chunk.getMinBlockX();
      int maxX = chunk.getMaxBlockX();
      int minZ = chunk.getMinBlockZ();
      int maxZ = chunk.getMaxBlockZ();

      for (int i = 0; i < cfg.triesPerChunk(); i++) {
         int x = minX + chunkRand.nextInt(16);
         int z = minZ + chunkRand.nextInt(16);
         int startY = Mth.clamp(origin.getY() + chunkRand.nextInt(40) - 20, minY + 4, maxY - 4);
         MutableBlockPos p = new MutableBlockPos(x, startY, z);
         boolean found = false;

         for (int dy = 0; dy < 48; dy++) {
            if (!level.isEmptyBlock(p) && level.isEmptyBlock(p.below())) {
               found = true;
               break;
            }

            p.move(0, -1, 0);
            if (p.getY() <= minY + 4) {
               break;
            }
         }

         if (found && !(chunkRand.nextDouble() > cfg.spawnChance())) {
            int len = Mth.nextInt(chunkRand, cfg.minLength(), cfg.maxLength());
            int rad = Mth.nextInt(chunkRand, cfg.minRadius(), cfg.maxRadius());
            placed += this.placePillarClipped(level, p.below(), cfg.block(), len, rad, minX, maxX, minZ, maxZ);
         }
      }

      return placed > 0;
   }

   private int placePillarClipped(WorldGenLevel level, BlockPos start, BlockState block, int length, int radius, int minX, int maxX, int minZ, int maxZ) {
      int placed = 0;
      MutableBlockPos m = new MutableBlockPos();

      for (int dy = 0; dy < length; dy++) {
         int y = start.getY() - dy;
         if (y <= level.getMinBuildHeight()) {
            break;
         }

         boolean ringPlaced = false;

         for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
               int px = start.getX() + dx;
               int pz = start.getZ() + dz;
               if (px >= minX && px <= maxX && pz >= minZ && pz <= maxZ) {
                  m.set(px, y, pz);
                  if (level.isEmptyBlock(m)) {
                     level.setBlock(m, block, 2);
                     ringPlaced = true;
                     placed++;
                  }
               }
            }
         }

         if (!ringPlaced) {
            break;
         }
      }

      return placed;
   }

   public static record Config(
      BlockState block, int triesPerChunk, int minLength, int maxLength, int minRadius, int maxRadius, double spawnChance, long noiseSeed
   ) implements FeatureConfiguration {
      public static final Codec<BlockyHangingPillarsFeature.Config> CODEC = RecordCodecBuilder.create(
         inst -> inst.group(
                  BlockState.CODEC.fieldOf("block").forGetter(BlockyHangingPillarsFeature.Config::block),
                  Codec.INT.fieldOf("tries_per_chunk").forGetter(BlockyHangingPillarsFeature.Config::triesPerChunk),
                  Codec.INT.fieldOf("min_length").forGetter(BlockyHangingPillarsFeature.Config::minLength),
                  Codec.INT.fieldOf("max_length").forGetter(BlockyHangingPillarsFeature.Config::maxLength),
                  Codec.INT.fieldOf("min_radius").forGetter(BlockyHangingPillarsFeature.Config::minRadius),
                  Codec.INT.fieldOf("max_radius").forGetter(BlockyHangingPillarsFeature.Config::maxRadius),
                  Codec.DOUBLE.fieldOf("spawn_chance").forGetter(BlockyHangingPillarsFeature.Config::spawnChance),
                  Codec.LONG.fieldOf("noise_seed").orElse(1337L).forGetter(BlockyHangingPillarsFeature.Config::noiseSeed)
               )
               .apply(inst, BlockyHangingPillarsFeature.Config::new)
      );
   }
}
