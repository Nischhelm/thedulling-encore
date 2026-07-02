package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.GreatDevourerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GreatDevourerModel extends GeoModel<GreatDevourerEntity> {
   public ResourceLocation getAnimationResource(GreatDevourerEntity entity) {
      return new ResourceLocation("thedulling", "animations/devourer.animation.json");
   }

   public ResourceLocation getModelResource(GreatDevourerEntity entity) {
      return new ResourceLocation("thedulling", "geo/devourer.geo.json");
   }

   public ResourceLocation getTextureResource(GreatDevourerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
