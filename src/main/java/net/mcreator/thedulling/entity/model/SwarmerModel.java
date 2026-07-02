package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SwarmerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SwarmerModel extends GeoModel<SwarmerEntity> {
   public ResourceLocation getAnimationResource(SwarmerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/theswarm.animation.json");
   }

   public ResourceLocation getModelResource(SwarmerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/theswarm.geo.json");
   }

   public ResourceLocation getTextureResource(SwarmerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
