package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class VampirismEffectHandler {
   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (event.getSource().getEntity() instanceof LivingEntity killer) {
            if (killer != event.getEntity()) {
               MobEffectInstance inst = killer.getEffect((MobEffect)ThedullingModMobEffects.VAMPIRISM.get());
               if (inst != null) {
                  int amp = inst.getAmplifier();
                  float heal = (float)((double)killer.getMaxHealth() * 0.05 + 2.0 * (double)amp);
                  if (heal > 0.0F) {
                     killer.heal(heal);
                     killer.level().playSound(null, killer.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 0.2F);
                  }
               }
            }
         }
      }
   }
}
