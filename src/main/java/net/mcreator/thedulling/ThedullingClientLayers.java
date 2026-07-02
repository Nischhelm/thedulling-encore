package net.mcreator.thedulling;

import net.mcreator.thedulling.client.RobeOfEquilibriumElytraLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ThedullingClientLayers {
   @SubscribeEvent
   public static void addLayers(AddLayers event) {
      for (String skin : event.getSkins()) {
         PlayerRenderer renderer = (PlayerRenderer)event.getSkin(skin);
         if (renderer != null) {
            renderer.addLayer(new RobeOfEquilibriumElytraLayer(renderer, event.getEntityModels()));
         }
      }
   }
}
