package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.GelbombEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GelbombModel extends GeoModel<GelbombEntity> {
   public ResourceLocation getAnimationResource(GelbombEntity entity) {
      return new ResourceLocation("thedulling", "animations/gelbomb.animation.json");
   }

   public ResourceLocation getModelResource(GelbombEntity entity) {
      return new ResourceLocation("thedulling", "geo/gelbomb.geo.json");
   }

   public ResourceLocation getTextureResource(GelbombEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
