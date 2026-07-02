package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SubjugatorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SubjugatorModel extends GeoModel<SubjugatorEntity> {
   public ResourceLocation getAnimationResource(SubjugatorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/subjugator.animation.json");
   }

   public ResourceLocation getModelResource(SubjugatorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/subjugator.geo.json");
   }

   public ResourceLocation getTextureResource(SubjugatorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
