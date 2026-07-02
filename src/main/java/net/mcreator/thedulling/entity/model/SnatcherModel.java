package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SnatcherEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SnatcherModel extends GeoModel<SnatcherEntity> {
   public ResourceLocation getAnimationResource(SnatcherEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/snatcher.animation.json");
   }

   public ResourceLocation getModelResource(SnatcherEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/snatcher.geo.json");
   }

   public ResourceLocation getTextureResource(SnatcherEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
