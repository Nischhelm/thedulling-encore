package net.mcreator.thedulling;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.ForgeRegistries.Keys;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public class ThedullingModLootModifiers {
   @SubscribeEvent
   public static void register(RegisterEvent event) {
      event.register(Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, helper -> {
         helper.register(ResourceLocation.fromNamespaceAndPath("thedulling", "elderwood_birch_leaf"), ElderwoodBirchLeafLootModifier.CODEC.get());
         helper.register(ResourceLocation.fromNamespaceAndPath("thedulling", "ghast_torment_shard"), GhastTormentShardLootModifier.CODEC.get());
         helper.register(ResourceLocation.fromNamespaceAndPath("thedulling", "end_city_chaos_shard"), EndCityChaosShardLootModifier.CODEC.get());
      });
   }
}
