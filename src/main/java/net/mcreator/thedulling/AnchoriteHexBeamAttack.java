package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SepulchreAnchoriteEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class AnchoriteHexBeamAttack implements AnchoriteAttack {
   private static final int DURATION_TICKS = 40;
   private Vec3 markedPosition = Vec3.ZERO;
   private boolean beamTriggered = false;

   @Override
   public int getDurationTicks() {
      return 40;
   }

   @Override
   public void start(SepulchreAnchoriteEntity mob, LivingEntity target) {
      this.beamTriggered = false;
      mob.setAnchoriteIdleAnimation("idlechant");
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      if (target != null) {
         this.markedPosition = new Vec3(target.getX(), target.getY(), target.getZ());
      } else {
         this.markedPosition = mob.position();
      }

      this.spawnWarningRing(mob);
   }

   @Override
   public void tick(SepulchreAnchoriteEntity mob, LivingEntity target, int attackTick) {
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      if (target != null && target.isAlive()) {
         mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }

      if (attackTick == 15 && !this.beamTriggered) {
         this.beamTriggered = true;
         this.triggerBeam(mob);
      }
   }

   @Override
   public void stop(SepulchreAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetAnchoriteIdleAnimation();
   }

   private void spawnWarningRing(SepulchreAnchoriteEntity mob) {
      if (mob.level() instanceof ServerLevel level) {
         double var14 = 3.0;
         double y = this.markedPosition.y + 0.15;

         for (int sound = 0; sound < 72; sound++) {
            double angle = (Math.PI * 2) * (double)sound / 72.0;
            double x = this.markedPosition.x + Math.cos(angle) * var14;
            double z = this.markedPosition.z + Math.sin(angle) * var14;
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.0, 0.02, 0.0, 0.01);
         }

         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hexring"));
         if (sound != null) {
            level.playSound(
               null,
               this.markedPosition.x,
               this.markedPosition.y,
               this.markedPosition.z,
               sound,
               SoundSource.HOSTILE,
               1.6F,
               0.6F + mob.getRandom().nextFloat() * 0.1F
            );
         }
      }
   }

   private void triggerBeam(SepulchreAnchoriteEntity mob) {
      if (mob.level() instanceof ServerLevel level) {
         AngelicBeamManager.trigger(level, this.markedPosition, 80, 3.0F);
      }
   }
}
