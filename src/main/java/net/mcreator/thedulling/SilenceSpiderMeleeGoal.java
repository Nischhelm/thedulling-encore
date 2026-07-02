package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.TheSilenceEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class SilenceSpiderMeleeGoal extends Goal {
   private static final int BURST_DURATION_TICKS = 10;
   private static final int BURST_COOLDOWN_TICKS = 5;
   private static final int ATTACK_WINDUP_TICKS = 10;
   private static final int POST_ATTACK_COOLDOWN_TICKS = 12;
   private static final double BURST_NAV_SPEED = 1.8;
   private static final double ATTACK_TRIGGER_RANGE = 3.0;
   private static final double ANGLED_BURST_DISTANCE = 7.0;
   private static final double DIRECT_BURST_DISTANCE = 6.0;
   private final TheSilenceEntity mob;
   private int burstMoveTicks;
   private int burstCooldownTicks;
   private int attackWindupTicks;
   private int postAttackCooldownTicks;
   private Vec3 burstPoint = Vec3.ZERO;
   private Vec3 dashAimPos = Vec3.ZERO;

   public SilenceSpiderMeleeGoal(TheSilenceEntity mob) {
      this.mob = mob;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      if (!this.mob.usesSpiderMeleeCycle()) {
         return false;
      } else {
         LivingEntity target = this.mob.getTarget();
         if (target instanceof Player player) {
            if (!target.isAlive()) {
               return false;
            } else if (!player.isCreative() && !player.isSpectator()) {
               double follow = this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
               return this.mob.distanceToSqr(target) <= follow * follow;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public boolean canContinueToUse() {
      return this.canUse();
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void start() {
      this.burstMoveTicks = 0;
      this.burstCooldownTicks = 0;
      this.attackWindupTicks = 0;
      this.postAttackCooldownTicks = 0;
      this.mob.setBurstMoveSpeed(false);
      this.mob.setCreeping(false);
   }

   public void stop() {
      this.burstMoveTicks = 0;
      this.burstCooldownTicks = 0;
      this.attackWindupTicks = 0;
      this.postAttackCooldownTicks = 0;
      this.mob.setAggressive(false);
      this.mob.setBurstMoveSpeed(false);
      this.mob.freezeHorizontalMovement();
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         double dist = (double)this.mob.distanceTo(target);
         if (this.attackWindupTicks > 0) {
            this.mob.setAggressive(false);
            this.mob.setBurstMoveSpeed(false);
            this.mob.freezeHorizontalMovement();
            this.attackWindupTicks--;
            if (this.attackWindupTicks == 0) {
               this.mob.doDarkbreatherDashStrike(target, this.dashAimPos);
               this.postAttackCooldownTicks = 12;
            }
         } else if (this.postAttackCooldownTicks > 0) {
            this.postAttackCooldownTicks--;
            this.mob.setAggressive(false);
            this.mob.setBurstMoveSpeed(false);
            this.mob.freezeHorizontalMovement();
         } else if (dist <= 3.0) {
            this.beginAttack(target);
         } else if (this.burstMoveTicks > 0) {
            this.burstMoveTicks--;
            this.mob.setAggressive(true);
            this.mob.setBurstMoveSpeed(true);
            this.mob.getNavigation().moveTo(this.burstPoint.x, this.burstPoint.y, this.burstPoint.z, 1.8);
            if (this.burstMoveTicks == 0) {
               this.burstCooldownTicks = 5;
               this.mob.setAggressive(false);
               this.mob.setBurstMoveSpeed(false);
               this.mob.freezeHorizontalMovement();
            }
         } else if (this.burstCooldownTicks > 0) {
            this.burstCooldownTicks--;
            this.mob.setAggressive(false);
            this.mob.setBurstMoveSpeed(false);
            this.mob.freezeHorizontalMovement();
         } else {
            this.burstPoint = this.pickBurstPoint(target, dist);
            this.burstMoveTicks = 10;
         }
      } else {
         this.stop();
      }
   }

   private void beginAttack(LivingEntity target) {
      this.burstMoveTicks = 0;
      this.burstCooldownTicks = 0;
      this.mob.getNavigation().stop();
      this.mob.setAggressive(true);
      this.mob.swing(InteractionHand.MAIN_HAND);
      this.dashAimPos = target.position();
      this.attackWindupTicks = 10;
      this.mob.freezeHorizontalMovement();
   }

   private Vec3 pickBurstPoint(LivingEntity target, double dist) {
      Vec3 mobPos = this.mob.position();
      Vec3 dir = target.position().subtract(mobPos);
      dir = new Vec3(dir.x, 0.0, dir.z);
      if (dir.lengthSqr() < 1.0E-6) {
         return mobPos;
      } else {
         dir = dir.normalize();
         if (dist > 5.0) {
            double angle = Math.toRadians(15.0 + this.mob.getRandom().nextDouble() * 30.0);
            if (this.mob.getRandom().nextBoolean()) {
               angle = -angle;
            }

            dir = TheSilenceEntity.rotateFlat(dir, angle).normalize();
            return mobPos.add(dir.scale(Math.min(7.0, Math.max(7.0, dist - 1.5))));
         } else {
            return mobPos.add(dir.scale(Math.min(6.0, dist + 1.0)));
         }
      }
   }
}
