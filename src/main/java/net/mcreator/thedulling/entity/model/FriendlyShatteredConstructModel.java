package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.FriendlyShatteredConstructEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FriendlyShatteredConstructModel extends GeoModel<FriendlyShatteredConstructEntity> {
   public ResourceLocation getAnimationResource(FriendlyShatteredConstructEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/shatteredconstruct.animation.json");
   }

   public ResourceLocation getModelResource(FriendlyShatteredConstructEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/shatteredconstruct.geo.json");
   }

   public ResourceLocation getTextureResource(FriendlyShatteredConstructEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
