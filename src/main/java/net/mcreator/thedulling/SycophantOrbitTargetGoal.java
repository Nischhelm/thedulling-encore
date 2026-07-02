package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.SycophantEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public class SycophantOrbitTargetGoal extends Goal {
   private final SycophantEntity mob;
   private final double speedModifier;
   private LivingEntity cachedTarget;
   private double radius;
   private float angle;
   private int orbitDir;
   private int nextFlipTick;

   public SycophantOrbitTargetGoal(SycophantEntity mob, double speedModifier) {
      this.mob = mob;
      this.speedModifier = speedModifier;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      LivingEntity t = this.mob.getTarget();
      return t != null && t.isAlive();
   }

   public boolean canContinueToUse() {
      LivingEntity t = this.mob.getTarget();
      return t != null && t.isAlive();
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void start() {
      this.cachedTarget = this.mob.getTarget();
      this.angle = this.mob.getRandom().nextFloat() * (float) (Math.PI * 2);
      this.orbitDir = this.mob.getRandom().nextBoolean() ? 1 : -1;
      this.radius = 8.0 + this.mob.getRandom().nextDouble() * 2.0;
      this.scheduleNextFlip();
      this.mob.getNavigation().stop();
   }

   public void stop() {
      this.cachedTarget = null;
      this.mob.getNavigation().stop();
   }

   public void tick() {
      LivingEntity t = this.mob.getTarget();
      if (t != null) {
         if (t != this.cachedTarget) {
            this.cachedTarget = t;
            this.angle = this.mob.getRandom().nextFloat() * (float) (Math.PI * 2);
            this.radius = 8.0 + this.mob.getRandom().nextDouble() * 2.0;
            this.scheduleNextFlip();
         }

         if (this.mob.tickCount >= this.nextFlipTick) {
            this.orbitDir *= -1;
            this.scheduleNextFlip();
         }

         float angularSpeed = 0.0115F;
         this.angle = this.angle + (float)this.orbitDir * angularSpeed;
         double desiredX = t.getX() + Math.cos((double)this.angle) * this.radius;
         double desiredZ = t.getZ() + Math.sin((double)this.angle) * this.radius;
         double desiredY = t.getY() + 5.0;
         int minY = this.mob.level().getMinBuildHeight() + 2;
         int maxY = this.mob.level().getMaxBuildHeight() - 2;
         desiredY = Mth.clamp(desiredY, (double)minY, (double)maxY);
         this.mob.getMoveControl().setWantedPosition(desiredX, desiredY, desiredZ, this.speedModifier);
         this.mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
      }
   }

   private void scheduleNextFlip() {
      this.nextFlipTick = this.mob.tickCount + 300 + this.mob.getRandom().nextInt(601);
   }
}
