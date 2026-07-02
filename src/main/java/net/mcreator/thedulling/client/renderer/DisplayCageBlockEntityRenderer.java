package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mcreator.thedulling.block.DisplayCageBlock;
import net.mcreator.thedulling.block.entity.DisplayCageBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;

public class DisplayCageBlockEntityRenderer implements BlockEntityRenderer<DisplayCageBlockEntity> {
   public DisplayCageBlockEntityRenderer(Context context) {
   }

   public void render(DisplayCageBlockEntity cage, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
      if (cage.getLevel() != null) {
         LivingEntity entity = cage.getOrCreatePreviewEntity();
         if (entity != null) {
            entity.tickCount = (int)cage.getLevel().getGameTime();
            entity.setYRot(0.0F);
            entity.yRotO = 0.0F;
            entity.setXRot(0.0F);
            entity.xRotO = 0.0F;
            entity.yHeadRot = 0.0F;
            entity.yHeadRotO = 0.0F;
            entity.yBodyRot = 0.0F;
            entity.yBodyRotO = 0.0F;
            entity.hurtTime = 0;
            entity.deathTime = 0;
            float scale = this.computeScale(entity);
            Direction facing = (Direction)cage.getBlockState().getValue(DisplayCageBlock.FACING);
            float yaw = 180.0F - facing.toYRot();
            EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            poseStack.pushPose();
            poseStack.translate(0.5, 0.02, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.scale(scale, scale, scale);
            dispatcher.setRenderShadow(false);
            dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, partialTick, poseStack, buffer, packedLight);
            dispatcher.setRenderShadow(true);
            poseStack.popPose();
         }
      }
   }

   private float computeScale(LivingEntity entity) {
      float width = Math.max(entity.getBbWidth(), 0.1F);
      float height = Math.max(entity.getBbHeight(), 0.1F);
      float maxHorizontal = 0.7F;
      float maxHeight = 0.8F;
      float widthScale = maxHorizontal / width;
      float heightScale = maxHeight / height;
      float scale = Math.min(widthScale, heightScale);
      return Math.min(scale, 1.0F);
   }
}
