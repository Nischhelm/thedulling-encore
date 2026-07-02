package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ProbeEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ProbeModel extends GeoModel<ProbeEntity> {
   public ResourceLocation getAnimationResource(ProbeEntity entity) {
      return new ResourceLocation("thedulling", "animations/dullingprobe.animation.json");
   }

   public ResourceLocation getModelResource(ProbeEntity entity) {
      return new ResourceLocation("thedulling", "geo/dullingprobe.geo.json");
   }

   public ResourceLocation getTextureResource(ProbeEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
