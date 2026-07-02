package net.mcreator.thedulling.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class AdapticonBossTimerHud {
   private static boolean visible = false;
   private static int countdownTicks = 0;

   private AdapticonBossTimerHud() {
   }

   public static void handlePacket(boolean visible, int countdownTicks) {
      AdapticonBossTimerHud.countdownTicks = Math.max(0, countdownTicks);
      AdapticonBossTimerHud.visible = visible && AdapticonBossTimerHud.countdownTicks > 0;
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      visible = false;
      countdownTicks = 0;
   }

   @SubscribeEvent
   public static void onRenderOverlay(Post event) {
      if (visible && countdownTicks > 0) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.font != null && !mc.options.hideGui) {
            ResourceKey<Level> dim = mc.player.level().dimension();
            if (Level.OVERWORLD.equals(dim)) {
               String timer = formatTime(countdownTicks);
               Component line1 = Component.literal(timer).withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.RED});
               Component line2 = Component.literal("The Adapticon is coming.").withStyle(ChatFormatting.RED);
               int sw = mc.getWindow().getGuiScaledWidth();
               int x1 = (sw - mc.font.width(line1)) / 2;
               int x2 = (sw - mc.font.width(line2)) / 2;
               int y1 = 10;
               int y2 = 24;
               event.getGuiGraphics().drawString(mc.font, line1, x1, y1, 16733525, true);
               event.getGuiGraphics().drawString(mc.font, line2, x2, y2, 16733525, true);
            }
         }
      }
   }

   private static String formatTime(int ticks) {
      int totalSeconds = Math.max(0, ticks / 20);
      int minutes = totalSeconds / 60;
      int seconds = totalSeconds % 60;
      return String.format("%02d:%02d", minutes, seconds);
   }
}
