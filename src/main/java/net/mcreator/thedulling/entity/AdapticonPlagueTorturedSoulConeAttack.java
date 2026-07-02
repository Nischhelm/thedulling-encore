package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class AdapticonPlagueTorturedSoulConeAttack {
   private static final int SHOTS_PER_VOLLEY = 9;
   private static final double HALF_ANGLE_RAD = Math.toRadians(30.0);
   private static final double PENTAGRAM_RADIUS = 2.4;
   private static final double PENTAGRAM_LINE_STEP = 0.18;

   private AdapticonPlagueTorturedSoulConeAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingcharge");
      spawnPentagramFx(self, level);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 20) {
         self.triggerAttackSwing();
         self.setFlightLoopAnimation("flying");
         fireVolley(self, level);
      } else if (t == 25 || t == 30) {
         fireVolley(self, level);
      }

      if (t >= 35) {
         AdapticonPlagueModeController.endCurrentAttack(self);
      }
   }

   private static void fireVolley(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         Vec3 spawn = self.position().add(self.getViewVector(1.0F).scale(3.0)).add(0.0, 2.0, 0.0);
         Vec3 axis = target.getEyePosition().subtract(spawn);
         if (axis.lengthSqr() <= 1.0E-6) {
            axis = self.getViewVector(1.0F);
         }

         axis = axis.normalize();
         level.sendParticles(ParticleTypes.EXPLOSION, spawn.x, spawn.y, spawn.z, 8, 0.45, 0.45, 0.45, 0.02);
         level.playSound(null, spawn.x, spawn.y, spawn.z, SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 2.0F, 0.2F);
         level.playSound(null, spawn.x, spawn.y, spawn.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 1.2F);
         Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);
         Vec3 right = axis.cross(worldUp);
         if (right.lengthSqr() <= 1.0E-6) {
            right = new Vec3(1.0, 0.0, 0.0);
         }

         right = right.normalize();
         Vec3 up = right.cross(axis).normalize();

         for (int i = 0; i < 9; i++) {
            Vec3 dir = randomConeDirection(self, axis, right, up);
            if (((EntityType)ThedullingModEntities.TORTURED_SOUL.get()).create(level) instanceof TorturedSoulEntity soul) {
               soul.setOwner(self);
               soul.setPos(spawn.x, spawn.y, spawn.z);
               soul.shoot(dir.x, dir.y, dir.z, 0.55F, 0.0F);
               level.addFreshEntity(soul);
            }
         }
      }
   }

   private static void spawnPentagramFx(TheAdapticonEntity self, ServerLevel level) {
      Vec3 center = self.position().add(self.getViewVector(1.0F).scale(3.0)).add(0.0, 2.0, 0.0);
      LivingEntity target = self.getTarget();
      Vec3 axis;
      if (target != null && target.isAlive()) {
         axis = target.getEyePosition().subtract(center);
         if (axis.lengthSqr() <= 1.0E-6) {
            axis = self.getViewVector(1.0F);
         }
      } else {
         axis = self.getViewVector(1.0F);
      }

      axis = axis.normalize();
      Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);
      Vec3 right = axis.cross(worldUp);
      if (right.lengthSqr() <= 1.0E-6) {
         right = new Vec3(1.0, 0.0, 0.0);
      }

      right = right.normalize();
      Vec3 up = right.cross(axis).normalize();
      Vec3[] points = new Vec3[5];

      for (int i = 0; i < 5; i++) {
         double angle = (-Math.PI / 2) + (double)i * (Math.PI * 2.0 / 5.0);
         double x = Math.cos(angle) * 2.4;
         double y = Math.sin(angle) * 2.4;
         points[i] = center.add(right.scale(x)).add(up.scale(y));
      }

      for (int i = 0; i < 5; i++) {
         spawnInkLine(level, points[i], points[(i + 1) % 5]);
      }

      for (int i = 0; i < 5; i++) {
         spawnInkLine(level, points[i], points[(i + 2) % 5]);
      }
   }

   private static void spawnInkLine(ServerLevel level, Vec3 from, Vec3 to) {
      Vec3 delta = to.subtract(from);
      double length = delta.length();
      if (!(length <= 1.0E-6)) {
         Vec3 step = delta.normalize().scale(0.18);
         int count = Math.max(1, (int)Math.ceil(length / 0.18));
         Vec3 pos = from;

         for (int i = 0; i <= count; i++) {
            level.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
            pos = pos.add(step);
         }
      }
   }

   private static Vec3 randomConeDirection(TheAdapticonEntity self, Vec3 axis, Vec3 right, Vec3 up) {
      double u = self.getRandom().nextDouble();
      double v = self.getRandom().nextDouble();
      double cosTheta = Mth.lerp(u, Math.cos(HALF_ANGLE_RAD), 1.0);
      double sinTheta = Math.sqrt(Math.max(0.0, 1.0 - cosTheta * cosTheta));
      double phi = v * (Math.PI * 2);
      Vec3 offset = right.scale(Math.cos(phi) * sinTheta).add(up.scale(Math.sin(phi) * sinTheta));
      return axis.scale(cosTheta).add(offset).normalize();
   }
}
