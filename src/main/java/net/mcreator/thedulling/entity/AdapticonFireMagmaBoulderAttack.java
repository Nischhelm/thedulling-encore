package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class AdapticonFireMagmaBoulderAttack {
   private AdapticonFireMagmaBoulderAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         Vec3 spawn = self.position().add(self.getViewVector(1.0F).scale(3.0)).add(0.0, 2.5, 0.0);
         Vec3 aim = target.getEyePosition().subtract(spawn);
         if (aim.lengthSqr() <= 1.0E-6) {
            aim = self.getViewVector(1.0F);
         }

         level.sendParticles(ParticleTypes.EXPLOSION, spawn.x, spawn.y, spawn.z, 8, 0.45, 0.45, 0.45, 0.02);
         level.sendParticles(ParticleTypes.LAVA, spawn.x, spawn.y, spawn.z, 16, 0.55, 0.55, 0.55, 0.02);
         level.playSound(null, spawn.x, spawn.y, spawn.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 1.2F);
         MagmaBoulderEntity boulder = new MagmaBoulderEntity((EntityType<? extends MagmaBoulderEntity>)ThedullingModEntities.MAGMA_BOULDER.get(), level);
         boulder.setOwner(self);
         boulder.moveTo(spawn.x, spawn.y, spawn.z, self.getYRot(), self.getXRot());
         boulder.shoot(aim.x, aim.y, aim.z, 1.0F, 0.0F);
         level.addFreshEntity(boulder);
      } else {
         AdapticonFireModeController.endCurrentAttack(self);
      }
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t >= 20) {
         AdapticonFireModeController.endCurrentAttack(self);
      }
   }
}
