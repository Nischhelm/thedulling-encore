package net.mcreator.thedulling.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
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
public final class FirstbornAvatarClientSoundHandler {
   private static final Map<Integer, FirstbornAvatarClientSoundHandler.FirstbornWindSound> ACTIVE_SOUNDS = new HashMap<>();
   private static final ResourceLocation FIRSTBORN_WIND_SOUND = ResourceLocation.fromNamespaceAndPath("thedulling", "firstbornwind");

   private FirstbornAvatarClientSoundHandler() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            stopAll();
         } else {
            SoundEvent soundEvent = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(FIRSTBORN_WIND_SOUND);
            if (soundEvent == null) {
               stopAll();
            } else {
               Set<Integer> seenFirstborns = new HashSet<>();

               for (Entity entity : mc.level.entitiesForRendering()) {
                  if (entity instanceof FirstbornAvatarEntity) {
                     FirstbornAvatarEntity firstborn = (FirstbornAvatarEntity)entity;
                     int entityId = firstborn.getId();
                     seenFirstborns.add(entityId);
                     FirstbornAvatarClientSoundHandler.FirstbornWindSound current = ACTIVE_SOUNDS.get(entityId);
                     if (firstborn.isAlive() && !firstborn.isRemoved()) {
                        if (current == null || current.isEnded()) {
                           FirstbornAvatarClientSoundHandler.FirstbornWindSound replacement = new FirstbornAvatarClientSoundHandler.FirstbornWindSound(
                              firstborn, soundEvent
                           );
                           ACTIVE_SOUNDS.put(entityId, replacement);
                           mc.getSoundManager().play(replacement);
                        }
                     } else if (current != null) {
                        current.requestStop();
                        ACTIVE_SOUNDS.remove(entityId);
                     }
                  }
               }

               Iterator<Entry<Integer, FirstbornAvatarClientSoundHandler.FirstbornWindSound>> iterator = ACTIVE_SOUNDS.entrySet().iterator();

               while (iterator.hasNext()) {
                  Entry<Integer, FirstbornAvatarClientSoundHandler.FirstbornWindSound> entry = iterator.next();
                  if (!seenFirstborns.contains(entry.getKey())) {
                     entry.getValue().requestStop();
                     iterator.remove();
                  }
               }
            }
         }
      }
   }

   private static void stopAll() {
      for (FirstbornAvatarClientSoundHandler.FirstbornWindSound sound : ACTIVE_SOUNDS.values()) {
         sound.requestStop();
      }

      ACTIVE_SOUNDS.clear();
   }

   private static final class FirstbornWindSound extends AbstractTickableSoundInstance {
      private final FirstbornAvatarEntity firstborn;
      private boolean requestStopFlag = false;
      private boolean ended = false;

      private FirstbornWindSound(FirstbornAvatarEntity firstborn, SoundEvent event) {
         super(event, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
         this.firstborn = firstborn;
         this.volume = 10.0F;
         this.pitch = 1.0F;
         this.looping = true;
         this.delay = 0;
         this.attenuation = Attenuation.LINEAR;
         this.updatePos();
      }

      private void updatePos() {
         this.x = (double)((float)this.firstborn.getX());
         this.y = (double)((float)(this.firstborn.getY() + (double)this.firstborn.getBbHeight() * 0.5));
         this.z = (double)((float)this.firstborn.getZ());
      }

      public void tick() {
         if (!this.ended) {
            if (!this.requestStopFlag && !this.firstborn.isRemoved() && this.firstborn.isAlive()) {
               this.updatePos();
            } else {
               this.stop();
               this.ended = true;
            }
         }
      }

      private void requestStop() {
         this.requestStopFlag = true;
      }

      private boolean isEnded() {
         return this.ended;
      }
   }
}
