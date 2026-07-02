package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.TestBeamEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class TestBeamRenderer extends EntityRenderer<TestBeamEntity> {
   private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/test_beam.png");
   private static final RenderType TYPE = RenderType.eyes(TEX);

   public TestBeamRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(TestBeamEntity e) {
      return TEX;
   }

   public void render(TestBeamEntity e, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buf, int packedLight) {
      Vec3 start = e.position();
      Vec3 end = e.getEnd();
      Vec3 delta = end.subtract(start);
      double len = delta.length();
      if (!(len < 0.01)) {
         float yaw = (float)Mth.atan2(delta.z, delta.x);
         float pitch = (float)Mth.atan2(delta.y, Math.sqrt(delta.x * delta.x + delta.z * delta.z));
         pose.pushPose();
         pose.mulPose(Axis.YP.rotation(-yaw));
         pose.mulPose(Axis.ZP.rotation(pitch));
         VertexConsumer vc = buf.getBuffer(TYPE);
         float half = 0.1F;
         int fullBright = 15728880;
         int segs = (int)Math.ceil(len);

         for (int i = 0; i < segs; i++) {
            float x0 = (float)i;
            float x1 = (float)Math.min((double)i + 1.0, len);
            drawStripQuad(vc, pose, x0, x1, half, fullBright);
            pose.pushPose();
            pose.mulPose(Axis.XP.rotation((float) (Math.PI / 2)));
            drawStripQuad(vc, pose, x0, x1, half, fullBright);
            pose.popPose();
         }

         pose.popPose();
         super.render(e, entityYaw, partialTicks, pose, buf, packedLight);
      }
   }

   private static void drawStripQuad(VertexConsumer vc, PoseStack pose, float x0, float x1, float half, int light) {
      Pose last = pose.last();
      Matrix4f m = last.pose();
      Matrix3f n = last.normal();
      float u0 = 0.0F;
      float u1 = 1.0F;
      float v0 = 0.0F;
      float v1 = 1.0F;
      int r = 255;
      int g = 255;
      int b = 255;
      int a = 255;
      vc.vertex(m, x0, -half, 0.0F).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, 1.0F).endVertex();
      vc.vertex(m, x1, -half, 0.0F).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, 1.0F).endVertex();
      vc.vertex(m, x1, half, 0.0F).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, 1.0F).endVertex();
      vc.vertex(m, x0, half, 0.0F).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, 1.0F).endVertex();
      vc.vertex(m, x0, -half, 0.0F).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
      vc.vertex(m, x0, half, 0.0F).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
      vc.vertex(m, x1, half, 0.0F).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
      vc.vertex(m, x1, -half, 0.0F).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 0.0F, -1.0F).endVertex();
   }
}
