package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SepulchreAnchoriteEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class AnchoriteTripleCollapseAttack implements AnchoriteAttack {
   private static final int DURATION_TICKS = 40;
   private int castsDone = 0;

   @Override
   public int getDurationTicks() {
      return 40;
   }

   @Override
   public void start(SepulchreAnchoriteEntity mob, LivingEntity target) {
      this.castsDone = 0;
      mob.setAnchoriteIdleAnimation("idlechant");
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      this.castAtTarget(mob, target);
   }

   @Override
   public void tick(SepulchreAnchoriteEntity mob, LivingEntity target, int attackTick) {
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      if (target != null && target.isAlive()) {
         mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }

      if ((attackTick == 10 || attackTick == 20) && this.castsDone < 3) {
         this.castAtTarget(mob, target);
      }
   }

   @Override
   public void stop(SepulchreAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetAnchoriteIdleAnimation();
   }

   private void castAtTarget(SepulchreAnchoriteEntity mob, LivingEntity target) {
      if (mob.level() instanceof ServerLevel level) {
         if (target != null && target.isAlive()) {
            Vec3 center = target.getBoundingBox().getCenter();
            NullifierCollapseAttackHelper.start(level, mob, center);
            this.castsDone++;
         }
      }
   }
}
