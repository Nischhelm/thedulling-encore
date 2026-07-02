package net.mcreator.thedulling.client;

import net.mcreator.thedulling.LocalSystemNameHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class FirstbornDeathNameClientHandler {
   private static final int FIRSTBORN_RED = 16719904;

   private FirstbornDeathNameClientHandler() {
   }

   public static void handle(boolean streamerMode, String fallbackMinecraftName) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player != null && mc.getUser() != null) {
         String localMinecraftName = mc.getUser().getName();
         String displayName = fallbackMinecraftName;
         if (!streamerMode) {
            displayName = LocalSystemNameHelper.getPrettyLocalNameForMinecraftUsernameOrDefault(localMinecraftName, fallbackMinecraftName);
         }

         mc.player.displayClientMessage(deathMessageThree(displayName), false);
      }
   }

   private static Component deathMessageThree(String displayName) {
      MutableComponent base = Component.literal("May you never rest again, knowing that I am always watching, ")
         .withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
      MutableComponent player = Component.literal(displayName != null && !displayName.isBlank() ? displayName : "player")
         .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD});
      MutableComponent end = Component.literal(".").withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
      return base.append(player).append(end);
   }
}
