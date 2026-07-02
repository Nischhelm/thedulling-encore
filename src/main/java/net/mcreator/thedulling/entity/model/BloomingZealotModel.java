package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.BloomingZealotEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class BloomingZealotModel extends GeoModel<BloomingZealotEntity> {
   public ResourceLocation getAnimationResource(BloomingZealotEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/zealot.animation.json");
   }

   public ResourceLocation getModelResource(BloomingZealotEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/zealot.geo.json");
   }

   public ResourceLocation getTextureResource(BloomingZealotEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(BloomingZealotEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("bone6");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
