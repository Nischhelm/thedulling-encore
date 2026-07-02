package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ShatteredConstructEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShatteredConstructModel extends GeoModel<ShatteredConstructEntity> {
   public ResourceLocation getAnimationResource(ShatteredConstructEntity entity) {
      return new ResourceLocation("thedulling", "animations/shatteredconstruct.animation.json");
   }

   public ResourceLocation getModelResource(ShatteredConstructEntity entity) {
      return new ResourceLocation("thedulling", "geo/shatteredconstruct.geo.json");
   }

   public ResourceLocation getTextureResource(ShatteredConstructEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
