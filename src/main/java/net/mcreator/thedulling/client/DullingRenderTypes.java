package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;

public final class DullingRenderTypes {
   private static final ResourceLocation DULLING_GLINT_TEX = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/dulling_enchanted_glint.png");
   public static final RenderType DULLING_ENTITY_GLINT_DIRECT = RenderType.create(
      "thedulling_entity_glint_direct",
      DefaultVertexFormat.NEW_ENTITY,
      Mode.QUADS,
      256,
      false,
      false,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$entityGlintDirectShader())
         .setTextureState(new TextureStateShard(DULLING_GLINT_TEX, true, false))
         .setTexturingState(RenderStateShardAccessor.thedulling$entityGlintTexturing())
         .setTransparencyState(RenderStateShardAccessor.thedulling$glintTransparency())
         .setDepthTestState(RenderStateShardAccessor.thedulling$equalDepthTest())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorWrite())
         .setLayeringState(RenderStateShardAccessor.thedulling$viewOffsetZLayering())
         .setLightmapState(RenderStateShardAccessor.thedulling$lightmap())
         .setOverlayState(RenderStateShardAccessor.thedulling$overlay())
         .createCompositeState(false)
   );

   private DullingRenderTypes() {
   }
}
