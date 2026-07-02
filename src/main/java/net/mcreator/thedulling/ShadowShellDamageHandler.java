package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ShadowShellDamageHandler {
   private ShadowShellDamageHandler() {
   }

   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity != null) {
         if (entity.hasEffect((MobEffect)ThedullingModMobEffects.SHADOW_SHELL.get())) {
            Level level = entity.level();
            BlockPos pos = entity.blockPosition();
            int brightness = level.getMaxLocalRawBrightness(pos);
            if (brightness < 7) {
               float amt = event.getAmount();
               if (amt > 0.0F) {
                  event.setAmount(amt * 0.5F);
               }
            }
         }
      }
   }
}
