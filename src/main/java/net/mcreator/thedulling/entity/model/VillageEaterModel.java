package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.VillageEaterEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class VillageEaterModel extends GeoModel<VillageEaterEntity> {
   public ResourceLocation getAnimationResource(VillageEaterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/village_eater.animation.json");
   }

   public ResourceLocation getModelResource(VillageEaterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/village_eater.geo.json");
   }

   public ResourceLocation getTextureResource(VillageEaterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
