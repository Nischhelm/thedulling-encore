package net.mcreator.thedulling.entity;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

public class DullPriestDeathstormAttack implements DullPriestAttack {
   @Override
   public int getDurationTicks() {
      return 50;
   }

   @Override
   public void onStart(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal) {
      goal.setDesiredOrbitYOffsetRange(1.0);
      goal.setIdleLoop("idle");
   }

   @Override
   public void tick(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal, int attackTick) {
      if (attackTick < 20) {
         double p = (double)(attackTick + 1) / 20.0;
         goal.setDesiredOrbitRadius(6.0 + 3.0 * p);
      } else if (attackTick < 40) {
         goal.setDesiredOrbitRadius(9.0);
      } else {
         double p = (double)(attackTick - 40 + 1) / 10.0;
         goal.setDesiredOrbitRadius(9.0 - 3.0 * p);
      }

      if (attackTick == 20) {
         goal.castDeathstorm();
      }

      if (attackTick == 30) {
         priest.swing(InteractionHand.MAIN_HAND, true);
      }
   }

   @Override
   public void onEnd(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal) {
      goal.setDesiredOrbitRadius(6.0);
      goal.setDesiredOrbitYOffsetRange(1.0);
      goal.setIdleLoop("idle");
   }
}
