package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.GorelickTumorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GorelickTumorModel extends GeoModel<GorelickTumorEntity> {
   public ResourceLocation getAnimationResource(GorelickTumorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/gorelicktumor.animation.json");
   }

   public ResourceLocation getModelResource(GorelickTumorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/gorelicktumor.geo.json");
   }

   public ResourceLocation getTextureResource(GorelickTumorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
