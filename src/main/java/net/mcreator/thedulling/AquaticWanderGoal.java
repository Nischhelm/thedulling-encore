package net.mcreator.thedulling;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public class AquaticWanderGoal extends Goal {
   private final PathfinderMob mob;
   private final double speed;
   private final int intervalTicks;
   private final int radiusXZ;
   private final int radiusY;
   private int cooldown;
   private double wx;
   private double wy;
   private double wz;

   public AquaticWanderGoal(PathfinderMob mob, double speed, int intervalTicks, int radiusXZ, int radiusY) {
      this.mob = mob;
      this.speed = speed;
      this.intervalTicks = intervalTicks;
      this.radiusXZ = radiusXZ;
      this.radiusY = radiusY;
      this.setFlags(EnumSet.of(Flag.MOVE));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      return !isActuallyInWater(this.mob) ? false : this.mob.getTarget() == null && this.mob.isInWaterOrBubble();
   }

   public boolean canContinueToUse() {
      return this.canUse();
   }

   public void start() {
      this.cooldown = 0;
      this.pickNewTargetAndMove();
   }

   public void stop() {
      this.mob.getNavigation().stop();
   }

   public void tick() {
      if (this.mob.getTarget() != null) {
         this.mob.getNavigation().stop();
      } else {
         if (this.cooldown-- <= 0 || this.mob.getNavigation().isDone()) {
            this.cooldown = this.intervalTicks;
            this.pickNewTargetAndMove();
         }
      }
   }

   private void pickNewTargetAndMove() {
      BlockPos origin = this.mob.blockPosition();
      RandomSource r = this.mob.getRandom();
      this.wx = this.mob.getX();
      this.wy = this.mob.getY();
      this.wz = this.mob.getZ();

      for (int i = 0; i < 20; i++) {
         int dx = r.nextInt(this.radiusXZ * 2 + 1) - this.radiusXZ;
         int dy = r.nextInt(this.radiusY * 2 + 1) - this.radiusY;
         int dz = r.nextInt(this.radiusXZ * 2 + 1) - this.radiusXZ;
         BlockPos p = origin.offset(dx, dy, dz);
         if (this.mob.level().getFluidState(p).is(FluidTags.WATER)
            && this.mob.level().getFluidState(p.above()).is(FluidTags.WATER)
            && this.mob.level().getBlockState(p).getCollisionShape(this.mob.level(), p).isEmpty()) {
            this.wx = (double)p.getX() + 0.5;
            this.wy = (double)p.getY() + 0.5;
            this.wz = (double)p.getZ() + 0.5;
            break;
         }
      }

      this.mob.getNavigation().moveTo(this.wx, this.wy, this.wz, this.speed);
   }

   private static boolean isActuallyInWater(PathfinderMob mob) {
      return mob.isInWaterOrBubble() || mob.level().getFluidState(mob.blockPosition()).is(FluidTags.WATER);
   }
}
