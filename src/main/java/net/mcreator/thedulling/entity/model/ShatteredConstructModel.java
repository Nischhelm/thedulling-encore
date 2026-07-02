package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ShatteredConstructEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShatteredConstructModel extends GeoModel<ShatteredConstructEntity> {
   public ResourceLocation getAnimationResource(ShatteredConstructEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/shatteredconstruct.animation.json");
   }

   public ResourceLocation getModelResource(ShatteredConstructEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/shatteredconstruct.geo.json");
   }

   public ResourceLocation getTextureResource(ShatteredConstructEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
