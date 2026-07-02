package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class CondemnationEvents {
   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      LivingEntity victim = event.getEntity();
      if (!victim.level().isClientSide) {
         if (victim.hasEffect((MobEffect)ThedullingModMobEffects.CONDEMNATION.get())) {
            float amount = event.getAmount();
            if (!(amount <= 0.0F)) {
               CompoundTag data = victim.getPersistentData();
               if (!data.getBoolean("thedulling_condemn_payout_guard")) {
                  float stored = data.getFloat("thedulling_condemn_stored_damage");
                  data.putFloat("thedulling_condemn_stored_damage", stored + amount);
               }
            }
         }
      }
   }
}
