package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.thedulling.RisingBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

public class RisingBlockRenderer extends EntityRenderer<RisingBlockEntity> {
   private final BlockRenderDispatcher blockRenderer;

   public RisingBlockRenderer(Context ctx) {
      super(ctx);
      this.blockRenderer = ctx.getBlockRenderDispatcher();
      this.shadowRadius = 0.5F;
   }

   public void render(RisingBlockEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      BlockState state = entity.getCarriedState();
      if (state != null && !state.isAir() && state.getRenderShape() == RenderShape.MODEL) {
         poseStack.pushPose();
         poseStack.translate(-0.5, 0.0, -0.5);
         this.blockRenderer.renderSingleBlock(state, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
         poseStack.popPose();
         super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
      }
   }

   public ResourceLocation getTextureLocation(RisingBlockEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
