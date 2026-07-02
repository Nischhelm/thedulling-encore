package net.mcreator.thedulling.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.phys.Vec3;

public final class AdapticonPlagueRingsAndSkullsAttack {
   private static final Map<UUID, Vec3[]> SNAPSHOTTED_RING_CENTERS = new HashMap<>();
   private static final double TRIANGLE_CENTER_RADIUS = 3.0;
   private static final double RING_RADIUS = 1.5;
   private static final int RING_PARTICLE_POINTS = 18;

   private AdapticonPlagueRingsAndSkullsAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingbeam");
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         Vec3[] centers = buildTriangleCenters(target.position());
         SNAPSHOTTED_RING_CENTERS.put(self.getUUID(), centers);
         spawnRingParticles(level, centers);
      } else {
         SNAPSHOTTED_RING_CENTERS.remove(self.getUUID());
      }
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 10) {
         Vec3[] centers = SNAPSHOTTED_RING_CENTERS.get(self.getUUID());
         if (centers != null) {
            spawnAuras(level, centers, self);
         }
      }

      if (t < 50 && t % 5 == 0) {
         fireWitherSkullVolley(self, level);
      }

      if (t >= 50) {
         SNAPSHOTTED_RING_CENTERS.remove(self.getUUID());
         self.setFlightLoopAnimation("flying");
         AdapticonPlagueModeController.endCurrentAttack(self);
      }
   }

   private static Vec3[] buildTriangleCenters(Vec3 center) {
      Vec3[] result = new Vec3[3];

      for (int i = 0; i < 3; i++) {
         double angle = (-Math.PI / 2) + (double)i * (Math.PI * 2.0 / 3.0);
         result[i] = new Vec3(center.x + Math.cos(angle) * 3.0, center.y + 0.1, center.z + Math.sin(angle) * 3.0);
      }

      return result;
   }

   private static void spawnRingParticles(ServerLevel level, Vec3[] centers) {
      for (Vec3 center : centers) {
         for (int i = 0; i < 18; i++) {
            double angle = (Math.PI * 2) * (double)i / 18.0;
            double px = center.x + Math.cos(angle) * 1.5;
            double pz = center.z + Math.sin(angle) * 1.5;
            level.sendParticles(ParticleTypes.END_ROD, px, center.y, pz, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   private static void spawnAuras(ServerLevel level, Vec3[] centers, TheAdapticonEntity self) {
      AreaEffectCloud weakness = new AreaEffectCloud(level, centers[0].x, centers[0].y, centers[0].z);
      weakness.setOwner(self);
      weakness.setRadius(1.5F);
      weakness.setDuration(120);
      weakness.setWaitTime(0);
      weakness.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
      level.addFreshEntity(weakness);
      playBellEcho(level, centers[0], self);
      AreaEffectCloud wither = new AreaEffectCloud(level, centers[1].x, centers[1].y, centers[1].z);
      wither.setOwner(self);
      wither.setRadius(1.5F);
      wither.setDuration(120);
      wither.setWaitTime(0);
      wither.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0));
      level.addFreshEntity(wither);
      playBellEcho(level, centers[1], self);
      AreaEffectCloud armorCrush = new AreaEffectCloud(level, centers[2].x, centers[2].y, centers[2].z);
      armorCrush.setOwner(self);
      armorCrush.setRadius(1.5F);
      armorCrush.setDuration(120);
      armorCrush.setWaitTime(0);
      armorCrush.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 300, 0));
      level.addFreshEntity(armorCrush);
      playBellEcho(level, centers[2], self);
   }

   private static void playBellEcho(ServerLevel level, Vec3 pos, TheAdapticonEntity self) {
      float pitch = 0.95F + self.getRandom().nextFloat() * 0.1F;
      level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.0F, pitch);
   }

   private static void fireWitherSkullVolley(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         Vec3 spawn = self.position().add(self.getViewVector(1.0F).scale(3.0)).add(0.0, 2.5, 0.0);
         Vec3 baseDir = target.getEyePosition().subtract(spawn);
         if (baseDir.lengthSqr() <= 1.0E-6) {
            baseDir = self.getViewVector(1.0F);
         }

         baseDir = baseDir.normalize();
         Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);
         Vec3 right = baseDir.cross(worldUp);
         if (right.lengthSqr() <= 1.0E-6) {
            right = new Vec3(1.0, 0.0, 0.0);
         }

         right = right.normalize();
         Vec3[] dirs = new Vec3[]{baseDir, baseDir.add(right.scale(0.12)).normalize(), baseDir.add(right.scale(-0.12)).normalize()};

         for (Vec3 dir : dirs) {
            WitherSkull skull = new WitherSkull(level, self, dir.x, dir.y, dir.z);
            skull.setPos(spawn.x, spawn.y, spawn.z);
            level.addFreshEntity(skull);
         }

         level.playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.0F, 0.6F);
      }
   }
}
