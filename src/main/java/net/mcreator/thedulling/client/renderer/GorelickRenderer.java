package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.GorelickEntity;
import net.mcreator.thedulling.entity.model.GorelickModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

public class GorelickRenderer extends GeoEntityRenderer<GorelickEntity> {
   private static final float HELD_X = 0.0F;
   private static final float HELD_Y = -1.5F;
   private static final float HELD_Z = 0.2F;
   private static final float HELD_SCALE = 1.0F;
   private static final float MAIN_ROT_X = -85.0F;
   private static final float MAIN_ROT_Y = 0.0F;
   private static final float MAIN_ROT_Z = 0.0F;
   private static final float OFF_ROT_X = 180.0F;
   private static final float OFF_ROT_Y = 0.0F;
   private static final float OFF_ROT_Z = 0.0F;

   public GorelickRenderer(Context renderManager) {
      super(renderManager, new GorelickModel());
      this.addRenderLayer(
         new BlockAndItemGeoLayer<GorelickEntity>(this) {
            protected ItemStack getStackForBone(GeoBone bone, GorelickEntity entity) {
               String name = bone.getName();
               if ("right_arm_bottom".equals(name)) {
                  return entity.getMainHandItem();
               } else {
                  return "left_arm_bottom".equals(name) ? entity.getOffhandItem() : ItemStack.EMPTY;
               }
            }

            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, GorelickEntity entity) {
               return "left_arm_bottom".equals(bone.getName()) ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            protected void renderStackForBone(
               PoseStack poseStack,
               GeoBone bone,
               ItemStack stack,
               GorelickEntity entity,
               MultiBufferSource bufferSource,
               float partialTick,
               int packedLight,
               int packedOverlay
            ) {
               poseStack.translate(0.0F, -1.5F, 0.2F);
               if ("left_arm_bottom".equals(bone.getName())) {
                  poseStack.translate(0.0F, 0.2F, 0.0F);
                  poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
               }

               boolean left = "left_arm_bottom".equals(bone.getName());
               float rx = left ? 180.0F : -85.0F;
               float ry = left ? 0.0F : 0.0F;
               float rz = left ? 0.0F : 0.0F;
               if (rx != 0.0F) {
                  poseStack.mulPose(Axis.XP.rotationDegrees(rx));
               }

               if (ry != 0.0F) {
                  poseStack.mulPose(Axis.YP.rotationDegrees(ry));
               }

               if (rz != 0.0F) {
                  poseStack.mulPose(Axis.ZP.rotationDegrees(rz));
               }

               poseStack.scale(1.0F, 1.0F, 1.0F);
               super.renderStackForBone(poseStack, bone, stack, entity, bufferSource, partialTick, packedLight, packedOverlay);
            }
         }
      );
      this.shadowRadius = 1.0F;
   }

   public RenderType getRenderType(GorelickEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      GorelickEntity entity,
      BakedGeoModel model,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      boolean isReRender,
      float partialTick,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      float scale = 1.0F;
      this.scaleHeight = scale;
      this.scaleWidth = scale;
      super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
