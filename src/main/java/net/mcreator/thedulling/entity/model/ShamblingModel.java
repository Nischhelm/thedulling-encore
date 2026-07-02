package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ShamblingEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShamblingModel extends GeoModel<ShamblingEntity> {
   public ResourceLocation getAnimationResource(ShamblingEntity entity) {
      return new ResourceLocation("thedulling", "animations/flatling.animation.json");
   }

   public ResourceLocation getModelResource(ShamblingEntity entity) {
      return new ResourceLocation("thedulling", "geo/flatling.geo.json");
   }

   public ResourceLocation getTextureResource(ShamblingEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
