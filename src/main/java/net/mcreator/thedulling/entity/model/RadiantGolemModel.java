package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.RadiantGolemEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class RadiantGolemModel extends GeoModel<RadiantGolemEntity> {
   public ResourceLocation getAnimationResource(RadiantGolemEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/radiant_construct.animation.json");
   }

   public ResourceLocation getModelResource(RadiantGolemEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/radiant_construct.geo.json");
   }

   public ResourceLocation getTextureResource(RadiantGolemEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/radiant_construct.png");
   }
}
