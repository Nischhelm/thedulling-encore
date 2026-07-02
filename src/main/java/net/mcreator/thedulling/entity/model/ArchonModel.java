package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ArchonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ArchonModel extends GeoModel<ArchonEntity> {
   public ResourceLocation getAnimationResource(ArchonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/trespasser.animation.json");
   }

   public ResourceLocation getModelResource(ArchonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/trespasser.geo.json");
   }

   public ResourceLocation getTextureResource(ArchonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
