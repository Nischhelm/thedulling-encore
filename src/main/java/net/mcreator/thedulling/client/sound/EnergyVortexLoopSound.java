package net.mcreator.thedulling.client.sound;

import java.util.HashMap;
import java.util.Map;
import net.mcreator.thedulling.entity.EnergyVortexEntity;
import net.mcreator.thedulling.init.ThedullingModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

public class EnergyVortexLoopSound extends AbstractTickableSoundInstance {
   private static final Map<Integer, EnergyVortexLoopSound> ACTIVE = new HashMap<>();
   private final EnergyVortexEntity entity;

   public EnergyVortexLoopSound(EnergyVortexEntity entity) {
      super((SoundEvent)ThedullingModSounds.TORNADO.get(), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
      this.entity = entity;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.0F;
      this.pitch = 1.0F;
      this.x = entity.getX();
      this.y = entity.getY() + (double)(entity.getMaxHeight() * 0.4F);
      this.z = entity.getZ();
   }

   public static void ensurePlaying(EnergyVortexEntity entity) {
      if (Minecraft.getInstance().level != null) {
         if (!ACTIVE.containsKey(entity.getId())) {
            EnergyVortexLoopSound sound = new EnergyVortexLoopSound(entity);
            ACTIVE.put(entity.getId(), sound);
            Minecraft.getInstance().getSoundManager().play(sound);
         }
      }
   }

   public void tick() {
      if (this.entity != null && this.entity.isAlive() && !this.entity.isRemoved()) {
         this.x = this.entity.getX();
         this.y = this.entity.getY() + (double)(this.entity.getCurrentHeight(0.0F) * 0.4F);
         this.z = this.entity.getZ();
         float lifeScale = this.entity.getVisualScale(0.0F);
         this.volume = 2.0F * Mth.clamp(lifeScale, 0.0F, 1.0F);
         this.pitch = 1.0F;
         if (this.volume <= 0.001F) {
            ACTIVE.remove(this.entity.getId());
            this.stop();
         }
      } else {
         ACTIVE.remove(this.entity.getId());
         this.stop();
      }
   }
}
