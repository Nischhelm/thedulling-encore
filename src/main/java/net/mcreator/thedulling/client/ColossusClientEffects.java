package net.mcreator.thedulling.client;

import net.mcreator.thedulling.entity.ColossusEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class ColossusClientEffects {
   private static final int SA_ROAR = 2;
   private static final float ROAR_SHAKE_INTENSITY = 3.5F;

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         Player player = mc.player;
         if (player != null && player.level() != null) {
            for (ColossusEntity col : player.level().getEntitiesOfClass(ColossusEntity.class, player.getBoundingBox().inflate(16.0))) {
               if (col.getSpecialAttackType() == 2 && col.getSpecialAttackRemain() > 0) {
                  ScreenShakeManager.startShake(col.getSpecialAttackRemain(), 3.5F);
                  break;
               }
            }
         }
      }
   }
}
