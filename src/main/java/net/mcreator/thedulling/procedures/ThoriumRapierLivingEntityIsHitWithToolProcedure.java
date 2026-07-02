package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class ThoriumRapierLivingEntityIsHitWithToolProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (0.5 > Math.random() && entity instanceof LivingEntity _entity && !_entity.level().isClientSide()) {
            _entity.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.REACTIVE.get(), 100, 0, true, true));
         }
      }
   }
}
