package net.mcreator.thedullingmixin;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.DepthTestStateShard;
import net.minecraft.client.renderer.RenderStateShard.LayeringStateShard;
import net.minecraft.client.renderer.RenderStateShard.LightmapStateShard;
import net.minecraft.client.renderer.RenderStateShard.OverlayStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TexturingStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderStateShard.WriteMaskStateShard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({RenderStateShard.class})
public interface RenderStateShardAccessor {
   @Accessor("RENDERTYPE_ENTITY_GLINT_DIRECT_SHADER")
   static ShaderStateShard thedulling$entityGlintDirectShader() {
      throw new AssertionError();
   }

   @Accessor("ENTITY_GLINT_TEXTURING")
   static TexturingStateShard thedulling$entityGlintTexturing() {
      throw new AssertionError();
   }

   @Accessor("GLINT_TRANSPARENCY")
   static TransparencyStateShard thedulling$glintTransparency() {
      throw new AssertionError();
   }

   @Accessor("EQUAL_DEPTH_TEST")
   static DepthTestStateShard thedulling$equalDepthTest() {
      throw new AssertionError();
   }

   @Accessor("NO_CULL")
   static CullStateShard thedulling$noCull() {
      throw new AssertionError();
   }

   @Accessor("COLOR_WRITE")
   static WriteMaskStateShard thedulling$colorWrite() {
      throw new AssertionError();
   }

   @Accessor("LIGHTMAP")
   static LightmapStateShard thedulling$lightmap() {
      throw new AssertionError();
   }

   @Accessor("OVERLAY")
   static OverlayStateShard thedulling$overlay() {
      throw new AssertionError();
   }

   @Accessor("RENDERTYPE_LIGHTNING_SHADER")
   static ShaderStateShard thedulling$lightningShader() {
      throw new AssertionError();
   }

   @Accessor("LIGHTNING_TRANSPARENCY")
   static TransparencyStateShard thedulling$lightningTransparency() {
      throw new AssertionError();
   }

   @Accessor("LEQUAL_DEPTH_TEST")
   static DepthTestStateShard thedulling$lequalDepthTest() {
      throw new AssertionError();
   }

   @Accessor("COLOR_DEPTH_WRITE")
   static WriteMaskStateShard thedulling$colorDepthWrite() {
      throw new AssertionError();
   }

   @Accessor("POSITION_COLOR_SHADER")
   static ShaderStateShard thedulling$positionColorShader() {
      throw new AssertionError();
   }

   @Accessor("TRANSLUCENT_TRANSPARENCY")
   static TransparencyStateShard thedulling$translucentTransparency() {
      throw new AssertionError();
   }

   @Accessor("VIEW_OFFSET_Z_LAYERING")
   static LayeringStateShard thedulling$viewOffsetZLayering() {
      throw new AssertionError();
   }
}
