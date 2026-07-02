package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.CrusherEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CrusherModel extends GeoModel<CrusherEntity> {
   public ResourceLocation getAnimationResource(CrusherEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/crusherfixed.animation.json");
   }

   public ResourceLocation getModelResource(CrusherEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/crusherfixed.geo.json");
   }

   public ResourceLocation getTextureResource(CrusherEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
