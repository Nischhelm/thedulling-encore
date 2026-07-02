package net.mcreator.thedulling.event;

import net.mcreator.thedulling.entity.BlackguardEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class BlackguardLifestealEvents {
   private static final float HEAL_AMOUNT = 2.0F;

   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      if (!(event.getAmount() <= 0.0F)) {
         if (event.getSource().getEntity() instanceof BlackguardEntity blackguard) {
            if (blackguard.isAlive()) {
               LivingEntity damaged = event.getEntity();
               LivingEntity target = blackguard.getTarget();
               if (target != null && damaged == target) {
                  blackguard.heal(2.0F);
               }
            }
         }
      }
   }
}
