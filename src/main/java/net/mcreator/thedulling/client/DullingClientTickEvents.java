package net.mcreator.thedulling.client;

import net.mcreator.thedulling.DullingFogClientState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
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
public class DullingClientTickEvents {
   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (DullingFogClientState.hasPendingUpdate()) {
            boolean inDullingChunk = DullingFogClientState.consumePendingValue();
            DullingClientData.setInDullingChunk(inDullingChunk);
         }

         DullingClientData.clientTickFailsafe();
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      DullingFogClientState.reset();
      DullingClientData.setInDullingChunk(false);
   }

   @SubscribeEvent
   public static void onLoggingIn(LoggingIn event) {
      DullingFogClientState.reset();
      DullingClientData.setInDullingChunk(false);
   }
}
