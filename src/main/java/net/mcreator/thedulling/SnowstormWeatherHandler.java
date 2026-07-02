package net.mcreator.thedulling;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class SnowstormWeatherHandler {
   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel serverLevel) {
            if (SnowstormState.isActive()) {
               if (serverLevel.dimension().equals(Level.OVERWORLD)) {
                  serverLevel.setWeatherParameters(0, 6000, true, true);
               }
            }
         }
      }
   }
}
