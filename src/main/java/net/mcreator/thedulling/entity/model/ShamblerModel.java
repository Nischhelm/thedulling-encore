package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ShamblerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShamblerModel extends GeoModel<ShamblerEntity> {
   public ResourceLocation getAnimationResource(ShamblerEntity entity) {
      return new ResourceLocation("thedulling", "animations/shamblersmaller.animation.json");
   }

   public ResourceLocation getModelResource(ShamblerEntity entity) {
      return new ResourceLocation("thedulling", "geo/shamblersmaller.geo.json");
   }

   public ResourceLocation getTextureResource(ShamblerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
