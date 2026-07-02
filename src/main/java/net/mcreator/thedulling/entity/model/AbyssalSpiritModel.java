package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.AbyssalSpiritEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AbyssalSpiritModel extends GeoModel<AbyssalSpiritEntity> {
   public ResourceLocation getAnimationResource(AbyssalSpiritEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/abyssal_spirit.animation.json");
   }

   public ResourceLocation getModelResource(AbyssalSpiritEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/abyssal_spirit.geo.json");
   }

   public ResourceLocation getTextureResource(AbyssalSpiritEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
