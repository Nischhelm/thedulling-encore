package net.mcreator.thedulling.event;

import net.mcreator.thedulling.GeneticCodeWorldData;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class GeneticStrengthEvents {
   private GeneticStrengthEvents() {
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (event.getEntity().level() instanceof ServerLevel level) {
         LivingEntity var7 = event.getEntity();
         Entity src = event.getSource().getEntity();
         Entity direct = event.getSource().getDirectEntity();
         if (src instanceof LivingEntity attacker) {
            if (direct == attacker) {
               if (attacker.hasEffect((MobEffect)ThedullingModMobEffects.GENETIC_STRENGTH.get())) {
                  if (GeneticCodeWorldData.isActiveGlobal(level, var7.getUUID())) {
                     float bonus = (float)((double)var7.getMaxHealth() * 0.5);
                     event.setAmount(event.getAmount() + bonus);
                  }
               }
            }
         }
      }
   }
}
