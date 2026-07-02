package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.thedulling.entity.LightningOrbEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class LightningOrbEntityRenderer extends EntityRenderer<LightningOrbEntity> {
   public LightningOrbEntityRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(LightningOrbEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
   }

   public ResourceLocation getTextureLocation(LightningOrbEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entity/lightning_orb_empty.png");
   }
}
