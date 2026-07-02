package net.mcreator.thedulling.client;

import net.mcreator.thedulling.OverworldBiomeCache;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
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
public class DullingClientTickHandler {
   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         boolean inOverworld = mc.level != null && mc.level.dimension().equals(Level.OVERWORLD);
         OverworldBiomeCache.setClientInOverworld(inOverworld);
         DullingClientData.clientTickFailsafe();
      }
   }
}
