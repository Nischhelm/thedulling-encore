package net.mcreator.thedulling.init;

import net.mcreator.thedulling.client.model.ModelStratager;
import net.mcreator.thedulling.client.model.Modeltemperance_Converted;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ThedullingModModels {
   @SubscribeEvent
   public static void registerLayerDefinitions(RegisterLayerDefinitions event) {
      event.registerLayerDefinition(Modeltemperance_Converted.LAYER_LOCATION, Modeltemperance_Converted::createBodyLayer);
      event.registerLayerDefinition(ModelStratager.LAYER_LOCATION, ModelStratager::createBodyLayer);
   }
}
