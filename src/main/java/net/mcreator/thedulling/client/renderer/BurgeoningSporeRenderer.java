package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.thedulling.entity.BurgeoningSporeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

public class BurgeoningSporeRenderer extends EntityRenderer<BurgeoningSporeEntity> {
   public BurgeoningSporeRenderer(Context context) {
      super(context);
   }

   public void render(BurgeoningSporeEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
   }

   public ResourceLocation getTextureLocation(BurgeoningSporeEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
