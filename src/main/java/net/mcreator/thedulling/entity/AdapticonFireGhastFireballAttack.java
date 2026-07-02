package net.mcreator.thedulling.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.phys.Vec3;

public final class AdapticonFireGhastFireballAttack {
   private AdapticonFireGhastFireballAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingshoot");
      fireOne(self, level);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 10 || t == 20 || t == 30 || t == 40) {
         fireOne(self, level);
      }

      if (t >= 50) {
         self.setFlightLoopAnimation("flying");
         AdapticonFireModeController.endCurrentAttack(self);
      }
   }

   private static void fireOne(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         Vec3 spawn = self.position().add(self.getViewVector(1.0F).scale(3.0)).add(0.0, 2.5, 0.0);
         Vec3 dir = target.getEyePosition().subtract(spawn);
         if (dir.lengthSqr() <= 1.0E-6) {
            dir = self.getViewVector(1.0F);
         }

         level.playSound(null, spawn.x, spawn.y, spawn.z, SoundEvents.GHAST_SHOOT, SoundSource.HOSTILE, 2.0F, Mth.nextFloat(self.getRandom(), 0.95F, 1.05F));
         LargeFireball fireball = new LargeFireball(level, self, dir.x, dir.y, dir.z, 1);
         fireball.moveTo(spawn.x, spawn.y, spawn.z, self.getYRot(), self.getXRot());
         level.addFreshEntity(fireball);
      }
   }
}
