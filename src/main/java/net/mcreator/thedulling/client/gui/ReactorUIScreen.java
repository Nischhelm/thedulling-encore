package net.mcreator.thedulling.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import net.mcreator.thedulling.world.inventory.ReactorUIMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class ReactorUIScreen extends AbstractContainerScreen<ReactorUIMenu> {
   private static final HashMap<String, Object> guistate = ReactorUIMenu.guistate;
   private final Level world;
   private final int x;
   private final int y;
   private final int z;
   private final Player entity;
   private static final int GUI_W = 176;
   private static final int REACTOR_W = 128;
   private static final int REACTOR_H = 128;
   private static final int INV_H = 96;
   private static final ResourceLocation REACTOR_BG = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/reactorbackground.png");
   private static final ResourceLocation ICON_ITEM = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/sacredswordui.png");
   private static final ResourceLocation ICON_BOOK = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/ancientenchantedbookui.png");
   private static final ResourceLocation CHEST_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/container/generic_54.png");

   public ReactorUIScreen(ReactorUIMenu container, Inventory inventory, Component text) {
      super(container, inventory, text);
      this.world = container.world;
      this.x = container.x;
      this.y = container.y;
      this.z = container.z;
      this.entity = container.entity;
      this.imageWidth = 176;
      this.imageHeight = 224;
   }

   public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
      this.renderBackground(guiGraphics);
      super.render(guiGraphics, mouseX, mouseY, partialTicks);
      this.renderTooltip(guiGraphics, mouseX, mouseY);
   }

   protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int gx, int gy) {
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      int reactorLeft = this.leftPos + 24;
      int reactorTop = this.topPos;
      int invStartY = this.topPos + 128;
      guiGraphics.blit(CHEST_TEX, this.leftPos, invStartY, 0.0F, 126.0F, 176, 96, 256, 256);
      guiGraphics.blit(REACTOR_BG, reactorLeft, reactorTop, 0.0F, 0.0F, 128, 128, 128, 128);
      guiGraphics.blit(ICON_ITEM, reactorLeft + 107, reactorTop + 82, 0.0F, 0.0F, 16, 16, 16, 16);
      guiGraphics.blit(ICON_BOOK, reactorLeft + 4, reactorTop + 4, 0.0F, 0.0F, 16, 16, 16, 16);
      RenderSystem.disableBlend();
   }

   public boolean keyPressed(int key, int b, int c) {
      if (key == 256) {
         this.minecraft.player.closeContainer();
         return true;
      } else {
         return super.keyPressed(key, b, c);
      }
   }

   protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
   }

   public void init() {
      super.init();
   }
}
