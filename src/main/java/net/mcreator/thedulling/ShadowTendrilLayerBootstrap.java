package net.mcreator.thedulling;

import net.mcreator.thedulling.client.ShadowTendrilLayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ShadowTendrilLayerBootstrap {
   @SubscribeEvent
   public static void onAddLayers(AddLayers event) {
      for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
         if (type != EntityType.PLAYER) {
            try {
               LivingEntityRenderer renderer = event.getRenderer(type);
               if (renderer != null) {
                  renderer.addLayer(new ShadowTendrilLayer(renderer));
               }
            } catch (ClassCastException var5) {
            }
         }
      }

      for (String skin : event.getSkins()) {
         try {
            LivingEntityRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
               renderer.addLayer(new ShadowTendrilLayer(renderer));
            }
         } catch (ClassCastException var4) {
         }
      }
   }
}
