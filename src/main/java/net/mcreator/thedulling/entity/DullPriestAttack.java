package net.mcreator.thedulling.entity;

import net.minecraft.world.entity.LivingEntity;

public interface DullPriestAttack {
   int getDurationTicks();

   default void onStart(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal) {
   }

   void tick(DullPriestEntity var1, LivingEntity var2, DullPriestCombatGoal var3, int var4);

   default void onEnd(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal) {
   }
}
