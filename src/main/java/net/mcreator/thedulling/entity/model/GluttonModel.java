package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.GluttonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GluttonModel extends GeoModel<GluttonEntity> {
   public ResourceLocation getAnimationResource(GluttonEntity entity) {
      return new ResourceLocation("thedulling", "animations/glutton.animation.json");
   }

   public ResourceLocation getModelResource(GluttonEntity entity) {
      return new ResourceLocation("thedulling", "geo/glutton.geo.json");
   }

   public ResourceLocation getTextureResource(GluttonEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
