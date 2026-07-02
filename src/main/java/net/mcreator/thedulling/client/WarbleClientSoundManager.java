package net.mcreator.thedulling.client;

import java.util.HashMap;
import java.util.Map;
import net.mcreator.thedulling.entity.WarbleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.ForgeRegistries;

public final class WarbleClientSoundManager {
   private static final Map<Integer, WarbleClientSoundManager.ActiveTrack> ACTIVE = new HashMap<>();

   private WarbleClientSoundManager() {
   }

   public static void tick(WarbleEntity warble) {
      if (warble != null) {
         int entityId = warble.getId();
         String soundId = warble.getClientTrackSoundId();
         long end = warble.getClientTrackEnd();
         if (soundId == null) {
            soundId = "";
         }

         if (!soundId.isEmpty() && end > 0L) {
            WarbleClientSoundManager.ActiveTrack active = ACTIVE.get(entityId);
            if (active != null && !active.sound.isEnded() && soundId.equals(active.soundId)) {
               if (warble.level() == null || warble.level().getGameTime() >= end) {
                  stop(entityId);
               }
            } else {
               stop(entityId);
               SoundEvent se = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath(soundId));
               if (se != null) {
                  WarbleClientSoundManager.WarbleMovingRecordSound sound = new WarbleClientSoundManager.WarbleMovingRecordSound(
                     entityId, warble, se, SoundSource.RECORDS, 1.0F, 1.0F, end
                  );
                  ACTIVE.put(entityId, new WarbleClientSoundManager.ActiveTrack(soundId, sound));
                  Minecraft.getInstance().getSoundManager().play(sound);
               }
            }
         } else {
            stop(entityId);
         }
      }
   }

   public static void stop(WarbleEntity warble) {
      if (warble != null) {
         stop(warble.getId());
      }
   }

   public static void stop(int entityId) {
      WarbleClientSoundManager.ActiveTrack active = ACTIVE.remove(entityId);
      if (active != null) {
         try {
            active.sound.requestStop();
         } catch (Throwable var4) {
         }

         try {
            Minecraft.getInstance().getSoundManager().stop(active.sound);
         } catch (Throwable var3) {
         }
      }
   }

   private static final class ActiveTrack {
      final String soundId;
      final WarbleClientSoundManager.WarbleMovingRecordSound sound;

      ActiveTrack(String soundId, WarbleClientSoundManager.WarbleMovingRecordSound sound) {
         this.soundId = soundId;
         this.sound = sound;
      }
   }

   private static final class WarbleMovingRecordSound extends AbstractTickableSoundInstance {
      private final int entityId;
      private final WarbleEntity warble;
      private final long endGameTime;
      private boolean requestStopFlag = false;
      private boolean ended = false;

      WarbleMovingRecordSound(int entityId, WarbleEntity warble, SoundEvent event, SoundSource src, float volume, float pitch, long endGameTime) {
         super(event, src, SoundInstance.createUnseededRandom());
         this.entityId = entityId;
         this.warble = warble;
         this.volume = volume;
         this.pitch = pitch;
         this.looping = false;
         this.endGameTime = endGameTime;
         this.attenuation = Attenuation.LINEAR;
         this.updatePos();
      }

      private void updatePos() {
         this.x = (double)((float)this.warble.getX());
         this.y = (double)((float)(this.warble.getY() + 0.5));
         this.z = (double)((float)this.warble.getZ());
      }

      public void tick() {
         if (!this.ended) {
            if (!this.requestStopFlag
               && !this.warble.isRemoved()
               && this.warble.isAlive()
               && this.warble.level() != null
               && this.warble.level().getGameTime() < this.endGameTime) {
               this.updatePos();
            } else {
               this.stop();
               this.ended = true;
               WarbleClientSoundManager.ACTIVE.remove(this.entityId);
            }
         }
      }

      public void requestStop() {
         this.requestStopFlag = true;
      }

      public boolean isEnded() {
         return this.ended;
      }
   }
}
