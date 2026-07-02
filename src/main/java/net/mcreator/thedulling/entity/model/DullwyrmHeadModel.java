package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullwyrmHeadEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullwyrmHeadModel extends GeoModel<DullwyrmHeadEntity> {
   public ResourceLocation getAnimationResource(DullwyrmHeadEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/dullwyrm.animation.json");
   }

   public ResourceLocation getModelResource(DullwyrmHeadEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/dullwyrm.geo.json");
   }

   public ResourceLocation getTextureResource(DullwyrmHeadEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
