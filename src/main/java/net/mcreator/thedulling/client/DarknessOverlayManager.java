package net.mcreator.thedulling.client;

import com.mojang.blaze3d.platform.Window;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class DarknessOverlayManager {
   private static final float FADE_IN_LERP = 0.04F;
   private static final float FADE_OUT_LERP = 0.04F;
   private static final float PULSE_AMPLITUDE = 0.08F;
   private static final float PULSE_OMEGA = (float) (Math.PI / 10);
   private static float currentAlpha01 = 0.0F;
   private static boolean wasShadowcreep = false;
   private static boolean savedHideGui = false;
   private static boolean hasSavedHideGui = false;

   private DarknessOverlayManager() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.player != null) {
            MobEffect effType = (MobEffect)ThedullingModMobEffects.SHADOWCREEP.get();
            boolean has = effType != null && mc.player.hasEffect(effType);
            if (has) {
               if (!wasShadowcreep) {
                  savedHideGui = mc.options.hideGui;
                  hasSavedHideGui = true;
               }

               mc.options.hideGui = false;
            } else if (wasShadowcreep) {
               if (hasSavedHideGui) {
                  mc.options.hideGui = savedHideGui;
               }

               hasSavedHideGui = false;
            }

            wasShadowcreep = has;
         } else {
            wasShadowcreep = false;
            hasSavedHideGui = false;
            currentAlpha01 = 0.0F;
         }
      }
   }

   @SubscribeEvent
   public static void onOverlay(Post e) {
      if (e.getOverlay() == VanillaGuiOverlay.VIGNETTE.type()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer p = mc.player;
         if (mc != null && p != null) {
            MobEffect effType = (MobEffect)ThedullingModMobEffects.SHADOWCREEP.get();
            float targetAlpha01 = 0.0F;
            if (effType != null) {
               MobEffectInstance inst = p.getEffect(effType);
               if (inst != null) {
                  int amp = inst.getAmplifier();
                  float baseIntensity = Math.min(0.35F + (float)amp * 0.15F, 0.85F);
                  baseIntensity = Mth.clamp(baseIntensity, 0.0F, 1.0F);
                  float t = mc.level != null ? (float)mc.level.getGameTime() + mc.getFrameTime() : 0.0F;
                  float pulse = 1.0F + 0.08F * Mth.sin(t * (float) (Math.PI / 10));
                  targetAlpha01 = Mth.clamp(baseIntensity * pulse, 0.0F, 1.0F);
               }
            }

            float lerp = targetAlpha01 > currentAlpha01 ? 0.04F : 0.04F;
            currentAlpha01 = Mth.lerp(lerp, currentAlpha01, targetAlpha01);
            int alpha = (int)(currentAlpha01 * 255.0F) & 0xFF;
            if (alpha > 0) {
               Window window = mc.getWindow();
               int w = window.getGuiScaledWidth();
               int h = window.getGuiScaledHeight();
               int argb = alpha << 24;
               e.getGuiGraphics().fill(0, 0, w, h, argb);
            }
         }
      }
   }
}
