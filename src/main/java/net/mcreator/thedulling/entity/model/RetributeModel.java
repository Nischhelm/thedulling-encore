package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.RetributeEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class RetributeModel extends GeoModel<RetributeEntity> {
   public ResourceLocation getAnimationResource(RetributeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/retribute.animation.json");
   }

   public ResourceLocation getModelResource(RetributeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/retribute.geo.json");
   }

   public ResourceLocation getTextureResource(RetributeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
