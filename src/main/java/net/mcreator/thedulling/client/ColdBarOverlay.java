package net.mcreator.thedulling.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class ColdBarOverlay {
   private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/cold_bar.png");
   private static final ResourceLocation LOST_INTERFOLD_DIM = ResourceLocation.fromNamespaceAndPath("thedulling", "lost_interfold");
   private static final int ICON_W = 9;
   private static final int ICON_H = 9;
   private static final int ROW_SPACING = 10;
   private static final int SHOW_AFTER_CHANGE_TICKS = 40;
   public static final IGuiOverlay OVERLAY = (gui, gg, partialTick, screenWidth, screenHeight) -> {
      Minecraft mc = gui.getMinecraft();
      if (mc.player != null && mc.level != null) {
         if (gui.shouldDrawSurvivalElements()) {
            if (!mc.options.hideGui) {
               Player p = mc.player;
               int cold = ColdBarClientState.getCold();
               int max = ColdBarClientState.getMaxCold();
               long lastChange = ColdBarClientState.getLastChangeGameTime();
               long gameTime = mc.level.getGameTime();
               boolean recentlyChanged = gameTime - lastChange <= 40L;
               boolean show = cold < max || recentlyChanged;
               if (show) {
                  int x0 = screenWidth / 2 - 91;
                  int y0 = screenHeight - gui.leftHeight;
                  gui.leftHeight += 10;
                  gui.setupOverlayRenderState(true, false);
                  RenderSystem.setShaderTexture(0, TEX);
                  int barMax = 20;
                  int scaled = (int)Math.round((double)cold * 20.0 / (double)max);
                  if (scaled < 0) {
                     scaled = 0;
                  }

                  if (scaled > 20) {
                     scaled = 20;
                  }

                  int full = scaled / 2;
                  boolean half = scaled % 2 == 1;
                  boolean draining = cold < ColdBarClientState.getLastCold();

                  for (int i = 0; i < 10; i++) {
                     int x = x0 + i * 8;
                     int y = y0;
                     if (draining && scaled < 20 && (p.tickCount + i & 1) == 0) {
                        y = y0 + 1;
                     }

                     int u;
                     if (i < full) {
                        u = 0;
                     } else if (i == full && half) {
                        u = 9;
                     } else {
                        u = 18;
                     }

                     gg.blit(TEX, x, y, (float)u, 0.0F, 9, 9, 27, 9);
                  }
               }
            }
         }
      }
   };

   private ColdBarOverlay() {
   }
}
