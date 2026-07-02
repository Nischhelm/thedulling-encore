package net.mcreator.thedullingmixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.mcreator.thedulling.SeamlessPortalMinecraftAccessor;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({Minecraft.class})
public abstract class MinecraftRenderTargetMixin implements SeamlessPortalMinecraftAccessor {
   @Mutable
   @Final
   @Shadow
   private RenderTarget mainRenderTarget;

   @Override
   public void thedulling$setMainRenderTarget(RenderTarget target) {
      this.mainRenderTarget = target;
   }
}
