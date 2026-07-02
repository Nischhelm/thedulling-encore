package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ShamblerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShamblerModel extends GeoModel<ShamblerEntity> {
   public ResourceLocation getAnimationResource(ShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/shamblersmaller.animation.json");
   }

   public ResourceLocation getModelResource(ShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/shamblersmaller.geo.json");
   }

   public ResourceLocation getTextureResource(ShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
