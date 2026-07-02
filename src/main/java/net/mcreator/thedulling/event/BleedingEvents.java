package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class BleedingEvents {
   @SubscribeEvent
   public static void onLivingHeal(LivingHealEvent event) {
      if (event.getEntity().hasEffect((MobEffect)ThedullingModMobEffects.BLEEDING.get())) {
         event.setCanceled(true);
      }
   }
}
