package net.mcreator.thedulling.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.DepthTestStateShard;
import net.minecraft.client.renderer.RenderStateShard.LightmapStateShard;
import net.minecraft.client.renderer.RenderStateShard.OverlayStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderStateShard.WriteMaskStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;

public class ThedullingRenderTypes {
   private static final TransparencyStateShard ADDITIVE_ALPHA_TRANSPARENCY = new TransparencyStateShard("thedulling:additive_alpha", () -> {
      RenderSystem.enableBlend();
      RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
   }, () -> {
      RenderSystem.disableBlend();
      RenderSystem.defaultBlendFunc();
   });
   private static final Function<ResourceLocation, RenderType> EMISSIVE_ADDITIVE = Util.memoize(
      tex -> {
         CompositeState state = CompositeState.builder()
            .setShaderState(new ShaderStateShard(GameRenderer::getRendertypeEntityTranslucentEmissiveShader))
            .setTextureState(new TextureStateShard(tex, false, false))
            .setTransparencyState(ADDITIVE_ALPHA_TRANSPARENCY)
            .setCullState(new CullStateShard(false))
            .setLightmapState(new LightmapStateShard(true))
            .setOverlayState(new OverlayStateShard(true))
            .setDepthTestState(new DepthTestStateShard("lequal", 515))
            .setWriteMaskState(new WriteMaskStateShard(true, false))
            .createCompositeState(true);
         return RenderType.create("thedulling:emissive_additive", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 256, true, true, state);
      }
   );
   public static final RenderType HEAL_BEAM = RenderType.create(
      "thedulling:heal_beam",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      256,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
         .setTransparencyState(ADDITIVE_ALPHA_TRANSPARENCY)
         .setCullState(new CullStateShard(false))
         .setLightmapState(new LightmapStateShard(false))
         .setOverlayState(new OverlayStateShard(false))
         .setDepthTestState(new DepthTestStateShard("lequal", 515))
         .setWriteMaskState(new WriteMaskStateShard(true, false))
         .createCompositeState(false)
   );

   public static RenderType emissiveAdditive(ResourceLocation tex) {
      return EMISSIVE_ADDITIVE.apply(tex);
   }
}
