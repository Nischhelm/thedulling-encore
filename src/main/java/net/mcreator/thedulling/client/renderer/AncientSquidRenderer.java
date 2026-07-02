package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.AncientSquidEntity;
import net.minecraft.client.model.SquidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class AncientSquidRenderer extends MobRenderer<AncientSquidEntity, SquidModel<AncientSquidEntity>> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/ancient_squid.png");

   public AncientSquidRenderer(Context context) {
      super(context, new SquidModel(context.bakeLayer(ModelLayers.SQUID)), 0.7F);
   }

   public ResourceLocation getTextureLocation(AncientSquidEntity entity) {
      return TEXTURE;
   }

   protected float getBob(AncientSquidEntity entity, float partialTick) {
      return Mth.lerp(partialTick, entity.oldTentacleAngle, entity.tentacleAngle);
   }

   protected void setupRotations(AncientSquidEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
      float xRot = Mth.lerp(partialTick, entity.xBodyRotO, entity.xBodyRot);
      float zRot = Mth.lerp(partialTick, entity.zBodyRotO, entity.zBodyRot);
      poseStack.translate(0.0F, 0.5F, 0.0F);
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - rotationYaw));
      poseStack.mulPose(Axis.XP.rotationDegrees(xRot));
      poseStack.mulPose(Axis.YP.rotationDegrees(zRot));
      poseStack.translate(0.0F, -1.2F, 0.0F);
   }
}
