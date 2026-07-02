package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ProtectorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ProtectorModel extends GeoModel<ProtectorEntity> {
   public ResourceLocation getAnimationResource(ProtectorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/protector.animation.json");
   }

   public ResourceLocation getModelResource(ProtectorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/protector.geo.json");
   }

   public ResourceLocation getTextureResource(ProtectorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
