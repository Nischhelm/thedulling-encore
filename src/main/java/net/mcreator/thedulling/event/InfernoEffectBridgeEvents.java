package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.MobEffectEvent.Added;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class InfernoEffectBridgeEvents {
   private InfernoEffectBridgeEvents() {
   }

   @SubscribeEvent
   public static void onEffectAdded(Added event) {
      LivingEntity entity = event.getEntity();
      MobEffectInstance effect = event.getEffectInstance();
      if (entity != null && effect != null && !entity.level().isClientSide()) {
         if (effect.getEffect() == ThedullingModMobEffects.INFERNO.get()) {
            int duration = effect.getDuration();
            entity.removeEffect((MobEffect)ThedullingModMobEffects.INFERNO.get());
            if (duration > 0) {
               InfernoHandler.applyInferno(entity, duration);
            }
         }
      }
   }
}
