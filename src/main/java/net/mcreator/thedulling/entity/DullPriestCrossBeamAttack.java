package net.mcreator.thedulling.entity;

import net.minecraft.world.entity.LivingEntity;

public class DullPriestCrossBeamAttack implements DullPriestAttack {
   @Override
   public int getDurationTicks() {
      return 90;
   }

   @Override
   public void onStart(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal) {
      goal.setDesiredOrbitYOffsetRange(1.0);
      goal.setIdleLoop("charge");
   }

   @Override
   public void tick(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal, int attackTick) {
      if (attackTick < 20) {
         double p = (double)(attackTick + 1) / 20.0;
         goal.setDesiredOrbitRadius(6.0 + 4.0 * p);
      } else if (attackTick < 70) {
         goal.setDesiredOrbitRadius(10.0);
      } else {
         double p = (double)(attackTick - 70 + 1) / 20.0;
         goal.setDesiredOrbitRadius(10.0 - 4.0 * p);
      }

      if (attackTick == 20) {
         goal.castCrossBeamAtTarget();
      }

      if (attackTick == 70) {
         goal.setIdleLoop("idle");
      }
   }

   @Override
   public void onEnd(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal) {
      goal.setDesiredOrbitRadius(6.0);
      goal.setDesiredOrbitYOffsetRange(1.0);
      goal.setIdleLoop("idle");
   }
}
