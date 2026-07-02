package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.AbductorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AbductorModel extends GeoModel<AbductorEntity> {
   public ResourceLocation getAnimationResource(AbductorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/abductor.animation.json");
   }

   public ResourceLocation getModelResource(AbductorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/abductor.geo.json");
   }

   public ResourceLocation getTextureResource(AbductorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
