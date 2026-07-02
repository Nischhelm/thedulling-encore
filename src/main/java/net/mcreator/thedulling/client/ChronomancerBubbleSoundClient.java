package net.mcreator.thedulling.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.ChronomancerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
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
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class ChronomancerBubbleSoundClient {
   private static final ResourceLocation LOOP_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "beam_loop");
   private static final Map<Integer, ChronomancerBubbleLoopSound> ACTIVE = new HashMap<>();

   private ChronomancerBubbleSoundClient() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level == null) {
            stopAll();
         } else {
            cleanupDeadSounds();
            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(LOOP_ID);
            if (sound != null) {
               for (Entity entity : level.entitiesForRendering()) {
                  if (entity instanceof ChronomancerEntity) {
                     ChronomancerEntity chronomancer = (ChronomancerEntity)entity;
                     if (chronomancer.hasTimeBubbleVisual() && chronomancer.isAlive()) {
                        if (!ACTIVE.containsKey(chronomancer.getId())) {
                           ChronomancerBubbleLoopSound loop = new ChronomancerBubbleLoopSound(chronomancer, sound);
                           ACTIVE.put(chronomancer.getId(), loop);
                           minecraft.getSoundManager().play(loop);
                        }
                     } else {
                        stopSoundFor(chronomancer.getId());
                     }
                  }
               }
            }
         }
      }
   }

   private static void cleanupDeadSounds() {
      Iterator<Entry<Integer, ChronomancerBubbleLoopSound>> iterator = ACTIVE.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<Integer, ChronomancerBubbleLoopSound> entry = iterator.next();
         ChronomancerBubbleLoopSound sound = entry.getValue();
         if (!sound.shouldStillExist()) {
            sound.requestStop();
            iterator.remove();
         }
      }
   }

   private static void stopSoundFor(int entityId) {
      ChronomancerBubbleLoopSound sound = ACTIVE.remove(entityId);
      if (sound != null) {
         sound.requestStop();
      }
   }

   private static void stopAll() {
      for (ChronomancerBubbleLoopSound sound : ACTIVE.values()) {
         sound.requestStop();
      }

      ACTIVE.clear();
   }
}
