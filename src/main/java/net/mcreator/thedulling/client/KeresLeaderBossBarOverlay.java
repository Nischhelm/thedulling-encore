package net.mcreator.thedulling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent.BossEventProgress;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class KeresLeaderBossBarOverlay {
   private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/keres_background.png");
   private static final ResourceLocation PROGRESS = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/keres_progress.png");
   private static final int BAR_WIDTH = 182;
   private static final int BAR_HEIGHT = 5;

   private KeresLeaderBossBarOverlay() {
   }

   @SubscribeEvent
   public static void onBossBarRender(BossEventProgress event) {
      String name = event.getBossEvent().getName().getString();
      if ("Keres Leader".equals(name)) {
         event.setCanceled(true);
         GuiGraphics guiGraphics = event.getGuiGraphics();
         Minecraft mc = Minecraft.getInstance();
         int x = event.getX();
         int y = event.getY();
         float progress = event.getBossEvent().getProgress();
         progress = Math.max(0.0F, Math.min(1.0F, progress));
         int filled = Math.round(progress * 182.0F);
         guiGraphics.blit(BACKGROUND, x, y, 0.0F, 0.0F, 182, 5, 182, 5);
         if (filled > 0) {
            guiGraphics.blit(PROGRESS, x, y, 0.0F, 0.0F, filled, 5, 182, 5);
         }

         Component title = event.getBossEvent().getName();
         int titleX = mc.getWindow().getGuiScaledWidth() / 2 - mc.font.width(title) / 2;
         int titleY = y - 9;
         guiGraphics.drawString(mc.font, title, titleX, titleY, 16777215, true);
         event.setIncrement(10);
      }
   }
}
