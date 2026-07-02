package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullgunnerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullgunnerModel extends GeoModel<DullgunnerEntity> {
   public ResourceLocation getAnimationResource(DullgunnerEntity entity) {
      return new ResourceLocation("thedulling", "animations/perspicacian.animation.json");
   }

   public ResourceLocation getModelResource(DullgunnerEntity entity) {
      return new ResourceLocation("thedulling", "geo/perspicacian.geo.json");
   }

   public ResourceLocation getTextureResource(DullgunnerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
