package net.mcreator.thedulling.entity;

import net.minecraft.server.level.ServerLevel;

public final class AdapticonChargeShockwaveAttack {
   private AdapticonChargeShockwaveAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingcharge");
      castShockwave(self, level);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 5 || t == 10) {
         castShockwave(self, level);
      }

      if (t >= 50) {
         self.triggerAttackSwing();
         self.setFlightLoopAnimation("flying");
         AdapticonBaseAttackController.endCurrentAttack(self);
      }
   }

   private static void castShockwave(TheAdapticonEntity self, ServerLevel level) {
      double targetY = self.getTarget() != null ? self.getTarget().getY() : self.getY();
      double rotation = AdapticonShockwaveAttack.rotationTowardTarget(self);
      AdapticonShockwaveAttack.scheduleShockwave(level, self.getX(), targetY, self.getZ(), 32.0, 6.0, 80, 20.0F, 180.0, rotation);
   }
}
