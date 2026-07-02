package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullwyrmBodyEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullwyrmBodyModel extends GeoModel<DullwyrmBodyEntity> {
   public ResourceLocation getAnimationResource(DullwyrmBodyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/dullwyrm.animation.json");
   }

   public ResourceLocation getModelResource(DullwyrmBodyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/dullwyrm.geo.json");
   }

   public ResourceLocation getTextureResource(DullwyrmBodyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
