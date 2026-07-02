package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.WatchfulShamblerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class WatchfulShamblerModel extends GeoModel<WatchfulShamblerEntity> {
   public ResourceLocation getAnimationResource(WatchfulShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/watchsmaller1.animation.json");
   }

   public ResourceLocation getModelResource(WatchfulShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/watchsmaller1.geo.json");
   }

   public ResourceLocation getTextureResource(WatchfulShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
