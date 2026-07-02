package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.AbductorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AbductorModel extends GeoModel<AbductorEntity> {
   public ResourceLocation getAnimationResource(AbductorEntity entity) {
      return new ResourceLocation("thedulling", "animations/abductor.animation.json");
   }

   public ResourceLocation getModelResource(AbductorEntity entity) {
      return new ResourceLocation("thedulling", "geo/abductor.geo.json");
   }

   public ResourceLocation getTextureResource(AbductorEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
