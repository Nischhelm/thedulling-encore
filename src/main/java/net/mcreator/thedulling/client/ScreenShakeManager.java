package net.mcreator.thedulling.client;

import java.util.Random;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class ScreenShakeManager {
   private static int remaining;
   private static float intensity;
   private static final Random RNG = new Random();

   public static void startShake(int ticks, float baseIntensity) {
      remaining = Math.max(remaining, ticks);
      intensity = Math.max(intensity, baseIntensity);
   }

   public static void stopShake() {
      remaining = 0;
      intensity = 0.0F;
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         if (remaining > 0) {
            remaining--;
            if (remaining == 0) {
               intensity = 0.0F;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onComputeCamera(ComputeCameraAngles e) {
      if (remaining > 0 && !(intensity <= 0.0F)) {
         float lifeScale = Math.min(1.0F, (float)remaining / 10.0F);
         float jit = intensity * lifeScale;
         float yawJit = (RNG.nextFloat() - 0.5F) * 2.0F * jit;
         float pitchJit = (RNG.nextFloat() - 0.5F) * 1.2F * jit;
         float rollJit = (RNG.nextFloat() - 0.5F) * 0.8F * jit;
         e.setYaw(e.getYaw() + yawJit);
         e.setPitch(e.getPitch() + pitchJit);
         e.setRoll(e.getRoll() + rollJit);
      }
   }
}
