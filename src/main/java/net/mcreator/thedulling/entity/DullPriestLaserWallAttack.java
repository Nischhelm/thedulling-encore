package net.mcreator.thedulling.entity;

import net.minecraft.world.entity.LivingEntity;

public class DullPriestLaserWallAttack implements DullPriestAttack {
   @Override
   public int getDurationTicks() {
      return 90;
   }

   @Override
   public void onStart(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal) {
      goal.setDesiredOrbitYOffsetRange(1.0);
      goal.setIdleLoop("idle");
   }

   @Override
   public void tick(DullPriestEntity priest, LivingEntity target, DullPriestCombatGoal goal, int attackTick) {
      if (attackTick < 30) {
         double p = (double)(attackTick + 1) / 30.0;
         goal.setDesiredOrbitRadius(6.0 + 2.0 * p);
      } else if (attackTick < 60) {
         goal.setDesiredOrbitRadius(8.0);
      } else {
         double p = (double)(attackTick - 60 + 1) / 30.0;
         goal.setDesiredOrbitRadius(8.0 - 2.0 * p);
      }

      if (attackTick == 30) {
         goal.setIdleLoop("chant");
         goal.castLaserWallAtTarget(3);
      }

      if (attackTick == 45) {
         goal.castLaserWallAtTarget(4);
      }

      if (attackTick == 60) {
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
