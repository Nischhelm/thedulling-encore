package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SculkDiscipleEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SculkDiscipleModel extends GeoModel<SculkDiscipleEntity> {
   public ResourceLocation getAnimationResource(SculkDiscipleEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/sculkdisciple.animation.json");
   }

   public ResourceLocation getModelResource(SculkDiscipleEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/sculkdisciple.geo.json");
   }

   public ResourceLocation getTextureResource(SculkDiscipleEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
