package net.mcreator.thedulling.event;

import net.mcreator.thedulling.entity.DarkEnergyProjectileEntity;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DarkEnergyExplosionImmunityEvent {
   @SubscribeEvent
   public static void onExplosionDetonate(Detonate event) {
      event.getAffectedEntities().removeIf(entity -> entity instanceof DarkEnergyProjectileEntity);
   }
}
