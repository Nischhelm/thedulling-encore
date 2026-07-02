package net.mcreator.thedulling.client;

import net.mcreator.thedulling.client.sounds.DullingChunkAmbientSoundInstance;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class ShadowcreepSoundHandler {
   private static DullingChunkAmbientSoundInstance ambientInstance = null;

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null) {
            if (mc.player == null) {
               if (ambientInstance != null) {
                  mc.getSoundManager().stop(ambientInstance);
                  ambientInstance = null;
               }
            } else {
               boolean hasShadowcreep = mc.player.hasEffect((MobEffect)ThedullingModMobEffects.SHADOWCREEP.get());
               if (hasShadowcreep) {
                  if (ambientInstance == null) {
                     ambientInstance = new DullingChunkAmbientSoundInstance();
                     mc.getSoundManager().play(ambientInstance);
                  }
               } else if (ambientInstance != null) {
                  mc.getSoundManager().stop(ambientInstance);
                  ambientInstance = null;
               }
            }
         }
      }
   }
}
