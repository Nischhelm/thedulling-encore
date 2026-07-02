package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ApostleEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ApostleModel extends GeoModel<ApostleEntity> {
   public ResourceLocation getAnimationResource(ApostleEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/apostle1.animation.json");
   }

   public ResourceLocation getModelResource(ApostleEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/apostle1.geo.json");
   }

   public ResourceLocation getTextureResource(ApostleEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
