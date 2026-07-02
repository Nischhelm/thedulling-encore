package net.mcreator.thedulling;

import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.entity.GoliathEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.phys.AABB;

public class GoliathBackRideGoal extends Goal {
   private final Mob rider;
   private final double searchRadius;
   private final double pickupRadius;
   private final double speed;
   private final int repathTicks;
   private GoliathEntity targetGoliath;
   private int repathCooldown = 0;

   public GoliathBackRideGoal(Mob rider) {
      this(rider, 18.0, 3.5, 1.05, 8);
   }

   public GoliathBackRideGoal(Mob rider, double searchRadius, double pickupRadius, double speed, int repathTicks) {
      this.rider = rider;
      this.searchRadius = Math.max(1.0, searchRadius);
      this.pickupRadius = Math.max(0.5, pickupRadius);
      this.speed = Math.max(0.1, speed);
      this.repathTicks = Math.max(1, repathTicks);
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      if (!this.canRiderSeekGoliath()) {
         return false;
      } else {
         this.targetGoliath = this.findBestGoliath();
         return this.targetGoliath != null;
      }
   }

   public boolean canContinueToUse() {
      if (!this.canRiderSeekGoliath()) {
         return false;
      } else {
         if (!this.isValidTargetGoliath(this.targetGoliath)) {
            this.targetGoliath = this.findBestGoliath();
         }

         return this.targetGoliath != null;
      }
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void start() {
      this.repathCooldown = 0;
   }

   public void stop() {
      this.targetGoliath = null;
      this.repathCooldown = 0;
      this.rider.getNavigation().stop();
   }

   public void tick() {
      if (this.targetGoliath != null) {
         this.rider.getLookControl().setLookAt(this.targetGoliath, 20.0F, 20.0F);
         if (this.rider.distanceToSqr(this.targetGoliath) <= this.pickupRadius * this.pickupRadius) {
            this.rider.getNavigation().stop();
            if (this.targetGoliath.tryStartCarryingCombatRider(this.rider)) {
               this.targetGoliath = null;
            }
         } else if (this.repathCooldown > 0) {
            this.repathCooldown--;
         } else {
            this.repathCooldown = this.repathTicks;
            this.rider.getNavigation().moveTo(this.targetGoliath, this.speed);
         }
      }
   }

   private boolean canRiderSeekGoliath() {
      if (this.rider == null || !this.rider.isAlive() || this.rider.isRemoved()) {
         return false;
      } else if (this.rider.level().isClientSide) {
         return false;
      } else if (!this.rider.isPassenger() && this.rider.getVehicle() == null) {
         LivingEntity target = this.rider.getTarget();
         return target != null && target.isAlive() ? false : !this.rider.isAggressive();
      } else {
         return false;
      }
   }

   private GoliathEntity findBestGoliath() {
      double radiusSqr = this.searchRadius * this.searchRadius;
      AABB box = this.rider.getBoundingBox().inflate(this.searchRadius);
      List<GoliathEntity> goliaths = this.rider.level().getEntitiesOfClass(GoliathEntity.class, box, this::isValidTargetGoliath);
      GoliathEntity best = null;
      double bestDist = radiusSqr;

      for (GoliathEntity goliath : goliaths) {
         double dist = this.rider.distanceToSqr(goliath);
         if (dist <= bestDist) {
            best = goliath;
            bestDist = dist;
         }
      }

      return best;
   }

   private boolean isValidTargetGoliath(GoliathEntity goliath) {
      if (goliath != null && goliath.isAlive() && !goliath.isRemoved()) {
         if (goliath.level() != this.rider.level()) {
            return false;
         } else {
            return this.rider.distanceToSqr(goliath) > this.searchRadius * this.searchRadius ? false : goliath.canAcceptCombatRider(this.rider);
         }
      } else {
         return false;
      }
   }
}
