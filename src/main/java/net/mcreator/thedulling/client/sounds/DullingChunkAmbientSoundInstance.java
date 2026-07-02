package net.mcreator.thedulling.client.sounds;

import net.mcreator.thedulling.client.DullingClientData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.registries.ForgeRegistries;

public class DullingChunkAmbientSoundInstance extends AbstractTickableSoundInstance {
   public DullingChunkAmbientSoundInstance() {
      super(getSoundEvent(), SoundSource.AMBIENT, RandomSource.create());
      this.looping = true;
      this.delay = 0;
      this.volume = 0.5F;
      this.pitch = 1.0F;
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player != null) {
         this.x = (double)((float)mc.player.getX());
         this.y = (double)((float)mc.player.getY());
         this.z = (double)((float)mc.player.getZ());
      }
   }

   private static SoundEvent getSoundEvent() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullingchunkambience"));
   }

   public void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.player == null || mc.level == null) {
         this.stop();
      } else if (!DullingClientData.shouldPlayChunkAmbience()) {
         this.stop();
      } else {
         this.x = mc.player.getX();
         this.y = mc.player.getY();
         this.z = mc.player.getZ();
      }
   }
}
