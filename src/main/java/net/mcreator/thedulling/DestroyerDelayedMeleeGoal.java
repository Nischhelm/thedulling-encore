package net.mcreator.thedulling;

import java.util.EnumSet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public class DestroyerDelayedMeleeGoal extends Goal {
   private final Mob mob;
   private final double speed;
   private final boolean longMemory;
   private final int animTicks;
   private final int hitTick;
   private final int cooldownTicks;
   private int animTick = 0;
   private int cooldown = 0;
   private boolean inAttack = false;
   private boolean didHit = false;
   private final double reachSqr = 8.0;
   private DestroyerDelayedMeleeGoal.HitTickAction hitTickAction = null;

   public DestroyerDelayedMeleeGoal(Mob mob, double speed, boolean longMemory, int animTicks, int hitTick, int cooldownTicks) {
      this.mob = mob;
      this.speed = speed;
      this.longMemory = longMemory;
      this.animTicks = Math.max(1, animTicks);
      this.hitTick = Math.max(0, Math.min(hitTick, this.animTicks));
      this.cooldownTicks = Math.max(0, cooldownTicks);
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public DestroyerDelayedMeleeGoal setHitTickAction(DestroyerDelayedMeleeGoal.HitTickAction action) {
      this.hitTickAction = action;
      return this;
   }

   protected void onHitTick(LivingEntity target, boolean hitConnected) {
      if (this.hitTickAction != null) {
         this.hitTickAction.run(this.mob, target, hitConnected);
      }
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
      this.mob.setAggressive(true);
   }

   public void stop() {
      this.animTick = 0;
      this.inAttack = false;
      this.didHit = false;
      this.mob.setAggressive(false);
      this.mob.getNavigation().stop();
      if (this.mob instanceof DelayedMeleeState d) {
         d.stopDelayedMelee();
         d.setDelayedMeleeTick(0);
      }
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null) {
         this.mob.setAggressive(true);
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (this.inAttack) {
            this.animTick++;
            if (this.mob instanceof DelayedMeleeState d) {
               d.setDelayedMeleeTick(this.animTick);
            }

            if (!this.didHit && this.animTick >= this.hitTick) {
               boolean hitConnected = false;
               if (target.isAlive() && this.mob.distanceToSqr(target) <= 17.0) {
                  hitConnected = this.mob.doHurtTarget(target);
               }

               this.onHitTick(target, hitConnected);
               this.didHit = true;
            }

            if (this.animTick >= this.animTicks) {
               this.inAttack = false;
               this.animTick = 0;
               this.didHit = false;
               this.cooldown = this.cooldownTicks;
               if (this.mob instanceof DelayedMeleeState d) {
                  d.stopDelayedMelee();
                  d.setDelayedMeleeTick(0);
               }
            }
         } else {
            this.mob.getNavigation().moveTo(target, this.speed * 2.0);
            if (this.cooldown == 0 && this.isInRange(target)) {
               this.inAttack = true;
               this.animTick = 0;
               this.didHit = false;
               if (this.mob instanceof DelayedMeleeState d) {
                  d.startDelayedMelee();
                  d.setDelayedMeleeTick(0);
               }

               this.mob.swing(InteractionHand.MAIN_HAND);
               this.mob.getNavigation().stop();
            }
         }
      }
   }

   private boolean isInRange(LivingEntity target) {
      return this.mob.distanceToSqr(target) <= 8.0;
   }

   @FunctionalInterface
   public interface HitTickAction {
      void run(Mob var1, LivingEntity var2, boolean var3);
   }
}
