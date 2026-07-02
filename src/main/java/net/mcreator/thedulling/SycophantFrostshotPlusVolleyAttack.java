package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SycophantEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public class SycophantFrostshotPlusVolleyAttack implements ISycophantAttack {
   private int castTicks;
   private int nextVolleyTick;

   @Override
   public void start(SycophantEntity mob, LivingEntity target) {
      this.castTicks = 100;
      this.nextVolleyTick = 0;
      SycophantCastingSystem.setCasting(mob, true);
   }

   @Override
   public boolean tick(SycophantEntity mob) {
      if (mob.level().isClientSide) {
         return false;
      } else {
         LivingEntity t = mob.getTarget();
         if (t != null && t.isAlive()) {
            if (mob.level() instanceof ServerLevel level) {
               int elapsed = 100 - this.castTicks;
               if (elapsed == this.nextVolleyTick) {
                  this.nextVolleyTick += 20;
                  firePlusVolley(level, mob, t);
               }

               this.castTicks--;
               if (this.castTicks <= 0) {
                  SycophantCastingSystem.setCasting(mob, false);
                  return true;
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            SycophantCastingSystem.setCasting(mob, false);
            return true;
         }
      }
   }

   @Override
   public void finish(SycophantEntity mob) {
      SycophantCastingSystem.setCasting(mob, false);
   }

   private static void firePlusVolley(ServerLevel level, SycophantEntity mob, LivingEntity target) {
      Vec3 origin = new Vec3(mob.getX(), mob.getEyeY() - 0.1, mob.getZ());
      Vec3 toTarget = new Vec3(target.getX(), target.getEyeY(), target.getZ()).subtract(origin).normalize();
      Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);
      Vec3 right = toTarget.cross(worldUp);
      if (right.lengthSqr() < 1.0E-6) {
         right = new Vec3(1.0, 0.0, 0.0);
      }

      right = right.normalize();
      Vec3 up = right.cross(toTarget).normalize();
      double spacing = 1.2;
      shootFrom(level, mob, target, origin, 1.6F, 1.0F);
      shootFrom(level, mob, target, origin.add(right.scale(spacing)), 1.6F, 1.0F);
      shootFrom(level, mob, target, origin.add(right.scale(-spacing)), 1.6F, 1.0F);
      shootFrom(level, mob, target, origin.add(up.scale(spacing)), 1.6F, 1.0F);
      shootFrom(level, mob, target, origin.add(up.scale(-spacing)), 1.6F, 1.0F);
   }

   private static void shootFrom(ServerLevel level, SycophantEntity mob, LivingEntity target, Vec3 spawnPos, float velocity, float inaccuracy) {
      if (((EntityType)ThedullingModEntities.FROSTSHOT.get()).create(level) instanceof Projectile p) {
         p.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
         p.setOwner(mob);
         double dx = target.getX() - spawnPos.x;
         double dy = target.getEyeY() - spawnPos.y;
         double dz = target.getZ() - spawnPos.z;
         p.shoot(dx, dy, dz, velocity, inaccuracy);
         level.addFreshEntity(p);
      }
   }
}
