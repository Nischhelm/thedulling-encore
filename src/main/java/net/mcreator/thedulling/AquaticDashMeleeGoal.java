package net.mcreator.thedulling;

import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.phys.Vec3;

public class AquaticDashMeleeGoal extends Goal {
   private final PathfinderMob mob;
   private final double speed;
   private final int attackInterval;
   private final double reach;
   private int attackCooldown;
   private int repathCooldown;
   private final boolean enableDash;
   private final int dashMinDelayTicks;
   private final int dashMaxDelayTicks;
   private final double dashImpulse;
   private final double dashMinDist;
   private final double dashMaxDist;
   private int dashCooldown;

   public AquaticDashMeleeGoal(
      PathfinderMob mob,
      double speed,
      int attackInterval,
      double reach,
      boolean enableDash,
      int dashMinDelayTicks,
      int dashMaxDelayTicks,
      double dashImpulse,
      double dashMinDist,
      double dashMaxDist
   ) {
      this.mob = mob;
      this.speed = speed;
      this.attackInterval = attackInterval;
      this.reach = reach;
      this.enableDash = enableDash;
      this.dashMinDelayTicks = Math.max(1, dashMinDelayTicks);
      this.dashMaxDelayTicks = Math.max(this.dashMinDelayTicks, dashMaxDelayTicks);
      this.dashImpulse = dashImpulse;
      this.dashMinDist = dashMinDist;
      this.dashMaxDist = dashMaxDist;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      LivingEntity t = this.mob.getTarget();
      return t != null && t.isAlive() && isActuallyInWater(this.mob) && t.isInWaterOrBubble();
   }

   public boolean canContinueToUse() {
      LivingEntity t = this.mob.getTarget();
      return t != null && t.isAlive() && isActuallyInWater(this.mob) && t.isInWaterOrBubble();
   }

   public void start() {
      this.attackCooldown = 0;
      this.repathCooldown = 0;
      this.dashCooldown = this.nextDashDelay();
   }

   public void stop() {
      this.mob.getNavigation().stop();
   }

   public void tick() {
      LivingEntity t = this.mob.getTarget();
      if (t != null) {
         this.mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
         if (this.repathCooldown-- <= 0) {
            this.repathCooldown = 10;
            this.mob.getNavigation().moveTo(t, this.speed);
         }

         if (this.enableDash && this.dashCooldown-- <= 0) {
            this.dashCooldown = this.nextDashDelay();
            this.tryDash(t);
         }

         if (this.attackCooldown > 0) {
            this.attackCooldown--;
         }

         double dist2 = this.mob.distanceToSqr(t);
         double reach2 = this.reach * this.reach;
         if (dist2 <= reach2 && this.attackCooldown == 0) {
            this.attackCooldown = this.attackInterval;
            this.mob.swing(InteractionHand.MAIN_HAND, true);
            this.mob.doHurtTarget(t);
         }
      }
   }

   private int nextDashDelay() {
      int span = this.dashMaxDelayTicks - this.dashMinDelayTicks + 1;
      return this.dashMinDelayTicks + this.mob.getRandom().nextInt(span);
   }

   private void tryDash(LivingEntity t) {
      if (isActuallyInWater(this.mob)) {
         double dist2 = this.mob.distanceToSqr(t);
         double min2 = this.dashMinDist * this.dashMinDist;
         double max2 = this.dashMaxDist * this.dashMaxDist;
         if (!(dist2 < min2) && !(dist2 > max2)) {
            Vec3 to = t.position().subtract(this.mob.position());
            Vec3 dir = new Vec3(to.x, to.y * 0.25, to.z);
            if (!(dir.lengthSqr() < 1.0E-6)) {
               Vec3 impulse = dir.normalize().scale(this.dashImpulse);
               this.mob.setDeltaMovement(this.mob.getDeltaMovement().add(impulse));
               this.mob.hasImpulse = true;
               if (this.mob.level() instanceof ServerLevel sl) {
                  sl.sendParticles(ParticleTypes.BUBBLE, this.mob.getX(), this.mob.getY() + 0.3, this.mob.getZ(), 6, 0.25, 0.15, 0.25, 0.0);
               }
            }
         }
      }
   }

   private static boolean isActuallyInWater(PathfinderMob mob) {
      return mob.isInWaterOrBubble() || mob.level().getFluidState(mob.blockPosition()).is(FluidTags.WATER);
   }
}
