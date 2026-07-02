package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.NebulaBoomEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class NebulaBoomRenderer extends EntityRenderer<NebulaBoomEntity> {
   public NebulaBoomRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public boolean shouldRender(NebulaBoomEntity entity, Frustum frustum, double camX, double camY, double camZ) {
      double scale = Math.max(1.0, (double)entity.getNebulaSize());
      AABB box = entity.getBoundingBox().inflate(3.5 * scale + 1.0);
      return frustum.isVisible(box);
   }

   public void render(NebulaBoomEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      float t = ((float)entity.tickCount + partialTick) / 10.0F;
      t = Mth.clamp(t, 0.0F, 1.0F);
      float eased = NebulaChargeRenderer.easeOutCubic(t);
      float radius = 3.5F * entity.getNebulaSize() * eased;
      float fade = 1.0F - t;
      float fadeCurve = fade * fade;
      int r = entity.getOuterRed();
      int g = entity.getOuterGreen();
      int b = entity.getOuterBlue();
      int darkR = scaleColor(r, 0.58F);
      int darkG = scaleColor(g, 0.58F);
      int darkB = scaleColor(b, 0.58F);
      int aOuter = (int)(110.0F * fadeCurve);
      int aMid = (int)(140.0F * fadeCurve);
      int aInner = (int)(175.0F * fadeCurve);
      VertexConsumer vc = buffer.getBuffer(NebulaChargeRenderer.NebulaRenderType.nebula());
      poseStack.pushPose();
      NebulaChargeRenderer.NebulaGeometry.renderSphere(poseStack, vc, radius, 12, 22, darkR, darkG, darkB, aOuter);
      NebulaChargeRenderer.NebulaGeometry.renderSphere(poseStack, vc, radius * 0.82F, 12, 22, r, g, b, aMid);
      NebulaChargeRenderer.NebulaGeometry.renderSphere(poseStack, vc, radius * 0.62F, 10, 18, 255, 255, 255, aInner);
      NebulaChargeRenderer.NebulaGeometry.renderSphere(poseStack, vc, radius * 0.42F, 10, 18, 255, 255, 255, (int)(125.0F * fadeCurve));
      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private static int scaleColor(int value, float scale) {
      return Math.max(0, Math.min(255, (int)((float)value * scale)));
   }

   public ResourceLocation getTextureLocation(NebulaBoomEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
