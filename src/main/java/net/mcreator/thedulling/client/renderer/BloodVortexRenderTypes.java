package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;

public class BloodVortexRenderTypes extends RenderType {
   private static final RenderType BLOOD_VORTEX = RenderType.create(
      "blood_vortex",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      1024,
      false,
      false,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setDepthTestState(RenderStateShardAccessor.thedulling$lequalDepthTest())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorWrite())
         .createCompositeState(false)
   );

   private BloodVortexRenderTypes(
      String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
   ) {
      super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
   }

   public static RenderType bloodVortex() {
      return BLOOD_VORTEX;
   }
}
