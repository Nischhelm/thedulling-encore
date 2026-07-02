package net.mcreator.thedulling.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.ChoirEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class ChoirClientSoundHandler {
   private static final Map<Integer, ChoirClientSoundHandler.ChoirMovingRecordSound> ACTIVE_SOUNDS = new HashMap<>();

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            stopAll();
         } else {
            Set<Integer> seenChoirs = new HashSet<>();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof ChoirEntity) {
                  ChoirEntity choir = (ChoirEntity)entity;
                  int entityId = choir.getId();
                  seenChoirs.add(entityId);
                  int idx = choir.getSyncedTrackIndex();
                  long end = choir.getSyncedTrackEnd();
                  ChoirClientSoundHandler.ChoirMovingRecordSound current = ACTIVE_SOUNDS.get(entityId);
                  if (idx >= 0 && end > 0L && choir.isAlive() && !choir.isRemoved()) {
                     if (current == null || current.isEnded() || current.getTrackIndex() != idx || current.getTrackEnd() != end) {
                        if (current != null) {
                           current.requestStop();
                        }

                        ResourceLocation soundId = ChoirEntity.getDiscSoundId(idx);
                        SoundEvent sound = soundId == null ? null : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(soundId);
                        if (sound != null) {
                           ChoirClientSoundHandler.ChoirMovingRecordSound replacement = new ChoirClientSoundHandler.ChoirMovingRecordSound(
                              choir, idx, sound, end
                           );
                           ACTIVE_SOUNDS.put(entityId, replacement);
                           mc.getSoundManager().play(replacement);
                        } else {
                           ACTIVE_SOUNDS.remove(entityId);
                        }
                     }
                  } else if (current != null) {
                     current.requestStop();
                     ACTIVE_SOUNDS.remove(entityId);
                  }
               }
            }

            Iterator<Entry<Integer, ChoirClientSoundHandler.ChoirMovingRecordSound>> it = ACTIVE_SOUNDS.entrySet().iterator();

            while (it.hasNext()) {
               Entry<Integer, ChoirClientSoundHandler.ChoirMovingRecordSound> entry = it.next();
               if (!seenChoirs.contains(entry.getKey())) {
                  entry.getValue().requestStop();
                  it.remove();
               }
            }
         }
      }
   }

   private static void stopAll() {
      for (ChoirClientSoundHandler.ChoirMovingRecordSound sound : ACTIVE_SOUNDS.values()) {
         sound.requestStop();
      }

      ACTIVE_SOUNDS.clear();
   }

   private static class ChoirMovingRecordSound extends AbstractTickableSoundInstance {
      private final ChoirEntity choir;
      private final int trackIndex;
      private final long trackEnd;
      private boolean requestStopFlag = false;
      private boolean ended = false;

      ChoirMovingRecordSound(ChoirEntity choir, int trackIndex, SoundEvent event, long trackEnd) {
         super(event, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
         this.choir = choir;
         this.trackIndex = trackIndex;
         this.trackEnd = trackEnd;
         this.volume = 1.0F;
         this.pitch = 1.0F;
         this.looping = false;
         this.attenuation = Attenuation.LINEAR;
         this.updatePos();
      }

      private void updatePos() {
         this.x = (double)((float)this.choir.getX());
         this.y = (double)((float)(this.choir.getY() + 0.5));
         this.z = (double)((float)this.choir.getZ());
      }

      public void tick() {
         if (!this.ended) {
            if (!this.requestStopFlag
               && !this.choir.isRemoved()
               && this.choir.isAlive()
               && this.choir.getSyncedTrackIndex() == this.trackIndex
               && this.choir.getSyncedTrackEnd() == this.trackEnd
               && (this.choir.level() == null || this.choir.level().getGameTime() < this.trackEnd)) {
               this.updatePos();
            } else {
               this.stop();
               this.ended = true;
            }
         }
      }

      public void requestStop() {
         this.requestStopFlag = true;
      }

      public boolean isEnded() {
         return this.ended;
      }

      public int getTrackIndex() {
         return this.trackIndex;
      }

      public long getTrackEnd() {
         return this.trackEnd;
      }
   }
}
