package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.NullifierHeartEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class NullifierHeartModel extends GeoModel<NullifierHeartEntity> {
   public ResourceLocation getAnimationResource(NullifierHeartEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/nullifierheart.animation.json");
   }

   public ResourceLocation getModelResource(NullifierHeartEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/nullifierheart.geo.json");
   }

   public ResourceLocation getTextureResource(NullifierHeartEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
