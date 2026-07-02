package net.mcreator.thedulling;

import net.mcreator.thedulling.worldgen.BurgeoningHeartDecorator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.ForgeRegistries.Keys;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public class ThedullingTreeDecoratorTypes {
   public static TreeDecoratorType<BurgeoningHeartDecorator> BURGEONING_HEART;

   @SubscribeEvent
   public static void registerTreeDecoratorTypes(RegisterEvent event) {
      event.register(Keys.TREE_DECORATOR_TYPES, helper -> {
         BURGEONING_HEART = new TreeDecoratorType(BurgeoningHeartDecorator.CODEC);
         helper.register(ResourceLocation.fromNamespaceAndPath("thedulling", "burgeoning_heart"), BURGEONING_HEART);
      });
   }
}
