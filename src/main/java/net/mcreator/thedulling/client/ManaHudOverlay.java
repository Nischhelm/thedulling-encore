package net.mcreator.thedulling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

@OnlyIn(Dist.CLIENT)
public class ManaHudOverlay {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/screens/mana_bar.png");
   private static final int ICON_WIDTH = 9;
   private static final int ICON_HEIGHT = 9;
   private static final int TEXTURE_WIDTH = 27;
   private static final int TEXTURE_HEIGHT = 9;
   private static final RandomSource RANDOM = RandomSource.create();
   public static final IGuiOverlay OVERLAY = (gui, guiGraphics, partialTick, screenWidth, screenHeight) -> {
      Minecraft minecraft = Minecraft.getInstance();
      Player player = minecraft.player;
      if (player != null && !minecraft.options.hideGui && !player.isSpectator() && !player.isCreative()) {
         int maxMana = ManaClientData.getMaxMana();
         if (maxMana > 0) {
            int currentMana = Mth.clamp(ManaClientData.getCurrentMana(), 0, maxMana);
            int iconCount = Mth.ceil((float)maxMana / 2.0F);
            int rows = Mth.ceil((float)iconCount / 10.0F);
            int startX = screenWidth / 2 + 91 - 81;
            int startY = screenHeight - gui.rightHeight;
            int guiTicks = minecraft.gui.getGuiTicks();
            boolean shake = ManaClientData.shouldShake(guiTicks);
            int hoppingIndex = ManaClientData.getHoppingIndex(guiTicks);
            RANDOM.setSeed((long)guiTicks * 312871L);

            for (int i = 0; i < iconCount; i++) {
               int row = i / 10;
               int col = i % 10;
               int x = startX + col * 8;
               int y = startY - row * 10;
               if (shake) {
                  y += RANDOM.nextInt(2);
               }

               if (i == hoppingIndex) {
                  y -= 2;
               }

               guiGraphics.blit(TEXTURE, x, y, 18.0F, 0.0F, 9, 9, 27, 9);
               int fill = Mth.clamp(currentMana - i * 2, 0, 2);
               if (fill == 1) {
                  guiGraphics.blit(TEXTURE, x, y, 9.0F, 0.0F, 9, 9, 27, 9);
               } else if (fill == 2) {
                  guiGraphics.blit(TEXTURE, x, y, 0.0F, 0.0F, 9, 9, 27, 9);
               }
            }

            gui.rightHeight += rows * 10;
         }
      }
   };
}
