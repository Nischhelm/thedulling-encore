package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedulling.entity.ArcaneOrbEntity;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.DepthTestStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderStateShard.WriteMaskStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;

public class ArcaneOrbRenderer extends EntityRenderer<ArcaneOrbEntity> {
   private static final int SPHERE_LAT_SEGMENTS = 14;
   private static final int SPHERE_LON_SEGMENTS = 24;
   private static final float[][] SPHERE_X = new float[15][25];
   private static final float[][] SPHERE_Y = new float[15][25];
   private static final float[][] SPHERE_Z = new float[15][25];
   private static final RenderType ARCANE_ORB_RENDER = RenderType.create(
      "thedulling:arcane_orb_procedural",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      512,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
         .setTransparencyState(new TransparencyStateShard("arcane_orb_transparency", () -> {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
         }, () -> RenderSystem.disableBlend()))
         .setCullState(new CullStateShard(false))
         .setDepthTestState(new DepthTestStateShard("lequal", 515))
         .setWriteMaskState(new WriteMaskStateShard(true, false))
         .createCompositeState(false)
   );

   public ArcaneOrbRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(ArcaneOrbEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      poseStack.pushPose();
      Matrix4f mat = poseStack.last().pose();
      VertexConsumer vc = buffer.getBuffer(ARCANE_ORB_RENDER);
      float pulse = 1.0F + 0.06F * Mth.sin(((float)entity.tickCount + partialTick) * 0.35F);
      float radius = 0.28F * pulse;
      renderSphereLayers(mat, vc, radius);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private static void renderSphereLayers(Matrix4f mat, VertexConsumer vc, float radius) {
      renderSphereShell(mat, vc, radius, 40, 110, 255, 40);
      renderSphereShell(mat, vc, radius * 0.86F, 60, 150, 255, 72);
      renderSphereShell(mat, vc, radius * 0.68F, 95, 185, 255, 116);
      renderSphereShell(mat, vc, radius * 0.48F, 150, 220, 255, 168);
      renderSphereShell(mat, vc, radius * 0.26F, 255, 255, 255, 255);
   }

   private static void renderSphereShell(Matrix4f mat, VertexConsumer vc, float radius, int r, int g, int b, int a) {
      for (int lat = 0; lat < 14; lat++) {
         for (int lon = 0; lon < 24; lon++) {
            float x1 = SPHERE_X[lat][lon] * radius;
            float y1 = SPHERE_Y[lat][lon] * radius;
            float z1 = SPHERE_Z[lat][lon] * radius;
            float x2 = SPHERE_X[lat + 1][lon] * radius;
            float y2 = SPHERE_Y[lat + 1][lon] * radius;
            float z2 = SPHERE_Z[lat + 1][lon] * radius;
            float x3 = SPHERE_X[lat + 1][lon + 1] * radius;
            float y3 = SPHERE_Y[lat + 1][lon + 1] * radius;
            float z3 = SPHERE_Z[lat + 1][lon + 1] * radius;
            float x4 = SPHERE_X[lat][lon + 1] * radius;
            float y4 = SPHERE_Y[lat][lon + 1] * radius;
            float z4 = SPHERE_Z[lat][lon + 1] * radius;
            addDoubleSidedQuad(vc, mat, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, r, g, b, a);
         }
      }
   }

   private static void addDoubleSidedQuad(
      VertexConsumer vc,
      Matrix4f mat,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4,
      int r,
      int g,
      int b,
      int a
   ) {
      vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
   }

   public ResourceLocation getTextureLocation(ArcaneOrbEntity entity) {
      return InventoryMenu.BLOCK_ATLAS;
   }

   static {
      for (int lat = 0; lat <= 14; lat++) {
         float v = (float)lat / 14.0F;
         float phi = (float) Math.PI * v - (float) (Math.PI / 2);
         float cosPhi = Mth.cos(phi);
         float sinPhi = Mth.sin(phi);

         for (int lon = 0; lon <= 24; lon++) {
            float u = (float)lon / 24.0F;
            float theta = (float) (Math.PI * 2) * u;
            SPHERE_X[lat][lon] = cosPhi * Mth.cos(theta);
            SPHERE_Y[lat][lon] = sinPhi;
            SPHERE_Z[lat][lon] = cosPhi * Mth.sin(theta);
         }
      }
   }
}
