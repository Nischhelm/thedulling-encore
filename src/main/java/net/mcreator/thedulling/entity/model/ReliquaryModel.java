package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ReliquaryEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ReliquaryModel extends GeoModel<ReliquaryEntity> {
   public ResourceLocation getAnimationResource(ReliquaryEntity entity) {
      return new ResourceLocation("thedulling", "animations/reliquary.animation.json");
   }

   public ResourceLocation getModelResource(ReliquaryEntity entity) {
      return new ResourceLocation("thedulling", "geo/reliquary.geo.json");
   }

   public ResourceLocation getTextureResource(ReliquaryEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
