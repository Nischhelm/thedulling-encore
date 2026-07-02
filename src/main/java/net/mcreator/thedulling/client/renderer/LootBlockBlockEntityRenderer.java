package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mcreator.thedulling.block.entity.LootBlockBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.network.chat.Component;

public class LootBlockBlockEntityRenderer implements BlockEntityRenderer<LootBlockBlockEntity> {
   public LootBlockBlockEntityRenderer(Context context) {
   }

   public void render(
      LootBlockBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay
   ) {
      Component text = blockEntity.getLootBlockDisplayName();
      if (text != null) {
         Minecraft mc = Minecraft.getInstance();
         Font font = mc.font;
         poseStack.pushPose();
         poseStack.translate(0.5, 1.35, 0.5);
         poseStack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
         poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
         poseStack.scale(0.025F, -0.025F, 0.025F);
         float x = (float)(-font.width(text)) / 2.0F;
         font.drawInBatch(text, x, 0.0F, 16777215, false, poseStack.last().pose(), bufferSource, DisplayMode.SEE_THROUGH, 0, 15728880);
         poseStack.popPose();
      }
   }
}
