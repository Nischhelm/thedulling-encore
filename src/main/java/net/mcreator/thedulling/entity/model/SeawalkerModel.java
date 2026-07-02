package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SeawalkerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SeawalkerModel extends GeoModel<SeawalkerEntity> {
   public ResourceLocation getAnimationResource(SeawalkerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/seawalker.animation.json");
   }

   public ResourceLocation getModelResource(SeawalkerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/seawalker.geo.json");
   }

   public ResourceLocation getTextureResource(SeawalkerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
