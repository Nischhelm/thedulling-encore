package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.YVXZEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class YVXZModel extends GeoModel<YVXZEntity> {
   public ResourceLocation getAnimationResource(YVXZEntity entity) {
      return new ResourceLocation("thedulling", "animations/yvxz.animation.json");
   }

   public ResourceLocation getModelResource(YVXZEntity entity) {
      return new ResourceLocation("thedulling", "geo/yvxz.geo.json");
   }

   public ResourceLocation getTextureResource(YVXZEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
