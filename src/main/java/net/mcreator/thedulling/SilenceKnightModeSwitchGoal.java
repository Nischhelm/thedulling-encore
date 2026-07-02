package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.TheSilenceEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

public class SilenceKnightModeSwitchGoal extends Goal {
   private final TheSilenceEntity mob;
   private int switchTicks;

   public SilenceKnightModeSwitchGoal(TheSilenceEntity mob) {
      this.mob = mob;
   }

   public boolean canUse() {
      return this.mob.isKnightMode() && this.mob.getTarget() != null && this.mob.getTarget().isAlive();
   }

   public boolean canContinueToUse() {
      return this.canUse();
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void start() {
      this.switchTicks = 120 + this.mob.getRandom().nextInt(41);
      this.mob.setKnightRangedPhase(false);
   }

   public void stop() {
      this.mob.setKnightRangedPhase(false);
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         if (!this.mob.isSilenceBusy()) {
            this.switchTicks--;
            if (this.switchTicks <= 0) {
               this.mob.setKnightRangedPhase(!this.mob.isKnightRangedPhase());
               this.mob.summonKnightSwarmersPair();
               this.switchTicks = 120 + this.mob.getRandom().nextInt(41);
            }
         }
      }
   }
}
