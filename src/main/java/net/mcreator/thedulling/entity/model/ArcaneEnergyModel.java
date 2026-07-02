package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ArcaneEnergyEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ArcaneEnergyModel extends GeoModel<ArcaneEnergyEntity> {
   public ResourceLocation getAnimationResource(ArcaneEnergyEntity entity) {
      return new ResourceLocation("thedulling", "animations/arcaneenergy.animation.json");
   }

   public ResourceLocation getModelResource(ArcaneEnergyEntity entity) {
      return new ResourceLocation("thedulling", "geo/arcaneenergy.geo.json");
   }

   public ResourceLocation getTextureResource(ArcaneEnergyEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
