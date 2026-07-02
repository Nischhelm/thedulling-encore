package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ChronomancerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ChronomancerModel extends GeoModel<ChronomancerEntity> {
   public ResourceLocation getAnimationResource(ChronomancerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/chronomancer.animation.json");
   }

   public ResourceLocation getModelResource(ChronomancerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/chronomancer.geo.json");
   }

   public ResourceLocation getTextureResource(ChronomancerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
