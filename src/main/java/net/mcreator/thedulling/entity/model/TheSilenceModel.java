package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.TheSilenceEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TheSilenceModel extends GeoModel<TheSilenceEntity> {
   public ResourceLocation getAnimationResource(TheSilenceEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/thesilence.animation.json");
   }

   public ResourceLocation getModelResource(TheSilenceEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/thesilence.geo.json");
   }

   public ResourceLocation getTextureResource(TheSilenceEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
