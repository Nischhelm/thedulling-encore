package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.ActiveSecurityBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class ActiveSecurityBlockRenderer extends EntityRenderer<ActiveSecurityBlockEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/block/activesecurityblock.png");

   public ActiveSecurityBlockRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(ActiveSecurityBlockEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      poseStack.pushPose();
      poseStack.translate(-0.5, 0.0, -0.5);
      Matrix4f pose = poseStack.last().pose();
      Matrix3f normal = poseStack.last().normal();
      VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
      int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
      addCube(vc, pose, normal, packedLight, overlay);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private static void addCube(VertexConsumer vc, Matrix4f pose, Matrix3f normal, int light, int overlay) {
      addFace(vc, pose, normal, light, overlay, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F);
      addFace(vc, pose, normal, light, overlay, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F);
      addFace(vc, pose, normal, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F, -1.0F, 0.0F, 0.0F);
      addFace(vc, pose, normal, light, overlay, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F);
      addFace(vc, pose, normal, light, overlay, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F);
      addFace(vc, pose, normal, light, overlay, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, -1.0F, 0.0F);
   }

   private static void addFace(
      VertexConsumer vc,
      Matrix4f pose,
      Matrix3f normal,
      int light,
      int overlay,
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
      float nx,
      float ny,
      float nz
   ) {
      vc.vertex(pose, x1, y1, z1).color(255, 255, 255, 255).uv(0.0F, 1.0F).overlayCoords(overlay).uv2(light).normal(normal, nx, ny, nz).endVertex();
      vc.vertex(pose, x2, y2, z2).color(255, 255, 255, 255).uv(1.0F, 1.0F).overlayCoords(overlay).uv2(light).normal(normal, nx, ny, nz).endVertex();
      vc.vertex(pose, x3, y3, z3).color(255, 255, 255, 255).uv(1.0F, 0.0F).overlayCoords(overlay).uv2(light).normal(normal, nx, ny, nz).endVertex();
      vc.vertex(pose, x4, y4, z4).color(255, 255, 255, 255).uv(0.0F, 0.0F).overlayCoords(overlay).uv2(light).normal(normal, nx, ny, nz).endVertex();
   }

   public ResourceLocation getTextureLocation(ActiveSecurityBlockEntity entity) {
      return TEXTURE;
   }
}
