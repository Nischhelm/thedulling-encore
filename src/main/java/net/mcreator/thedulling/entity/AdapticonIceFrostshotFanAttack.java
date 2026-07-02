package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class AdapticonIceFrostshotFanAttack {
   private static final double[] FAN_ANGLES_DEG = new double[]{-24.0, -18.0, -12.0, -6.0, 0.0, 6.0, 12.0, 18.0, 24.0};
   private static final double[] FAN_VERTICAL_OFFSETS = new double[]{2.5, 0.0, -2.5};

   private AdapticonIceFrostshotFanAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingcharge");
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 40) {
         self.triggerAttackSwing();
         self.setFlightLoopAnimation("flying");
         fireFans(self, level);
      }

      if (t >= 50) {
         AdapticonIceModeController.endCurrentAttack(self);
      }
   }

   private static void fireFans(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         Vec3 fxPos = self.position().add(self.getViewVector(1.0F).scale(3.0)).add(0.0, 2.5, 0.0);
         level.sendParticles(ParticleTypes.EXPLOSION, fxPos.x, fxPos.y, fxPos.z, 8, 0.45, 0.45, 0.45, 0.02);
         level.playSound(null, fxPos.x, fxPos.y, fxPos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 1.2F);
         level.playSound(null, fxPos.x, fxPos.y, fxPos.z, SoundEvents.BLAZE_DEATH, SoundSource.HOSTILE, 2.0F, 0.2F);
         level.playSound(null, fxPos.x, fxPos.y, fxPos.z, SoundEvents.POLAR_BEAR_DEATH, SoundSource.HOSTILE, 2.0F, 0.2F);
         Vec3 baseForward = target.getEyePosition().subtract(self.position()).normalize();
         Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);

         for (double verticalOffset : FAN_VERTICAL_OFFSETS) {
            Vec3 spawn = self.position().add(self.getViewVector(1.0F).scale(3.0)).add(0.0, 2.5 + verticalOffset, 0.0);
            Vec3 forward = target.getEyePosition().subtract(spawn);
            if (forward.lengthSqr() <= 1.0E-6) {
               forward = baseForward;
            } else {
               forward = forward.normalize();
            }

            for (double angleDeg : FAN_ANGLES_DEG) {
               Vec3 dir = rotateAroundAxis(forward, worldUp, Math.toRadians(angleDeg)).normalize();
               spawnFrostshot(level, self, spawn, dir);
            }
         }
      }
   }

   private static void spawnFrostshot(ServerLevel level, TheAdapticonEntity self, Vec3 spawn, Vec3 dir) {
      if (((EntityType)ThedullingModEntities.FROSTSHOT.get()).create(level) instanceof Projectile projectile) {
         projectile.setOwner(self);
         projectile.setPos(spawn.x, spawn.y, spawn.z);
         projectile.shoot(dir.x, dir.y, dir.z, 1.0F, 0.0F);
         level.addFreshEntity(projectile);
      }
   }

   private static Vec3 rotateAroundAxis(Vec3 vector, Vec3 axis, double angleRad) {
      Vec3 nAxis = axis.normalize();
      double cos = Math.cos(angleRad);
      double sin = Math.sin(angleRad);
      Vec3 term1 = vector.scale(cos);
      Vec3 term2 = nAxis.cross(vector).scale(sin);
      Vec3 term3 = nAxis.scale(nAxis.dot(vector) * (1.0 - cos));
      return term1.add(term2).add(term3);
   }
}
