package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.StargazerAnchoriteEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class StargazerAnchoriteModel extends GeoModel<StargazerAnchoriteEntity> {
   public ResourceLocation getAnimationResource(StargazerAnchoriteEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/stargazer_anchorite.animation.json");
   }

   public ResourceLocation getModelResource(StargazerAnchoriteEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/stargazer_anchorite.geo.json");
   }

   public ResourceLocation getTextureResource(StargazerAnchoriteEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(StargazerAnchoriteEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("uppertorso");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
