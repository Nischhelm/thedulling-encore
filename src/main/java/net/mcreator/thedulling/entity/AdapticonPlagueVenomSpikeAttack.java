package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;

public final class AdapticonPlagueVenomSpikeAttack {
   private AdapticonPlagueVenomSpikeAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingshoot");
      fireOne(self, level);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 10 || t == 20) {
         fireOne(self, level);
      }

      if (t >= 30) {
         self.setFlightLoopAnimation("flying");
         AdapticonPlagueModeController.endCurrentAttack(self);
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

         if (((EntityType)ThedullingModEntities.VENOM_SPIKE.get()).create(level) instanceof AbstractArrow spike) {
            spike.setOwner(self);
            spike.setPos(spawn.x, spawn.y, spawn.z);
            spike.shoot(dir.x, dir.y, dir.z, 0.85F, 0.0F);
            level.addFreshEntity(spike);
         }
      }
   }
}
