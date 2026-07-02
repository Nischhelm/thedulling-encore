package net.mcreator.thedulling.client.sounds;

import net.mcreator.thedulling.entity.UmbralBlackHoleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.registries.ForgeRegistries;

public class UmbralBlackHoleSoundInstance extends AbstractTickableSoundInstance {
   private final UmbralBlackHoleEntity blackHole;

   public UmbralBlackHoleSoundInstance(UmbralBlackHoleEntity blackHole) {
      super(getSoundEvent(), SoundSource.HOSTILE, RandomSource.create());
      this.blackHole = blackHole;
      this.looping = true;
      this.delay = 0;
      this.x = (double)((float)blackHole.getX());
      this.y = (double)((float)blackHole.getY());
      this.z = (double)((float)blackHole.getZ());
      this.volume = 2.0F;
      this.pitch = 1.0F;
   }

   private static SoundEvent getSoundEvent() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "black_hole_screams"));
   }

   public void tick() {
      if (this.blackHole != null && !this.blackHole.isRemoved()) {
         this.x = (double)((float)this.blackHole.getX());
         this.y = (double)((float)this.blackHole.getY());
         this.z = (double)((float)this.blackHole.getZ());
      } else {
         this.stop();
      }
   }

   public static void play(UmbralBlackHoleEntity blackHole) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.level != null) {
         mc.getSoundManager().play(new UmbralBlackHoleSoundInstance(blackHole));
      }
   }
}
