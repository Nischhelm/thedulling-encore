package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.StainEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class StainModel extends GeoModel<StainEntity> {
   public ResourceLocation getAnimationResource(StainEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/stainerator.animation.json");
   }

   public ResourceLocation getModelResource(StainEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/stainerator.geo.json");
   }

   public ResourceLocation getTextureResource(StainEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
