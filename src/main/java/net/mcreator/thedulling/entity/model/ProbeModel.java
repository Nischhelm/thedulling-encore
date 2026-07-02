package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ProbeEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ProbeModel extends GeoModel<ProbeEntity> {
   public ResourceLocation getAnimationResource(ProbeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/dullingprobe.animation.json");
   }

   public ResourceLocation getModelResource(ProbeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/dullingprobe.geo.json");
   }

   public ResourceLocation getTextureResource(ProbeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
