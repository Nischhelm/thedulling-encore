package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.ColossusEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public class ColossusDelayedMeleeGoal extends Goal {
   private final ColossusEntity mob;
   private final double speed;
   private final boolean longMemory;
   private final int animTicks;
   private final int hitTick;
   private final int cooldownTicks;
   private int animTick = 0;
   private int cooldown = 0;
   private boolean inAttack = false;
   private boolean didHit = false;
   private final double reachSqr = 6.0;

   public ColossusDelayedMeleeGoal(ColossusEntity mob, double speed, boolean longMemory, int animTicks, int hitTick, int cooldownTicks) {
      this.mob = mob;
      this.speed = speed;
      this.longMemory = longMemory;
      this.animTicks = Math.max(1, animTicks);
      this.hitTick = Math.max(0, Math.min(hitTick, this.animTicks));
      this.cooldownTicks = Math.max(0, cooldownTicks);
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      LivingEntity t = this.mob.getTarget();
      return t != null && t.isAlive();
   }

   public boolean canContinueToUse() {
      LivingEntity t = this.mob.getTarget();
      if (t == null || !t.isAlive()) {
         return false;
      } else if (this.inAttack) {
         return true;
      } else {
         return !this.longMemory ? !this.mob.getNavigation().isDone() : true;
      }
   }

   public void start() {
      this.animTick = 0;
      this.cooldown = 0;
      this.inAttack = false;
      this.didHit = false;
      this.mob.stopColossusAttack();
   }

   public void stop() {
      this.animTick = 0;
      this.inAttack = false;
      this.didHit = false;
      this.mob.stopColossusAttack();
      this.mob.getNavigation().stop();
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null) {
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (this.inAttack) {
            this.animTick++;
            this.mob.setColossusAttackTick(this.animTick);
            if (!this.didHit && this.animTick >= this.hitTick) {
               if (target.isAlive() && this.mob.distanceToSqr(target) <= 15.0) {
                  this.mob.doHurtTarget(target);
               }

               this.didHit = true;
            }

            if (this.animTick >= this.animTicks) {
               this.inAttack = false;
               this.animTick = 0;
               this.didHit = false;
               this.cooldown = this.cooldownTicks;
               this.mob.stopColossusAttack();
            }
         } else {
            this.mob.getNavigation().moveTo(target, this.speed);
            if (this.cooldown == 0 && this.isInRange(target)) {
               this.inAttack = true;
               this.animTick = 0;
               this.didHit = false;
               this.mob.startColossusAttack();
               this.mob.setColossusAttackTick(0);
               this.mob.getNavigation().stop();
            }
         }
      }
   }

   private boolean isInRange(LivingEntity target) {
      return this.mob.distanceToSqr(target) <= 6.0;
   }
}
