package net.mcreator.thedulling.potion;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class BirchToxinMobEffect extends MobEffect {
   public BirchToxinMobEffect() {
      super(MobEffectCategory.NEUTRAL, -16759772);
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (!entity.level().isClientSide()) {
         if (entity.isAlive() && !entity.isDeadOrDying()) {
            float damage = 4.0F + (float)amplifier;
            if (entity instanceof Player) {
               entity.hurt(entity.damageSources().generic(), damage);
            } else {
               if (entity.getHealth() > damage) {
                  entity.setHealth(entity.getHealth() - damage);
               } else {
                  entity.invulnerableTime = 0;
                  entity.hurt(entity.damageSources().genericKill(), Float.MAX_VALUE);
               }
            }
         }
      }
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return duration % 10 == 0;
   }
}
