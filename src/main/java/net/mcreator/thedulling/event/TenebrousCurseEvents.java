package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class TenebrousCurseEvents {
   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity victim = event.getEntity();
      if (!victim.level().isClientSide) {
         if (victim.hasEffect((MobEffect)ThedullingModMobEffects.TENEBROUS_CURSE.get())) {
            float amt = event.getAmount();
            if (!(amt <= 0.0F)) {
               event.setAmount(amt * 1.5F);
               if (victim.level() instanceof ServerLevel sl) {
                  sl.sendParticles(
                     (SimpleParticleType)ThedullingModParticleTypes.EYE.get(),
                     victim.getX(),
                     victim.getY() + (double)victim.getBbHeight() * 0.5,
                     victim.getZ(),
                     12,
                     2.0,
                     1.0,
                     2.0,
                     0.02
                  );
               }
            }
         }
      }
   }
}
