package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.StargazerAnchoriteEntity;
import net.minecraft.world.entity.LivingEntity;

public interface StargazerAnchoriteAttack {
   int getAttackId();

   int getDurationTicks();

   default boolean canStart(StargazerAnchoriteEntity mob, LivingEntity target) {
      return true;
   }

   void start(StargazerAnchoriteEntity var1, LivingEntity var2);

   void tick(StargazerAnchoriteEntity var1, LivingEntity var2, int var3);

   default void stop(StargazerAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetStargazerIdleAnimation();
   }
}
