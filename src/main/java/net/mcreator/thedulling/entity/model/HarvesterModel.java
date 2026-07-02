package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.HarvesterEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class HarvesterModel extends GeoModel<HarvesterEntity> {
   public ResourceLocation getAnimationResource(HarvesterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/harvester.animation.json");
   }

   public ResourceLocation getModelResource(HarvesterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/harvester.geo.json");
   }

   public ResourceLocation getTextureResource(HarvesterEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/harvesterfinal.png");
   }
}
