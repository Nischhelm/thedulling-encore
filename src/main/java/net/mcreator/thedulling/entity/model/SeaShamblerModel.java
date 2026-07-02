package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SeaShamblerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SeaShamblerModel extends GeoModel<SeaShamblerEntity> {
   public ResourceLocation getAnimationResource(SeaShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/shuffler.animation.json");
   }

   public ResourceLocation getModelResource(SeaShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/shuffler.geo.json");
   }

   public ResourceLocation getTextureResource(SeaShamblerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
