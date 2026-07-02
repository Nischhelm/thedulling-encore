package net.mcreator.thedulling.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class BloodRainClientState {
   private static boolean active = false;
   private static float visualStrength = 0.0F;
   public static float FADE_IN_PER_TICK = 0.035F;
   public static float FADE_OUT_PER_TICK = 0.045F;

   private BloodRainClientState() {
   }

   public static void setActive(boolean value) {
      active = value;
   }

   public static boolean isActive() {
      return active;
   }

   public static float getVisualStrength() {
      return visualStrength;
   }

   public static boolean shouldRenderIn(ClientLevel level) {
      return level != null && level.dimension() == Level.OVERWORLD && (active || visualStrength > 0.01F);
   }

   public static void clientTick() {
      if (active) {
         visualStrength = Math.min(1.0F, visualStrength + FADE_IN_PER_TICK);
      } else {
         visualStrength = Math.max(0.0F, visualStrength - FADE_OUT_PER_TICK);
      }
   }
}
