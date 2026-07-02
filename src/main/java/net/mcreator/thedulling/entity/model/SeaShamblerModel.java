package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SeaShamblerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SeaShamblerModel extends GeoModel<SeaShamblerEntity> {
   public ResourceLocation getAnimationResource(SeaShamblerEntity entity) {
      return new ResourceLocation("thedulling", "animations/shuffler.animation.json");
   }

   public ResourceLocation getModelResource(SeaShamblerEntity entity) {
      return new ResourceLocation("thedulling", "geo/shuffler.geo.json");
   }

   public ResourceLocation getTextureResource(SeaShamblerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
