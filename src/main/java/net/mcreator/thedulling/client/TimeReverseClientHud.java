package net.mcreator.thedulling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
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
public final class TimeReverseClientHud {
   private static final int TIMER_COLOR = -14554160;
   private static final int PIXELS_ABOVE_CROSSHAIR = 24;

   private TimeReverseClientHud() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (!minecraft.isPaused()) {
            TimeReverseClientState.clientTick();
         }
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      if (TimeReverseClientState.isVisible()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.player != null && !minecraft.options.hideGui) {
            GuiGraphics graphics = event.getGuiGraphics();
            String text = TimeReverseClientState.getHudText();
            int screenWidth = minecraft.getWindow().getGuiScaledWidth();
            int screenHeight = minecraft.getWindow().getGuiScaledHeight();
            int x = (screenWidth - minecraft.font.width(text)) / 2;
            int y = screenHeight / 2 - 24;
            graphics.drawString(minecraft.font, text, x, y, -14554160, true);
         }
      }
   }
}
