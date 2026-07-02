package net.mcreator.thedulling.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class DullingClientEvents {
   private static float dullFogBlend = 0.0F;
   private static final float FADE_TICKS = 40.0F;

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         boolean targetInDulling = DullingClientData.isInDullingChunk();
         float step = 0.025F;
         if (targetInDulling) {
            dullFogBlend = Math.min(1.0F, dullFogBlend + step);
         } else {
            dullFogBlend = Math.max(0.0F, dullFogBlend - step);
         }
      }
   }

   @SubscribeEvent
   public static void onComputeFogColor(ComputeFogColor event) {
      if (!(dullFogBlend <= 0.0F)) {
         float baseR = event.getRed();
         float baseG = event.getGreen();
         float baseB = event.getBlue();
         float targetR = 0.0F;
         float targetG = 0.0F;
         float targetB = 0.0F;
         float t = dullFogBlend;
         event.setRed(baseR + (targetR - baseR) * t);
         event.setGreen(baseG + (targetG - baseG) * t);
         event.setBlue(baseB + (targetB - baseB) * t);
      }
   }
}
