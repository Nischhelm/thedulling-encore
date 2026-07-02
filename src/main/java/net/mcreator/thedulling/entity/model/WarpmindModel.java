package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.WarpmindEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class WarpmindModel extends GeoModel<WarpmindEntity> {
   public ResourceLocation getAnimationResource(WarpmindEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/warpmind.animation.json");
   }

   public ResourceLocation getModelResource(WarpmindEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/warpmind.geo.json");
   }

   public ResourceLocation getTextureResource(WarpmindEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
