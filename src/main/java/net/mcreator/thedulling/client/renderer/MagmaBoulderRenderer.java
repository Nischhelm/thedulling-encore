package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.MagmaBoulderEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class MagmaBoulderRenderer extends EntityRenderer<MagmaBoulderEntity> {
   private final BlockRenderDispatcher blockRenderer = Minecraft.getInstance().getBlockRenderer();

   public MagmaBoulderRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.75F;
   }

   public void render(MagmaBoulderEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      BlockState state = Blocks.MAGMA_BLOCK.defaultBlockState();
      poseStack.pushPose();
      poseStack.translate(0.0, 0.5, 0.0);
      float yaw = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
      float pitch = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());
      float spin = ((float)entity.tickCount + partialTicks) * 18.0F;
      poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
      poseStack.mulPose(Axis.ZP.rotationDegrees(pitch));
      poseStack.mulPose(Axis.XP.rotationDegrees(spin));
      poseStack.translate(-0.5, -0.5, -0.5);
      this.blockRenderer.renderSingleBlock(state, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
   }

   public ResourceLocation getTextureLocation(MagmaBoulderEntity entity) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
