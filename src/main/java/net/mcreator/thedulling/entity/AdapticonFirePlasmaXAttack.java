package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class AdapticonFirePlasmaXAttack {
   private static final double DIAGONAL_SPREAD = 0.2;

   private AdapticonFirePlasmaXAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingshoot");
      fireVolley(self, level);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t > 0 && t % 5 == 0 && t < 50) {
         fireVolley(self, level);
      }

      if (t >= 50) {
         self.setFlightLoopAnimation("flying");
         AdapticonFireModeController.endCurrentAttack(self);
      }
   }

   private static void fireVolley(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         Vec3 spawn = self.position().add(self.getViewVector(1.0F).scale(3.0)).add(0.0, 2.5, 0.0);
         Vec3 forward = target.getEyePosition().subtract(spawn);
         if (forward.lengthSqr() <= 1.0E-6) {
            forward = self.getViewVector(1.0F);
         }

         forward = forward.normalize();
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew"));
         if (sound != null) {
            level.playSound(null, spawn.x, spawn.y, spawn.z, sound, SoundSource.HOSTILE, 2.0F, Mth.nextFloat(self.getRandom(), 0.95F, 1.05F));
         }

         Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);
         Vec3 right = forward.cross(worldUp);
         if (right.lengthSqr() <= 1.0E-6) {
            right = new Vec3(1.0, 0.0, 0.0);
         }

         right = right.normalize();
         Vec3 up = right.cross(forward).normalize();
         Vec3[] dirs = new Vec3[]{
            forward,
            forward.add(right.scale(0.2)).add(up.scale(0.2)).normalize(),
            forward.add(right.scale(0.2)).add(up.scale(-0.2)).normalize(),
            forward.add(right.scale(-0.2)).add(up.scale(0.2)).normalize(),
            forward.add(right.scale(-0.2)).add(up.scale(-0.2)).normalize()
         };

         for (Vec3 dir : dirs) {
            PlasmaSphereEntity sphere = new PlasmaSphereEntity((EntityType<? extends PlasmaSphereEntity>)ThedullingModEntities.PLASMA_SPHERE.get(), level);
            sphere.setOwner(self);
            sphere.setPos(spawn.x, spawn.y, spawn.z);
            sphere.shoot(dir);
            level.addFreshEntity(sphere);
         }
      }
   }
}
