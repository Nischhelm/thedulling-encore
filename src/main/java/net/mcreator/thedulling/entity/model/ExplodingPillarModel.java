package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ExplodingPillarEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ExplodingPillarModel extends GeoModel<ExplodingPillarEntity> {
   public ResourceLocation getAnimationResource(ExplodingPillarEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/pillar.animation.json");
   }

   public ResourceLocation getModelResource(ExplodingPillarEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/pillar.geo.json");
   }

   public ResourceLocation getTextureResource(ExplodingPillarEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
