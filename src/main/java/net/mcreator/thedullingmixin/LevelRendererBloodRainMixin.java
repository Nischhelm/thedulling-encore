package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.client.BloodRainRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LevelRenderer.class})
public class LevelRendererBloodRainMixin {
   @Inject(
      method = {"renderSnowAndRain(Lnet/minecraft/client/renderer/LightTexture;FDDD)V"},
      at = {@At("HEAD")}
   )
   private void thedulling$renderBloodRain(LightTexture lightTexture, float partialTick, double cameraX, double cameraY, double cameraZ, CallbackInfo ci) {
      Object ob = this;
      LevelRenderer self = (LevelRenderer)ob;
      BloodRainRenderer.renderBloodRainInVanillaWeatherPass(self, lightTexture, partialTick, cameraX, cameraY, cameraZ);
   }
}
