package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.BuilderEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BuilderModel extends GeoModel<BuilderEntity> {
   public ResourceLocation getAnimationResource(BuilderEntity entity) {
      return new ResourceLocation("thedulling", "animations/builder.animation.json");
   }

   public ResourceLocation getModelResource(BuilderEntity entity) {
      return new ResourceLocation("thedulling", "geo/builder.geo.json");
   }

   public ResourceLocation getTextureResource(BuilderEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
