package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ArcaneEnergyEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ArcaneEnergyModel extends GeoModel<ArcaneEnergyEntity> {
   public ResourceLocation getAnimationResource(ArcaneEnergyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/arcaneenergy.animation.json");
   }

   public ResourceLocation getModelResource(ArcaneEnergyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/arcaneenergy.geo.json");
   }

   public ResourceLocation getTextureResource(ArcaneEnergyEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
