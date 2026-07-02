package net.mcreator.thedulling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ManaClientData {
   private static int currentMana = 0;
   private static int maxMana = 0;
   private static int shakeUntilTick = 0;
   private static int hopUntilTick = 0;

   public static void receive(int newCurrentMana, int newMaxMana) {
      Minecraft minecraft = Minecraft.getInstance();
      int guiTicks = minecraft.gui == null ? 0 : minecraft.gui.getGuiTicks();
      if (newCurrentMana < currentMana) {
         shakeUntilTick = guiTicks + 10;
      } else if (newCurrentMana > currentMana) {
         hopUntilTick = guiTicks + 24;
      }

      currentMana = Math.max(0, newCurrentMana);
      maxMana = Math.max(0, newMaxMana);
   }

   public static void reset() {
      currentMana = 0;
      maxMana = 0;
      shakeUntilTick = 0;
      hopUntilTick = 0;
   }

   public static int getCurrentMana() {
      return currentMana;
   }

   public static int getMaxMana() {
      return maxMana;
   }

   public static boolean shouldShake(int guiTicks) {
      return guiTicks < shakeUntilTick;
   }

   public static int getHoppingIndex(int guiTicks) {
      int iconCount = Mth.ceil((float)maxMana / 2.0F);
      return iconCount > 0 && guiTicks < hopUntilTick ? guiTicks / 2 % iconCount : -1;
   }
}
