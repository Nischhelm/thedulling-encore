package net.mcreator.thedullingmixin;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.worldgen.BurgeoningHeartDecorator;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration.TreeConfigurationBuilder;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({TreeFeatures.class})
public class TreeFeaturesMixin {
   @Redirect(
      method = {"bootstrap"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/data/worldgen/features/FeatureUtils;register(Lnet/minecraft/data/worldgen/BootstapContext;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/level/levelgen/feature/Feature;Lnet/minecraft/world/level/levelgen/feature/configurations/FeatureConfiguration;)V"
      )
   )
   private static <FC extends FeatureConfiguration, F extends Feature<FC>> void thedulling$patchBirchTrees(
      BootstapContext<ConfiguredFeature<?, ?>> context, ResourceKey<ConfiguredFeature<?, ?>> key, F feature, FC config
   ) {
      if (feature == Feature.TREE && config instanceof TreeConfiguration tree && shouldPatch(key)) {
         FC patched = (FC)appendHeartDecorator(tree);
         FeatureUtils.register(context, key, feature, patched);
         return;
      }

      FeatureUtils.register(context, key, feature, config);
   }

   private static boolean shouldPatch(ResourceKey<ConfiguredFeature<?, ?>> key) {
      return key.equals(TreeFeatures.BIRCH)
         || key.equals(TreeFeatures.BIRCH_BEES_0002)
         || key.equals(TreeFeatures.BIRCH_BEES_002)
         || key.equals(TreeFeatures.BIRCH_BEES_005)
         || key.equals(TreeFeatures.SUPER_BIRCH_BEES_0002)
         || key.equals(TreeFeatures.SUPER_BIRCH_BEES);
   }

   private static TreeConfiguration appendHeartDecorator(TreeConfiguration original) {
      List<TreeDecorator> decorators = new ArrayList<>(original.decorators);

      for (TreeDecorator decorator : decorators) {
         if (decorator instanceof BurgeoningHeartDecorator) {
            return original;
         }
      }

      decorators.add(BurgeoningHeartDecorator.INSTANCE);
      return new TreeConfigurationBuilder(original.trunkProvider, original.trunkPlacer, original.foliageProvider, original.foliagePlacer, original.minimumSize)
         .decorators(decorators)
         .build();
   }
}
