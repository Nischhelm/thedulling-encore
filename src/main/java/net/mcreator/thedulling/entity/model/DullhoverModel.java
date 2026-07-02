package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullhoverEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullhoverModel extends GeoModel<DullhoverEntity> {
   public ResourceLocation getAnimationResource(DullhoverEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/dullhover.animation.json");
   }

   public ResourceLocation getModelResource(DullhoverEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/dullhover.geo.json");
   }

   public ResourceLocation getTextureResource(DullhoverEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
