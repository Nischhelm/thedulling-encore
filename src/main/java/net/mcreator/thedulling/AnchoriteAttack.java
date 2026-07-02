package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SepulchreAnchoriteEntity;
import net.minecraft.world.entity.LivingEntity;

public interface AnchoriteAttack {
   int getDurationTicks();

   void start(SepulchreAnchoriteEntity var1, LivingEntity var2);

   void tick(SepulchreAnchoriteEntity var1, LivingEntity var2, int var3);

   default void stop(SepulchreAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetAnchoriteIdleAnimation();
   }
}
