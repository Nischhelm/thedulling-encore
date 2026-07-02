package net.mcreator.thedulling.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

public class ThedullingConfiguredFeatures {
   public static final ResourceKey<ConfiguredFeature<?, ?>> ELDERWOOD_TREE = ResourceKey.create(
      Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath("thedulling", "elderwood_tree")
   );
}
