package net.mcreator.thedullingmixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

public final class CoolOffWaterHooks {
   public static final TagKey<Biome> COOL_OFF = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("thedulling", "cool_off"));

   private CoolOffWaterHooks() {
   }

   public static boolean allowsWaterInUltraWarm(Level level, BlockPos pos) {
      return level.dimensionType().ultraWarm() && level.getBiome(pos).is(COOL_OFF);
   }
}
