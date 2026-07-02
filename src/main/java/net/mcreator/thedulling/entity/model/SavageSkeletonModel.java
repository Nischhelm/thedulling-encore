package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SavageSkeletonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class SavageSkeletonModel extends GeoModel<SavageSkeletonEntity> {
   public ResourceLocation getAnimationResource(SavageSkeletonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/skellington.animation.json");
   }

   public ResourceLocation getModelResource(SavageSkeletonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/skellington.geo.json");
   }

   public ResourceLocation getTextureResource(SavageSkeletonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(SavageSkeletonEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("skull");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
