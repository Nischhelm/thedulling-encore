package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.client.DaySpeedClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {LevelRenderer.class},
   priority = 500
)
public class LevelTimeOfDayMixin {
   @Redirect(
      method = {"renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"
      ),
      require = 0
   )
   private float thedulling$redirectSkyTimeOfDay(ClientLevel level, float partialTick) {
      return !DaySpeedClient.isActive(level) ? level.getTimeOfDay(partialTick) : DaySpeedClient.getSmoothTimeOfDay(level, partialTick);
   }
}
