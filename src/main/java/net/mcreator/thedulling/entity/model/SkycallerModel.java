package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SkycallerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class SkycallerModel extends GeoModel<SkycallerEntity> {
   public ResourceLocation getAnimationResource(SkycallerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/theskycaller.animation.json");
   }

   public ResourceLocation getModelResource(SkycallerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/theskycaller.geo.json");
   }

   public ResourceLocation getTextureResource(SkycallerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(SkycallerEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("body");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
