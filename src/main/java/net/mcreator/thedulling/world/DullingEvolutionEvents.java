package net.mcreator.thedulling.world;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingEvolutionEvents {
   @SubscribeEvent
   public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide()) {
         if (event.getEntity() instanceof LivingEntity le) {
            if (DullingEvolutionManager.isDull(le)) {
               MinecraftServer server = ((ServerLevel)event.getLevel()).getServer();
               DullingEvolutionManager.applyAllEvolutions(server, le);
            }
         }
      }
   }
}
