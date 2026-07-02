package net.mcreator.thedulling.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;

public class HypernovaRenderTypes extends RenderType {
   public static final RenderType HYPERNOVA = RenderType.create(
      "thedulling_hypernova",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      262144,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$lightningShader())
         .setTransparencyState(RenderStateShardAccessor.thedulling$lightningTransparency())
         .setDepthTestState(RenderStateShardAccessor.thedulling$lequalDepthTest())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorDepthWrite())
         .setLayeringState(RenderStateShardAccessor.thedulling$viewOffsetZLayering())
         .createCompositeState(true)
   );

   private HypernovaRenderTypes(
      String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
   ) {
      super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
   }
}
