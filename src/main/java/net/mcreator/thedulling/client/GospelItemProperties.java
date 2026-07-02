package net.mcreator.thedulling.client;

import net.mcreator.thedulling.init.ThedullingModItems;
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
public class GospelItemProperties {
   private static final float FULL_DRAW_TICKS = 24.0F;

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(
         () -> {
            ItemProperties.register((Item)ThedullingModItems.GOSPEL.get(), ResourceLocation.fromNamespaceAndPath("minecraft", "pull"), (stack, level, entity, seed) -> {
               if (entity == null) {
                  return 0.0F;
               } else {
                  return entity.getUseItem() != stack ? 0.0F : (float)(stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 24.0F;
               }
            });
            ItemProperties.register(
               (Item)ThedullingModItems.GOSPEL.get(),
               ResourceLocation.fromNamespaceAndPath("minecraft", "pulling"),
               (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
            );
            ItemProperties.register(
               (Item)ThedullingModItems.ABBOT_SHIELD.get(),
               ResourceLocation.fromNamespaceAndPath("minecraft", "blocking"),
               (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
            );
         }
      );
   }
}
