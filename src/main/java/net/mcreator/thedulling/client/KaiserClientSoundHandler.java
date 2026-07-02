package net.mcreator.thedulling.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.KaiserEntity;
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
public class KaiserClientSoundHandler {
   private static final ResourceLocation KAZOTSKY_SOUND = ResourceLocation.fromNamespaceAndPath("thedulling", "kazotsky_kick_mono");
   private static final float KAZOTSKY_VOLUME = 4.0F;
   private static final float KAZOTSKY_PITCH = 1.0F;
   private static final double MUSIC_SUPPRESSION_DISTANCE = 64.0;
   private static final double MUSIC_SUPPRESSION_DISTANCE_SQR = 4096.0;
   private static final Map<Integer, KaiserClientSoundHandler.KaiserKazotskySound> ACTIVE_SOUNDS = new HashMap<>();

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null) {
            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(KAZOTSKY_SOUND);
            if (sound == null) {
               stopAll();
            } else {
               Set<Integer> validDanceIds = new HashSet<>();
               boolean suppressBackgroundMusic = false;

               for (Entity entity : mc.level.entitiesForRendering()) {
                  if (entity instanceof KaiserEntity) {
                     KaiserEntity kaiser = (KaiserEntity)entity;
                     if (isValidDanceSource(kaiser, mc)) {
                        int id = kaiser.getId();
                        validDanceIds.add(id);
                        if (mc.player.distanceToSqr(kaiser) <= 4096.0) {
                           suppressBackgroundMusic = true;
                        }

                        KaiserClientSoundHandler.KaiserKazotskySound active = ACTIVE_SOUNDS.get(id);
                        if (active == null || active.isEnded()) {
                           KaiserClientSoundHandler.KaiserKazotskySound newSound = new KaiserClientSoundHandler.KaiserKazotskySound(sound, kaiser);
                           ACTIVE_SOUNDS.put(id, newSound);
                           mc.getSoundManager().play(newSound);
                        }
                     }
                  }
               }

               if (suppressBackgroundMusic) {
                  mc.getMusicManager().stopPlaying();
               }

               Iterator<Entry<Integer, KaiserClientSoundHandler.KaiserKazotskySound>> iterator = ACTIVE_SOUNDS.entrySet().iterator();

               while (iterator.hasNext()) {
                  Entry<Integer, KaiserClientSoundHandler.KaiserKazotskySound> entry = iterator.next();
                  KaiserClientSoundHandler.KaiserKazotskySound active = entry.getValue();
                  if (!validDanceIds.contains(entry.getKey()) || active.isEnded() || !active.isSourceValid(mc)) {
                     active.requestStop();
                     iterator.remove();
                  }
               }
            }
         } else {
            stopAll();
         }
      }
   }

   private static boolean isValidDanceSource(KaiserEntity kaiser, Minecraft mc) {
      return kaiser != null && kaiser.level() == mc.level && kaiser.isAlive() && !kaiser.isRemoved() && kaiser.shouldPlayDanceMusicClient();
   }

   private static void stopAll() {
      for (KaiserClientSoundHandler.KaiserKazotskySound sound : ACTIVE_SOUNDS.values()) {
         sound.requestStop();
      }

      ACTIVE_SOUNDS.clear();
   }

   private static class KaiserKazotskySound extends AbstractTickableSoundInstance {
      private final KaiserEntity source;
      private boolean requestStopFlag = false;
      private boolean ended = false;

      KaiserKazotskySound(SoundEvent event, KaiserEntity source) {
         super(event, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
         this.source = source;
         this.volume = 4.0F;
         this.pitch = 1.0F;
         this.looping = true;
         this.delay = 0;
         this.relative = false;
         this.attenuation = Attenuation.LINEAR;
         this.updatePosition();
      }

      public void tick() {
         if (!this.ended) {
            Minecraft mc = Minecraft.getInstance();
            if (!this.requestStopFlag && this.isSourceValid(mc)) {
               this.updatePosition();
            } else {
               this.stopAndMarkEnded();
            }
         }
      }

      private void updatePosition() {
         if (this.source != null) {
            this.x = this.source.getX();
            this.y = this.source.getY() + (double)this.source.getBbHeight() * 0.5;
            this.z = this.source.getZ();
         }
      }

      public void requestStop() {
         this.requestStopFlag = true;
      }

      public boolean isEnded() {
         return this.ended;
      }

      public boolean isSourceValid(Minecraft mc) {
         return this.source != null
            && mc != null
            && mc.level != null
            && this.source.level() == mc.level
            && this.source.isAlive()
            && !this.source.isRemoved()
            && this.source.shouldPlayDanceMusicClient();
      }

      private void stopAndMarkEnded() {
         this.stop();
         this.ended = true;
      }
   }
}
