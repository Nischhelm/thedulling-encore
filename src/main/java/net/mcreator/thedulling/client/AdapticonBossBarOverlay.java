package net.mcreator.thedulling.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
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
public final class AdapticonBossBarOverlay {
   private static final ResourceLocation FILL_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/adapticon_boss_bar_fill.png");
   private static final ResourceLocation TINT_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/adapticon_boss_bar_tint.png");
   private static final ResourceLocation FRAME_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/adapticon_boss_bar_frame.png");
   private static final Component TITLE = Component.literal("The Adapticon");
   private static final int TITLE_COLOR = -8781824;
   private static final int BAR_WIDTH = 182;
   private static final int BAR_HEIGHT = 10;
   private static final int FRAME_WIDTH = 256;
   private static final int FRAME_HEIGHT = 32;
   private static final int BAR_OFFSET_X = 37;
   private static final int BAR_OFFSET_Y = 11;
   private static final int TITLE_Y_OFFSET = 34;

   private AdapticonBossBarOverlay() {
   }

   @SubscribeEvent
   public static void onBossBarRender(BossEventProgress event) {
      LerpingBossEvent bossEvent = event.getBossEvent();
      AdapticonBossBarClientData.BossBarState state = AdapticonBossBarClientData.get(bossEvent.getId());
      if (state != null) {
         event.setCanceled(true);
         event.setIncrement(46);
         GuiGraphics guiGraphics = event.getGuiGraphics();
         Minecraft mc = Minecraft.getInstance();
         int frameX = event.getX() - 37;
         int frameY = event.getY() - 11;
         int barX = frameX + 37;
         int barY = frameY + 11;
         float progress = Mth.clamp(bossEvent.getProgress(), 0.0F, 1.0F);
         int filledWidth = Mth.ceil(progress * 182.0F);
         int tintArgb = resolveTintColor(state, event.getPartialTick());
         RenderSystem.enableBlend();
         guiGraphics.blit(FILL_TEXTURE, barX, barY, 0.0F, 0.0F, 182, 10, 182, 10);
         if (filledWidth > 0) {
            float a = (float)(tintArgb >>> 24 & 0xFF) / 255.0F;
            float r = (float)(tintArgb >>> 16 & 0xFF) / 255.0F;
            float g = (float)(tintArgb >>> 8 & 0xFF) / 255.0F;
            float b = (float)(tintArgb & 0xFF) / 255.0F;
            RenderSystem.setShaderColor(r, g, b, a);
            guiGraphics.blit(TINT_TEXTURE, barX, barY, 0.0F, 0.0F, filledWidth, 10, 182, 10);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         }

         guiGraphics.blit(FRAME_TEXTURE, frameX, frameY, 0.0F, 0.0F, 256, 32, 256, 32);
         int centerX = barX + 91;
         int titleY = frameY + 34;
         guiGraphics.drawCenteredString(mc.font, TITLE, centerX, titleY, -8781824);
         RenderSystem.disableBlend();
      }
   }

   private static int resolveTintColor(AdapticonBossBarClientData.BossBarState state, float partialTick) {
      if (state.phase() >= 3) {
         return rainbowColor(partialTick);
      } else {
         return switch (state.mode()) {
            case 1 -> -34280;
            case 2 -> -10495745;
            case 3 -> -6605313;
            default -> -3072206;
         };
      }
   }

   private static int rainbowColor(float partialTick) {
      Minecraft mc = Minecraft.getInstance();
      float time = (float)(mc.level != null ? mc.level.getGameTime() : 0L) + partialTick;
      float hue = time % 120.0F / 120.0F;
      int rgb = Mth.hsvToRgb(hue, 1.0F, 1.0F);
      return 0xFF000000 | rgb;
   }
}
