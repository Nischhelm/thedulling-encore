package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullchestEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullchestModel extends GeoModel<DullchestEntity> {
   public ResourceLocation getAnimationResource(DullchestEntity entity) {
      return new ResourceLocation("thedulling", "animations/dullchest.animation.json");
   }

   public ResourceLocation getModelResource(DullchestEntity entity) {
      return new ResourceLocation("thedulling", "geo/dullchest.geo.json");
   }

   public ResourceLocation getTextureResource(DullchestEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
