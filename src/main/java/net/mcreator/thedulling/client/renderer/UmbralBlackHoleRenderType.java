package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;

public final class UmbralBlackHoleRenderType extends RenderType {
   private static final RenderType SPHERE = create(
      "umbral_black_hole_sphere",
      DefaultVertexFormat.POSITION_COLOR_LIGHTMAP,
      Mode.QUADS,
      131072,
      false,
      true,
      CompositeState.builder()
         .setShaderState(POSITION_COLOR_LIGHTMAP_SHADER)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setLightmapState(LIGHTMAP)
         .setCullState(NO_CULL)
         .setDepthTestState(LEQUAL_DEPTH_TEST)
         .setWriteMaskState(COLOR_WRITE)
         .setOutputState(TRANSLUCENT_TARGET)
         .createCompositeState(false)
   );

   private UmbralBlackHoleRenderType(
      String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
   ) {
      super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
   }

   public static RenderType sphere() {
      return SPHERE;
   }
}
