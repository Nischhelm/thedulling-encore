package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullgunnerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullgunnerModel extends GeoModel<DullgunnerEntity> {
   public ResourceLocation getAnimationResource(DullgunnerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/perspicacian.animation.json");
   }

   public ResourceLocation getModelResource(DullgunnerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/perspicacian.geo.json");
   }

   public ResourceLocation getTextureResource(DullgunnerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
