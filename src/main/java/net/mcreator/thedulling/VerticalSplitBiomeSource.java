package net.mcreator.thedulling;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate.Sampler;

public class VerticalSplitBiomeSource extends BiomeSource {
   public static final Codec<VerticalSplitBiomeSource> CODEC = RecordCodecBuilder.create(
      instance -> instance.group(
               Biome.CODEC.fieldOf("top_biome").forGetter(s -> s.topBiome),
               Biome.CODEC.fieldOf("bottom_biome").forGetter(s -> s.bottomBiome),
               Codec.INT.fieldOf("split_y").forGetter(s -> s.splitY)
            )
            .apply(instance, VerticalSplitBiomeSource::new)
   );
   private final Holder<Biome> topBiome;
   private final Holder<Biome> bottomBiome;
   private final int splitY;

   public VerticalSplitBiomeSource(Holder<Biome> topBiome, Holder<Biome> bottomBiome, int splitY) {
      this.topBiome = topBiome;
      this.bottomBiome = bottomBiome;
      this.splitY = splitY;
   }

   protected Stream<Holder<Biome>> collectPossibleBiomes() {
      return Stream.of(this.topBiome, this.bottomBiome);
   }

   public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Sampler sampler) {
      int blockY = QuartPos.toBlock(quartY);
      return blockY >= this.splitY ? this.topBiome : this.bottomBiome;
   }

   protected Codec<? extends BiomeSource> codec() {
      return CODEC;
   }
}
