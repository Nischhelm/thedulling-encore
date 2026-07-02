package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.TheSilenceEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class SilenceSpiderRangedGoal extends Goal {
   private static final int BURST_DURATION_TICKS = 10;
   private static final int BURST_COOLDOWN_TICKS = 5;
   private static final double BURST_NAV_SPEED = 1.8;
   private static final double RETREAT_BURST_DISTANCE = 7.0;
   private final TheSilenceEntity mob;
   private int burstMoveTicks;
   private int burstCooldownTicks;
   private int castTicks;
   private int rangedCooldownTicks;
   private boolean firedThisCast;
   private Vec3 burstPoint = Vec3.ZERO;

   public SilenceSpiderRangedGoal(TheSilenceEntity mob) {
      this.mob = mob;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      if (!this.mob.usesSpiderRangedCycle()) {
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
      this.castTicks = 0;
      this.rangedCooldownTicks = 30 + this.mob.getRandom().nextInt(21);
      this.firedThisCast = false;
      this.mob.setBurstMoveSpeed(false);
      this.mob.setCreeping(false);
   }

   public void stop() {
      this.burstMoveTicks = 0;
      this.burstCooldownTicks = 0;
      this.castTicks = 0;
      this.firedThisCast = false;
      this.mob.setAggressive(false);
      this.mob.setBurstMoveSpeed(false);
      this.mob.freezeHorizontalMovement();
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         double dist = (double)this.mob.distanceTo(target);
         if (this.castTicks > 0) {
            this.mob.setAggressive(false);
            this.mob.setBurstMoveSpeed(false);
            this.mob.freezeHorizontalMovement();
            if (this.castTicks == 10 && !this.firedThisCast) {
               this.mob.fireShadowSpitCone(target);
               this.firedThisCast = true;
            }

            this.castTicks--;
            if (this.castTicks == 0) {
               this.rangedCooldownTicks = 30 + this.mob.getRandom().nextInt(21);
               this.firedThisCast = false;
            }
         } else {
            if (this.rangedCooldownTicks > 0) {
               this.rangedCooldownTicks--;
            }

            if (dist > 5.0 && this.rangedCooldownTicks <= 0 && this.mob.hasLineOfSight(target)) {
               this.castTicks = 20;
               this.firedThisCast = false;
               this.mob.playCastAnimation();
               this.mob.freezeHorizontalMovement();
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
               if (dist < 12.0) {
                  this.burstPoint = this.pickRetreatBurstPoint(target);
                  this.burstMoveTicks = 10;
               } else {
                  this.mob.setAggressive(false);
                  this.mob.setBurstMoveSpeed(false);
                  this.mob.freezeHorizontalMovement();
               }
            }
         }
      } else {
         this.stop();
      }
   }

   private Vec3 pickRetreatBurstPoint(LivingEntity target) {
      Vec3 mobPos = this.mob.position();
      Vec3 dir = mobPos.subtract(target.position());
      dir = new Vec3(dir.x, 0.0, dir.z);
      if (dir.lengthSqr() < 1.0E-6) {
         dir = new Vec3(1.0, 0.0, 0.0);
      }

      dir = dir.normalize();
      double angle = Math.toRadians(15.0 + this.mob.getRandom().nextDouble() * 30.0);
      if (this.mob.getRandom().nextBoolean()) {
         angle = -angle;
      }

      dir = TheSilenceEntity.rotateFlat(dir, angle).normalize();
      return mobPos.add(dir.scale(7.0));
   }
}
