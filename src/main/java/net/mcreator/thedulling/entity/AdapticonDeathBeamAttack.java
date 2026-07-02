package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.world.DeathBeamManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class AdapticonDeathBeamAttack {
   private AdapticonDeathBeamAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingbeam");
      LivingEntity target = self.getTarget();
      Vec3 initialDirection;
      if (target != null && target.isAlive()) {
         initialDirection = target.getBoundingBox().getCenter().subtract(self.position());
      } else {
         initialDirection = self.getViewVector(1.0F);
      }

      DeathBeamManager.start(
         level,
         self.position(),
         new DeathBeamManager.Settings()
            .owner(self)
            .durationTicks(100)
            .introTicks(20)
            .fadeTicks(10)
            .beamThickness(3.0)
            .maxRange(64.0)
            .damagePerPulse(2.0F)
            .trackingSpeedDegPerTick(1.2)
            .initialDirection(initialDirection)
            .originController(DeathBeamManager.followEntity(self, Vec3.ZERO))
            .directionController(
               DeathBeamManager.trackPoint(
                  () -> {
                     LivingEntity liveTarget = self.getTarget();
                     return liveTarget != null && liveTarget.isAlive()
                        ? liveTarget.getBoundingBox().getCenter()
                        : self.position().add(self.getViewVector(1.0F).scale(16.0));
                  }
               )
            )
      );
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 100) {
         self.setFlightLoopAnimation("flying");
      }

      if (t >= 110) {
         AdapticonBaseAttackController.endCurrentAttack(self);
      }
   }
}
