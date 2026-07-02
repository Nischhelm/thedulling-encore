package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DestroyerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DestroyerModel extends GeoModel<DestroyerEntity> {
   public ResourceLocation getAnimationResource(DestroyerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/destroyer.animation.json");
   }

   public ResourceLocation getModelResource(DestroyerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/destroyer.geo.json");
   }

   public ResourceLocation getTextureResource(DestroyerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
