package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.WatchfulShamblerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class WatchfulShamblerModel extends GeoModel<WatchfulShamblerEntity> {
   public ResourceLocation getAnimationResource(WatchfulShamblerEntity entity) {
      return new ResourceLocation("thedulling", "animations/watchsmaller1.animation.json");
   }

   public ResourceLocation getModelResource(WatchfulShamblerEntity entity) {
      return new ResourceLocation("thedulling", "geo/watchsmaller1.geo.json");
   }

   public ResourceLocation getTextureResource(WatchfulShamblerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
