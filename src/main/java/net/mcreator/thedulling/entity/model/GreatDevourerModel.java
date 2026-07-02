package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.GreatDevourerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GreatDevourerModel extends GeoModel<GreatDevourerEntity> {
   public ResourceLocation getAnimationResource(GreatDevourerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/devourer.animation.json");
   }

   public ResourceLocation getModelResource(GreatDevourerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/devourer.geo.json");
   }

   public ResourceLocation getTextureResource(GreatDevourerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
