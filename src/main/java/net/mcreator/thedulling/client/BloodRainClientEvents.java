package net.mcreator.thedulling.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public class BloodRainClientEvents {
   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         BloodRainClientState.clientTick();
         BloodRainSoundHandler.clientTick();
         BloodRainSplashHandler.clientTick();
      }
   }
}
