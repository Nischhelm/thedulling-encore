package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullcubeEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullcubeModel extends GeoModel<DullcubeEntity> {
   public ResourceLocation getAnimationResource(DullcubeEntity entity) {
      return new ResourceLocation("thedulling", "animations/dullcube.animation.json");
   }

   public ResourceLocation getModelResource(DullcubeEntity entity) {
      return new ResourceLocation("thedulling", "geo/dullcube.geo.json");
   }

   public ResourceLocation getTextureResource(DullcubeEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
