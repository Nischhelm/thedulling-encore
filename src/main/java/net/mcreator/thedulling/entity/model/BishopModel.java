package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.BishopEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BishopModel extends GeoModel<BishopEntity> {
   public ResourceLocation getAnimationResource(BishopEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/bishop.animation.json");
   }

   public ResourceLocation getModelResource(BishopEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/bishop.geo.json");
   }

   public ResourceLocation getTextureResource(BishopEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
