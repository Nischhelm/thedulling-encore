package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.GulperEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GulperModel extends GeoModel<GulperEntity> {
   public ResourceLocation getAnimationResource(GulperEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/gulper.animation.json");
   }

   public ResourceLocation getModelResource(GulperEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/gulper.geo.json");
   }

   public ResourceLocation getTextureResource(GulperEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
