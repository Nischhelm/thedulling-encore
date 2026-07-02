package net.mcreator.thedulling.network;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public class GrievingHookNetInit {
   @SubscribeEvent
   public static void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(GrievingHookNet::init);
   }
}
