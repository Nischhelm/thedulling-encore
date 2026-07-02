package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ChronomancerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ChronomancerModel extends GeoModel<ChronomancerEntity> {
   public ResourceLocation getAnimationResource(ChronomancerEntity entity) {
      return new ResourceLocation("thedulling", "animations/chronomancer.animation.json");
   }

   public ResourceLocation getModelResource(ChronomancerEntity entity) {
      return new ResourceLocation("thedulling", "geo/chronomancer.geo.json");
   }

   public ResourceLocation getTextureResource(ChronomancerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
