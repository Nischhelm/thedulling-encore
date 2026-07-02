package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullcopterEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullcopterModel extends GeoModel<DullcopterEntity> {
   public ResourceLocation getAnimationResource(DullcopterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/dullcopter.animation.json");
   }

   public ResourceLocation getModelResource(DullcopterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/dullcopter.geo.json");
   }

   public ResourceLocation getTextureResource(DullcopterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
