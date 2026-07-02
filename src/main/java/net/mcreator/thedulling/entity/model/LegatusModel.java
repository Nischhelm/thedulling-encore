package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.LegatusEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class LegatusModel extends GeoModel<LegatusEntity> {
   public ResourceLocation getAnimationResource(LegatusEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/legatus.animation.json");
   }

   public ResourceLocation getModelResource(LegatusEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/legatus.geo.json");
   }

   public ResourceLocation getTextureResource(LegatusEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(LegatusEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("torso");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
