package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.WarbleEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class WarbleModel extends GeoModel<WarbleEntity> {
   public ResourceLocation getAnimationResource(WarbleEntity entity) {
      return new ResourceLocation("thedulling", "animations/warble.animation.json");
   }

   public ResourceLocation getModelResource(WarbleEntity entity) {
      return new ResourceLocation("thedulling", "geo/warble.geo.json");
   }

   public ResourceLocation getTextureResource(WarbleEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
