package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.RunnerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class RunnerModel extends GeoModel<RunnerEntity> {
   public ResourceLocation getAnimationResource(RunnerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/funnyrunner.animation.json");
   }

   public ResourceLocation getModelResource(RunnerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/funnyrunner.geo.json");
   }

   public ResourceLocation getTextureResource(RunnerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
