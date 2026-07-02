package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.thedulling.entity.WaterBoltEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class WaterBoltRenderer extends EntityRenderer<WaterBoltEntity> {
   private static final ResourceLocation DUMMY_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

   public WaterBoltRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(WaterBoltEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
   }

   public ResourceLocation getTextureLocation(WaterBoltEntity entity) {
      return DUMMY_TEXTURE;
   }
}
