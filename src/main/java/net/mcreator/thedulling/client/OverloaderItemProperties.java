package net.mcreator.thedulling.client;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.item.OverloaderItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class OverloaderItemProperties {
   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(
         () -> {
            ItemProperties.register(
               (Item)ThedullingModItems.OVERLOADER.get(),
               ResourceLocation.fromNamespaceAndPath("minecraft", "pull"),
               (stack, level, entity, seed) -> {
                  if (entity == null) {
                     return 0.0F;
                  } else {
                     return entity.getUseItem() != stack
                        ? 0.0F
                        : (float)(stack.getUseDuration() - entity.getUseItemRemainingTicks()) / (float)OverloaderItem.getChargeDuration(stack);
                  }
               }
            );
            ItemProperties.register((Item)ThedullingModItems.OVERLOADER.get(), ResourceLocation.fromNamespaceAndPath("minecraft", "pulling"), (stack, level, entity, seed) -> {
               if (entity == null) {
                  return 0.0F;
               } else if (entity.getUseItem() != stack) {
                  return 0.0F;
               } else {
                  int loaded = OverloaderItem.getLoadedCount(stack);
                  if (loaded <= 0) {
                     return 1.0F;
                  } else {
                     return loaded < 3 && entity.isCrouching() ? 1.0F : 0.0F;
                  }
               }
            });
            ItemProperties.register(
               (Item)ThedullingModItems.OVERLOADER.get(),
               ResourceLocation.fromNamespaceAndPath("minecraft", "charged"),
               (stack, level, entity, seed) -> OverloaderItem.getLoadedCount(stack) > 0 ? 1.0F : 0.0F
            );
            ItemProperties.register((Item)ThedullingModItems.OVERLOADER.get(), ResourceLocation.fromNamespaceAndPath("minecraft", "firework"), (stack, level, entity, seed) -> 0.0F);
            ItemProperties.register(
               (Item)ThedullingModItems.OVERLOADER.get(),
               ResourceLocation.fromNamespaceAndPath("thedulling", "overload"),
               (stack, level, entity, seed) -> OverloaderItem.getOverloadRatio(stack)
            );
         }
      );
   }
}
