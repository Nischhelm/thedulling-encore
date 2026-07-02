package net.mcreator.thedulling;

import net.mcreator.thedulling.world.feature.ArcaneAbyssKomatiiteConesFeature;
import net.mcreator.thedulling.world.feature.BlockyHangingPillarsFeature;
import net.mcreator.thedulling.world.feature.DeceasedTreeFeature;
import net.mcreator.thedulling.world.feature.FleshTendonFeature;
import net.mcreator.thedulling.world.feature.GorescapeSurfaceVariantFeature;
import net.mcreator.thedulling.world.feature.GorestalkPatchFeature;
import net.mcreator.thedulling.world.feature.LostExpanseIceClusterFeature;
import net.mcreator.thedulling.world.feature.ShatteredCragWallFeature;
import net.mcreator.thedulling.world.features.ManaSpringsSanctumFeature;
import net.mcreator.thedulling.world.features.ThuliteHangingFeature1;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModFeatures {
   public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, "thedulling");
   public static final RegistryObject<Feature<BlockyHangingPillarsFeature.Config>> BLOCKY_HANGING_PILLARS = FEATURES.register(
      "blocky_hanging_pillars", () -> new BlockyHangingPillarsFeature(BlockyHangingPillarsFeature.Config.CODEC)
   );
   public static final RegistryObject<Feature<?>> WYRD_MUSH_TREE = FEATURES.register("wyrd_mush_tree", WyrdMushTreeFeature::new);
   public static final RegistryObject<Feature<NoneFeatureConfiguration>> THULITE_HANGING_FEATURE = FEATURES.register(
      "thulite_hanging_feature", () -> new ThuliteHangingFeature1(NoneFeatureConfiguration.CODEC)
   );
   public static final RegistryObject<Feature<?>> SPINAL_TREE_FEATURE = FEATURES.register("spinal_tree_feature", SpinalTreeFeature::new);
   public static final RegistryObject<Feature<NoneFeatureConfiguration>> GORESTALK_PATCH = FEATURES.register(
      "gorestalk_patch", () -> new GorestalkPatchFeature(NoneFeatureConfiguration.CODEC)
   );
   public static final RegistryObject<Feature<NoneFeatureConfiguration>> FLESH_TENDON = FEATURES.register(
      "flesh_tendon", () -> new FleshTendonFeature(NoneFeatureConfiguration.CODEC)
   );
   public static final RegistryObject<Feature<NoneFeatureConfiguration>> GORESCAPE_SURFACE_VARIANT = FEATURES.register(
      "gorescape_surface_variant", () -> new GorescapeSurfaceVariantFeature(NoneFeatureConfiguration.CODEC)
   );
   public static final RegistryObject<Feature<NoneFeatureConfiguration>> LOST_EXPANSE_ICE_CLUSTER = FEATURES.register(
      "lost_expanse_ice_cluster", () -> new LostExpanseIceClusterFeature(NoneFeatureConfiguration.CODEC)
   );
   public static final RegistryObject<Feature<NoneFeatureConfiguration>> SHATTERED_CRAG_WALL = FEATURES.register(
      "shattered_crag_wall", () -> new ShatteredCragWallFeature(NoneFeatureConfiguration.CODEC)
   );
   public static final RegistryObject<Feature<?>> DECEASED_TREE = FEATURES.register(
      "deceased_tree", () -> new DeceasedTreeFeature(NoneFeatureConfiguration.CODEC)
   );
   public static final RegistryObject<Feature<NoneFeatureConfiguration>> ARCANE_ABYSS_KOMATITE_CONES = FEATURES.register(
      "arcane_abyss_komatite_cones", ArcaneAbyssKomatiiteConesFeature::new
   );
   public static final RegistryObject<Feature<NoneFeatureConfiguration>> MANA_SPRINGS_SANCTUM = FEATURES.register(
      "mana_springs_sanctum", () -> new ManaSpringsSanctumFeature(NoneFeatureConfiguration.CODEC)
   );
}
