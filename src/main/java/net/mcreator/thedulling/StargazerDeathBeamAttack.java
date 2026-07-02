package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.StargazerAnchoriteEntity;
import net.mcreator.thedulling.world.DeathBeamManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class StargazerDeathBeamAttack implements StargazerAnchoriteAttack {
   public static final int ID = 1;
   private static final int DURATION_TICKS = 100;

   @Override
   public int getAttackId() {
      return 1;
   }

   @Override
   public int getDurationTicks() {
      return 100;
   }

   @Override
   public void start(StargazerAnchoriteEntity mob, LivingEntity target) {
      mob.setStargazerIdleAnimation("idlechant");
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      if (mob.level() instanceof ServerLevel level) {
         if (target != null && target.isAlive()) {
            Vec3 origin = mob.position().add(0.0, (double)mob.getBbHeight() + 2.0, 0.0);
            Vec3 initialDirection = target.getBoundingBox().getCenter().subtract(origin);
            if (initialDirection.lengthSqr() < 1.0E-6) {
               initialDirection = DeathBeamManager.DEFAULT_DOWN;
            }

            DeathBeamManager.start(
               level,
               origin,
               new DeathBeamManager.Settings()
                  .owner(mob)
                  .durationTicks(100)
                  .introTicks(10)
                  .fadeTicks(10)
                  .beamThickness(1.0)
                  .damagePerPulse(2.0F)
                  .maxRange(48.0)
                  .trackingSpeedDegPerTick(0.5)
                  .initialDirection(initialDirection)
                  .originController(DeathBeamManager.followEntity(mob, new Vec3(0.0, (double)mob.getBbHeight() + 2.0, 0.0)))
                  .directionController(DeathBeamManager.trackEntity(target))
            );
         }
      }
   }

   @Override
   public void tick(StargazerAnchoriteEntity mob, LivingEntity target, int attackTick) {
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      if (target != null && target.isAlive()) {
         mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }
   }

   @Override
   public void stop(StargazerAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetStargazerIdleAnimation();
   }
}
