package net.mcreator.thedulling.client;

import net.mcreator.thedulling.entity.ChronomancerEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class ChronomancerBubbleLoopSound extends AbstractTickableSoundInstance {
   private final ChronomancerEntity chronomancer;

   public ChronomancerBubbleLoopSound(ChronomancerEntity chronomancer, SoundEvent sound) {
      super(sound, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
      this.chronomancer = chronomancer;
      this.looping = true;
      this.delay = 0;
      this.volume = 3.0F;
      this.pitch = 1.0F;
      this.attenuation = Attenuation.LINEAR;
      this.relative = false;
      this.updatePosition();
   }

   public void tick() {
      if (this.chronomancer != null && !this.chronomancer.isRemoved() && this.chronomancer.isAlive() && this.chronomancer.hasTimeBubbleVisual()) {
         this.volume = 3.0F;
         this.pitch = 1.0F;
         this.updatePosition();
      } else {
         this.stop();
      }
   }

   public boolean isFor(ChronomancerEntity entity) {
      return this.chronomancer == entity;
   }

   public boolean shouldStillExist() {
      return this.chronomancer != null && !this.chronomancer.isRemoved() && this.chronomancer.isAlive() && this.chronomancer.hasTimeBubbleVisual();
   }

   public void requestStop() {
      this.stop();
   }

   private void updatePosition() {
      this.x = this.chronomancer.getX();
      this.y = this.chronomancer.getY() + (double)this.chronomancer.getBbHeight() * 0.5;
      this.z = this.chronomancer.getZ();
   }
}
