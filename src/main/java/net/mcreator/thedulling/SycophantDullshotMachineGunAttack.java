package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SycophantEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

public class SycophantDullshotMachineGunAttack implements ISycophantAttack {
   private int castTicks;
   private int fireCooldown;
   private LivingEntity targetSnap;

   @Override
   public void start(SycophantEntity mob, LivingEntity target) {
      this.castTicks = 60;
      this.fireCooldown = 6;
      this.targetSnap = target;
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
               if (this.fireCooldown > 0) {
                  this.fireCooldown--;
               } else {
                  this.fireCooldown = 2 + mob.getRandom().nextInt(3);
                  shootAt(level, mob, t, 0.7F, 12.0F);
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

   private static void shootAt(ServerLevel level, SycophantEntity mob, LivingEntity target, float velocity, float inaccuracy) {
      if (((EntityType)ThedullingModEntities.NEBULA_CHARGE.get()).create(level) instanceof Projectile p) {
         double sx = mob.getX();
         double sy = mob.getEyeY() - 0.1;
         double sz = mob.getZ();
         p.setPos(sx, sy, sz);
         p.setOwner(mob);
         double dx = target.getX() - sx;
         double dy = target.getEyeY() - sy;
         double dz = target.getZ() - sz;
         p.shoot(dx, dy, dz, velocity, inaccuracy);
         level.addFreshEntity(p);
      }
   }
}
