package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.InjectorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class InjectorModel extends GeoModel<InjectorEntity> {
   public ResourceLocation getAnimationResource(InjectorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/injector.animation.json");
   }

   public ResourceLocation getModelResource(InjectorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/injector.geo.json");
   }

   public ResourceLocation getTextureResource(InjectorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
