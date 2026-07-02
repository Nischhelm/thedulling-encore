package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.DullwarkEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public class DullwarkDelayedMeleeGoal extends Goal {
   private final DullwarkEntity mob;
   private final double speed;
   private final boolean longMemory;
   private final int animTicks;
   private final int hitTick;
   private final int cooldownTicks;
   private int animTick = 0;
   private int cooldown = 0;
   private boolean inAttack = false;
   private boolean didHit = false;
   private static final double REACH_SQR = 8.0;
   private static final float SHIELDED_TURN_SPEED = 4.0F;
   private static final float SHIELDED_ATTACK_ANGLE = 25.0F;

   public DullwarkDelayedMeleeGoal(DullwarkEntity mob, double speed, boolean longMemory, int animTicks, int hitTick, int cooldownTicks) {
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
         return !this.longMemory ? true : true;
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
         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (this.inAttack) {
            this.handleAttackTick(target);
         } else {
            if (this.mob.isShieldBroken()) {
               this.handleEnragedChase(target);
            } else {
               this.handleShieldedChase(target);
            }

            if (this.cooldown == 0 && this.isInRange(target) && this.canStartAttackOn(target)) {
               this.startAttack();
            }
         }
      }
   }

   private void handleAttackTick(LivingEntity target) {
      this.animTick++;
      if (this.mob instanceof DelayedMeleeState d) {
         d.setDelayedMeleeTick(this.animTick);
      }

      if (this.mob.isShieldBroken()) {
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      } else {
         this.turnTowardShielded(target);
      }

      if (!this.didHit && this.animTick >= this.hitTick) {
         if (target.isAlive() && this.mob.distanceToSqr(target) <= 17.0 && this.canLandHitOn(target)) {
            this.mob.doHurtTarget(target);
         }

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
   }

   private void handleEnragedChase(LivingEntity target) {
      this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      this.mob.getNavigation().moveTo(target, this.speed * 2.0);
   }

   private void handleShieldedChase(LivingEntity target) {
      this.turnTowardShielded(target);
      this.mob.getNavigation().moveTo(target, this.speed * 2.0);
   }

   private void turnTowardShielded(LivingEntity target) {
      float delta = this.getYawDeltaTo(target);
      this.turnBy(delta, 4.0F);
   }

   private float getYawDeltaTo(LivingEntity target) {
      double dx = target.getX() - this.mob.getX();
      double dz = target.getZ() - this.mob.getZ();
      if (dx * dx + dz * dz < 1.0E-6) {
         return 0.0F;
      } else {
         float desiredYaw = (float)(Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
         return Mth.wrapDegrees(desiredYaw - this.mob.getYRot());
      }
   }

   private void turnBy(float delta, float maxStep) {
      float newYaw = this.mob.getYRot() + Mth.clamp(delta, -maxStep, maxStep);
      this.mob.setYRot(newYaw);
      this.mob.setYBodyRot(newYaw);
      this.mob.setYHeadRot(newYaw);
   }

   private void startAttack() {
      this.inAttack = true;
      this.animTick = 0;
      this.didHit = false;
      this.mob.getNavigation().stop();
      if (this.mob instanceof DelayedMeleeState d) {
         d.startDelayedMelee();
         d.setDelayedMeleeTick(0);
      }

      this.mob.swing(InteractionHand.MAIN_HAND);
   }

   private boolean isInRange(LivingEntity target) {
      return this.mob.distanceToSqr(target) <= 8.0;
   }

   private boolean canStartAttackOn(LivingEntity target) {
      return this.mob.isShieldBroken() ? true : Math.abs(this.getYawDeltaTo(target)) <= 25.0F;
   }

   private boolean canLandHitOn(LivingEntity target) {
      return this.mob.isShieldBroken() ? true : Math.abs(this.getYawDeltaTo(target)) <= 25.0F;
   }
}
