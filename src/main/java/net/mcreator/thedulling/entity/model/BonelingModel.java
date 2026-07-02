package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.BonelingEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class BonelingModel extends GeoModel<BonelingEntity> {
   public ResourceLocation getAnimationResource(BonelingEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/boneling.animation.json");
   }

   public ResourceLocation getModelResource(BonelingEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/boneling.geo.json");
   }

   public ResourceLocation getTextureResource(BonelingEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(BonelingEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("head");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
