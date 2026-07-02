package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.world.DarkEnergyAttackManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class AdapticonDarkEnergyAttack {
   private static final double TRIANGLE_RADIUS = 7.0;
   private static final double TRIANGLE_HEIGHT = 2.0;

   private AdapticonDarkEnergyAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      spawnDarkEnergy(self, level, 0);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 5) {
         spawnDarkEnergy(self, level, 1);
      } else if (t == 10) {
         spawnDarkEnergy(self, level, 2);
      } else if (t >= 30) {
         AdapticonBaseAttackController.endCurrentAttack(self);
      }
   }

   private static void spawnDarkEnergy(TheAdapticonEntity self, ServerLevel level, int index) {
      Vec3 spawnPos = getTrianglePoint(self, index);
      LivingEntity target = self.getTarget();
      DarkEnergyAttackManager.Settings settings = new DarkEnergyAttackManager.Settings()
         .owner(self)
         .projectileCount(4)
         .projectileIntervalTicks(1)
         .projectileSpeed(0.35);
      if (target != null && target.isAlive()) {
         settings.targetController(DarkEnergyAttackManager.trackEntity(target));
      }

      DarkEnergyAttackManager.start(level, spawnPos, settings);
   }

   private static Vec3 getTrianglePoint(TheAdapticonEntity self, int index) {
      LivingEntity target = self.getTarget();
      double baseAngle;
      if (target != null && target.isAlive()) {
         baseAngle = Math.atan2(self.getZ() - target.getZ(), self.getX() - target.getX());
      } else {
         baseAngle = (double)self.tickCount * 0.15;
      }

      double angle = baseAngle + (Math.PI * 2.0 / 3.0) * (double)index;
      return new Vec3(self.getX() + Math.cos(angle) * 7.0, self.getY() + 2.0, self.getZ() + Math.sin(angle) * 7.0);
   }
}
