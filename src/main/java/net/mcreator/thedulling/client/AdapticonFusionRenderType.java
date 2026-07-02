package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;

public final class AdapticonFusionRenderType {
   private static final RenderType FUSION_REACTION = RenderType.create(
      "thedulling_adapticon_fusion",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      262144,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$lightningShader())
         .setTransparencyState(RenderStateShardAccessor.thedulling$lightningTransparency())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setDepthTestState(RenderStateShardAccessor.thedulling$lequalDepthTest())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorDepthWrite())
         .createCompositeState(false)
   );

   private AdapticonFusionRenderType() {
   }

   public static RenderType fusionReaction() {
      return FUSION_REACTION;
   }
}
