package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.ShockwaveManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class AdapticonShockwaveAttack {
   private AdapticonShockwaveAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      double targetY = target != null ? target.getY() : self.getY();
      scheduleShockwave(level, self.getX(), targetY, self.getZ(), 32.0, 3.0, 80, 20.0F, 0.0, 0.0);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t >= 50) {
         AdapticonBaseAttackController.endCurrentAttack(self);
      }
   }

   public static void scheduleShockwave(
      ServerLevel level, double x, double y, double z, double range, double thickness, int durationTicks, float damage, double angleDeg, double rotationDeg
   ) {
      ShockwaveManager.start(
         level,
         new Vec3(x, y, z),
         new ShockwaveManager.Settings()
            .torusMaxRadius((float)range)
            .ringThickness((float)thickness)
            .torusExpandTicks(durationTicks)
            .damage(damage)
            .angleDeg((float)angleDeg)
            .rotationDeg((float)rotationDeg)
      );
   }

   public static double rotationTowardTarget(TheAdapticonEntity self) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         double dx = target.getX() - self.getX();
         double dz = target.getZ() - self.getZ();
         return (double)Mth.wrapDegrees((float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F);
      } else {
         return 0.0;
      }
   }
}
