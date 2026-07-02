package net.mcreator.thedulling.client.renderer;

import net.mcreator.thedulling.entity.DeepwraithEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

public class DeepwraithRenderer extends HumanoidMobRenderer<DeepwraithEntity, HumanoidModel<DeepwraithEntity>> {
   public DeepwraithRenderer(Context context) {
      super(context, new DeepwraithRenderer.DeepwraithHumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
      this.addLayer(
         new HumanoidArmorLayer(
            this,
            new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
            new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
            context.getModelManager()
         )
      );
   }

   public ResourceLocation getTextureLocation(DeepwraithEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/7e041f80a4107e8d.png");
   }

   protected boolean isBodyVisible(DeepwraithEntity entity) {
      return false;
   }

   private static class DeepwraithHumanoidModel extends HumanoidModel<DeepwraithEntity> {
      public DeepwraithHumanoidModel(ModelPart root) {
         super(root);
      }

      public void prepareMobModel(DeepwraithEntity entity, float limbSwing, float limbSwingAmount, float partialTick) {
         super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
         this.setDeepwraithArmPoses(entity);
      }

      private void setDeepwraithArmPoses(DeepwraithEntity entity) {
         ArmPose mainPose = this.getDeepwraithArmPose(entity, InteractionHand.MAIN_HAND);
         ArmPose offPose = this.getDeepwraithArmPose(entity, InteractionHand.OFF_HAND);
         if (mainPose.isTwoHanded()) {
            offPose = entity.getOffhandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
         }

         if (entity.getMainArm() == HumanoidArm.RIGHT) {
            this.rightArmPose = mainPose;
            this.leftArmPose = offPose;
         } else {
            this.rightArmPose = offPose;
            this.leftArmPose = mainPose;
         }
      }

      private ArmPose getDeepwraithArmPose(DeepwraithEntity entity, InteractionHand hand) {
         ItemStack stack = entity.getItemInHand(hand);
         if (stack.isEmpty()) {
            return ArmPose.EMPTY;
         } else {
            if (entity.isUsingItem() && entity.getUsedItemHand() == hand) {
               UseAnim useAnim = stack.getUseAnimation();
               if (useAnim == UseAnim.BLOCK) {
                  return ArmPose.BLOCK;
               }

               if (useAnim == UseAnim.BOW) {
                  return ArmPose.BOW_AND_ARROW;
               }

               if (useAnim == UseAnim.CROSSBOW) {
                  return ArmPose.CROSSBOW_CHARGE;
               }
            }

            return stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack) ? ArmPose.CROSSBOW_HOLD : ArmPose.ITEM;
         }
      }
   }
}
