package net.mcreator.thedulling.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingWorldVisualTickHandler {
   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            if (level.dimension().equals(Level.OVERWORLD)) {
               DullingWorldData.get(level).tickQueuedVisuals(level);
            }
         }
      }
   }
}
