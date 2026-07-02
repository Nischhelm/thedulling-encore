package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DimensionalEnergyEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DimensionalEnergyModel extends GeoModel<DimensionalEnergyEntity> {
   public ResourceLocation getAnimationResource(DimensionalEnergyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/arcaneenergy.animation.json");
   }

   public ResourceLocation getModelResource(DimensionalEnergyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/arcaneenergy.geo.json");
   }

   public ResourceLocation getTextureResource(DimensionalEnergyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
